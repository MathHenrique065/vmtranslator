# VMTranslator — Tradutor VM → Assembly Hack

Tradutor da linguagem intermediária da máquina virtual (VM) do **Nand2Tetris** (Projects 07 e 08) para **Assembly Hack**.

## Integrantes

- **Nome Completo 1** — Matrícula: `PREENCHER_MATRICULA_1`
- **Nome Completo 2** — Matrícula: `PREENCHER_MATRICULA_2`

## Linguagem e Versão

- **Linguagem:** Java
- **Versão:** JDK 21 (`21.0.9` LTS)
- **Justificativa:** Java oferece tipagem estática forte, excelente suporte padrão a I/O (`java.nio.file`) sem dependências externas e organização clara em pacotes (`parser`, `codewriter`, `main`).

## Estrutura do Projeto

```text
src/
├── main/java/vmtranslator/
│   ├── parser/       # CommandType e Parser (leitura e tokenização de .vm)
│   ├── codewriter/   # CodeWriter (geração de Assembly Hack)
│   └── main/         # Main (CLI)
└── test/java/vmtranslator/
    ├── ParserTest.java
    ├── HackSimulator.java
    └── Part1IntegrationTest.java
```

## Build e Execução

### Compilar

No Windows:

```bat
build.bat
```

Ou diretamente com `javac`:

```sh
javac -encoding UTF-8 -d out src/main/java/vmtranslator/parser/*.java src/main/java/vmtranslator/codewriter/*.java src/main/java/vmtranslator/main/*.java
```

### Executar (Parte 1)

```bat
vmtranslator caminho\Xxx.vm
```

Gera `caminho\Xxx.asm`.

### Rodar Testes

```bat
javac -encoding UTF-8 -d out src\main\java\vmtranslator\parser\*.java src\main\java\vmtranslator\codewriter\*.java src\main\java\vmtranslator\main\*.java src\test\java\vmtranslator\*.java
java -cp out vmtranslator.ParserTest
java -cp out vmtranslator.Part1IntegrationTest
```
