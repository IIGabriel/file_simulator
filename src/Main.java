/**
 * Ponto de entrada do Simulador de Sistema de Arquivos com Journaling.
 *
 * Uso:
 *   java Main                        -> usa "filesystem.dat" (padrão)
 *   java Main meu_fs.dat             -> usa arquivo especificado
 *   java Main demo                   -> executa uma demonstração automática
 */
public class Main {

    private static final String DEFAULT_FS_PATH = "filesystem.dat";

    public static void main(String[] args) {
        String fsPath = DEFAULT_FS_PATH;
        boolean demoMode = false;

        if (args.length > 0) {
            if (args[0].equalsIgnoreCase("demo")) {
                demoMode = true;
            } else {
                fsPath = args[0];
            }
        }

        FileSystemSimulator fs = FileSystemSimulator.load(fsPath);

        if (demoMode) {
            runDemo(fs);
        } else {
            new Shell(fs).run();
        }
    }

    /**
     * Demonstração automática de todas as operações do simulador.
     * Útil para verificar o funcionamento sem interação manual.
     */
    private static void runDemo(FileSystemSimulator fs) {
        System.out.println();
        System.out.println("══════════════════════════════════════════════");
        System.out.println("   MODO DEMONSTRAÇÃO — Simulador de Arquivos  ");
        System.out.println("══════════════════════════════════════════════");
        System.out.println();

        step("1. Criar diretórios");
        fs.createDirectory("documentos");
        fs.createDirectory("imagens");
        fs.createDirectory("backup");
        fs.listDirectory();

        step("2. Criar arquivos");
        fs.createFile("readme.txt", "Bem-vindo ao simulador de sistema de arquivos!");
        fs.createFile("notas.txt", "Anotações importantes sobre o projeto.");
        fs.listDirectory();

        step("3. Entrar em 'documentos' e criar arquivos");
        fs.changeDirectory("documentos");
        fs.createFile("relatorio.txt", "Relatório do sistema operacional - AV3");
        fs.createFile("apresentacao.txt", "Slides da apresentação final");
        fs.listDirectory();

        step("4. Copiar arquivo");
        fs.copyFile("relatorio.txt", "relatorio_backup.txt");
        fs.listDirectory();

        step("5. Renomear arquivo");
        fs.renameFile("apresentacao.txt", "slides_final.txt");
        fs.listDirectory();

        step("6. Ler conteúdo de arquivo");
        String content = fs.readFile("relatorio.txt");
        System.out.println("Conteúdo de 'relatorio.txt': " + content);
        System.out.println();

        step("7. Escrever novo conteúdo em arquivo");
        fs.writeFile("relatorio.txt", "Relatório ATUALIZADO — versão 2.0");
        System.out.println("Novo conteúdo: " + fs.readFile("relatorio.txt"));
        System.out.println();

        step("8. Apagar arquivo");
        fs.deleteFile("relatorio_backup.txt");
        fs.listDirectory();

        step("9. Voltar à raiz e renomear diretório");
        fs.changeDirectory("..");
        fs.renameDirectory("backup", "backup_antigo");
        fs.listDirectory();

        step("10. Apagar diretório vazio");
        fs.deleteDirectory("backup_antigo");
        fs.listDirectory();

        step("11. Exibir journal completo de operações");
        fs.getJournal().display();

        System.out.println("══════════════════════════════════════════════");
        System.out.println("   Demonstração concluída com sucesso!         ");
        System.out.println("   O estado foi persistido em: filesystem.dat  ");
        System.out.println("   O journal foi salvo em: filesystem.dat.journal");
        System.out.println("══════════════════════════════════════════════");
        System.out.println();
        System.out.println("Execute 'java Main' para continuar no modo shell interativo.");
    }

    private static void step(String description) {
        System.out.println(">>> " + description);
    }
}
