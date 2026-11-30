package vmtranslator.parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lê um arquivo .vm, remove comentários e espaços em branco e fornece acesso sequencial aos comandos.
 */
public class Parser {
    private final List<String> commands;
    private int currentIndex = -1;
    private String[] currentTokens;

    /**
     * Abre o arquivo VM informado e pré-carrega os comandos válidos.
     *
     * @param sourcePath caminho para o arquivo .vm
     * @throws IOException caso o arquivo não possa ser lido
     */
    public Parser(Path sourcePath) throws IOException {
        List<String> rawLines = Files.readAllLines(sourcePath);
        this.commands = new ArrayList<>();
        for (String line : rawLines) {
            String cleaned = cleanLine(line);
            if (!cleaned.isEmpty()) {
                this.commands.add(cleaned);
            }
        }
    }

    private static String cleanLine(String line) {
        int commentIndex = line.indexOf("//");
        String withoutComment = commentIndex >= 0 ? line.substring(0, commentIndex) : line;
        return withoutComment.trim().replaceAll("\\s+", " ");
    }

    /**
     * Indica se ainda há comandos a processar.
     */
    public boolean hasMoreCommands() {
        return currentIndex + 1 < commands.size();
    }

    /**
     * Avança para o próximo comando válido da entrada.
     */
    public void advance() {
        if (!hasMoreCommands()) {
            throw new IllegalStateException("Não há mais comandos para avançar.");
        }
        currentIndex++;
        currentTokens = commands.get(currentIndex).split(" ");
    }

    /**
     * Retorna a linha normalizada do comando atual.
     */
    public String currentCommand() {
        ensureCommandLoaded();
        return commands.get(currentIndex);
    }

    protected void ensureCommandLoaded() {
        if (currentTokens == null) {
            throw new IllegalStateException("Nenhum comando carregado; chame advance() primeiro.");
        }
    }

    protected String[] getCurrentTokens() {
        ensureCommandLoaded();
        return currentTokens;
    }
}
