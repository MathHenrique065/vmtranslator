package vmtranslator.codewriter;

import vmtranslator.parser.CommandType;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Gera código Assembly Hack equivalente aos comandos VM recebidos.
 */
public class CodeWriter implements Closeable {
    private static final Map<String, String> SEGMENT_POINTERS = Map.of(
        "local", "LCL",
        "argument", "ARG",
        "this", "THIS",
        "that", "THAT"
    );

    private static final List<String> SAVED_FRAME_POINTERS = List.of("LCL", "ARG", "THIS", "THAT");
    private static final List<String> RESTORE_FRAME_POINTERS = List.of("THAT", "THIS", "ARG", "LCL");

    private final BufferedWriter writer;
    private String currentFileName = "";
    private String currentFunction = "";
    private int labelCounter = 0;
    private int callCounter = 0;

    /**
     * Abre (ou cria) o arquivo .asm de destino para escrita.
     *
     * @param outputPath caminho do arquivo .asm
     * @throws IOException caso o arquivo não possa ser aberto
     */
    public CodeWriter(Path outputPath) throws IOException {
        this.writer = Files.newBufferedWriter(outputPath);
    }

    /**
     * Informa ao CodeWriter o nome do arquivo VM atual (usado em variáveis static).
     *
     * @param fileName nome base do arquivo sem extensão .vm
     */
    public void setFileName(String fileName) {
        this.currentFileName = fileName;
        this.currentFunction = "";
    }

    /**
     * Traduz um comando aritmético ou lógico para Assembly Hack.
     */
    public void writeArithmetic(String command) throws IOException {
        writeComment(command);
        switch (command) {
            case "add" -> writeBinaryOp("M=D+M");
            case "sub" -> writeBinaryOp("M=M-D");
            case "and" -> writeBinaryOp("M=D&M");
            case "or" -> writeBinaryOp("M=D|M");
            case "neg" -> writeUnaryOp("M=-M");
            case "not" -> writeUnaryOp("M=!M");
            case "eq" -> writeComparison("JEQ");
            case "gt" -> writeComparison("JGT");
            case "lt" -> writeComparison("JLT");
            default -> throw new IllegalArgumentException("Comando aritmético desconhecido: " + command);
        }
    }

    private void writeBinaryOp(String operation) throws IOException {
        popToD();
        emit("@SP");
        emit("A=M-1");
        emit(operation);
    }

    private void writeUnaryOp(String operation) throws IOException {
        emit("@SP");
        emit("A=M-1");
        emit(operation);
    }

    private void writeComparison(String jumpCondition) throws IOException {
        int id = nextLabelId();
        String trueLabel = "CMP_TRUE_" + id;
        String endLabel = "CMP_END_" + id;

        popToD();
        emit("@SP");
        emit("A=M-1");
        emit("D=M-D");
        emit("@" + trueLabel);
        emit("D;" + jumpCondition);
        emit("@SP");
        emit("A=M-1");
        emit("M=0");
        emit("@" + endLabel);
        emit("0;JMP");
        emit("(" + trueLabel + ")");
        emit("@SP");
        emit("A=M-1");
        emit("M=-1");
        emit("(" + endLabel + ")");
    }

    /**
     * Traduz um comando de push ou pop para Assembly Hack.
     */
    public void writePushPop(CommandType commandType, String segment, int index) throws IOException {
        writeComment(commandType == CommandType.C_PUSH ? "push " + segment + " " + index : "pop " + segment + " " + index);
        if (commandType == CommandType.C_PUSH && "constant".equals(segment)) {
            emit("@" + index);
            emit("D=A");
            pushD();
            return;
        }
        String pointerSymbol = SEGMENT_POINTERS.get(segment);
        if (pointerSymbol != null) {
            if (commandType == CommandType.C_PUSH) {
                emit("@" + pointerSymbol);
                emit("D=M");
                emit("@" + index);
                emit("A=D+A");
                emit("D=M");
                pushD();
            } else {
                emit("@" + pointerSymbol);
                emit("D=M");
                emit("@" + index);
                emit("D=D+A");
                emit("@R13");
                emit("M=D");
                popToD();
                emit("@R13");
                emit("A=M");
                emit("M=D");
            }
            return;
        }
        String directSymbol = resolveDirectSymbol(segment, index);
        if (directSymbol != null) {
            if (commandType == CommandType.C_PUSH) {
                emit("@" + directSymbol);
                emit("D=M");
                pushD();
            } else {
                popToD();
                emit("@" + directSymbol);
                emit("M=D");
            }
            return;
        }
        throw new IllegalArgumentException("Segmento ou operação inválida: " + segment);
    }

