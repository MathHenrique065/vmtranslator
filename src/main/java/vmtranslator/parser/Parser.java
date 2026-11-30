package vmtranslator.parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Lê um arquivo .vm, remove comentários e espaços em branco e fornece acesso sequencial aos comandos.
 */
public class Parser {
    private static final Set<String> ARITHMETIC_COMMANDS = Set.of(
        "add", "sub", "neg", "eq", "gt", "lt", "and", "or", "not"
    );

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
        this(Files.readAllLines(sourcePath));
    }

    /**
     * Constrói um parser a partir de linhas já carregadas em memória.
     *
     * @param rawLines linhas brutas do código VM
     */
    public Parser(List<String> rawLines) {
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

    /**
     * Retorna o tipo do comando atual.
     */
    public CommandType commandType() {
        ensureCommandLoaded();
        String op = currentTokens[0];
        if (ARITHMETIC_COMMANDS.contains(op)) {
            return CommandType.C_ARITHMETIC;
        }
        return switch (op) {
            case "push" -> CommandType.C_PUSH;
            case "pop" -> CommandType.C_POP;
            case "label" -> CommandType.C_LABEL;
            case "goto" -> CommandType.C_GOTO;
            case "if-goto" -> CommandType.C_IF;
            case "function" -> CommandType.C_FUNCTION;
            case "call" -> CommandType.C_CALL;
            case "return" -> CommandType.C_RETURN;
            default -> throw new IllegalArgumentException("Comando VM desconhecido: " + currentCommand());
        };
    }

    /**
     * Retorna o primeiro argumento do comando atual (ou o próprio operador aritmético).
     */
    public String arg1() {
        CommandType type = commandType();
        if (type == CommandType.C_RETURN) {
            throw new IllegalStateException("arg1 não é válido para comando C_RETURN");
        }
        if (type == CommandType.C_ARITHMETIC) {
            return currentTokens[0];
        }
        if (currentTokens.length < 2) {
            throw new IllegalArgumentException("Falta arg1 no comando: " + currentCommand());
        }
        return currentTokens[1];
    }

    /**
     * Retorna o segundo argumento inteiro do comando atual (push, pop, function, call).
     */
    public int arg2() {
        CommandType type = commandType();
        if (type != CommandType.C_PUSH
            && type != CommandType.C_POP
            && type != CommandType.C_FUNCTION
            && type != CommandType.C_CALL) {
            throw new IllegalStateException("arg2 não é válido para comando do tipo " + type);
        }
        if (currentTokens.length < 3) {
            throw new IllegalArgumentException("Falta arg2 no comando: " + currentCommand());
        }
        return Integer.parseInt(currentTokens[2]);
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
