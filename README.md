# VMTranslator — Tradutor VM → Assembly Hack

Tradutor completo da linguagem intermediária da máquina virtual (VM) do **Nand2Tetris** (Projects 07 e 08) para **Assembly Hack**.

## Integrantes

- **Nome Completo 1** — Matrícula: `PREENCHER_MATRICULA_1`
- **Nome Completo 2** — Matrícula: `PREENCHER_MATRICULA_2`

> **Atenção:** Substitua os campos acima pelos nomes completos e matrículas da dupla antes da entrega final.

## Linguagem e Versão

- **Linguagem:** Java
- **Versão:** JDK 21 (`21.0.9` LTS)
- **Justificativa:** Java oferece tipagem estática forte, manipulação de arquivos nativa via `java.nio.file` sem necessidade de bibliotecas externas e separação modular clara entre `parser`, `codewriter` e `main`.

## Funcionalidades Implementadas

### Parte 1 (Project 07 — tag `parte1`)
- Comandos de acesso à memória (`push` / `pop`) para todos os segmentos: `constant`, `local`, `argument`, `this`, `that`, `temp`, `pointer` e `static`.
- Comandos aritméticos e lógicos: `add`, `sub`, `neg`, `eq`, `gt`, `lt`, `and`, `or`, `not`.

### Parte 2 (Project 08)
- Controle de fluxo com escopo por função (`func$label`): `label`, `goto`, `if-goto`.
- Sub-rotinas e pilha de chamadas: `function`, `call`, `return`.
- Código de inicialização (*bootstrap*): `SP = 256` e `call Sys.init 0` ao traduzir diretórios que contenham `Sys.vm` / `Sys.init`.
- Tradução de diretórios contendo múltiplos arquivos `.vm` para um único `<NomeDoDiretorio>.asm`.

## Estrutura do Projeto

```text
.
├── pom.xml
├── build.bat
├── vmtranslator
├── vmtranslator.bat
├── README.md
└── src/
    ├── main/java/vmtranslator/
    │   ├── parser/
    │   │   ├── CommandType.java
    │   │   └── Parser.java
    │   ├── codewriter/
    │   │   └── CodeWriter.java
    │   └── main/
    │       └── Main.java
    └── test/java/vmtranslator/
        ├── ParserTest.java
        ├── HackSimulator.java
        ├── Part1IntegrationTest.java
        └── Part2IntegrationTest.java
```

## Build e Execução

### 1. Compilar

No Windows:

```bat
build.bat
```

Ou manualmente (Windows / Linux / macOS):

```sh
mkdir -p out
javac -encoding UTF-8 -d out src/main/java/vmtranslator/parser/*.java src/main/java/vmtranslator/codewriter/*.java src/main/java/vmtranslator/main/*.java
```

### 2. Executar o Tradutor

Traduzir um único arquivo `.vm`:

```bat
vmtranslator caminho\Xxx.vm
```
Saída gerada: `caminho\Xxx.asm`.

Traduzir um diretório com um ou mais arquivos `.vm`:

```bat
vmtranslator caminho\Xxx\
```
Saída gerada: `caminho\Xxx\Xxx.asm` (inclui *bootstrap* e todos os `.vm` do diretório traduzidos em sequência).

No Linux/macOS/Git Bash, execute `./vmtranslator caminho/Xxx.vm` ou `./vmtranslator caminho/Xxx/`.

### 3. Executar os Testes

```bat
javac -encoding UTF-8 -d out src\main\java\vmtranslator\parser\*.java src\main\java\vmtranslator\codewriter\*.java src\main\java\vmtranslator\main\*.java src\test\java\vmtranslator\*.java
java -cp out vmtranslator.ParserTest
java -cp out vmtranslator.Part1IntegrationTest
java -cp out vmtranslator.Part2IntegrationTest
```
