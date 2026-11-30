package vmtranslator;

import vmtranslator.main.Main;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Testes de integração da Parte 1 (equivalentes aos testes do Project 07 do Nand2Tetris).
 */
public class Part1IntegrationTest {
    public static void runAll() throws IOException {
        testSimpleAdd();
        testStackTest();
        testBasicTest();
        testPointerTest();
        testStaticTest();
        System.out.println("Part1IntegrationTest: todos os testes do Project 07 passaram!");
    }

    private static void testSimpleAdd() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);

        runVmFile("SimpleAdd.vm", """
            push constant 7
            push constant 8
            add
            """, sim, 100);

        assertEquals(257, sim.getRam(0), "SP após SimpleAdd");
        assertEquals(15, sim.getRam(256), "Resultado SimpleAdd");
    }

    private static void testStackTest() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);

        runVmFile("StackTest.vm", """
            push constant 17
            push constant 17
            eq
            push constant 17
            push constant 16
            eq
            push constant 16
            push constant 17
            eq
            push constant 892
            push constant 891
            lt
            push constant 891
            push constant 892
            lt
            push constant 891
            push constant 891
            lt
            push constant 32767
            push constant 32766
            gt
            push constant 32766
            push constant 32767
            gt
            push constant 32766
            push constant 32766
            gt
            push constant 57
            push constant 31
            push constant 53
            add
            push constant 112
            sub
            neg
            and
            push constant 82
            or
            not
            """, sim, 1000);

        assertEquals(266, sim.getRam(0), "SP após StackTest");
        assertEquals(-1, sim.getRam(256), "17 == 17");
        assertEquals(0, sim.getRam(257), "17 == 16");
        assertEquals(0, sim.getRam(258), "16 == 17");
        assertEquals(0, sim.getRam(259), "892 < 891");
        assertEquals(-1, sim.getRam(260), "891 < 892");
        assertEquals(0, sim.getRam(261), "891 < 891");
        assertEquals(-1, sim.getRam(262), "32767 > 32766");
        assertEquals(0, sim.getRam(263), "32766 > 32767");
        assertEquals(0, sim.getRam(264), "32766 > 32766");
        assertEquals(-91, sim.getRam(265), "Resultado final aritmético/lógico StackTest");
    }

    private static void testBasicTest() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);
        sim.setRam(1, 300);
        sim.setRam(2, 400);
        sim.setRam(3, 3000);
        sim.setRam(4, 3010);

        runVmFile("BasicTest.vm", """
            push constant 10
            pop local 0
            push constant 21
            push constant 22
            pop argument 2
            pop argument 1
            push constant 36
            pop this 6
            push constant 42
            push constant 45
            pop that 5
            pop that 2
            push constant 510
            pop temp 6
            push local 0
            push that 5
            add
            push argument 1
            sub
            push this 6
            push this 6
            add
            sub
            push temp 6
            add
            """, sim, 600);

        assertEquals(472, sim.getRam(256), "Topo da pilha BasicTest");
        assertEquals(10, sim.getRam(300), "LCL[0]");
        assertEquals(21, sim.getRam(401), "ARG[1]");
        assertEquals(22, sim.getRam(402), "ARG[2]");
        assertEquals(36, sim.getRam(3006), "THIS[6]");
        assertEquals(42, sim.getRam(3012), "THAT[2]");
        assertEquals(45, sim.getRam(3015), "THAT[5]");
        assertEquals(510, sim.getRam(11), "TEMP[6]");
    }

    private static void testPointerTest() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);

        runVmFile("PointerTest.vm", """
            push constant 3030
            pop pointer 0
            push constant 3040
            pop pointer 1
            push constant 32
            pop this 2
            push constant 46
            pop that 6
            push pointer 0
            push pointer 1
            add
            push this 2
            sub
            push that 6
            add
            """, sim, 500);

        assertEquals(6084, sim.getRam(256), "Topo da pilha PointerTest");
        assertEquals(3030, sim.getRam(3), "THIS");
        assertEquals(3040, sim.getRam(4), "THAT");
        assertEquals(32, sim.getRam(3032), "THIS[2]");
        assertEquals(46, sim.getRam(3046), "THAT[6]");
    }

    private static void testStaticTest() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);

        runVmFile("StaticTest.vm", """
            push constant 111
            push constant 333
            push constant 888
            pop static 8
            pop static 3
            pop static 1
            push static 3
            push static 1
            sub
            push static 8
            add
            """, sim, 500);

        assertEquals(1110, sim.getRam(256), "Resultado StaticTest");
    }

    private static void runVmFile(String fileName, String vmContent, HackSimulator sim, int cycles) throws IOException {
        Path tempDir = Files.createTempDirectory("vm_part1_");
        Path vmFile = tempDir.resolve(fileName);
        Files.writeString(vmFile, vmContent);
        Path asmFile = Main.translate(vmFile);
        List<String> asmLines = Files.readAllLines(asmFile);
        sim.run(asmLines, cycles);
    }

    private static void assertEquals(int expected, int actual, String msg) {
        if (expected != actual) {
            throw new AssertionError(msg + " | esperado=" + expected + ", atual=" + actual);
        }
    }

    public static void main(String[] args) throws IOException {
        runAll();
    }
}
