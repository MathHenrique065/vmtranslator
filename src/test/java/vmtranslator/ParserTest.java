package vmtranslator;

import vmtranslator.parser.CommandType;
import vmtranslator.parser.Parser;

import java.util.List;

/**
 * Testes unitários para o módulo Parser (Parte 1).
 */
public class ParserTest {
    public static void runAll() {
        testIgnoresCommentsAndWhitespace();
        testArithmeticCommands();
        testPushAndPopCommands();
        System.out.println("ParserTest: todos os testes passaram!");
    }

    private static void testIgnoresCommentsAndWhitespace() {
        Parser parser = new Parser(List.of(
            "// comentário inicial",
            "   ",
            "  push   constant   7  // push inline",
            "\tadd\t",
            "// fim"
        ));

        assertTrue(parser.hasMoreCommands(), "Deveria haver comandos");
        parser.advance();
        assertEquals(CommandType.C_PUSH, parser.commandType(), "Primeiro comando deve ser C_PUSH");
        assertEquals("constant", parser.arg1(), "arg1 esperado: constant");
        assertEquals(7, parser.arg2(), "arg2 esperado: 7");

        assertTrue(parser.hasMoreCommands(), "Deveria haver segundo comando");
        parser.advance();
        assertEquals(CommandType.C_ARITHMETIC, parser.commandType(), "Segundo comando deve ser C_ARITHMETIC");
        assertEquals("add", parser.arg1(), "arg1 esperado: add");

        assertTrue(!parser.hasMoreCommands(), "Não deveria haver mais comandos");
    }

    private static void testArithmeticCommands() {
        List<String> ops = List.of("add", "sub", "neg", "eq", "gt", "lt", "and", "or", "not");
        Parser parser = new Parser(ops);
        for (String op : ops) {
            assertTrue(parser.hasMoreCommands(), "Esperado comando " + op);
            parser.advance();
            assertEquals(CommandType.C_ARITHMETIC, parser.commandType(), "Tipo deve ser C_ARITHMETIC para " + op);
            assertEquals(op, parser.arg1(), "arg1 deve ser " + op);
        }
        assertTrue(!parser.hasMoreCommands(), "Fim da lista aritmética");
    }

    private static void testPushAndPopCommands() {
        Parser parser = new Parser(List.of(
            "push local 0",
            "pop argument 2",
            "push static 5",
            "pop temp 3",
            "push pointer 1"
        ));

        parser.advance();
        assertEquals(CommandType.C_PUSH, parser.commandType(), "push local");
        assertEquals("local", parser.arg1(), "local");
        assertEquals(0, parser.arg2(), "0");

        parser.advance();
        assertEquals(CommandType.C_POP, parser.commandType(), "pop argument");
        assertEquals("argument", parser.arg1(), "argument");
        assertEquals(2, parser.arg2(), "2");

        parser.advance();
        assertEquals(CommandType.C_PUSH, parser.commandType(), "push static");
        assertEquals("static", parser.arg1(), "static");
        assertEquals(5, parser.arg2(), "5");

        parser.advance();
        assertEquals(CommandType.C_POP, parser.commandType(), "pop temp");
        assertEquals("temp", parser.arg1(), "temp");
        assertEquals(3, parser.arg2(), "3");

        parser.advance();
        assertEquals(CommandType.C_PUSH, parser.commandType(), "push pointer");
        assertEquals("pointer", parser.arg1(), "pointer");
        assertEquals(1, parser.arg2(), "1");
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError(msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " | esperado=" + expected + ", atual=" + actual);
        }
    }

    public static void main(String[] args) {
        runAll();
    }
}
