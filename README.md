# Simulador de Sistema de Arquivos com Journaling

---

## Parte 1 — Introdução ao Sistema de Arquivos com Journaling

### O que é um Sistema de Arquivos?

Um **sistema de arquivos** é a estrutura lógica que um sistema operacional utiliza para organizar, armazenar e recuperar dados em dispositivos de armazenamento (HDs, SSDs, pendrives, etc.). Ele define como os dados são nomeados, organizados em hierarquias de diretórios, acessados e protegidos.

Sem um sistema de arquivos, os dados seriam apenas uma sequência bruta de bits, sem qualquer organização. Com ele, o SO consegue:

- Mapear nomes legíveis (ex: `relatorio.txt`) para blocos físicos no disco.
- Controlar permissões de acesso.
- Manter metadados como data de criação, tamanho e tipo.
- Garantir integridade dos dados mesmo após falhas.

Exemplos reais: **ext4** (Linux), **NTFS** (Windows), **APFS** (macOS), **FAT32** (dispositivos removíveis).

---

### O que é Journaling?

**Journaling** é uma técnica de tolerância a falhas usada por sistemas de arquivos modernos. A ideia central é manter um **diário (journal/log)** de operações *antes* de realizá-las de fato. Assim, se o sistema falhar no meio de uma operação (queda de energia, crash), é possível consultar o log e saber exatamente o que foi ou não concluído, restaurando a consistência.

Sem journaling, uma falha no meio de uma operação de escrita poderia deixar o sistema de arquivos em um estado corrompido — por exemplo, um arquivo criado na árvore de diretórios mas cujos blocos de dados nunca foram escritos.

#### Tipos de Journaling

| Tipo | Descrição |
|------|-----------|
| **Write-Ahead Logging (WAL)** | A operação é registrada no journal *antes* de ser aplicada. É o método mais comum (usado por ext3, ext4, NTFS). |
| **Log-Structured File System** | Todo o sistema de arquivos é um log sequencial. Escritas são sempre append. Usado no LFS e em alguns SSDs. |
| **Copy-on-Write (CoW)** | Nunca sobrescreve dados antigos; escreve em novo local e atualiza ponteiros atomicamente. Usado no Btrfs e ZFS. |
| **Journaling de Metadados** | Registra apenas alterações de metadados (não dados em si). Mais rápido, mas dados podem ser perdidos em crash. |
| **Journaling completo (full)** | Registra metadados e dados. Mais seguro, porém mais lento. |

**Este simulador implementa Write-Ahead Logging (WAL):** toda operação é registrada como `PENDING` no journal antes de ser executada. Após conclusão, vira `COMMITTED`. Em caso de erro, vira `ROLLED_BACK`. Na próxima inicialização, entradas `PENDING` indicam operações incompletas.

---

## Parte 2 — Arquitetura do Simulador

### Estrutura de Dados

O sistema de arquivos é representado em memória como uma **árvore de nós**, onde cada nó é ou um arquivo ou um diretório:

```
/  (raiz — DirectoryNode)
├── documentos/  (DirectoryNode)
│   ├── relatorio.txt  (FileNode)
│   └── slides.txt     (FileNode)
├── imagens/     (DirectoryNode)
└── readme.txt   (FileNode)
```

#### Classes de Nós

```
FileSystemNode  (abstrata)
├── FileNode       — representa um arquivo com nome e conteúdo
└── DirectoryNode  — representa um diretório com mapa de filhos
```

**`FileSystemNode`** — classe base abstrata:
- `name`: nome do nó
- `createdAt`, `modifiedAt`: timestamps
- `isDirectory()`: método abstrato para distinguir tipo

**`FileNode`** — representa um arquivo:
- `content` (String): conteúdo do arquivo
- `getSize()`: tamanho em bytes
- `copy(newName)`: cria uma cópia com novo nome

**`DirectoryNode`** — representa um diretório:
- `children` (LinkedHashMap): mapeia nome → nó filho
- Operações: `addChild`, `removeChild`, `renameChild`, `getChild`

---

### Journaling — Implementação WAL

```
JournalEntry
├── id         — identificador único sequencial
├── operation  — tipo da operação (enum OperationType)
├── params     — parâmetros (caminho, nomes envolvidos)
├── status     — PENDING | COMMITTED | ROLLED_BACK
└── timestamp  — data/hora do registro

Journal
├── entries (List<JournalEntry>)  — histórico em memória
└── logFilePath                   — caminho do arquivo .journal em disco
```

**Fluxo de uma operação com WAL:**

```
1. journal.begin(op, params)    → grava PENDING no log em disco
2. executa a operação na árvore em memória
3. filesystem.save()            → persiste árvore no .dat
4a. journal.commit(entry)       → atualiza para COMMITTED no log
4b. journal.rollback(entry)     → atualiza para ROLLED_BACK em caso de erro
```