    private String resolveDirectSymbol(String segment, int index) {
        return switch (segment) {
            case "temp" -> {
                if (index < 0 || index > 7) {
                    throw new IllegalArgumentException("Índice inválido para temp: " + index);
                }
                yield String.valueOf(5 + index);
            }
            case "pointer" -> switch (index) {
                case 0 -> "THIS";
                case 1 -> "THAT";
                default -> throw new IllegalArgumentException("Índice inválido para pointer: " + index);
            };
            case "static" -> currentFileName + "." + index;
            default -> null;
        };
    }

    /**
     * Traduz o comando label (rótulo local à função atual).
     */
    public void writeLabel(String label) throws IOException {
        writeComment("label " + label);
        emit("(" + scopedLabel(label) + ")");
    }

    /**
     * Traduz o comando goto (salto incondicional).
     */
    public void writeGoto(String label) throws IOException {
        writeComment("goto " + label);
        emit("@" + scopedLabel(label));
        emit("0;JMP");
    }

    /**
     * Traduz o comando if-goto (salto condicional se o topo da pilha for diferente de zero).
     */
    public void writeIf(String label) throws IOException {
        writeComment("if-goto " + label);
        popToD();
        emit("@" + scopedLabel(label));
        emit("D;JNE");
    }

    /**
     * Escreve o código de inicialização (bootstrap): SP = 256 e call Sys.init 0.
     */
    public void writeInit() throws IOException {
        writeComment("bootstrap");
        emit("@256");
        emit("D=A");
        emit("@SP");
        emit("M=D");
        writeCall("Sys.init", 0);
    }

    /**
     * Traduz a declaração de uma função (function nome nVars).
     */
    public void writeFunction(String functionName, int nVars) throws IOException {
        writeComment("function " + functionName + " " + nVars);
        currentFunction = functionName;
        emit("(" + functionName + ")");
        for (int i = 0; i < nVars; i++) {
            emit("@SP");
            emit("A=M");
            emit("M=0");
            emit("@SP");
            emit("M=M+1");
        }
    }

    /**
     * Traduz a chamada de uma função (call nome nArgs).
     */
    public void writeCall(String functionName, int nArgs) throws IOException {
        writeComment("call " + functionName + " " + nArgs);
        String callerScope = currentFunction.isEmpty() ? "BOOTSTRAP" : currentFunction;
        String returnLabel = callerScope + "$ret." + (callCounter++);

        emit("@" + returnLabel);
        emit("D=A");
        pushD();

        for (String pointer : SAVED_FRAME_POINTERS) {
            emit("@" + pointer);
            emit("D=M");
            pushD();
        }

        // ARG = SP - 5 - nArgs
        emit("@SP");
        emit("D=M");
        emit("@5");
        emit("D=D-A");
        if (nArgs > 0) {
            emit("@" + nArgs);
            emit("D=D-A");
        }
        emit("@ARG");
        emit("M=D");

        // LCL = SP
        emit("@SP");
        emit("D=M");
        emit("@LCL");
        emit("M=D");

        emit("@" + functionName);
        emit("0;JMP");
        emit("(" + returnLabel + ")");
    }

    /**
     * Traduz o retorno de função (return).
     */
    public void writeReturn() throws IOException {
        writeComment("return");
        // R13 = endFrame (LCL), R14 = retAddr (*(endFrame - 5))
        emit("@LCL");
        emit("D=M");
        emit("@R13");
        emit("M=D");
        emit("@5");
        emit("A=D-A");
        emit("D=M");
        emit("@R14");
        emit("M=D");

        // *ARG = pop()
        popToD();
        emit("@ARG");
        emit("A=M");
        emit("M=D");

        // SP = ARG + 1
        emit("@ARG");
        emit("D=M+1");
        emit("@SP");
        emit("M=D");

        // Restaura THAT, THIS, ARG e LCL a partir de endFrame
        for (String pointer : RESTORE_FRAME_POINTERS) {
            emit("@R13");
            emit("AM=M-1");
            emit("D=M");
            emit("@" + pointer);
            emit("M=D");
        }

        emit("@R14");
        emit("A=M");
        emit("0;JMP");
    }

    private String scopedLabel(String label) {
        return currentFunction.isEmpty() ? label : currentFunction + "$" + label;
    }

    protected void pushD() throws IOException {
        emit("@SP");
        emit("A=M");
        emit("M=D");
        emit("@SP");
        emit("M=M+1");
    }

    protected void popToD() throws IOException {
        emit("@SP");
        emit("AM=M-1");
        emit("D=M");
    }

    protected void writeComment(String text) throws IOException {
        emit("// " + text);
    }

    protected void emit(String line) throws IOException {
        writer.write(line);
        writer.newLine();
    }

    protected int nextLabelId() {
        return labelCounter++;
    }

    protected String getCurrentFileName() {
        return currentFileName;
    }

    @Override
    public void close() throws IOException {
        writer.close();
    }
}
