package vmtranslator;

import vmtranslator.main.Main;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Testes de integração da Parte 2 (equivalentes aos testes do Project 08 do Nand2Tetris).
 */
public class Part2IntegrationTest {
    public static void runAll() throws IOException {
        testBasicLoop();
        testBasicLoopDirectoryWithoutBootstrap();
        testFibonacciSeries();
        testSimpleFunction();
        testNestedCall();
        testFibonacciElement();
        testStaticsTest();
        System.out.println("Part2IntegrationTest: todos os testes do Project 08 passaram!");
    }

    private static void testBasicLoop() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);
        sim.setRam(1, 300);
        sim.setRam(2, 400);
        sim.setRam(400, 3);

        runVmFile("BasicLoop.vm", """
            push constant 0
            pop local 0
            label LOOP
            push argument 0
            push local 0
            add
            pop local 0
            push argument 0
            push constant 1
            sub
            pop argument 0
            push argument 0
            if-goto LOOP
            push local 0
            """, sim, 600);

        assertEquals(257, sim.getRam(0), "SP após BasicLoop");
        assertEquals(6, sim.getRam(256), "Soma BasicLoop (0+1+2+3)");
    }

    private static void testBasicLoopDirectoryWithoutBootstrap() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);
        sim.setRam(1, 300);
        sim.setRam(2, 400);
        sim.setRam(400, 4);

        runVmDirectory("BasicLoopDir", Map.of(
            "BasicLoop.vm", """
                push constant 0
                pop local 0
                label LOOP
                push argument 0
                push local 0
                add
                pop local 0
                push argument 0
                push constant 1
                sub
                pop argument 0
                push argument 0
                if-goto LOOP
                push local 0
                """
        ), sim, 800);

        assertEquals(257, sim.getRam(0), "SP após diretório sem Sys.vm");
        assertEquals(10, sim.getRam(256), "Soma BasicLoopDir (0+1+2+3+4)");
    }

    private static void testFibonacciSeries() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 256);
        sim.setRam(1, 300);
        sim.setRam(2, 400);
        sim.setRam(400, 6);
        sim.setRam(401, 3000);

        runVmFile("FibonacciSeries.vm", """
            push argument 1
            pop pointer 1
            push constant 0
            pop that 0
            push constant 1
            pop that 1
            push argument 0
            push constant 2
            sub
            pop argument 0
            label LOOP
            push argument 0
            if-goto COMPUTE_ELEMENT
            goto END
            label COMPUTE_ELEMENT
            push that 0
            push that 1
            add
            pop that 2
            push pointer 1
            push constant 1
            add
            pop pointer 1
            push argument 0
            push constant 1
            sub
            pop argument 0
            goto LOOP
            label END
            """, sim, 1500);

        assertEquals(0, sim.getRam(3000), "Fib[0]");
        assertEquals(1, sim.getRam(3001), "Fib[1]");
        assertEquals(1, sim.getRam(3002), "Fib[2]");
        assertEquals(2, sim.getRam(3003), "Fib[3]");
        assertEquals(3, sim.getRam(3004), "Fib[4]");
        assertEquals(5, sim.getRam(3005), "Fib[5]");
    }

    private static void testSimpleFunction() throws IOException {
        HackSimulator sim = new HackSimulator();
        sim.setRam(0, 317);
        sim.setRam(1, 317);
        sim.setRam(2, 310);
        sim.setRam(3, 3000);
        sim.setRam(4, 4000);
        sim.setRam(310, 1234);
        sim.setRam(311, 37);
        sim.setRam(312, 1000);
        sim.setRam(313, 305);
        sim.setRam(314, 300);
        sim.setRam(315, 3010);
        sim.setRam(316, 3020);

        runVmFile("SimpleFunction.vm", """
            function SimpleFunction.test 2
            push local 0
            push local 1
            add
            not
            push argument 0
            add
            push argument 1
            sub
            return
            """, sim, 300);

        assertEquals(311, sim.getRam(0), "SP após SimpleFunction");
        assertEquals(305, sim.getRam(1), "LCL restaurado");
        assertEquals(300, sim.getRam(2), "ARG restaurado");
        assertEquals(3010, sim.getRam(3), "THIS restaurado");
        assertEquals(3020, sim.getRam(4), "THAT restaurado");
        assertEquals(1196, sim.getRam(310), "Valor de retorno SimpleFunction");
    }

    private static void testNestedCall() throws IOException {
        HackSimulator sim = new HackSimulator();
        runVmDirectory("NestedCall", Map.of(
            "Sys.vm", """
                function Sys.init 0
                push constant 4000
                pop pointer 0
                push constant 5000
                pop pointer 1
                call Sys.main 0
                pop temp 1
                label LOOP
                goto LOOP

                function Sys.main 5
                push constant 4001
                pop pointer 0
                push constant 5001
                pop pointer 1
                push constant 200
                pop local 1
                push constant 40
                pop local 2
                push constant 6
                pop local 3
                push constant 123
                call Sys.add12 1
                pop temp 0
                push local 0
                push local 1
                push local 2
                push local 3
                push local 4
                add
                add
                add
                add
                return

                function Sys.add12 0
                push constant 4002
                pop pointer 0
                push constant 5002
                pop pointer 1
                push argument 0
                push constant 12
                add
                return
                """
        ), sim, 4000);

        assertEquals(261, sim.getRam(0), "SP NestedCall");
        assertEquals(261, sim.getRam(1), "LCL NestedCall");
        assertEquals(256, sim.getRam(2), "ARG NestedCall");
        assertEquals(4000, sim.getRam(3), "THIS NestedCall");
        assertEquals(5000, sim.getRam(4), "THAT NestedCall");
        assertEquals(135, sim.getRam(5), "TEMP[0] NestedCall");
        assertEquals(246, sim.getRam(6), "TEMP[1] NestedCall");
    }

    private static void testFibonacciElement() throws IOException {
        HackSimulator sim = new HackSimulator();
        runVmDirectory("FibonacciElement", Map.of(
            "Main.vm", """
                function Main.fibonacci 0
                push argument 0
                push constant 2
                lt
                if-goto N_LT_2
                goto N_GE_2
                label N_LT_2
                push argument 0
                return
                label N_GE_2
                push argument 0
                push constant 2
                sub
                call Main.fibonacci 1
                push argument 0
                push constant 1
                sub
                call Main.fibonacci 1
                add
                return
                """,
            "Sys.vm", """
                function Sys.init 0
                push constant 4
                call Main.fibonacci 1
                label END
                goto END
                """
        ), sim, 6000);

        assertEquals(262, sim.getRam(0), "SP FibonacciElement");
        assertEquals(3, sim.getRam(261), "Main.fibonacci(4) == 3");
    }

    private static void testStaticsTest() throws IOException {
        HackSimulator sim = new HackSimulator();
        runVmDirectory("StaticsTest", Map.of(
            "Class1.vm", """
                function Class1.set 0
                push argument 0
                pop static 0
                push argument 1
                pop static 1
                push constant 0
                return

                function Class1.get 0
                push static 0
                push static 1
                sub
                return
                """,
            "Class2.vm", """
                function Class2.set 0
                push argument 0
                pop static 0
                push argument 1
                pop static 1
                push constant 0
                return

                function Class2.get 0
                push static 0
                push static 1
                sub
                return
                """,
            "Sys.vm", """
                function Sys.init 0
                push constant 6
                push constant 8
                call Class1.set 2
                pop temp 0
                push constant 23
                push constant 15
                call Class2.set 2
                pop temp 0
                call Class1.get 0
                call Class2.get 0
                label END
                goto END
                """
        ), sim, 4000);

        assertEquals(263, sim.getRam(0), "SP StaticsTest");
        assertEquals(-2, sim.getRam(261), "Class1.get() == -2");
        assertEquals(8, sim.getRam(262), "Class2.get() == 8");
    }

    private static void runVmFile(String fileName, String vmContent, HackSimulator sim, int cycles) throws IOException {
        Path tempDir = Files.createTempDirectory("vm_part2_file_");
        Path vmFile = tempDir.resolve(fileName);
        Files.writeString(vmFile, vmContent);
        Path asmFile = Main.translate(vmFile);
        sim.run(Files.readAllLines(asmFile), cycles);
    }

    private static void runVmDirectory(String dirName, Map<String, String> files, HackSimulator sim, int cycles)
        throws IOException {
        Path tempRoot = Files.createTempDirectory("vm_part2_dir_");
        Path targetDir = tempRoot.resolve(dirName);
        Files.createDirectories(targetDir);
        for (Map.Entry<String, String> entry : files.entrySet()) {
            Files.writeString(targetDir.resolve(entry.getKey()), entry.getValue());
        }
        Path asmFile = Main.translate(targetDir);
        if (!asmFile.getFileName().toString().equals(dirName + ".asm")) {
            throw new AssertionError("Nome de saída inválido para diretório: " + asmFile);
        }
        sim.run(Files.readAllLines(asmFile), cycles);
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
