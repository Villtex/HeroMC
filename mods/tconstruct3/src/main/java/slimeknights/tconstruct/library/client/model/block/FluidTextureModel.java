package slimeknights.tconstruct.library.client.model.block;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.model.data.ModelData;
import slimeknights.mantle.client.model.RetexturedModel;
import slimeknights.mantle.client.model.util.QuadRetexture;
import slimeknights.mantle.client.model.util.QuadRetexture.StatedElement;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.model.ModelProperties;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Model that replaces fluid textures with the fluid from the block entity model data, and retextured textures with the
 * texture block ({@code "loader": "tconstruct3:fluid_texture"}, {@code "fluids"} and {@code "retextured"}: texture
 * names). Used by drains, ducts and controllers to show the fluid of the structure.
 * Port (T3): the model file bakes like a normal coloured model with the default textures. In the world, the block state
 * model {@code "type": "tconstruct3:fluid_texture"} (added by the asset import of the build) swaps the sprite of the
 * fluid faces for the still texture of {@link ModelProperties#FLUID_STACK} (tinted, with the light level of the fluid)
 * and the retextured faces like {@link RetexturedModel}. Items use {@code mantle:retextured}, as in 1.20.1 the item
 * only swapped the texture block.
 */
public class FluidTextureModel extends RetexturedModel {
  /** Loader instance */
  public static final UnbakedModelLoader<FluidTextureModel> LOADER = FluidTextureModel::deserialize;
  /** ID of the loader and the block state model */
  public static final Identifier ID = TConstruct.getResource("fluid_texture");

  private final Set<String> fluids;
  private final Set<String> retextured;

  protected FluidTextureModel(CuboidModel delegate, ColoredGeometry geometry, Set<String> fluids, Set<String> retextured) {
    super(delegate, geometry, retextured);
    this.fluids = fluids;
    this.retextured = retextured;
  }

  /** Reads an optional list of texture names */
  private static Set<String> readNames(JsonObject json, String key) {
    if (!json.has(key)) {
      return Set.of();
    }
    JsonElement element = json.get(key);
    if (element.isJsonPrimitive()) {
      return Set.of(element.getAsString());
    }
    List<String> names = new ArrayList<>();
    for (JsonElement name : GsonHelper.getAsJsonArray(json, key)) {
      names.add(GsonHelper.convertToString(name, key));
    }
    return Set.copyOf(names);
  }

  /** Deserializes this model from JSON */
  public static FluidTextureModel deserialize(JsonObject json, JsonDeserializationContext context) {
    CuboidModel model = readVanilla(json, context);
    return new FluidTextureModel(model, readGeometry(model, json), readNames(json, "fluids"), readNames(json, "retextured"));
  }

  /** Finds the fluid texture model in the parent chain of a resolved model */
  @Nullable
  private static FluidTextureModel findModel(@Nullable ResolvedModel model) {
    for (int i = 0; model != null && i < 64; i++, model = model.parent()) {
      if (model.wrapped() instanceof FluidTextureModel fluid) {
        return fluid;
      }
    }
    return null;
  }

  /** Quad with the given sprite, a constant color and light emission, for the fluid faces */
  private static BakedQuad fluidQuad(BakedQuad quad, TextureAtlasSprite sprite, int color, int light) {
    BakedQuad swapped = QuadRetexture.swapSprite(quad, sprite);
    BakedQuad.MaterialInfo info = swapped.materialInfo();
    BakedQuad.MaterialInfo lit = new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(), info.itemGlintRenderType(),
      info.itemGlintSpecialRenderType(), info.tintIndex(), info.shadeDirectionOverride(), Math.max(light, info.lightEmission()), info.ambientOcclusion());
    return new BakedQuad(swapped.position0(), swapped.position1(), swapped.position2(), swapped.position3(),
      swapped.packedUV0(), swapped.packedUV1(), swapped.packedUV2(), swapped.packedUV3(),
      swapped.direction(), lit, swapped.bakedNormals(), color == -1 ? swapped.bakedColors() : BakedColors.of(color, color, color, color));
  }

  /** Adds all quads of the collection to the builder, mapped by the function */
  private static void addMapped(QuadCollection.Builder builder, QuadCollection quads, java.util.function.UnaryOperator<BakedQuad> mapper) {
    for (Direction side : Direction.values()) {
      for (BakedQuad quad : quads.getQuads(side)) {
        builder.addCulledFace(side, mapper.apply(quad));
      }
    }
    for (BakedQuad quad : quads.getQuads(null)) {
      builder.addUnculledFace(mapper.apply(quad));
    }
  }

  /** Cache key, fluid stacks have no equality over the fluid alone */
  private record CacheKey(@Nullable FluidStack fluid, @Nullable Block block) {
    @Override
    public boolean equals(Object other) {
      if (!(other instanceof CacheKey key) || key.block != block) {
        return false;
      }
      if (fluid == null || key.fluid == null) {
        return fluid == key.fluid;
      }
      return FluidStack.isSameFluidSameComponents(fluid, key.fluid);
    }

    @Override
    public int hashCode() {
      return 31 * (fluid == null ? 0 : FluidStack.hashFluidAndComponents(fluid)) + (block == null ? 0 : block.hashCode());
    }
  }

  /** World aware block state model of a fluid texture model */
  public static class BlockModel implements DynamicBlockStateModel {
    private final BlockStateModelPart plain;
    private final QuadCollection staticQuads;
    private final QuadCollection retexturedQuads;
    private final QuadCollection fluidQuads;
    private final Map<CacheKey,BlockStateModelPart> cache = new ConcurrentHashMap<>();

    private BlockModel(BlockStateModelPart plain, QuadCollection staticQuads, QuadCollection retexturedQuads, QuadCollection fluidQuads) {
      this.plain = plain;
      this.staticQuads = staticQuads;
      this.retexturedQuads = retexturedQuads;
      this.fluidQuads = fluidQuads;
    }

    /** Builds the model part for the given key */
    private BlockStateModelPart bake(CacheKey key) {
      TextureAtlasSprite blockSprite = key.block == null ? null : getSprite(key.block);
      QuadCollection.Builder builder = new QuadCollection.Builder().addAll(staticQuads);
      if (blockSprite != null) {
        QuadRetexture.addSwapped(builder, retexturedQuads, old -> blockSprite);
      } else {
        builder.addAll(retexturedQuads);
      }
      FluidStack fluid = key.fluid;
      if (fluid != null) {
        TextureAtlasSprite still = FluidRenderer.getStillSprite(fluid);
        int color = FluidRenderer.getColor(fluid);
        int light = fluid.getFluid().getFluidType().getLightLevel(fluid);
        addMapped(builder, fluidQuads, quad -> fluidQuad(quad, still, color, light));
      } else {
        builder.addAll(fluidQuads);
      }
      return new SimpleModelWrapper(builder.build(), plain.useAmbientOcclusion(), plain.particleMaterial());
    }

    /** Gets the cache key for the block entity at the position, null for the default model */
    @Nullable
    private CacheKey getKey(BlockAndTintGetter level, BlockPos pos) {
      if (level == BlockAndTintGetter.EMPTY) {
        return null;
      }
      ModelData data = level.getModelData(pos);
      FluidStack fluid = fluidQuads.getAll().isEmpty() ? null : data.get(ModelProperties.FLUID_STACK);
      if (fluid != null && fluid.isEmpty()) {
        fluid = null;
      }
      Block block = retexturedQuads.getAll().isEmpty() ? null : data.get(RetexturedHelper.BLOCK_PROPERTY);
      if (fluid == null && block == null) {
        return null;
      }
      return new CacheKey(fluid == null ? null : fluid.copyWithAmount(1), block);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      CacheKey key = getKey(level, pos);
      parts.add(key == null ? plain : cache.computeIfAbsent(key, this::bake));
    }

    @Nullable
    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      CacheKey key = getKey(level, pos);
      return key == null ? this : new GeometryKey(this, key);
    }

    private record GeometryKey(BlockModel model, CacheKey key) {}

    @Override
    public Material.Baked particleMaterial() {
      return plain.particleMaterial();
    }

    @Override
    public int materialFlags() {
      return plain.materialFlags();
    }
  }

  /** Block state model {@code "type": "tconstruct3:fluid_texture"}, same fields as a vanilla variant */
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
      FluidTextureModel model = findModel(resolved);
      ModelState state = variant.modelState().asModelState();
      List<StatedElement> elements = model == null ? null : QuadRetexture.elements(resolved, state);
      if (model == null || elements == null) {
        return new SingleVariant(plain);
      }
      TextureSlots slots = resolved.getTopTextureSlots();
      List<TextureSlots.Data> chain = QuadRetexture.textureChain(resolved);
      QuadCollection.Builder staticQuads = new QuadCollection.Builder();
      QuadCollection.Builder retexturedQuads = new QuadCollection.Builder();
      QuadCollection.Builder fluidQuads = new QuadCollection.Builder();
      for (StatedElement stated : elements) {
        CuboidModelElement element = stated.element();
        Map<Direction,CuboidFace> plainFaces = new EnumMap<>(Direction.class);
        Map<Direction,CuboidFace> retexturedFaces = new EnumMap<>(Direction.class);
        Map<Direction,CuboidFace> fluidFaces = new EnumMap<>(Direction.class);
        for (Map.Entry<Direction,CuboidFace> entry : element.faces().entrySet()) {
          String texture = entry.getValue().texture();
          if (!model.fluids.isEmpty() && !QuadRetexture.findTextureName(texture, chain, model.fluids::contains).isEmpty()) {
            fluidFaces.put(entry.getKey(), entry.getValue());
          } else if (!model.retextured.isEmpty() && !QuadRetexture.findTextureName(texture, chain, model.retextured::contains).isEmpty()) {
            retexturedFaces.put(entry.getKey(), entry.getValue());
          } else {
            plainFaces.put(entry.getKey(), entry.getValue());
          }
        }
        if (!plainFaces.isEmpty()) {
          staticQuads.addAll(QuadRetexture.bake(List.of(QuadRetexture.withFaces(element, plainFaces)), slots, baker, stated.state(), resolved));
        }
        if (!retexturedFaces.isEmpty()) {
          retexturedQuads.addAll(QuadRetexture.bake(List.of(QuadRetexture.withFaces(element, retexturedFaces)), slots, baker, stated.state(), resolved));
        }
        if (!fluidFaces.isEmpty()) {
          fluidQuads.addAll(QuadRetexture.bake(List.of(QuadRetexture.withFaces(element, fluidFaces)), slots, baker, stated.state(), resolved));
        }
      }
      return new BlockModel(plain, staticQuads.build(), retexturedQuads.build(), fluidQuads.build());
    }
  }
}
