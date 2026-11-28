package slimeknights.tconstruct.library.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import slimeknights.mantle.client.model.util.ColoredBlockModel;
import slimeknights.mantle.client.model.util.QuadRetexture;
import slimeknights.tconstruct.TConstruct;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * Model providing a variant for the GUI ({@code "loader": "tconstruct3:gui"}, the GUI elements under {@code "gui"}).
 * Port (Teil 27g2): the model file bakes like a normal block model (world, hands); the item model
 * {@code tconstruct3:gui} draws the elements of {@code "gui"} in GUIs, with the textures of the model.
 */
public class UniqueGuiModel extends ColoredBlockModel {
  /** Shared loader instance */
  public static final UnbakedModelLoader<UniqueGuiModel> LOADER = UniqueGuiModel::deserialize;
  /** ID of the loader and the item model */
  public static final Identifier ID = TConstruct.getResource("gui");

  /** Elements drawn in the GUI */
  private final List<CuboidModelElement> gui;

  protected UniqueGuiModel(CuboidModel delegate, ColoredGeometry geometry, List<CuboidModelElement> gui) {
    super(delegate, geometry);
    this.gui = gui;
  }

  /** Loader for this model */
  public static UniqueGuiModel deserialize(JsonObject json, JsonDeserializationContext context) {
    CuboidModel model = readVanilla(json, context);
    CuboidModel gui = readVanilla(GsonHelper.getAsJsonObject(json, "gui"), context);
    List<CuboidModelElement> guiElements = gui.geometry() instanceof UnbakedCuboidGeometry cuboid ? cuboid.elements() : List.of();
    return new UniqueGuiModel(model, readGeometry(model, json), guiElements);
  }

  /** Item model definition {@code {"type": "tconstruct3:gui", "model": "<1.20.1 model>"}} */
  public record ItemUnbaked(Identifier model) implements ItemModel.Unbaked {
    public static final MapCodec<ItemUnbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("model").forGetter(ItemUnbaked::model)
    ).apply(inst, ItemUnbaked::new));

    @Override
    public MapCodec<ItemUnbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public void resolveDependencies(ResolvableModel.Resolver resolver) {
      resolver.markDependency(model);
    }

    @Override
    public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
      ModelBaker baker = context.blockModelBaker();
      ResolvedModel resolved = baker.getModel(model);
      TextureSlots slots = resolved.getTopTextureSlots();
      ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolved, slots);
      QuadCollection main = resolved.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY);
      UniqueGuiModel config = TinkerItemModel.find(resolved, UniqueGuiModel.class);
      QuadCollection gui = config == null || config.gui.isEmpty() ? main : QuadRetexture.bake(config.gui, slots, baker, BlockModelRotation.IDENTITY, resolved);
      return new Item(Quads.of(main), Quads.of(gui), properties, transformation);
    }
  }

  private record Quads(ItemQuads quads, Supplier<Vector3fc[]> extents, boolean animated) {
    static Quads of(QuadCollection collection) {
      List<BakedQuad> all = collection.getAll();
      return new Quads(ItemQuads.split(all), com.google.common.base.Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(all)), collection.hasMaterialFlag(2));
    }
  }

  /** Item model swapping the quads in GUIs */
  private record Item(Quads main, Quads gui, ModelRenderProperties properties, Matrix4fc transformation) implements ItemModel {
    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
      Quads quads = context == ItemDisplayContext.GUI ? gui : main;
      output.appendModelIdentityElement(quads);
      ItemStackRenderState.LayerRenderState layer = output.newLayer();
      if (stack.hasFoil()) {
        layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
        output.setAnimated();
        output.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
      }
      layer.setExtents(quads.extents());
      layer.setLocalTransform(transformation);
      properties.applyToLayer(layer, context);
      layer.setQuads(quads.quads());
      if (quads.animated()) {
        output.setAnimated();
      }
    }
  }
}
