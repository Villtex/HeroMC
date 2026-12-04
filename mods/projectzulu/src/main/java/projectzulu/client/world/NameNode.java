package projectzulu.client.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Node of the original: a tree of dotted names for the selection list ("minecraft.entity.zombie.ambient" is three
 * folders and a leaf). Folders come before names, each sorted by name (Node.compareTo).
 */
final class NameNode {
    private final NameNode parent;
    private final String name;
    private final List<NameNode> children = new ArrayList<>();

    NameNode(NameNode parent, String name) {
        this.parent = parent;
        this.name = name;
    }

    NameNode parent() {
        return this.parent;
    }

    String name() {
        return this.name;
    }

    List<NameNode> children() {
        return this.children;
    }

    boolean isFolder() {
        return !this.children.isEmpty();
    }

    /** Adds the dotted name below this node. */
    void add(String dotted) {
        String[] parts = dotted.split("\\.", 2);
        NameNode child = null;
        for (NameNode existing : this.children) {
            if (existing.name.equals(parts[0])) {
                child = existing;
                break;
            }
        }
        if (child == null) {
            child = new NameNode(this, parts[0]);
            this.children.add(child);
        }
        if (parts.length > 1) {
            child.add(parts[1]);
        }
    }

    /** getFullName: the dotted name up to (not including) the root. */
    String fullName() {
        return this.parent == null || this.parent.parent == null ? this.name : this.parent.fullName() + "." + this.name;
    }

    void sort() {
        this.children.sort((a, b) -> a.isFolder() != b.isFolder() ? (a.isFolder() ? -1 : 1) : a.name.compareTo(b.name));
        for (NameNode child : this.children) {
            child.sort();
        }
    }
}
