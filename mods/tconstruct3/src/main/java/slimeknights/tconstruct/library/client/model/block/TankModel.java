package slimeknights.tconstruct.library.client.model.block;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import slimeknights.tconstruct.library.client.model.ModelProperties;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import slimeknights.mantle.fluid.compat.FluidTank;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import slimeknights.mantle.client.model.util.ColoredBlockModel;
import slimeknights.mantle.client.model.util.QuadRetexture;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidCuboid.FluidFace;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.model.TinkerItemModel;
import slimeknights.tconstruct.smeltery.item.TankItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

/**
 * Model of a tank with a single scalable fluid ({@code "loader": "tconstruct3:tank"}, {@code "fluid"} with
 * {@code "increments"}, optional {@code "gui"} elements).
 * Port (T3): the model file bakes like a normal (coloured) block model; in the world the fluid is drawn by the block
 * entity renderers (the client config {@code tankFluidModel} has no effect). Only models with
 * {@code render_fluid_in_model} (lanterns, no block entity fluid cuboids) add the fluid of the block entity model data
 * through the block state model {@code "type": "tconstruct3:tank"} (set by the asset import). The item model {@code tconstruct3:tank} draws the GUI elements in GUIs like
 * {@code tconstruct3:gui} and adds the fluid of the stack ({@link TankItem#getTank(ItemStack, int)}) scaled to its
 * amount, like the 1.20.1 item overrides of the baked model.
 */
public class TankModel extends ColoredBlockModel {
  /** Shared loader instance */
  public static final UnbakedModelLoader<TankModel> LOADER = TankModel::deserialize;
  /** ID of the loader and the item model */
  public static final Identifier ID = TConstruct.getResource("tank");

  /** Elements drawn in the GUI, empty to use the main elements */
  private final List<CuboidModelElement> gui;
  /** Fluid cuboid scaled by the amount */
  private final FluidCuboid fluid;
  /** Number of steps the fluid height is rounded to */
  private final int increments;
  /** If true, the fluid is part of the block model in the world (lanterns), otherwise the block entity renderer draws it */
  private final boolean forceModelFluid;

  protected TankModel(CuboidModel delegate, ColoredGeometry geometry, List<CuboidModelElement> gui, FluidCuboid fluid, int increments, boolean forceModelFluid) {
    super(delegate, geometry);
    this.gui = gui;
    this.fluid = fluid;
    this.increments = increments;
    this.forceModelFluid = forceModelFluid;
  }

  /** Loader for this model */
  public static TankModel deserialize(JsonObject json, JsonDeserializationContext context) {
    CuboidModel model = readVanilla(json, context);
    List<CuboidModelElement> guiElements = List.of();
    if (json.has("gui")) {
      CuboidModel gui = readVanilla(GsonHelper.getAsJsonObject(json, "gui"), context);
      guiElements = gui.geometry() instanceof UnbakedCuboidGeometry cuboid ? cuboid.elements() : List.of();
    }
    JsonObject fluidJson = GsonHelper.getAsJsonObject(json, "fluid");
    FluidCuboid fluid = FluidCuboid.LOADABLE.deserialize(fluidJson);
    int increments = Math.max(1, GsonHelper.getAsInt(fluidJson, "increments"));
    boolean forceModelFluid = GsonHelper.getAsBoolean(json, "render_fluid_in_model", false);
    return new TankModel(model, readGeometry(model, json), guiElements, fluid, increments, forceModelFluid);
  }

  /* Fluid quads */

  /** Vertex consumer baking every four vertices into a quad */
  private static class FluidQuadSink extends QuadBakingVertexConsumer {
    private final List<BakedQuad> output;
    private final Material.Baked material;
    private final int emissivity;
    private final Direction direction;
    private int vertices = 0;

    FluidQuadSink(List<BakedQuad> output, TextureAtlasSprite sprite, Direction direction, int emissivity) {
      super();
      this.output = output;
      this.material = new Material.Baked(sprite, true);
      this.direction = direction;
      this.emissivity = emissivity;
      setup();
    }

    /** NeoForge 26.3 clears sprite, direction and light after every quad, so set them again */
    private void setup() {
      setSprite(material);
      setDirection(direction);
      setLightEmission(emissivity);
      setAmbientOcclusion(false);
    }

    @Override
    public QuadBakingVertexConsumer setNormal(float x, float y, float z) {
      super.setNormal(x, y, z);
      // normal is the last element FluidRenderer sets on a vertex
      vertices++;
      if (vertices == 4) {
        vertices = 0;
        output.add(bakeQuad());
        setup();
      }
      return this;
    }
  }

