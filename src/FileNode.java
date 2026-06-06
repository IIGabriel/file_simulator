import java.io.Serializable;

public class FileNode extends FileSystemNode implements Serializable {
    private static final long serialVersionUID = 1L;

    private String content;

    public FileNode(String name) {
        super(name);
        this.content = "";
    }

    public FileNode(String name, String content) {
        super(name);
        this.content = content != null ? content : "";
    }

    public String getContent() { return content; }

    public void setContent(String content) {
        this.content = content != null ? content : "";
        touch();
    }

    public long getSize() { return content.getBytes().length; }

    public FileNode copy(String newName) {
        return new FileNode(newName, this.content);
    }

    @Override
    public boolean isDirectory() { return false; }

    @Override
    public String toString() {
        return String.format("[ARQ] %-25s %6d B   %s", name, getSize(), getFormattedModified());
    }
}
