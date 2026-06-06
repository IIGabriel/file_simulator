import java.util.Scanner;

/**
 * Shell interativo do simulador de sistema de arquivos.
 * Interpreta comandos digitados pelo usuário e delega ao FileSystemSimulator.
 */
public class Shell {

    private final FileSystemSimulator fs;
    private final Scanner scanner;

    public Shell(FileSystemSimulator fs) {
        this.fs = fs;
        this.scanner = new Scanner(System.in);
    }

    public void run() {
        printBanner();
        System.out.println("Digite 'help' para ver os comandos disponíveis.\n");

        while (true) {
            System.out.print(fs.getCurrentPath() + " $ ");
            String line;
            try {
                line = scanner.nextLine().trim();
            } catch (Exception e) {
                break;
            }
            if (line.isEmpty()) continue;

            String[] tokens = line.split("\\s+", 3);
            String cmd = tokens[0].toLowerCase();

            try {
                if (!processCommand(cmd, tokens)) break;
            } catch (Exception e) {
                System.err.println("Erro inesperado: " + e.getMessage());
            }
        }
    }

    /**
     * Processa um comando. Retorna false quando o usuário pede para sair.
     */
    private boolean processCommand(String cmd, String[] tokens) {
        switch (cmd) {
            // ── Saída ──────────────────────────────────────────────────
            case "exit":
            case "quit":
            case "sair":
                System.out.println("Encerrando simulador. Até logo!");
                return false;

            // ── Ajuda ──────────────────────────────────────────────────
            case "help":
            case "ajuda":
                printHelp();
                break;

            // ── Navegação ──────────────────────────────────────────────
            case "pwd":
                System.out.println(fs.getCurrentPath());
                break;

            case "cd":
                if (tokens.length < 2) { System.err.println("Uso: cd <diretório>"); break; }
                fs.changeDirectory(tokens[1]);
                break;

            case "ls":
            case "dir":
                fs.listDirectory();
                break;

            // ── Arquivos ───────────────────────────────────────────────
            case "touch":
                if (tokens.length < 2) { System.err.println("Uso: touch <nome>"); break; }
                if (fs.createFile(tokens[1]))
                    System.out.println("Arquivo '" + tokens[1] + "' criado.");
                break;

            case "write":
                if (tokens.length < 3) { System.err.println("Uso: write <nome> <conteúdo>"); break; }
                if (fs.writeFile(tokens[1], tokens[2]))
                    System.out.println("Conteúdo gravado em '" + tokens[1] + "'.");
                break;

            case "cat":
                if (tokens.length < 2) { System.err.println("Uso: cat <nome>"); break; }
                String content = fs.readFile(tokens[1]);
                if (content == null) System.err.println("Arquivo '" + tokens[1] + "' não encontrado ou é diretório.");
                else if (content.isEmpty()) System.out.println("(arquivo vazio)");
                else System.out.println(content);
                break;

            case "rm":
                if (tokens.length < 2) { System.err.println("Uso: rm <nome>"); break; }
                if (fs.deleteFile(tokens[1]))
                    System.out.println("Arquivo '" + tokens[1] + "' apagado.");
                break;

            case "rename":
                if (tokens.length < 3) { System.err.println("Uso: rename <nome-atual> <novo-nome>"); break; }
                if (fs.renameFile(tokens[1], tokens[2]))
                    System.out.println("Arquivo renomeado: '" + tokens[1] + "' -> '" + tokens[2] + "'.");
                break;

            case "cp":
                if (tokens.length < 3) { System.err.println("Uso: cp <origem> <destino>"); break; }
                if (fs.copyFile(tokens[1], tokens[2]))
                    System.out.println("Arquivo copiado: '" + tokens[1] + "' -> '" + tokens[2] + "'.");
                break;

            // ── Diretórios ────────────────────────────────────────────
            case "mkdir":
                if (tokens.length < 2) { System.err.println("Uso: mkdir <nome>"); break; }
                if (fs.createDirectory(tokens[1]))
                    System.out.println("Diretório '" + tokens[1] + "' criado.");
                break;

            case "rmdir":
                if (tokens.length < 2) { System.err.println("Uso: rmdir <nome>"); break; }
                if (fs.deleteDirectory(tokens[1]))
                    System.out.println("Diretório '" + tokens[1] + "' apagado.");
                break;

            case "renamedir":
                if (tokens.length < 3) { System.err.println("Uso: renamedir <nome-atual> <novo-nome>"); break; }
                if (fs.renameDirectory(tokens[1], tokens[2]))
                    System.out.println("Diretório renomeado: '" + tokens[1] + "' -> '" + tokens[2] + "'.");
                break;

            // ── Journal ───────────────────────────────────────────────
            case "journal":
            case "log":
                fs.getJournal().display();
                break;

            default:
                System.out.println("Comando desconhecido: '" + cmd + "'. Digite 'help' para ajuda.");
        }
        return true;
    }

    private void printBanner() {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║      Simulador de Sistema de Arquivos            ║");
        System.out.println("║         com Journaling  —  AV3  SO               ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
        System.out.println();
    }

    private void printHelp() {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                      COMANDOS DISPONÍVEIS                   ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  NAVEGAÇÃO                                                   ║");
        System.out.println("║  ls / dir                    Lista o diretório atual         ║");
        System.out.println("║  cd <nome>                   Entra em um subdiretório        ║");
        System.out.println("║  cd ..                       Volta para o diretório pai      ║");
        System.out.println("║  cd /                        Vai para a raiz                 ║");
        System.out.println("║  pwd                         Exibe o caminho atual           ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  ARQUIVOS                                                    ║");
        System.out.println("║  touch <nome>                Cria arquivo vazio              ║");
        System.out.println("║  write <nome> <conteúdo>     Escreve no arquivo              ║");
        System.out.println("║  cat <nome>                  Exibe conteúdo do arquivo       ║");
        System.out.println("║  cp <origem> <destino>       Copia um arquivo                ║");
        System.out.println("║  rename <atual> <novo>       Renomeia um arquivo             ║");
        System.out.println("║  rm <nome>                   Apaga um arquivo                ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  DIRETÓRIOS                                                  ║");
        System.out.println("║  mkdir <nome>                Cria um diretório               ║");
        System.out.println("║  rmdir <nome>                Apaga um diretório vazio        ║");
        System.out.println("║  renamedir <atual> <novo>    Renomeia um diretório           ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  JOURNAL                                                     ║");
        System.out.println("║  journal / log               Exibe o log de operações        ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  exit / quit / sair          Encerra o simulador             ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        System.out.println();
    }
}
