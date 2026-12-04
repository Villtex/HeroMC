package projectzulu.client.world;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import projectzulu.ProjectZulu;
import projectzulu.network.world.LimitedMobSpawnerEditPayload;
import projectzulu.world.LimitedMobSpawnerBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * GuiLimitedMobSpawner: the editor a creative player opens on the limited mob spawner. Page 0 holds the spawner
 * values (delay in seconds, activation range, how many to spawn, how many nearby) and the debug mode; every further
 * page one entry of the spawn list (mob, sound, weight, the mob's NBT as a tree with an edit field). "..." opens a
 * list of the mobs or sounds to pick from, sorted into folders by their dotted names. "Save & Quit" sends the whole
 * saved data to the server (PacketManagerMobSpawner); entries without a known mob, weight or NBT are dropped.
 *
 * <p>Layout and textures of the original. Differences: mobs and sounds are ids of today (namespace as the first
 * folder), compounds and lists are edited as SNBT, the debug button says whether debug is on (1.5.2 drew it
 * greyed out but clickable), "Recreate NBT" leaves out the UUID of the sample mob.
 */
public class LimitedMobSpawnerScreen extends Screen {
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(ProjectZulu.MOD_ID, "textures/gui/mob_spawner.png");
    private static final Identifier LIST = Identifier.fromNamespaceAndPath(ProjectZulu.MOD_ID, "textures/gui/creature_list.png");
    private static final int WIDTH = 256;
    private static final int HEIGHT = 244;
    private static final int LABEL = 0xFF404040;
    private static final int WHITE = 0xFFFFFFFF;
    /** fontRenderer.FONT_HEIGHT + 8 */
    private static final int ROW = 17;

    private enum ListType {
        NONE, CREATURE, SOUND
    }

    private static @Nullable NameNode creatureRoot;
    private static @Nullable NameNode soundRoot;

    private final BlockPos pos;
    private final SpawnerEditorModel model;
    private int page;
    private ListType listType = ListType.NONE;
    private @Nullable NameNode listNode;
    private int listScroll;
    private int left;
    private int top;

    public LimitedMobSpawnerScreen(LimitedMobSpawnerBlockEntity spawner, CompoundTag data) {
        super(Component.literal("Edit Mob Spawner Settings"));
        this.pos = spawner.getBlockPos();
        this.model = new SpawnerEditorModel(data);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- widgets

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        int bottom = this.top + HEIGHT;
        this.addRenderableWidget(Button.builder(Component.literal("<<"), b -> this.turn(-1)).bounds(this.width / 2 - 50, bottom - 47, 25, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">>"), b -> this.turn(1)).bounds(this.width / 2 - 4, bottom - 47, 25, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Save & Quit"), b -> this.saveAndQuit())
                .bounds(this.width / 2 - 123, bottom - 47, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(this.width / 2 - 123, bottom - 25, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("New Entry"), b -> this.newEntry()).bounds(this.width / 2 + 23, bottom - 47, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Delete Entry"), b -> this.deleteEntry())
                .bounds(this.width / 2 + 23, bottom - 25, 70, 20).build());
        if (this.page == 0) {
            this.initSpawnerPage();
        } else {
            this.initCreaturePage(this.creature());
        }
        if (this.listType != ListType.NONE) {
            this.addRenderableWidget(Button.builder(Component.literal("Parent Dir."), b -> {
                if (this.listNode != null && this.listNode.parent() != null) {
                    this.listNode = this.listNode.parent();
                    this.listScroll = 0;
                }
            }).bounds(this.width / 2 + 106, bottom - 240, 85, 20).build());
        }
    }

    private void initSpawnerPage() {
        SpawnerEditorModel.SpawnerPage spawner = this.model.spawner;
        this.numberBox(177, 24, 20, spawner.minDelay, v -> spawner.minDelay = v);
        this.numberBox(201, 24, 20, spawner.maxDelay, v -> spawner.maxDelay = v);
        this.numberBox(201, 41, 39, spawner.playerRange, v -> spawner.playerRange = v);
        this.numberBox(201, 58, 20, spawner.maxToSpawn, v -> spawner.maxToSpawn = v);
        this.numberBox(201, 75, 39, spawner.maxNearby, v -> spawner.maxNearby = v);
        String debug = this.model.isDebugEnabled() ? "Debug: On" : "Toggle Debug";
        this.addRenderableWidget(Button.builder(Component.literal(debug), b -> {
            this.send(this.model.toggleDebug());
            this.rebuildWidgets();
        }).bounds(this.left + 5, this.top + 175, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Reset Debug"), b -> {
            CompoundTag reset = this.model.resetDebug();
            if (reset != null) {
                this.send(reset);
                this.rebuildWidgets();
            }
        }).bounds(this.left + 151, this.top + 175, 70, 20).build());
    }

    private void initCreaturePage(SpawnerEditorModel.CreaturePage creature) {
        this.textBox(82, 27, 116, 18, 60, creature.name, v -> creature.name = v);
        this.textBox(82, 49, 116, 18, 60, creature.sound, v -> creature.sound = v);
        EditBox weight = this.textBox(206, 72, 20, 18, 2, creature.weight, null);
        weight.setResponder(v -> {
            String digits = v.replaceAll("[^0-9]", "");
            if (!digits.equals(v)) {
                weight.setValue(digits);
            } else {
                creature.weight = v;
            }
        });
        EditBox tag = this.textBox(8, 181, 116, 18, 30000, creature.tagText, v -> creature.tagText = v);
        tag.setEditable(creature.selected != null);
        this.addRenderableWidget(Button.builder(Component.literal("..."), b -> this.toggleList(ListType.CREATURE))
                .bounds(this.left + 201, this.top + 20, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("..."), b -> this.toggleList(ListType.SOUND))
                .bounds(this.left + 201, this.top + 42, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Recreate NBT"), b -> this.recreateNbt(creature))
                .bounds(this.left + 78, this.top + 219, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> this.saveTag(creature))
                .bounds(this.left + 151, this.top + 175, 34, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Abort"), b -> {
            creature.select(null, -1);
            this.rebuildWidgets();
        }).bounds(this.left + 187, this.top + 175, 34, 20).build());
    }

    /** GuiTextField without background, white text (setupTextField). */
    private EditBox textBox(int x, int y, int w, int h, int maxLength, String value, @Nullable Consumer<String> set) {
        EditBox box = new EditBox(this.font, this.left + x, this.top + y, w, h, Component.empty());
        box.setBordered(false);
        box.setMaxLength(maxLength);
        box.setTextColor(WHITE);
        box.setTextColorUneditable(WHITE);
        box.setValue(value);
        if (set != null) {
            box.setResponder(set);
        }
        return this.addRenderableWidget(box);
    }

    /** SpawnerFields.correctIfInvalid: digits only, no leading zeros, "0" when empty, at most three digits. */
    private void numberBox(int x, int y, int w, String value, Consumer<String> set) {
        EditBox box = this.textBox(x, y, w, 14, 3, value, null);
        box.setResponder(v -> {
            String digits = v.replaceAll("[^0-9]", "").replaceAll("^0*", "");
            if (digits.isEmpty()) {
                digits = "0";
            }
            if (!digits.equals(v)) {
                box.setValue(digits);
            } else {
                set.accept(v);
            }
        });
    }

    // ---------------------------------------------------------------- actions

    private SpawnerEditorModel.CreaturePage creature() {
        return this.model.creatures.get(this.page - 1);
    }

    private void turn(int step) {
        int next = this.page + step;
        if (next >= 0 && next <= this.model.creatures.size()) {
            this.page = next;
            this.rebuildWidgets();
        }
    }

    private void newEntry() {
        this.model.creatures.add(new SpawnerEditorModel.CreaturePage());
        this.page = this.model.creatures.size();
        this.rebuildWidgets();
    }

    private void deleteEntry() {
        if (this.page != 0) {
            this.model.creatures.remove(this.page - 1);
            this.page--;
            this.rebuildWidgets();
        }
    }

    private void saveAndQuit() {
        this.send(this.model.build());
        this.onClose();
    }

    private void send(CompoundTag data) {
        ClientPacketDistributor.sendToServer(new LimitedMobSpawnerEditPayload(this.pos, data));
    }

    /** resetNBTList: the NBT a fresh mob of the named kind saves. */
    private void recreateNbt(SpawnerEditorModel.CreaturePage creature) {
        EntityType<?> type = LimitedMobSpawnerBlockEntity.entityType(creature.name);
        if (type == null || this.minecraft.level == null) {
            return;
        }
        Entity entity = type.create(this.minecraft.level, EntitySpawnReason.SPAWNER);
        if (entity == null) {
            return;
        }
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, this.minecraft.level.registryAccess());
        entity.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        tag.remove("UUID");
        creature.nbt = new NbtNode("Properties", tag, null);
        creature.select(null, -1);
        creature.scroll = 0;
        this.rebuildWidgets();
    }

    /** Save: the edited value replaces the selected tag, if it parses (else nothing happens). */
    private void saveTag(SpawnerEditorModel.CreaturePage creature) {
        NbtNode selected = creature.selected;
        if (selected == null || creature.nbt == null) {
            return;
        }
        Tag parsed = selected.parse(creature.tagText);
        if (parsed == null) {
            return;
        }
        if (selected == creature.nbt) {
            creature.nbt = new NbtNode("Properties", parsed, null);
        } else {
            selected.replaceWith(parsed);
        }
        creature.select(null, -1);
        this.rebuildWidgets();
    }

    private void toggleList(ListType type) {
        if (this.listType == type) {
            this.listType = ListType.NONE;
        } else {
            this.listType = type;
            this.listNode = type == ListType.CREATURE ? this.creatureRoot() : soundRoot();
            this.listScroll = 0;
        }
        this.rebuildWidgets();
    }

    /** EntityList names of EntityLiving classes then, entity types whose entity is a Mob now. */
    private NameNode creatureRoot() {
        if (creatureRoot == null && this.minecraft.level != null) {
            NameNode root = new NameNode(null, "root");
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                try {
                    if (type.create(this.minecraft.level, EntitySpawnReason.SPAWNER) instanceof Mob) {
                        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                        root.add(id.getNamespace() + "." + id.getPath());
                    }
                } catch (RuntimeException e) {
                    // an entity that cannot be made without more context is no mob for a spawner
                }
            }
            root.sort();
            creatureRoot = root;
        }
        return creatureRoot == null ? new NameNode(null, "root") : creatureRoot;
    }

    /** The sound pool names then, the sound events the client knows now. */
    private NameNode soundRoot() {
        if (soundRoot == null) {
            NameNode root = new NameNode(null, "root");
            for (Identifier id : this.minecraft.getSoundManager().getAvailableSounds()) {
                root.add(id.getNamespace() + "." + id.getPath());
            }
            root.sort();
            soundRoot = root;
        }
        return soundRoot;
    }

    /** A leaf of the selection list: the id goes into the field (setDataFromList), a new mob gets fresh NBT. */
    private void pick(NameNode node) {
        String id = node.fullName().replaceFirst("\\.", ":");
        SpawnerEditorModel.CreaturePage creature = this.creature();
        ListType type = this.listType;
        this.listType = ListType.NONE;
        if (type == ListType.CREATURE) {
            creature.name = id;
            this.recreateNbt(creature);
        } else {
            creature.sound = id;
        }
        this.rebuildWidgets();
    }

    // ---------------------------------------------------------------- lists

    private int nbtX0() {
        return this.left + 6;
    }

    private int nbtY0() {
        return this.top + 86;
    }

    private int nbtY1() {
        return this.top + HEIGHT - 72;
    }

    private int listX0() {
        return this.left + 234;
    }

    private int listY0() {
        return this.top + 25;
    }

    private int listY1() {
        return this.top + HEIGHT - 20;
    }

    private List<NbtNode> nbtRows(SpawnerEditorModel.CreaturePage creature) {
        List<NbtNode> rows = new ArrayList<>();
        if (creature.nbt != null) {
            creature.nbt.flatten(rows);
        }
        return rows;
    }

    private static boolean inside(double x, double y, int x0, int y0, int x1, int y1) {
        return x >= x0 && x < x1 && y >= y0 && y < y1;
    }

    private static int clampScroll(int scroll, int rows, int height) {
        return Math.max(0, Math.min(scroll, rows * ROW - height));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x();
        double y = event.y();
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.clickList(x, y)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** A click into the selection list or the NBT list. */
    private boolean clickList(double x, double y) {
        if (this.listType != ListType.NONE && this.listNode != null && inside(x, y, this.listX0(), this.listY0(), this.listX0() + 85, this.listY1())) {
            int row = ((int) y - this.listY0() + this.listScroll) / ROW;
            if (row < this.listNode.children().size()) {
                NameNode child = this.listNode.children().get(row);
                if (child.isFolder()) {
                    this.listNode = child;
                    this.listScroll = 0;
                } else if (this.page != 0) {
                    this.pick(child);
                }
            }
            return true;
        }
        if (this.page != 0 && inside(x, y, this.nbtX0(), this.nbtY0(), this.nbtX0() + 214, this.nbtY1())) {
            SpawnerEditorModel.CreaturePage creature = this.creature();
            List<NbtNode> rows = this.nbtRows(creature);
            int row = ((int) y - this.nbtY0() + creature.scroll) / ROW;
            if (row < rows.size()) {
                creature.select(rows.get(row), row);
                this.rebuildWidgets();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY) * ROW;
        if (this.listType != ListType.NONE && this.listNode != null && inside(x, y, this.listX0(), this.listY0(), this.listX0() + 85, this.listY1())) {
            this.listScroll = clampScroll(this.listScroll - step, this.listNode.children().size(), this.listY1() - this.listY0());
            return true;
        }
        if (this.page != 0 && inside(x, y, this.nbtX0(), this.nbtY0(), this.nbtX0() + 214, this.nbtY1())) {
            SpawnerEditorModel.CreaturePage creature = this.creature();
            creature.scroll = clampScroll(creature.scroll - step, this.nbtRows(creature).size(), this.nbtY1() - this.nbtY0());
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, this.left, this.top, 0, 0, WIDTH, HEIGHT, 256, 256);
        if (this.page == 0) {
            this.label(g, "Spawn Delay [Min / Max]", 46, 26);
            this.label(g, "Player Activation Range", 46, 43);
            this.label(g, "Maximum To Spawn", 46, 58);
            this.label(g, "Maximum Nearby", 46, 75);
            this.box(g, 175, 21, 154, 0, 22, 14);
            this.box(g, 199, 21, 154, 0, 22, 14);
            this.box(g, 199, 38, 154, 0, 22, 14);
            this.box(g, 199, 55, 154, 0, 22, 14);
            this.box(g, 199, 72, 154, 0, 22, 14);
        } else {
            SpawnerEditorModel.CreaturePage creature = this.creature();
            this.extractNbtList(g, creature);
            this.label(g, "Name", 48, 30);
            this.label(g, "Sound", 48, 52);
            this.label(g, "Weight", 168, 74);
            this.box(g, 80, 20, 136, 66, 120, 20);
            this.box(g, 80, 42, 136, 66, 120, 20);
            this.box(g, 201, 64, 236, 0, 20, 20);
            this.box(g, 6, 175, 136, creature.selected != null ? 66 : 89, 120, 20);
        }
        if (this.listType != ListType.NONE && this.listNode != null) {
            this.extractSelectionList(g);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        String title = "Edit Mob Spawner Settings " + this.page + "/" + this.model.creatures.size();
        g.text(this.font, title, (this.width - this.font.width(title)) / 2, this.top + 8, LABEL, false);
    }

    private void label(GuiGraphicsExtractor g, String text, int x, int y) {
        g.text(this.font, text, this.left + x, this.top + y, LABEL, false);
    }

    private void box(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, LIST, this.left + x, this.top + y, u, v, w, h, 256, 256);
    }

    /** GUINBTList: name indented by depth, the value (first three characters of a longer one) of a tag without children. */
    private void extractNbtList(GuiGraphicsExtractor g, SpawnerEditorModel.CreaturePage creature) {
        int x0 = this.nbtX0();
        int y0 = this.nbtY0();
        int y1 = this.nbtY1();
        g.fill(x0, y0, x0 + 214, y1, 0xC0101010);
        List<NbtNode> rows = this.nbtRows(creature);
        creature.scroll = clampScroll(creature.scroll, rows.size(), y1 - y0);
        g.enableScissor(x0, y0, x0 + 214, y1);
        for (int i = 0; i < rows.size(); i++) {
            int y = y0 + i * ROW - creature.scroll;
            if (y + ROW < y0 || y > y1) {
                continue;
            }
            if (i == creature.selectedRow) {
                g.fill(x0, y, x0 + 214 - 6, y + ROW - 1, 0xFF808080);
                g.fill(x0 + 1, y + 1, x0 + 214 - 7, y + ROW - 2, 0xFF000000);
            }
            NbtNode node = rows.get(i);
            g.text(this.font, "   ".repeat(node.depth()) + node.name(), x0 + 3, y + 4, WHITE, true);
            if (node.children().isEmpty()) {
                String value = node.value();
                g.text(this.font, value.length() > 4 ? value.substring(0, 3) : value, x0 + 140, y + 4, WHITE, true);
            }
        }
        g.disableScissor();
        this.scrollBar(g, x0 + 214 - 6, y0, y1, rows.size(), creature.scroll);
    }

    /** GUISelectionList: "D:" before folders, names cut to 13 characters. */
    private void extractSelectionList(GuiGraphicsExtractor g) {
        g.blit(RenderPipelines.GUI_TEXTURED, LIST, this.left + 230, this.top, 0, 0, 91, 244, 256, 256);
        int x0 = this.listX0();
        int y0 = this.listY0();
        int y1 = this.listY1();
        List<NameNode> children = this.listNode.children();
        this.listScroll = clampScroll(this.listScroll, children.size(), y1 - y0);
        g.enableScissor(x0, y0, x0 + 85, y1);
        for (int i = 0; i < children.size(); i++) {
            int y = y0 + i * ROW - this.listScroll;
            if (y + ROW < y0 || y > y1) {
                continue;
            }
            NameNode child = children.get(i);
            String text = child.isFolder() ? "D:" + child.name() : child.name();
            g.text(this.font, text.length() > 13 ? text.substring(0, 13) : text, x0 + 3, y + 4, WHITE, true);
        }
        g.disableScissor();
        this.scrollBar(g, x0 + 85 - 6, y0, y1, children.size(), this.listScroll);
    }

    private void scrollBar(GuiGraphicsExtractor g, int x, int y0, int y1, int rows, int scroll) {
        int content = rows * ROW;
        int height = y1 - y0;
        if (content <= height) {
            return;
        }
        int bar = Math.max(32, height * height / content);
        int barY = y0 + scroll * (height - bar) / (content - height);
        g.fill(x, y0, x + 6, y1, 0xFF000000);
        g.fill(x, barY, x + 6, barY + bar, 0xFF808080);
        g.fill(x, barY, x + 5, barY + bar - 1, 0xFFC0C0C0);
    }
}
