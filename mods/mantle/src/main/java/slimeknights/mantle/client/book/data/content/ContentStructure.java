package slimeknights.mantle.client.book.data.content;

import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.element.TextData;
import slimeknights.mantle.client.book.repository.BookRepository;
import slimeknights.mantle.client.screen.book.ArrowButton;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.client.screen.book.element.AnimationToggleElement;
import slimeknights.mantle.client.screen.book.element.BookElement;
import slimeknights.mantle.client.screen.book.element.StructureElement;
import slimeknights.mantle.client.screen.book.element.TextElement;
import slimeknights.mantle.util.html.HtmlElement;
import slimeknights.mantle.util.html.HtmlGroup;
import slimeknights.mantle.util.html.HtmlSerializable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Book page showing a rotatable structure ({@code "type": "mantle:structure"}, {@code data} is a structure NBT file).
 * Port (T6): the structure file is read directly instead of through {@code StructureTemplate} (its palettes are
 * private in 26.3): data fixed to the current version like vanilla structures, then the first palette is resolved.
 * Block IDs of another mod are first looked up in the namespace of the structure file, so files of a mod whose ID was
 * renamed on import still work (Tinkers 3: {@code tconstruct} to {@code tconstruct3}; {@code tconstruct} is the 1.4.3
 * port, which has blocks of the same name, e.g. {@code seared_bricks}).
 */
public class ContentStructure extends PageContent {

  public static final transient Identifier ID = Mantle.getResource("structure");

  @Getter
  public String title;
  public String data;

  public TextData[] description;

  public transient Vec3i size = Vec3i.ZERO;
  public transient Map<BlockPos, BlockState> templateBlocks = new HashMap<>();

  @Override
  public void load() {
    BookRepository repo = this.parent.source;

    if (this.data == null || this.data.isEmpty()) {
      return;
    }

    Identifier location = repo.getResourceLocation(this.data);
    Resource resource = repo.getResource(location);

    if (resource == null) {
      return;
    }

    CompoundTag tag;
    try (InputStream stream = resource.open()) {
      tag = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
    } catch (IOException e) {
      Mantle.logger.error("Failed to read book structure {}", location, e);
      return;
    }
    tag = DataFixTypes.STRUCTURE.updateToCurrentVersion(Minecraft.getInstance().getFixerUpper(), tag, NbtUtils.getDataVersion(tag, 500));

    ListTag sizeTag = tag.getListOrEmpty("size");
    this.size = new Vec3i(sizeTag.getIntOr(0, 0), sizeTag.getIntOr(1, 0), sizeTag.getIntOr(2, 0));

    // palette: either "palette" or the first of "palettes"
    ListTag paletteTag = tag.getListOrEmpty("palette");
    if (paletteTag.isEmpty()) {
      paletteTag = tag.getListOrEmpty("palettes").getListOrEmpty(0);
    }
    BlockState[] palette = new BlockState[paletteTag.size()];
    for (int i = 0; i < palette.length; i++) {
      CompoundTag stateTag = paletteTag.getCompoundOrEmpty(i).copy();
      // the data fixer writes the 26.3 keys (id, properties), older files use Name and Properties
      String nameKey = stateTag.contains("id") ? "id" : "Name";
      Identifier name = Identifier.tryParse(stateTag.getStringOr(nameKey, "minecraft:air"));
      if (name != null && !name.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && !name.getNamespace().equals(location.getNamespace())) {
        Identifier renamed = Identifier.fromNamespaceAndPath(location.getNamespace(), name.getPath());
        if (BuiltInRegistries.BLOCK.containsKey(renamed)) {
          stateTag.putString(nameKey, renamed.toString());
        }
      }
      palette[i] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, stateTag);
    }

    this.templateBlocks = new HashMap<>();
    ListTag blocks = tag.getListOrEmpty("blocks");
    for (int i = 0; i < blocks.size(); i++) {
      CompoundTag blockTag = blocks.getCompoundOrEmpty(i);
      int index = blockTag.getIntOr("state", -1);
      if (index < 0 || index >= palette.length) {
        continue;
      }
      BlockState state = palette[index];
      if (state.isAir()) {
        continue;
      }
      ListTag posTag = blockTag.getListOrEmpty("pos");
      this.templateBlocks.put(new BlockPos(posTag.getIntOr(0, 0), posTag.getIntOr(1, 0), posTag.getIntOr(2, 0)), state);
    }
    // blocks that do not exist are read as air, name them once
    for (int i = 0; i < palette.length; i++) {
      CompoundTag stateTag = paletteTag.getCompoundOrEmpty(i);
      String name = stateTag.getStringOr("id", stateTag.getStringOr("Name", ""));
      if (palette[i].isAir() && !name.endsWith("air")) {
        Mantle.logger.error("Unknown block {} in book structure {}", name, location);
      }
    }
  }

  @Override
  public void build(BookData book, ArrayList<BookElement> list, boolean rightSide) {
    int y = getTitleHeight();

    if (this.title == null || this.title.isEmpty()) {
      y = 0;
    } else {
      this.addTitle(list, this.title);
    }

    int offset = 0;
    int structureSizeX = BookScreen.PAGE_WIDTH;
    int structureSizeY = BookScreen.PAGE_HEIGHT - y - 10;

    if (this.description != null && this.description.length > 0) {
      offset = 15;
      structureSizeX -= 2 * offset;
      structureSizeY -= 2 * offset;
      list.add(new TextElement(0, BookScreen.PAGE_HEIGHT - 10 - 2 * offset, BookScreen.PAGE_WIDTH, 2 * offset, this.description));
    }

    if (!this.templateBlocks.isEmpty() && !Vec3i.ZERO.equals(this.size)) {
      boolean showButtons = this.size.getY() > 1;

      StructureElement structureElement = new StructureElement(offset, y, structureSizeX, structureSizeY, this.size, this.templateBlocks);
      list.add(structureElement);

      if (showButtons) {
        int col = book.appearance.structureButtonColor;
        int colHover = book.appearance.structureButtonColorHovered;
        int colToggled = book.appearance.structureButtonColorToggled;

        list.add(new AnimationToggleElement(BookScreen.PAGE_WIDTH - ArrowButton.ArrowType.REFRESH.w, 0, ArrowButton.ArrowType.REFRESH, col, colHover, colToggled, structureElement));
      }
    }
  }

  @Override
  public HtmlSerializable toHTML(BookData book) {
    return HtmlGroup.indent().add(
      makeTitleHTML(),
      HtmlElement.div().style("padding-top", 240).add(TextData.toHtml(description, book))
    );
  }
}