  /**
   * Builds the quads of a fluid cuboid, the 1.20.1 {@code IncrementalFluidCuboid} part baked with the fluid textures
   * @param cube        Fluid cuboid, coordinates in pixels
   * @param fluid       Fluid to draw
   * @param amount      Number of filled increments
   * @param increments  Total increments
   * @return  Quads in block coordinates (0 to 1)
   */
  public static List<BakedQuad> fluidQuads(FluidCuboid cube, FluidStack fluid, int amount, int increments) {
    return fluidQuads(cube, fluid, amount, increments, new Matrix4f());
  }

  /**
   * Builds the quads of a fluid cuboid with a transformation
   * @param matrix  Transformation of the block coordinates, for rotated block state variants
   */
  public static List<BakedQuad> fluidQuads(FluidCuboid cube, FluidStack fluid, int amount, int increments, Matrix4f matrix) {
    FluidType type = fluid.getFluid().getFluidType();
    boolean gas = type.isLighterThanAir();
    Vector3f from = new Vector3f(cube.getFrom()).mul(1 / 16f);
    Vector3f to = new Vector3f(cube.getTo()).mul(1 / 16f);
    float minY = from.y(), maxY = to.y();
    if (gas) {
      from.y = maxY + (amount * (minY - maxY) / increments);
    } else {
      to.y = minY + (amount * (maxY - minY) / increments);
    }
    TextureAtlasSprite still = FluidRenderer.getStillSprite(fluid);
    TextureAtlasSprite flowing = FluidRenderer.getFlowingSprite(fluid);
    int color = FluidRenderer.getColor(fluid);
    int light = type.getLightLevel(fluid);
    int rotation = gas ? 180 : 0;
    boolean identity = (matrix.properties() & Matrix4f.PROPERTY_IDENTITY) != 0;
    List<BakedQuad> quads = new ArrayList<>();
    for (Direction dir : Direction.values()) {
      FluidFace face = cube.getFace(dir);
      if (face != null) {
        boolean isFlowing = face.isFlowing();
        TextureAtlasSprite sprite = isFlowing ? flowing : still;
        Direction quadDir = identity ? dir : Direction.rotate(matrix, dir);
        FluidRenderer.putTexturedQuad(new FluidQuadSink(quads, sprite, quadDir, light), matrix, sprite, from, to, dir, color, 0, (rotation + face.rotation()) % 360, isFlowing);
      }
    }
    return quads;
  }

  /* Block state model (lanterns) */