**Crash Recovery:** ao carregar o `.dat` na inicialização, o simulador verifica se há entradas `PENDING` no journal. Sua presença indica que uma operação foi interrompida antes de ser confirmada.

---

### Persistência

O estado completo do sistema de arquivos (toda a árvore de nós) é serializado em um arquivo binário `.dat` via `ObjectOutputStream` / `ObjectInputStream` do Java. O journal é gravado em um arquivo texto `.journal` paralelo, com uma linha por evento (`BEGIN`, `COMMIT`, `ROLLBACK`).

---

## Parte 3 — Implementação em Java

### Visão Geral das Classes

| Arquivo | Responsabilidade |
|---------|-----------------|
| `FileSystemNode.java` | Classe base abstrata para nós do sistema de arquivos |
| `FileNode.java` | Representa um arquivo (nome + conteúdo) |
| `DirectoryNode.java` | Representa um diretório (nome + filhos) |
| `JournalEntry.java` | Uma entrada do journal (operação, status, timestamp) |
| `Journal.java` | Gerencia o log WAL em memória e em disco |
| `FileSystemSimulator.java` | Orquestra todas as operações sobre a árvore com journaling |
| `Shell.java` | Interface de linha de comando interativa |
| `Main.java` | Ponto de entrada; seleciona modo shell ou demonstração |

---

### Operações Implementadas

#### Arquivos
| Método | Descrição |
|--------|-----------|
| `createFile(name, content)` | Cria arquivo no diretório atual |
| `deleteFile(name)` | Apaga arquivo do diretório atual |
| `renameFile(oldName, newName)` | Renomeia arquivo |
| `copyFile(src, dest)` | Copia arquivo dentro do diretório atual |
| `writeFile(name, content)` | Sobrescreve conteúdo de um arquivo |
| `readFile(name)` | Retorna conteúdo de um arquivo |

#### Diretórios
| Método | Descrição |
|--------|-----------|
| `createDirectory(name)` | Cria subdiretório |
| `deleteDirectory(name)` | Apaga diretório vazio |
| `renameDirectory(oldName, newName)` | Renomeia diretório |
| `changeDirectory(name)` | Navega para subdiretório ou `..` |
| `listDirectory()` | Lista conteúdo do diretório atual |

#### Sistema
| Método | Descrição |
|--------|-----------|
| `save()` | Persiste estado em disco (.dat) |
| `FileSystemSimulator.load(path)` | Carrega estado do disco ou cria novo |
| `getJournal().display()` | Exibe o journal completo |

---

### Fluxo do Journal — Trecho de Código

```java
// FileSystemSimulator.java — método createFile
public boolean createFile(String name, String content) {
    // 1. WRITE-AHEAD: grava operação como PENDING antes de executar
    JournalEntry entry = journal.begin(
        JournalEntry.OperationType.CREATE_FILE, getCurrentPath(), name);
    try {
        validateName(name);
        if (currentDir.hasChild(name))
            throw new IllegalArgumentException("Já existe: " + name);

        // 2. Executa a operação na árvore em memória
        currentDir.addChild(new FileNode(name, content));

        // 3. Persiste o estado no arquivo .dat
        save();

        // 4a. COMMIT: operação concluída com sucesso
        journal.commit(entry);
        return true;
    } catch (Exception e) {
        // 4b. ROLLBACK: operação falhou
        journal.rollback(entry);
        return false;
    }
}
```

---

## Parte 4 — Instalação e Funcionamento

### Pré-requisitos

