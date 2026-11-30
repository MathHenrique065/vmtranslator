package vmtranslator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Montador Hack (2 passagens) e simulador da CPU Hack para testes de integração.
 */
public class HackSimulator {
    private final short[] ram = new short[32768];
    private short aReg = 0;
    private short dReg = 0;
    private int pc = 0;

    public void setRam(int address, int value) {
        ram[address] = (short) value;
    }

    public int getRam(int address) {
        return ram[address];
    }

    /**
     * Monta o código Assembly Hack e executa até maxCycles ciclos (ou até atingir um laço infinito final).
     */
    public void run(List<String> asmLines, int maxCycles) {
        int[] rom = assemble(asmLines);
        pc = 0;
        for (int cycle = 0; cycle < maxCycles && pc >= 0 && pc < rom.length; cycle++) {
            int inst = rom[pc];
            if ((inst & 0x8000) == 0) {
                aReg = (short) (inst & 0x7FFF);
                pc++;
                continue;
            }

            int oldAddr = aReg & 0x7FFF;
            int aBit = (inst >> 12) & 1;
            int compBits = (inst >> 6) & 0x3F;
            int destBits = (inst >> 3) & 0x7;
            int jumpBits = inst & 0x7;

            short y = (aBit == 1) ? ram[oldAddr] : aReg;
            short out = evaluateAlu(compBits, dReg, y);

            if ((destBits & 0x1) != 0) {
                ram[oldAddr] = out;
            }
            if ((destBits & 0x2) != 0) {
                dReg = out;
            }
            if ((destBits & 0x4) != 0) {
                aReg = out;
            }

            boolean jump = ((jumpBits & 0x4) != 0 && out < 0)
                || ((jumpBits & 0x2) != 0 && out == 0)
                || ((jumpBits & 0x1) != 0 && out > 0);

            if (jump) {
                // Encerra mais cedo se entrou em laço infinito (@END / 0;JMP)
                if (jumpBits == 0x7 && oldAddr == pc - 1) {
                    break;
                }
                pc = oldAddr;
            } else {
                pc++;
            }
        }
    }

    private static short evaluateAlu(int comp, short x, short y) {
        int result = switch (comp) {
            case 0b101010 -> 0;
            case 0b111111 -> 1;
            case 0b111010 -> -1;
            case 0b001100 -> x;
            case 0b110000 -> y;
            case 0b001101 -> ~x;
            case 0b110001 -> ~y;
            case 0b001111 -> -x;
            case 0b110011 -> -y;
            case 0b011111 -> x + 1;
            case 0b110111 -> y + 1;
            case 0b001110 -> x - 1;
            case 0b110010 -> y - 1;
            case 0b000010 -> x + y;
            case 0b010011 -> x - y;
            case 0b000111 -> y - x;
            case 0b000000 -> x & y;
            case 0b010101 -> x | y;
            default -> throw new IllegalArgumentException("Código comp inválido: " + Integer.toBinaryString(comp));
        };
        return (short) result;
    }

    public static int[] assemble(List<String> lines) {
        Map<String, Integer> symbols = new HashMap<>();
        symbols.put("SP", 0);
        symbols.put("LCL", 1);
        symbols.put("ARG", 2);
        symbols.put("THIS", 3);
        symbols.put("THAT", 4);
        for (int i = 0; i <= 15; i++) {
            symbols.put("R" + i, i);
        }
        symbols.put("SCREEN", 16384);
        symbols.put("KBD", 24576);

        List<String> instructions = new ArrayList<>();
        for (String raw : lines) {
            int comment = raw.indexOf("//");
            String clean = (comment >= 0 ? raw.substring(0, comment) : raw).trim();
            if (clean.isEmpty()) {
                continue;
            }
            if (clean.startsWith("(") && clean.endsWith(")")) {
                String label = clean.substring(1, clean.length() - 1);
                symbols.put(label, instructions.size());
            } else {
                instructions.add(clean);
            }
        }

        int nextVarAddress = 16;
        int[] rom = new int[instructions.size()];
        for (int i = 0; i < instructions.size(); i++) {
            String inst = instructions.get(i);
            if (inst.startsWith("@")) {
                String target = inst.substring(1);
                int addr;
                if (Character.isDigit(target.charAt(0))) {
                    addr = Integer.parseInt(target);
                } else {
                    if (!symbols.containsKey(target)) {
                        symbols.put(target, nextVarAddress++);
                    }
                    addr = symbols.get(target);
                }
                rom[i] = addr & 0x7FFF;
            } else {
                rom[i] = encodeCInstruction(inst);
            }
        }
        return rom;
    }

    private static int encodeCInstruction(String inst) {
        String dest = "";
        String rest = inst;
        int eqIdx = inst.indexOf('=');
        if (eqIdx >= 0) {
            dest = inst.substring(0, eqIdx).trim();
            rest = inst.substring(eqIdx + 1).trim();
        }
        String comp = rest;
        String jump = "";
        int semiIdx = rest.indexOf(';');
        if (semiIdx >= 0) {
            comp = rest.substring(0, semiIdx).trim();
            jump = rest.substring(semiIdx + 1).trim();
        }

        int compCode = switch (comp) {
            case "0"   -> 0b0_101010;
            case "1"   -> 0b0_111111;
            case "-1"  -> 0b0_111010;
            case "D"   -> 0b0_001100;
            case "A"   -> 0b0_110000;
            case "M"   -> 0b1_110000;
            case "!D"  -> 0b0_001101;
            case "!A"  -> 0b0_110001;
            case "!M"  -> 0b1_110001;
            case "-D"  -> 0b0_001111;
            case "-A"  -> 0b0_110011;
            case "-M"  -> 0b1_110011;
            case "D+1" -> 0b0_011111;
            case "A+1" -> 0b0_110111;
            case "M+1" -> 0b1_110111;
            case "D-1" -> 0b0_001110;
            case "A-1" -> 0b0_110010;
            case "M-1" -> 0b1_110010;
            case "D+A" -> 0b0_000010;
            case "D+M" -> 0b1_000010;
            case "D-A" -> 0b0_010011;
            case "D-M" -> 0b1_010011;
            case "A-D" -> 0b0_000111;
            case "M-D" -> 0b1_000111;
            case "D&A" -> 0b0_000000;
            case "D&M" -> 0b1_000000;
            case "D|A" -> 0b0_010101;
            case "D|M" -> 0b1_010101;
            default -> throw new IllegalArgumentException("comp inválido: " + comp);
        };

        int destCode = (dest.contains("A") ? 4 : 0)
            | (dest.contains("D") ? 2 : 0)
            | (dest.contains("M") ? 1 : 0);

        int jumpCode = switch (jump) {
            case ""    -> 0b000;
            case "JGT" -> 0b001;
            case "JEQ" -> 0b010;
            case "JGE" -> 0b011;
            case "JLT" -> 0b100;
            case "JNE" -> 0b101;
            case "JLE" -> 0b110;
            case "JMP" -> 0b111;
            default -> throw new IllegalArgumentException("jump inválido: " + jump);
        };

        return 0b111_0000000_000_000 | (compCode << 6) | (destCode << 3) | jumpCode;
    }
}