  /** Block state model {@code "type": "tconstruct3:tank"}, same fields as a vanilla variant */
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
      TankModel config = TinkerItemModel.find(baker.getModel(variant.modelLocation()), TankModel.class);
      if (config == null || !config.forceModelFluid) {
        return new SingleVariant(plain);
      }
      // rotations of the variant turn around the block center
      Matrix4f matrix = new Matrix4f().translate(0.5f, 0.5f, 0.5f)
        .mul(variant.modelState().asModelState().transformation().getMatrix())
        .translate(-0.5f, -0.5f, -0.5f);
      if (variant.modelState().asModelState().transformation().isIdentity()) {
        matrix.identity();
      }
      return new BlockModel(plain, config, matrix);
    }
  }

  /** World aware block state model adding the fluid of the block entity */
  public static class BlockModel implements DynamicBlockStateModel {
    private final BlockStateModelPart plain;
    private final TankModel config;
    private final Matrix4f matrix;
    private final Cache<CacheKey,BlockStateModelPart> cache = CacheBuilder.newBuilder().maximumSize(64).build();

    private BlockModel(BlockStateModelPart plain, TankModel config, Matrix4f matrix) {
      this.plain = plain;
      this.config = config;
      this.matrix = matrix;
    }

    /** Gets the cache key for the block entity at the position, null for the empty model */
    @Nullable
    private CacheKey getKey(BlockAndTintGetter level, BlockPos pos) {
      if (level == BlockAndTintGetter.EMPTY) {
        return null;
      }
      ModelData data = level.getModelData(pos);
      FluidStack fluid = data.get(ModelProperties.FLUID_STACK);
      if (fluid == null || fluid.isEmpty()) {
        return null;
      }
      Integer capacity = data.get(ModelProperties.TANK_CAPACITY);
      int max = capacity == null || capacity <= 0 ? fluid.getAmount() : capacity;
      return new CacheKey(fluid.copyWithAmount(1), Mth.clamp(fluid.getAmount() * config.increments / max, 1, config.increments));
    }

    private BlockStateModelPart bake(CacheKey key) {
      QuadCollection.Builder builder = new QuadCollection.Builder();
      for (Direction side : Direction.values()) {
        for (BakedQuad quad : plain.getQuads(side)) {
          builder.addCulledFace(side, quad);
        }
      }
      for (BakedQuad quad : plain.getQuads(null)) {
        builder.addUnculledFace(quad);
      }
      for (BakedQuad quad : fluidQuads(config.fluid, key.fluid, key.increments, config.increments, new Matrix4f(matrix))) {
        builder.addUnculledFace(quad);
      }
      return new SimpleModelWrapper(builder.build(), plain.useAmbientOcclusion(), plain.particleMaterial());
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      CacheKey key = getKey(level, pos);
      if (key == null) {
        parts.add(plain);
        return;
      }
      try {
        parts.add(cache.get(key, () -> bake(key)));
      } catch (ExecutionException e) {
        TConstruct.LOG.error("Failed to build tank block model", e);
        parts.add(plain);
      }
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

  /* Item model */

  /** Item model definition {@code {"type": "tconstruct3:tank", "model": "<1.20.1 model>"}} */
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
      TankModel config = TinkerItemModel.find(resolved, TankModel.class);
      QuadCollection gui = config == null || config.gui.isEmpty() ? main : QuadRetexture.bake(config.gui, slots, baker, BlockModelRotation.IDENTITY, resolved);
      return new Item(config, main.getAll(), gui.getAll(), properties, transformation);
    }
  }

  /** Quads of one item variant */
  private record Quads(ItemQuads quads, Supplier<Vector3fc[]> extents, boolean animated) {
    static Quads of(List<BakedQuad> all) {
      return new Quads(ItemQuads.split(all), com.google.common.base.Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(all)), TinkerItemModel.animated(all));
    }
  }

  /** Cache key since fluid stacks do not compare amounts by equality */
  private record CacheKey(FluidStack fluid, int increments) {
    @Override
    public boolean equals(Object other) {
      return other instanceof CacheKey key && key.increments == increments && FluidStack.isSameFluidSameComponents(key.fluid, fluid);
    }

    @Override
    public int hashCode() {
      return 31 * FluidStack.hashFluidAndComponents(fluid) + increments;
    }
  }

  /** Main and GUI quads with the fluid part */
  private record Filled(Quads main, Quads gui) {}

  /** Item model swapping the quads in GUIs and adding the fluid */
  private static class Item implements ItemModel {
    @Nullable
    private final TankModel config;
    private final List<BakedQuad> mainQuads, guiQuads;
    private final Filled empty;
    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;
    private final Cache<CacheKey,Filled> cache = CacheBuilder.newBuilder().maximumSize(64).build();

    Item(@Nullable TankModel config, List<BakedQuad> main, List<BakedQuad> gui, ModelRenderProperties properties, Matrix4fc transformation) {
      this.config = config;
      this.mainQuads = main;
      this.guiQuads = gui;
      this.empty = new Filled(Quads.of(main), Quads.of(gui));
      this.properties = properties;
      this.transformation = transformation;
    }

    /** Builds the quads with the fluid part */
    private Filled bake(CacheKey key) {
      assert config != null;
      List<BakedQuad> fluid = fluidQuads(config.fluid, key.fluid, key.increments, config.increments);
      List<BakedQuad> main = new ArrayList<>(mainQuads);
      main.addAll(fluid);
      List<BakedQuad> gui = new ArrayList<>(guiQuads);
      gui.addAll(fluid);
      return new Filled(Quads.of(main), Quads.of(gui));
    }

    /** Gets the quads for the fluid of the stack */
    private Filled get(ItemStack stack) {
      if (config == null || !TankItem.mayHaveFluid(stack)) {
        return empty;
      }
      FluidTank tank = TankItem.getTank(stack, 1);
      FluidStack fluid = tank.getFluid();
      if (fluid.isEmpty() || tank.getCapacity() <= 0) {
        return empty;
      }
      int increments = config.increments;
      CacheKey key = new CacheKey(fluid.copyWithAmount(1), Mth.clamp(fluid.getAmount() * increments / tank.getCapacity(), 1, increments));
      try {
        return cache.get(key, () -> bake(key));
      } catch (ExecutionException e) {
        TConstruct.LOG.error("Failed to build tank item model", e);
        return empty;
      }
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
      Filled filled = get(stack);
      Quads quads = context == ItemDisplayContext.GUI ? filled.gui : filled.main;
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
