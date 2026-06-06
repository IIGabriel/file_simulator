import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public abstract class FileSystemNode implements Serializable {
    private static final long serialVersionUID = 1L;

    protected String name;
    protected LocalDateTime createdAt;
    protected LocalDateTime modifiedAt;

    public FileSystemNode(String name) {
        this.name = name;
        this.createdAt = LocalDateTime.now();
        this.modifiedAt = LocalDateTime.now();
    }

    public String getName() { return name; }

    public void setName(String name) {
        this.name = name;
        this.modifiedAt = LocalDateTime.now();
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getModifiedAt() { return modifiedAt; }

    public void touch() { this.modifiedAt = LocalDateTime.now(); }

    public abstract boolean isDirectory();

    public String getFormattedModified() {
        return modifiedAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }

    public String getFormattedCreated() {
        return createdAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }
}
