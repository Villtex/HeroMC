package slimeknights.tconstruct.library.client.model.tools;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.model.data.ModelData;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import slimeknights.mantle.client.model.RetexturedModel;
import slimeknights.mantle.client.model.util.ColoredBlockModel;
import slimeknights.mantle.client.model.util.QuadRetexture;
import slimeknights.mantle.client.model.util.QuadRetexture.StatedElement;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.TinkerSprites;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo.TintedSprite;
import slimeknights.tconstruct.library.client.model.ModelProperties;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Model that handles dynamic materials using the block model elements style ({@code "loader": "tconstruct3:material_block"}).
 * <p>
 * Port (Teil 27g2): in 1.20.1 a baked model that re-baked itself per material (model data in the world, item overrides
 * for stacks). In 26.3 the model file bakes like a normal block model with the default textures; the world uses the
 * block state model {@code "type": "tconstruct3:material_block"} (added by the asset import of the build) and items the
 * item model {@code tconstruct3:material_block}. Both bake the faces using a retextured texture apart once and swap in
 * the sprite of the material (colour and light of its render info) or of the texture block (anvils) when drawn.
 * Of the three 1.20.1 variants, {@code "retextured"} (anvils: texture block or material) and {@code "material"} (fake
 * storage block) exist; the tool variant ({@code "parts"}) is used by no model of Tinkers 3.12.1 and draws untextured.
 */
public class MaterialBlockModel extends ColoredBlockModel {
  /** Shared loader instance */
  public static final UnbakedModelLoader<MaterialBlockModel> LOADER = MaterialBlockModel::deserialize;
  /** ID of the loader, the block state model and the item model */
  public static final Identifier ID = TConstruct.getResource("material_block");

  public enum ModelType { TOOL, PART, ANVIL }

  /** Texture names to retexture */
  private final Set<String> retextured;
  /** Type of model to create. */
  private final ModelType type;

  protected MaterialBlockModel(CuboidModel delegate, ColoredGeometry geometry, Set<String> retextured, ModelType type) {
    super(delegate, geometry);
    this.retextured = retextured;
    this.type = type;
  }

  /** Loads a material block model from JSON */
  public static MaterialBlockModel deserialize(JsonObject json, JsonDeserializationContext context) {
    CuboidModel model = readVanilla(json, context);
    ColoredGeometry geometry = readGeometry(model, json);
    // if retextured is set, using the anvil style model
    if (json.has("retextured")) {
      return new MaterialBlockModel(model, geometry, RetexturedModel.getRetexturedNames(json), ModelType.ANVIL);
    }
    // if material is set, using the parts model
    if (json.has("material")) {
      return new MaterialBlockModel(model, geometry, readNames(json, "material"), ModelType.PART);
    }
    // otherwise, using the tool model
    return new MaterialBlockModel(model, geometry, Set.of(), ModelType.TOOL);
  }

  /** Reads a string or a list of strings */
  private static Set<String> readNames(JsonObject json, String key) {
    var element = json.get(key);
    if (element.isJsonArray()) {
      List<String> names = new ArrayList<>();
      element.getAsJsonArray().forEach(e -> names.add(e.getAsString()));
      return Set.copyOf(names);
    }
    return Set.of(element.getAsString());
  }

  /** Finds the material block model in the parent chain of a resolved model */
  @Nullable
  public static MaterialBlockModel find(@Nullable ResolvedModel model) {
    for (int i = 0; model != null && i < 64; i++, model = model.parent()) {
      if (model.wrapped() instanceof MaterialBlockModel material) {
        return material;
      }
    }
    return null;
  }


  /* Baking and retexturing */

