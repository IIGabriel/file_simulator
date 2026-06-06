import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gerencia o log de operações do sistema de arquivos (Write-Ahead Logging).
 *
 * Antes de qualquer operação ser executada, uma entrada PENDING é gravada.
 * Após conclusão bem-sucedida, a entrada é marcada como COMMITTED.
 * Em caso de falha, é marcada como ROLLED_BACK.
 * Na inicialização, entradas PENDING indicam operações interrompidas que
 * precisam ser tratadas (crash recovery).
 */
public class Journal implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<JournalEntry> entries;
    private transient String logFilePath;

    public Journal(String logFilePath) {
        this.entries = new ArrayList<>();
        this.logFilePath = logFilePath;
        initLogFile();
    }

    private void initLogFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(logFilePath, true))) {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            pw.println("=== SESSÃO INICIADA EM " + ts + " ===");
        } catch (IOException e) {
            System.err.println("Aviso: não foi possível inicializar o arquivo de journal: " + e.getMessage());
        }
    }

    /** Registra o início de uma operação (PENDING) — write-ahead. */
    public JournalEntry begin(JournalEntry.OperationType operation, String... params) {
        JournalEntry entry = new JournalEntry(operation, params);
        entries.add(entry);
        appendToLog("BEGIN", entry);
        return entry;
    }

    /** Marca a operação como concluída com sucesso. */
    public void commit(JournalEntry entry) {
        entry.setStatus(JournalEntry.Status.COMMITTED);
        appendToLog("COMMIT", entry);
    }

    /** Marca a operação como revertida por erro. */
    public void rollback(JournalEntry entry) {
        entry.setStatus(JournalEntry.Status.ROLLED_BACK);
        appendToLog("ROLLBACK", entry);
    }

    private void appendToLog(String event, JournalEntry entry) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(logFilePath, true))) {
            pw.println(event + " | " + entry);
        } catch (IOException e) {
            System.err.println("Aviso: erro ao escrever no journal: " + e.getMessage());
        }
    }

    public List<JournalEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public List<JournalEntry> getPendingEntries() {
        List<JournalEntry> pending = new ArrayList<>();
        for (JournalEntry e : entries) {
            if (e.getStatus() == JournalEntry.Status.PENDING) pending.add(e);
        }
        return pending;
    }

    public void setLogFilePath(String path) {
        this.logFilePath = path;
    }

    /** Exibe o journal formatado no console. */
    public void display() {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║                        JOURNAL DE OPERAÇÕES                             ║");
        System.out.println("╚══════════════════════════════════════════════════════════════════════════╝");
        if (entries.isEmpty()) {
            System.out.println("  (nenhuma operação registrada nesta sessão)");
        } else {
            for (JournalEntry e : entries) {
                System.out.println("  " + e);
            }
        }
        List<JournalEntry> pending = getPendingEntries();
        if (!pending.isEmpty()) {
            System.out.println();
            System.out.println("  ATENÇÃO: " + pending.size() + " operação(ões) PENDENTE(S) — possível inconsistência!");
        }
        System.out.println("══════════════════════════════════════════════════════════════════════════");
        System.out.println("  Total: " + entries.size() + " entrada(s)");
        System.out.println();
    }
}
