import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class JournalEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum OperationType {
        CREATE_FILE("Criar Arquivo"),
        DELETE_FILE("Apagar Arquivo"),
        RENAME_FILE("Renomear Arquivo"),
        COPY_FILE("Copiar Arquivo"),
        WRITE_FILE("Escrever em Arquivo"),
        CREATE_DIR("Criar Diretório"),
        DELETE_DIR("Apagar Diretório"),
        RENAME_DIR("Renomear Diretório");

        private final String label;
        OperationType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum Status {
        PENDING("PENDENTE"),
        COMMITTED("CONFIRMADO"),
        ROLLED_BACK("REVERTIDO");

        private final String label;
        Status(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private static long nextId = 1;

    private final long id;
    private final OperationType operation;
    private final String[] params;
    private Status status;
    private final LocalDateTime timestamp;

    public JournalEntry(OperationType operation, String... params) {
        this.id = nextId++;
        this.operation = operation;
        this.params = params != null ? params : new String[0];
        this.status = Status.PENDING;
        this.timestamp = LocalDateTime.now();
    }

    public long getId() { return id; }
    public OperationType getOperation() { return operation; }
    public String[] getParams() { return params; }
    public Status getStatus() { return status; }
    public LocalDateTime getTimestamp() { return timestamp; }

    public void setStatus(Status status) { this.status = status; }

    public String getStatusIcon() {
        switch (status) {
            case PENDING:     return "⏳";
            case COMMITTED:   return "✔";
            case ROLLED_BACK: return "✘";
            default:          return "?";
        }
    }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        String paramsStr = String.join(", ", params);
        return String.format("#%03d [%s] %s | %-20s | %-12s | Params: [%s]",
                id,
                timestamp.format(fmt),
                getStatusIcon(),
                operation.getLabel(),
                status.getLabel(),
                paramsStr);
    }
}
