package vmtranslator.main;

import vmtranslator.codewriter.CodeWriter;
import vmtranslator.parser.CommandType;
import vmtranslator.parser.Parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Ponto de entrada da CLI do VMTranslator (suporta arquivo .vm ou diretório).
 */
public class Main {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: vmtranslator <arquivo.vm | diretorio>");
            System.exit(1);
        }

        Path inputPath = Path.of(args[0]).toAbsolutePath().normalize();
        try {
            Path outputPath = translate(inputPath);
            System.out.println("Arquivo gerado: " + outputPath);
        } catch (IOException | RuntimeException e) {
            System.err.println("Erro na tradução: " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * Traduz um arquivo .vm ou todos os arquivos .vm de um diretório para um único .asm.
     *
     * @param inputPath caminho do arquivo .vm ou diretório
     * @return caminho do arquivo .asm gerado
     */
    public static Path translate(Path inputPath) throws IOException {
        if (Files.isDirectory(inputPath)) {
            return translateDirectory(inputPath);
        }
        if (Files.isRegularFile(inputPath) && inputPath.getFileName().toString().endsWith(".vm")) {
            String baseName = stripVmExtension(inputPath);
            Path outputPath = inputPath.resolveSibling(baseName + ".asm");
            try (CodeWriter writer = new CodeWriter(outputPath)) {
                translateFile(inputPath, baseName, writer);
            }
            return outputPath;
        }
        throw new IllegalArgumentException("Entrada inválida (esperado arquivo .vm ou diretório): " + inputPath);
    }

    private static Path translateDirectory(Path dirPath) throws IOException {
        List<Path> vmFiles;
        try (Stream<Path> entries = Files.list(dirPath)) {
            vmFiles = entries
                .filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().endsWith(".vm"))
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();
        }
        if (vmFiles.isEmpty()) {
            throw new IllegalArgumentException("Nenhum arquivo .vm encontrado em: " + dirPath);
        }

        String dirName = dirPath.getFileName().toString();
        Path outputPath = dirPath.resolve(dirName + ".asm");
        boolean needsBootstrap = hasSysInit(vmFiles);

        try (CodeWriter writer = new CodeWriter(outputPath)) {
            if (needsBootstrap) {
                writer.writeInit();
            }
            for (Path vmFile : vmFiles) {
                translateFile(vmFile, stripVmExtension(vmFile), writer);
            }
        }
        return outputPath;
    }

    private static boolean hasSysInit(List<Path> vmFiles) throws IOException {
        for (Path vmFile : vmFiles) {
            if ("Sys.vm".equals(vmFile.getFileName().toString())) {
                return true;
            }
            Parser parser = new Parser(vmFile);
            while (parser.hasMoreCommands()) {
                parser.advance();
                if (parser.commandType() == CommandType.C_FUNCTION && "Sys.init".equals(parser.arg1())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String stripVmExtension(Path vmFile) {
        String fileName = vmFile.getFileName().toString();
        return fileName.substring(0, fileName.length() - 3);
    }

    protected static void translateFile(Path vmFile, String baseName, CodeWriter writer) throws IOException {
        writer.setFileName(baseName);
        Parser parser = new Parser(vmFile);
        while (parser.hasMoreCommands()) {
            parser.advance();
            CommandType type = parser.commandType();
            switch (type) {
                case C_ARITHMETIC -> writer.writeArithmetic(parser.arg1());
                case C_PUSH, C_POP -> writer.writePushPop(type, parser.arg1(), parser.arg2());
                case C_LABEL -> writer.writeLabel(parser.arg1());
                case C_GOTO -> writer.writeGoto(parser.arg1());
                case C_IF -> writer.writeIf(parser.arg1());
                case C_FUNCTION -> writer.writeFunction(parser.arg1(), parser.arg2());
                case C_CALL -> writer.writeCall(parser.arg1(), parser.arg2());
                case C_RETURN -> writer.writeReturn();
            }
        }
    }
}