- **Java JDK 11 ou superior**
  - Verificar com: `java -version` e `javac -version`
  - Download: [https://adoptium.net](https://adoptium.net)
- **Terminal** (Bash/Zsh no Linux/macOS, PowerShell/CMD no Windows)

---

### Estrutura do Projeto

```
av3_so/
├── src/
│   ├── FileSystemNode.java       ← classe base abstrata
│   ├── FileNode.java             ← representa arquivos
│   ├── DirectoryNode.java        ← representa diretórios
│   ├── JournalEntry.java         ← entrada do journal
│   ├── Journal.java              ← gerenciador do WAL
│   ├── FileSystemSimulator.java  ← núcleo do simulador
│   ├── Shell.java                ← interface de shell interativo
│   └── Main.java                 ← ponto de entrada
├── Makefile                      ← atalhos de compilação
├── .gitignore
└── README.md
```

---

### Passo a Passo — Compilação e Execução

#### Opção A — Usando Make (Linux/macOS)

```bash
# Clonar o repositório
git clone https://github.com/IIGabriel/file_simulator
cd file_simulator

# Compilar
make compile

# Executar no modo shell interativo
make run

# Executar demonstração automática
make demo

# Limpar arquivos compilados e de dados
make clean
```

#### Opção B — Usando javac diretamente (qualquer OS)

```bash
# 1. Criar diretório de saída
mkdir -p out

# 2. Compilar (todos os .java de src/)
javac -encoding UTF-8 -d out src/*.java

# 3a. Executar no modo shell interativo (padrão: filesystem.dat)
java -cp out Main

# 3b. Especificar um arquivo de sistema de arquivos personalizado
java -cp out Main meu_sistema.dat

# 3c. Executar demonstração automática sem interação
java -cp out Main demo
```

---

### Comandos Disponíveis no Shell

Após iniciar o simulador (`java -cp out Main`), os comandos disponíveis são:

```
NAVEGAÇÃO
  ls / dir                    Lista o diretório atual
  cd <nome>                   Entra em um subdiretório
  cd ..                       Volta para o diretório pai
  cd /                        Vai para a raiz
  pwd                         Exibe o caminho atual

ARQUIVOS
  touch <nome>                Cria arquivo vazio
  write <nome> <conteúdo>     Escreve/sobrescreve conteúdo
  cat <nome>                  Exibe conteúdo do arquivo
  cp <origem> <destino>       Copia um arquivo
  rename <atual> <novo>       Renomeia um arquivo
  rm <nome>                   Apaga um arquivo

DIRETÓRIOS
  mkdir <nome>                Cria um diretório
  rmdir <nome>                Apaga um diretório vazio
  renamedir <atual> <novo>    Renomeia um diretório

JOURNAL
  journal / log               Exibe o log de operações

  exit / quit / sair          Encerra o simulador
```

---

### Exemplo de Sessão Interativa

```
Novo sistema de arquivos criado em: filesystem.dat
/ $ mkdir projetos
Diretório 'projetos' criado.
/ $ cd projetos
/projetos $ touch main.java
Arquivo 'main.java' criado.
/projetos $ write main.java public class Main { }
Conteúdo gravado em 'main.java'.
/projetos $ cat main.java
public class Main { }
/projetos $ cp main.java main_backup.java
Arquivo copiado: 'main.java' -> 'main_backup.java'.
/projetos $ ls

Diretório: /projetos
──────────────────────────────────────────────────────────────────────
  Tipo   Nome                         Tamanho      Modificado em
  [ARQ]  main.java                    22 B         05/06/2026 11:30:00
  [ARQ]  main_backup.java             22 B         05/06/2026 11:30:00
──────────────────────────────────────────────────────────────────────
  2 item(s)

/projetos $ journal

╔══════════════════════════════════════════════════════════════════════════╗
║                        JOURNAL DE OPERAÇÕES                             ║
╚══════════════════════════════════════════════════════════════════════════╝
  #001 [05/06/2026 11:30:00] ✔ | Criar Diretório      | CONFIRMADO   | Params: [/, projetos]
  #002 [05/06/2026 11:30:00] ✔ | Criar Arquivo        | CONFIRMADO   | Params: [/projetos, main.java]
  #003 [05/06/2026 11:30:00] ✔ | Escrever em Arquivo  | CONFIRMADO   | Params: [/projetos, main.java]
  #004 [05/06/2026 11:30:00] ✔ | Copiar Arquivo       | CONFIRMADO   | Params: [/projetos, main.java, main_backup.java]
══════════════════════════════════════════════════════════════════════════
  Total: 4 entrada(s)
```

---

### Arquivos Gerados em Tempo de Execução

| Arquivo | Conteúdo |
|---------|----------|
| `filesystem.dat` | Estado serializado da árvore de diretórios/arquivos |
| `filesystem.dat.journal` | Log de texto com todas as operações (BEGIN/COMMIT/ROLLBACK) |

O arquivo `.dat` é recarregado automaticamente na próxima execução, mantendo o estado entre sessões. O `.journal` acumula o histórico completo de todas as sessões.

---

## Resultados Esperados

O simulador demonstra na prática:

1. **Organização hierárquica** de arquivos e diretórios, análoga à encontrada em sistemas reais (ext4, NTFS).
2. **Journaling WAL**: cada operação passa pelos estados `PENDING → COMMITTED | ROLLED_BACK`, garantindo rastreabilidade.
3. **Crash recovery**: entradas `PENDING` no journal ao inicializar indicam operações interrompidas, permitindo diagnóstico de inconsistências.
4. **Persistência entre sessões**: o estado é salvo em disco após cada operação, de forma análoga ao comportamento de um SO real que persiste o sistema de arquivos no dispositivo de armazenamento.
5. **Tratamento de erros**: operações inválidas (nome duplicado, diretório não vazio, tipo errado) são rejeitadas e registradas como `ROLLED_BACK` no journal.

---

*Projeto desenvolvido para a disciplina de Sistemas Operacionais — AV3.*

GITHUB: https://github.com/IIGabriel/file_simulator
