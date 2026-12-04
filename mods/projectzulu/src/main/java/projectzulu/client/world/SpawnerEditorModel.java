package projectzulu.client.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jspecify.annotations.Nullable;
import projectzulu.world.LimitedMobSpawnerBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * What the limited mob spawner editor edits, without screen classes: page 0 (SpawnerFields) and one page per spawn
 * entry (CreatureFields), read from and written back into the saved data of the spawner (keys of
 * {@link LimitedMobSpawnerBlockEntity#saveAdditional}).
 */
final class SpawnerEditorModel {
    /** SpawnerFields: delays in seconds, at most three digits each. */
    static final class SpawnerPage {
        String minDelay = "0";
        String maxDelay = "0";
        String maxToSpawn = "0";
        String playerRange = "0";
        String maxNearby = "0";
    }

    /** CreatureFields: one TileEntityLimitedMobSpawnData. */
    static final class CreaturePage {
        String name = "";
        String sound = "";
        String weight = "";
        @Nullable NbtNode nbt;
        @Nullable NbtNode selected;
        int selectedRow = -1;
        String tagText = "";
        int scroll;

        void select(@Nullable NbtNode node, int row) {
            this.selected = node;
            this.selectedRow = node == null ? -1 : row;
            this.tagText = node == null ? "" : node.value();
        }

        /** isEntryValid: a known mob, a weight and NBT data. */
        boolean isValid() {
            return this.nbt != null && !this.name.isEmpty() && LimitedMobSpawnerBlockEntity.entityType(this.name) != null && !this.weight.isEmpty();
        }
    }

    /** The saved data of the spawner as the client has it; the editor's values are written over a copy. */
    CompoundTag data;
    final SpawnerPage spawner = new SpawnerPage();
    final List<CreaturePage> creatures = new ArrayList<>();

    SpawnerEditorModel(CompoundTag data) {
        this.load(data);
    }

    /** loadFromTileEntity of every page. */
    void load(CompoundTag data) {
        this.data = data;
        this.spawner.minDelay = Integer.toString(data.getShortOr("MinSpawnDelay", (short) 200) / 20);
        this.spawner.maxDelay = Integer.toString(data.getShortOr("MaxSpawnDelay", (short) 800) / 20);
        this.spawner.maxToSpawn = Integer.toString(data.getShortOr("MaxSpawnableEntities", (short) 5));
        this.spawner.playerRange = Integer.toString(data.getShortOr("RequiredPlayerRange", (short) 16));
        this.spawner.maxNearby = Integer.toString(data.getShortOr("MaxNearbyEntities", (short) 6));
        this.creatures.clear();
        ListTag list = data.getListOrEmpty("SpawnPotentials");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompoundOrEmpty(i);
            CreaturePage page = new CreaturePage();
            String type = entry.getStringOr("Type", "");
            if (!type.isEmpty()) {
                page.name = type;
                page.weight = Integer.toString(entry.getIntOr("Weight", 0));
                page.nbt = new NbtNode("Properties", entry.getCompoundOrEmpty("Properties").copy(), null);
                page.sound = entry.getStringOr("SpawnSound", "");
            }
            this.creatures.add(page);
        }
    }

    boolean isDebugEnabled() {
        return !this.data.getCompoundOrEmpty("DebugSavedSetup").isEmpty();
    }

    /** Toggle Debug: keep the spawner as it is now (the saved data, not the edits) as the debug setup, or drop it. */
    CompoundTag toggleDebug() {
        if (this.isDebugEnabled()) {
            this.data.put("DebugSavedSetup", new CompoundTag());
        } else {
            CompoundTag saved = this.data.copy();
            saved.put("DebugSavedSetup", new CompoundTag());
            this.data.put("DebugSavedSetup", saved);
        }
        return this.data.copy();
    }

    /** Reset Debug: back to the debug setup (loadDebugNBT), debug off, the pages reloaded. Null when debug is off. */
    @Nullable CompoundTag resetDebug() {
        if (!this.isDebugEnabled()) {
            return null;
        }
        CompoundTag saved = this.data.getCompoundOrEmpty("DebugSavedSetup").copy();
        saved.put("DebugSavedSetup", new CompoundTag());
        this.load(saved);
        return saved.copy();
    }

    /** saveGuiToTileEntity: the spawner values and the valid entries over the saved data (invalid entries are dropped). */
    CompoundTag build() {
        CompoundTag out = this.data.copy();
        out.putShort("MinSpawnDelay", (short) (number(this.spawner.minDelay) * 20));
        out.putShort("MaxSpawnDelay", (short) (number(this.spawner.maxDelay) * 20));
        out.putShort("MaxSpawnableEntities", (short) number(this.spawner.maxToSpawn));
        out.putShort("RequiredPlayerRange", (short) number(this.spawner.playerRange));
        out.putShort("MaxNearbyEntities", (short) number(this.spawner.maxNearby));
        ListTag list = new ListTag();
        for (CreaturePage page : this.creatures) {
            if (!page.isValid()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString("Type", page.name);
            entry.putInt("Weight", number(page.weight));
            Tag properties = page.nbt.build();
            entry.put("Properties", properties instanceof CompoundTag ? properties : new CompoundTag());
            entry.putString("SpawnSound", page.sound);
            list.add(entry);
        }
        if (list.isEmpty()) {
            out.remove("SpawnPotentials");
        } else {
            out.put("SpawnPotentials", list);
        }
        return out;
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