  /**
   * Quads of the model split into the faces that never change and the faces of each retextured texture name
   * @param staticQuads  Faces without a retextured texture
   * @param retextured   Faces per texture name, with the default texture
   * @param defaults     Default texture per name, the base for the material texture
   * @param type         Model type
   * @param particle     Plain particle material
   * @param particleRetextured  If true, the particle follows the material
   */
  private record Split(QuadCollection staticQuads, Map<String,QuadCollection> retextured, Map<String,Material> defaults, ModelType type,
                       Material.Baked particle, boolean particleRetextured) {
    /** Bakes the split quads of the model, null if the model has no cuboid elements */
    @Nullable
    static Split bake(MaterialBlockModel model, ResolvedModel resolved, ModelBaker baker, ModelState state, Material.Baked particle) {
      List<StatedElement> elements = QuadRetexture.elements(resolved, state);
      if (elements == null) {
        return null;
      }
      TextureSlots slots = resolved.getTopTextureSlots();
      List<TextureSlots.Data> chain = QuadRetexture.textureChain(resolved);
      QuadCollection.Builder staticQuads = new QuadCollection.Builder();
      Map<String,QuadCollection.Builder> retextured = new LinkedHashMap<>();
      for (StatedElement stated : elements) {
        CuboidModelElement element = stated.element();
        Map<Direction,CuboidFace> plainFaces = new EnumMap<>(Direction.class);
        Map<String,Map<Direction,CuboidFace>> namedFaces = new HashMap<>();
        for (Map.Entry<Direction,CuboidFace> entry : element.faces().entrySet()) {
          String texture = QuadRetexture.findTextureName(entry.getValue().texture(), chain, model.retextured::contains);
          if (texture.isEmpty()) {
            plainFaces.put(entry.getKey(), entry.getValue());
          } else {
            namedFaces.computeIfAbsent(texture, t -> new EnumMap<>(Direction.class)).put(entry.getKey(), entry.getValue());
          }
        }
        if (!plainFaces.isEmpty()) {
          staticQuads.addAll(QuadRetexture.bake(List.of(QuadRetexture.withFaces(element, plainFaces)), slots, baker, stated.state(), resolved));
        }
        for (Map.Entry<String,Map<Direction,CuboidFace>> entry : namedFaces.entrySet()) {
          retextured.computeIfAbsent(entry.getKey(), k -> new QuadCollection.Builder())
            .addAll(QuadRetexture.bake(List.of(QuadRetexture.withFaces(element, entry.getValue())), slots, baker, stated.state(), resolved));
        }
      }
      Map<String,QuadCollection> built = new LinkedHashMap<>();
      Map<String,Material> defaults = new HashMap<>();
      retextured.forEach((name, builder) -> built.put(name, builder.build()));
      for (String name : model.retextured) {
        Material material = slots.getMaterial(name);
        if (material != null) {
          defaults.put(name, material);
        }
      }
      return new Split(staticQuads.build(), built, defaults, model.type, particle, model.retextured.contains("particle"));
    }

    /** Builds the quads with the sprites of the given material, null if the material has no render info */
    @Nullable
    Retextured withMaterial(MaterialVariantId material) {
      if (MaterialId.UNKNOWN.equals(material)) {
        return null;
      }
      Map<Material,TintedSprite> seen = new HashMap<>();
      Map<String,TintedSprite> sprites = new HashMap<>();
      for (Map.Entry<String,Material> entry : defaults.entrySet()) {
        TintedSprite sprite = seen.computeIfAbsent(entry.getValue(), texture -> MaterialModel.getMaterialSprite(TinkerSprites.GETTER, texture, material));
        sprites.put(entry.getKey(), sprite);
      }
      return build(sprites::get);
    }

    /** Builds the quads with the particle texture of the given block, null if it has none */
    @Nullable
    Retextured withBlock(Block block) {
      TextureAtlasSprite sprite = RetexturedModel.getSprite(block);
      if (sprite == null) {
        return null;
      }
      TintedSprite tinted = new TintedSprite(sprite, -1, 0);
      return build(name -> tinted);
    }

    /** Builds the quads, swapping sprites by name */
    private Retextured build(Function<String,TintedSprite> sprites) {
      QuadCollection.Builder builder = new QuadCollection.Builder().addAll(staticQuads);
      for (Map.Entry<String,QuadCollection> entry : retextured.entrySet()) {
        TintedSprite sprite = sprites.apply(entry.getKey());
        if (sprite == null) {
          builder.addAll(entry.getValue());
        } else {
          for (Direction side : Direction.values()) {
            for (BakedQuad quad : entry.getValue().getQuads(side)) {
              builder.addCulledFace(side, retexture(quad, sprite));
            }
          }
          for (BakedQuad quad : entry.getValue().getQuads(null)) {
            builder.addUnculledFace(retexture(quad, sprite));
          }
        }
      }
      Material.Baked particle = this.particle;
      if (particleRetextured) {
        TintedSprite sprite = sprites.apply("particle");
        if (sprite != null) {
          particle = new Material.Baked(sprite.sprite(), false);
        }
      }
      return new Retextured(builder.build(), particle);
    }
  }

