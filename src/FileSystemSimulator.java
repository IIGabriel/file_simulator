import java.io.*;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

/**
 * Simulador de Sistema de Arquivos com Journaling (Write-Ahead Logging).
 *
 * Mantém uma árvore de diretórios e arquivos em memória,
 * persiste o estado em um arquivo .dat via serialização Java,
 * e registra todas as operações em um journal antes de executá-las.
 */
public class FileSystemSimulator implements Serializable {
    private static final long serialVersionUID = 1L;

    private DirectoryNode root;
    private Journal journal;

    private transient DirectoryNode currentDir;
    private transient Deque<DirectoryNode> dirStack;
    private transient Deque<String> pathStack;
    private transient String fsPath;

    // ==================== INICIALIZAÇÃO ====================

    public FileSystemSimulator(String fsPath) {
        this.fsPath = fsPath;
        this.root = new DirectoryNode("/");
        this.journal = new Journal(fsPath + ".journal");
        initTransient(root);
    }

    private void initTransient(DirectoryNode root) {
        this.currentDir = root;
        this.dirStack = new ArrayDeque<>();
        this.pathStack = new ArrayDeque<>();
    }

    public void setFsPath(String fsPath) {
        this.fsPath = fsPath;
        this.journal.setLogFilePath(fsPath + ".journal");
    }

    // ==================== OPERAÇÕES DE ARQUIVO ====================

    /**
     * Cria um arquivo vazio no diretório atual.
     */
    public boolean createFile(String name) {
        return createFile(name, "");
    }

