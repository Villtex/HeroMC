package projectzulu.client.world;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * NBTNode/NBTTree/NBTHelper of the original: one tag of a mob's data with its children (compound entries by name,
 * list entries as [0], [1] …). Numbers and strings are edited as their value; compounds, lists and arrays as SNBT
 * (1.5.2 edited the child names and type ids of a compound or list as "name:type,…", tags have no names any more).
 */
final class NbtNode {
    private final String name;
    private final @Nullable NbtNode parent;
    private final Tag tag;
    private final List<NbtNode> children = new ArrayList<>();

    NbtNode(String name, Tag tag, @Nullable NbtNode parent) {
        this.name = name;
        this.tag = tag;
        this.parent = parent;
        if (tag instanceof CompoundTag compound) {
            for (String key : new TreeSet<>(compound.keySet())) {
                this.children.add(new NbtNode(key, compound.get(key), this));
            }
        } else if (tag instanceof ListTag list) {
            for (int i = 0; i < list.size(); i++) {
                this.children.add(new NbtNode("[" + i + "]", list.get(i), this));
            }
        }
    }

    String name() {
        return this.name;
    }

    List<NbtNode> children() {
        return this.children;
    }

    int depth() {
        return this.parent == null ? 0 : this.parent.depth() + 1;
    }

    /** NBTHelper.getValue. */
    String value() {
        if (this.tag instanceof StringTag string) {
            return string.value();
        }
        if (this.tag instanceof NumericTag number) {
            return number.box().toString();
        }
        return this.build().toString();
    }

    /** The tag with the children as they are now (writeNodeandChildrenToNBT). */
    Tag build() {
        if (this.tag instanceof CompoundTag) {
            CompoundTag compound = new CompoundTag();
            for (NbtNode child : this.children) {
                compound.put(child.name, child.build());
            }
            return compound;
        }
        if (this.tag instanceof ListTag) {
            ListTag list = new ListTag();
            for (NbtNode child : this.children) {
                list.add(child.build());
            }
            return list;
        }
        return this.tag;
    }

    /** NBTHelper.getNBTFromString: a tag of the same type from the text, or null when it does not parse. */
    @Nullable Tag parse(String text) {
        try {
            Tag parsed = switch (this.tag) {
                case StringTag ignored -> StringTag.valueOf(text);
                case ByteTag ignored -> ByteTag.valueOf(Byte.parseByte(text.trim()));
                case ShortTag ignored -> ShortTag.valueOf(Short.parseShort(text.trim()));
                case IntTag ignored -> IntTag.valueOf(Integer.parseInt(text.trim()));
                case LongTag ignored -> LongTag.valueOf(Long.parseLong(text.trim()));
                case FloatTag ignored -> FloatTag.valueOf(Float.parseFloat(text.trim()));
                case DoubleTag ignored -> DoubleTag.valueOf(Double.parseDouble(text.trim()));
                default -> TagParser.create(NbtOps.INSTANCE).parseFully(text);
            };
            return parsed.getId() == this.tag.getId() ? parsed : null;
        } catch (NumberFormatException | CommandSyntaxException e) {
            return null;
        }
    }

    /** GUIEditNodeTextField.saveAndClear: this node replaced by one holding {@code tag}; false at the root. */
    boolean replaceWith(Tag tag) {
        if (this.parent == null) {
            return false;
        }
        int index = this.parent.children.indexOf(this);
        if (index < 0) {
            return false;
        }
        this.parent.children.set(index, new NbtNode(this.name, tag, this.parent));
        return true;
    }

    /** writeNodeandChildrenToArrayList: this node and all below it, depth first. */
    void flatten(List<NbtNode> out) {
        out.add(this);
        for (NbtNode child : this.children) {
            child.flatten(out);
        }
    }
}