  /** Quads retextured with one material or block */
  private record Retextured(QuadCollection quads, Material.Baked particle) {}

  /** Swaps the sprite of the quad and applies the colour and light of the material */
  private static BakedQuad retexture(BakedQuad quad, TintedSprite sprite) {
    BakedQuad swapped = TinkerSprites.swapSprite(quad, sprite.sprite());
    int color = sprite.color();
    int light = sprite.emissivity();
    if (color == -1 && light <= swapped.materialInfo().lightEmission()) {
      return swapped;
    }
    BakedQuad.MaterialInfo info = swapped.materialInfo();
    if (light > info.lightEmission()) {
      info = new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(), info.itemGlintRenderType(), info.itemGlintSpecialRenderType(),
        info.tintIndex(), info.shadeDirectionOverride(), light, info.ambientOcclusion());
    }
    BakedColors colors = swapped.bakedColors();
    if (color != -1) {
      BakedColors old = colors;
      colors = BakedColors.of(ARGB.multiply(old.color(0), color), ARGB.multiply(old.color(1), color),
                              ARGB.multiply(old.color(2), color), ARGB.multiply(old.color(3), color));
    }
    return new BakedQuad(swapped.position0(), swapped.position1(), swapped.position2(), swapped.position3(),
      swapped.packedUV0(), swapped.packedUV1(), swapped.packedUV2(), swapped.packedUV3(), swapped.direction(), info, swapped.bakedNormals(), colors);
  }

  /** Cache of retextured variants, keyed by material or block */
  private static final class VariantCache {
    private final Split split;
    private final Map<Object,Retextured> cache = new ConcurrentHashMap<>();
    private final Retextured plain;

    VariantCache(Split split) {
      this.split = split;
      this.plain = new Retextured(split.build(name -> null).quads(), split.particle());
    }

    /** Gets the variant for the texture block (anvils) or the material, plain if neither */
    Retextured get(@Nullable Block block, @Nullable MaterialVariantId material) {
      if (split.type() == ModelType.ANVIL && block != null && block != Blocks.AIR) {
        return cache.computeIfAbsent(block, b -> Objects.requireNonNullElse(split.withBlock(block), plain));
      }
      if (split.type() != ModelType.TOOL && material != null && !MaterialId.UNKNOWN.equals(material)) {
        return cache.computeIfAbsent(material, m -> Objects.requireNonNullElse(split.withMaterial(material), plain));
      }
      return plain;
    }
  }


  /* World */

  /** World aware block state model, reads the texture block and material of the block entity */
  public static class BlockModel implements DynamicBlockStateModel {
    private final BlockStateModelPart plain;
    private final VariantCache cache;
    private final Map<Retextured,BlockStateModelPart> parts = new ConcurrentHashMap<>();

    private BlockModel(BlockStateModelPart plain, Split split) {
      this.plain = plain;
      this.cache = new VariantCache(split);
    }

    private BlockStateModelPart getPart(BlockAndTintGetter level, BlockPos pos) {
      if (level == BlockAndTintGetter.EMPTY) {
        return plain;
      }
      ModelData data = level.getModelData(pos);
      Block block = data.get(RetexturedHelper.BLOCK_PROPERTY);
      MaterialVariantId material = data.get(ModelProperties.MATERIAL);
      if (block == null && material == null) {
        return plain;
      }
      Retextured variant = cache.get(block, material);
      if (variant == cache.plain) {
        return plain;
      }
      return parts.computeIfAbsent(variant, v -> new SimpleModelWrapper(v.quads(), plain.useAmbientOcclusion(), v.particle()));
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      parts.add(getPart(level, pos));
    }

    @Nullable
    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      return getPart(level, pos);
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return getPart(level, pos).particleMaterial();
    }

    @Override
    public Material.Baked particleMaterial() {
      return plain.particleMaterial();
    }

    @Override
    public int materialFlags() {
      return plain.materialFlags();
    }
  }

  /** Block state model {@code "type": "tconstruct3:material_block"}, same fields as a vanilla variant */
  public record Unbaked(Variant variant) implements CustomUnbakedBlockStateModel {
    public static final MapCodec<Unbaked> MAP_CODEC = Variant.MAP_CODEC.xmap(Unbaked::new, Unbaked::variant);

    @Override
    public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
      return MAP_CODEC;
    }

    @Override
    public void resolveDependencies(ResolvableModel.Resolver resolver) {
      variant.resolveDependencies(resolver);
    }

    @Override
    public BlockStateModel bake(ModelBaker baker) {
      BlockStateModelPart plain = variant.bake(baker);
      ResolvedModel resolved = baker.getModel(variant.modelLocation());
      MaterialBlockModel model = find(resolved);
      Split split = model == null ? null : Split.bake(model, resolved, baker, variant.modelState().asModelState(), plain.particleMaterial());
      if (split == null) {
        return new SingleVariant(plain);
      }
      return new BlockModel(plain, split);
    }
  }


  /* Items */

  /** Item model definition {@code {"type": "tconstruct3:material_block", "model": "<1.20.1 model>"}} */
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
      MaterialBlockModel config = find(resolved);
      Split split = config == null ? null : Split.bake(config, resolved, baker, BlockModelRotation.IDENTITY, properties.particleMaterial());
      if (split == null) {
        TConstruct.LOG.error("Item model {} needs a model with loader tconstruct3:material_block and elements", model);
        split = new Split(resolved.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY), Map.of(), Map.of(), ModelType.TOOL, properties.particleMaterial(), false);
      }
      return new Item(new VariantCache(split), properties, transformation);
    }
  }

  /** Item model choosing the quads by the texture block or material of the stack */
  public static class Item implements ItemModel {
    private final VariantCache cache;
    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;
    private final Map<Retextured,ItemVariant> variants = new ConcurrentHashMap<>();

    Item(VariantCache cache, ModelRenderProperties properties, Matrix4fc transformation) {
      this.cache = cache;
      this.properties = properties;
      this.transformation = transformation;
    }

    private record ItemVariant(ItemQuads quads, Supplier<Vector3fc[]> extents, boolean animated) {
      static ItemVariant of(QuadCollection quads) {
        List<BakedQuad> all = quads.getAll();
        return new ItemVariant(ItemQuads.split(all), com.google.common.base.Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(all)), quads.hasMaterialFlag(2));
      }
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
      Block block = cache.split.type() == ModelType.ANVIL ? RetexturedHelper.getTexture(stack) : null;
      MaterialVariantId material = IMaterialItem.getMaterialFromStack(stack);
      Retextured retextured = cache.get(block, material);
      ItemVariant variant = variants.computeIfAbsent(retextured, r -> ItemVariant.of(r.quads()));
      output.appendModelIdentityElement(retextured);
      ItemStackRenderState.LayerRenderState layer = output.newLayer();
      if (stack.hasFoil()) {
        layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
        output.setAnimated();
        output.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
      }
      layer.setExtents(variant.extents());
      layer.setLocalTransform(transformation);
      properties.applyToLayer(layer, context);
      layer.setQuads(variant.quads());
      if (variant.animated()) {
        output.setAnimated();
      }
    }
  }
}
