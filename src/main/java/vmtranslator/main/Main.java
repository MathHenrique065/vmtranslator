package vmtranslator.main;

import vmtranslator.codewriter.CodeWriter;
import vmtranslator.parser.CommandType;
import vmtranslator.parser.Parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ponto de entrada da CLI do VMTranslator.
 */
public class Main {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: vmtranslator <arquivo.vm>");
            System.exit(1);
        }

        Path inputPath = Path.of(args[0]).toAbsolutePath().normalize();
        try {
            translate(inputPath);
        } catch (IOException | RuntimeException e) {
            System.err.println("Erro na tradução: " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * Traduz um arquivo .vm gerando o arquivo .asm correspondente.
     *
     * @param inputPath caminho do arquivo .vm de entrada
     * @return caminho do arquivo .asm gerado
     */
    public static Path translate(Path inputPath) throws IOException {
        if (!Files.isRegularFile(inputPath) || !inputPath.getFileName().toString().endsWith(".vm")) {
            throw new IllegalArgumentException("Informe um arquivo .vm válido: " + inputPath);
        }

        String fileName = inputPath.getFileName().toString();
        String baseName = fileName.substring(0, fileName.length() - 3);
        Path outputPath = inputPath.resolveSibling(baseName + ".asm");

        try (CodeWriter writer = new CodeWriter(outputPath)) {
            translateFile(inputPath, baseName, writer);
        }
        return outputPath;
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
            }
        }
    }
}