    /**
     * Cria um arquivo com conteúdo no diretório atual.
     */
    public boolean createFile(String name, String content) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.CREATE_FILE, getCurrentPath(), name);
        try {
            validateName(name);
            if (currentDir.hasChild(name))
                throw new IllegalArgumentException("Já existe um item com o nome '" + name + "'.");
            currentDir.addChild(new FileNode(name, content));
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao criar arquivo", e);
            return false;
        }
    }

    /**
     * Apaga um arquivo do diretório atual.
     */
    public boolean deleteFile(String name) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.DELETE_FILE, getCurrentPath(), name);
        try {
            FileSystemNode node = requireNode(name);
            if (node.isDirectory())
                throw new IllegalArgumentException("'" + name + "' é um diretório. Use 'rmdir'.");
            currentDir.removeChild(name);
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao apagar arquivo", e);
            return false;
        }
    }

    /**
     * Renomeia um arquivo no diretório atual.
     */
    public boolean renameFile(String oldName, String newName) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.RENAME_FILE, getCurrentPath(), oldName, newName);
        try {
            validateName(newName);
            FileSystemNode node = requireNode(oldName);
            if (node.isDirectory())
                throw new IllegalArgumentException("'" + oldName + "' é um diretório. Use 'renamedir'.");
            if (currentDir.hasChild(newName))
                throw new IllegalArgumentException("Já existe um item com o nome '" + newName + "'.");
            currentDir.renameChild(oldName, newName);
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao renomear arquivo", e);
            return false;
        }
    }

    /**
     * Copia um arquivo dentro do diretório atual.
     */
    public boolean copyFile(String srcName, String destName) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.COPY_FILE, getCurrentPath(), srcName, destName);
        try {
            validateName(destName);
            FileSystemNode node = requireNode(srcName);
            if (node.isDirectory())
                throw new IllegalArgumentException("'" + srcName + "' é um diretório; cópia de diretórios não suportada.");
            if (currentDir.hasChild(destName))
                throw new IllegalArgumentException("Já existe um item com o nome '" + destName + "'.");
            currentDir.addChild(((FileNode) node).copy(destName));
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao copiar arquivo", e);
            return false;
        }
    }

    /**
     * Escreve (ou sobrescreve) o conteúdo de um arquivo existente.
     */
    public boolean writeFile(String name, String content) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.WRITE_FILE, getCurrentPath(), name);
        try {
            FileSystemNode node = requireNode(name);
            if (node.isDirectory())
                throw new IllegalArgumentException("'" + name + "' é um diretório.");
            ((FileNode) node).setContent(content);
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao escrever no arquivo", e);
            return false;
        }
    }

    /**
     * Retorna o conteúdo de um arquivo.
     */
    public String readFile(String name) {
        FileSystemNode node = currentDir.getChild(name);
        if (node == null) return null;
        if (node.isDirectory()) return null;
        return ((FileNode) node).getContent();
    }

    // ==================== OPERAÇÕES DE DIRETÓRIO ====================

    /**
     * Cria um diretório no diretório atual.
     */
    public boolean createDirectory(String name) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.CREATE_DIR, getCurrentPath(), name);
        try {
            validateName(name);
            if (currentDir.hasChild(name))
                throw new IllegalArgumentException("Já existe um item com o nome '" + name + "'.");
            currentDir.addChild(new DirectoryNode(name));
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao criar diretório", e);
            return false;
        }
    }

    /**
     * Apaga um diretório vazio do diretório atual.
     */
    public boolean deleteDirectory(String name) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.DELETE_DIR, getCurrentPath(), name);
        try {
            FileSystemNode node = requireNode(name);
            if (!node.isDirectory())
                throw new IllegalArgumentException("'" + name + "' é um arquivo. Use 'rm'.");
            DirectoryNode dir = (DirectoryNode) node;
            if (!dir.isEmpty())
                throw new IllegalArgumentException(
                        "Diretório '" + name + "' não está vazio (" + dir.size() + " item(s)).");
            currentDir.removeChild(name);
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao apagar diretório", e);
            return false;
        }
    }

    /**
     * Renomeia um diretório no diretório atual.
     */
    public boolean renameDirectory(String oldName, String newName) {
        JournalEntry entry = journal.begin(
                JournalEntry.OperationType.RENAME_DIR, getCurrentPath(), oldName, newName);
        try {
            validateName(newName);
            FileSystemNode node = requireNode(oldName);
            if (!node.isDirectory())
                throw new IllegalArgumentException("'" + oldName + "' é um arquivo. Use 'rename'.");
            if (currentDir.hasChild(newName))
                throw new IllegalArgumentException("Já existe um item com o nome '" + newName + "'.");
            currentDir.renameChild(oldName, newName);
            save();
            journal.commit(entry);
            return true;
        } catch (Exception e) {
            journal.rollback(entry);
            printError("Erro ao renomear diretório", e);
            return false;
        }
    }

    // ==================== NAVEGAÇÃO E LISTAGEM ====================

    /**
     * Muda para um subdiretório ou para o pai com "..".
     */
    public boolean changeDirectory(String name) {
        if (name.equals("..")) {
            if (dirStack.isEmpty()) {
                System.out.println("Já está na raiz '/'.");
                return false;
            }
            currentDir = dirStack.pop();
            pathStack.pop();
            return true;
        }
        if (name.equals("/")) {
            dirStack.clear();
            pathStack.clear();
            currentDir = root;
            return true;
        }
        FileSystemNode node = currentDir.getChild(name);
        if (node == null) {
            System.err.println("Erro: diretório '" + name + "' não encontrado.");
            return false;
        }
        if (!node.isDirectory()) {
            System.err.println("Erro: '" + name + "' é um arquivo, não um diretório.");
            return false;
        }
        dirStack.push(currentDir);
        pathStack.push(name);
        currentDir = (DirectoryNode) node;
        return true;
    }

    /**
     * Lista o conteúdo do diretório atual no console.
     */
    public void listDirectory() {
        Map<String, FileSystemNode> children = currentDir.getChildren();
        System.out.println();
        System.out.println("Diretório: " + getCurrentPath());
        System.out.println("─".repeat(70));
        if (children.isEmpty()) {
            System.out.println("  (vazio)");
        } else {
            System.out.printf("  %-6s %-28s %-12s %-20s%n", "Tipo", "Nome", "Tamanho", "Modificado em");
            System.out.println("  " + "─".repeat(66));
            for (FileSystemNode node : children.values()) {
                String type = node.isDirectory() ? "[DIR]" : "[ARQ]";
                String size = node.isDirectory()
                        ? ((DirectoryNode) node).size() + " item(s)"
                        : ((FileNode) node).getSize() + " B";
                System.out.printf("  %-6s %-28s %-12s %-20s%n",
                        type, node.getName(), size, node.getFormattedModified());
            }
        }
        System.out.println("─".repeat(70));
        System.out.printf("  %d item(s) | Criado: %s%n%n",
                children.size(), currentDir.getFormattedCreated());
    }

    /** Retorna o caminho absoluto do diretório atual. */
    public String getCurrentPath() {
        if (pathStack.isEmpty()) return "/";
        StringBuilder sb = new StringBuilder();
        String[] parts = pathStack.toArray(new String[0]);
        for (int i = parts.length - 1; i >= 0; i--) {
            sb.append("/").append(parts[i]);
        }
        return sb.toString();
    }

    public Journal getJournal() { return journal; }
    public DirectoryNode getRoot() { return root; }
    public DirectoryNode getCurrentDir() { return currentDir; }

    // ==================== PERSISTÊNCIA ====================

    /** Persiste o estado atual do sistema de arquivos em disco. */
    public void save() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(fsPath))) {
            oos.writeObject(this);
        } catch (IOException e) {
            System.err.println("Erro ao salvar sistema de arquivos: " + e.getMessage());
        }
    }

    /**
     * Carrega o sistema de arquivos do disco. Se não existir, cria um novo.
     * Detecta entradas PENDING no journal (crash recovery).
     */
    public static FileSystemSimulator load(String fsPath) {
        File file = new File(fsPath);
        if (!file.exists()) {
            System.out.println("Novo sistema de arquivos criado em: " + fsPath);
            return new FileSystemSimulator(fsPath);
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(fsPath))) {
            FileSystemSimulator fs = (FileSystemSimulator) ois.readObject();
            fs.initTransient(fs.root);
            fs.setFsPath(fsPath);
            System.out.println("Sistema de arquivos carregado de: " + fsPath);

            // crash recovery
            if (!fs.journal.getPendingEntries().isEmpty()) {
                System.out.println("AVISO: operações PENDENTES encontradas no journal — possível crash anterior!");
                System.out.println("Use 'journal' para verificar o estado.");
            }
            return fs;
        } catch (Exception e) {
            System.err.println("Erro ao carregar sistema de arquivos: " + e.getMessage());
            System.out.println("Criando novo sistema de arquivos...");
            return new FileSystemSimulator(fsPath);
        }
    }

    // ==================== UTILITÁRIOS ====================

    private FileSystemNode requireNode(String name) {
        FileSystemNode node = currentDir.getChild(name);
        if (node == null)
            throw new IllegalArgumentException("Item '" + name + "' não encontrado no diretório atual.");
        return node;
    }

    private void validateName(String name) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Nome não pode ser vazio.");
        if (name.contains("/") || name.contains("\\"))
            throw new IllegalArgumentException("Nome não pode conter '/' ou '\\'.");
    }

    private void printError(String context, Exception e) {
        System.err.println(context + ": " + e.getMessage());
    }
}
