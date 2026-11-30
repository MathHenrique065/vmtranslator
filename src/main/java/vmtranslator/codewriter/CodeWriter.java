package vmtranslator.codewriter;

import vmtranslator.parser.CommandType;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Gera código Assembly Hack equivalente aos comandos VM recebidos.
 */
public class CodeWriter implements Closeable {
    private final BufferedWriter writer;
    private String currentFileName = "";
    private int labelCounter = 0;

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
        throw new UnsupportedOperationException("Segmento ainda não implementado: " + segment);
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
