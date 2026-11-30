package vmtranslator.parser;

/**
 * Representa todos os tipos de comandos da máquina virtual do Nand2Tetris (Partes 1 e 2).
 */
public enum CommandType {
    C_ARITHMETIC,
    C_PUSH,
    C_POP,
    C_LABEL,
    C_GOTO,
    C_IF,
    C_FUNCTION,
    C_RETURN,
    C_CALL
}
