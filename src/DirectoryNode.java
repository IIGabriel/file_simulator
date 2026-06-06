import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class DirectoryNode extends FileSystemNode implements Serializable {
    private static final long serialVersionUID = 1L;

    private Map<String, FileSystemNode> children;

    public DirectoryNode(String name) {
        super(name);
        this.children = new LinkedHashMap<>();
    }

    public void addChild(FileSystemNode node) {
        children.put(node.getName(), node);
        touch();
    }

    public void removeChild(String name) {
        children.remove(name);
        touch();
    }

    public void renameChild(String oldName, String newName) {
        FileSystemNode node = children.remove(oldName);
        if (node != null) {
            node.setName(newName);
            children.put(newName, node);
            touch();
        }
    }

    public FileSystemNode getChild(String name) {
        return children.get(name);
    }

    public boolean hasChild(String name) {
        return children.containsKey(name);
    }

    public Map<String, FileSystemNode> getChildren() {
        return Collections.unmodifiableMap(children);
    }

    public boolean isEmpty() { return children.isEmpty(); }

    public int size() { return children.size(); }

    @Override
    public boolean isDirectory() { return true; }

    @Override
    public String toString() {
        return String.format("[DIR] %-25s %6d item(s)  %s", name, children.size(), getFormattedModified());
    }
}
