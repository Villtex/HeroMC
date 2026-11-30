package slimeknights.tconstruct.world;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.skull.PiglinHeadModel;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Items;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.util.Lazy;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.particle.SlimeParticle;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.tools.client.SlimeskullArmorModel;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.world.block.FoliageType;
import slimeknights.tconstruct.world.client.PiglinSkullModel;
import slimeknights.tconstruct.world.client.SkullModelHelper;
import slimeknights.tconstruct.world.client.SlimeColorReloadListener;
import slimeknights.tconstruct.world.client.SlimeColorizer;
import slimeknights.tconstruct.world.client.TerracubeRenderer;
import slimeknights.tconstruct.world.client.TinkerSlimeRenderer;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Client events of the world module.
 * <p>Port (Teil 27j) of the 1.20.1 {@code WorldClientEvents}: listeners are added in {@link #init}. Skull models and
 * textures are registered with {@link EntityRenderersEvent.CreateSkullModels}, block colors are block tint sources,
 * the item colors of slime foliage are constant tints in the item model definitions (written by the asset import,
 * {@code ImportTagAssets.ITEM_TINTS}).
 */
public final class WorldClientEvents {
  private WorldClientEvents() {}

  /** Skull textures of the Tinkers heads */
  private static final Map<TinkerHeadType,Identifier> HEAD_TEXTURES = new EnumMap<>(TinkerHeadType.class);
  static {
    HEAD_TEXTURES.put(TinkerHeadType.BLAZE, Identifier.withDefaultNamespace("textures/entity/blaze/blaze.png"));
    HEAD_TEXTURES.put(TinkerHeadType.ENDERMAN, TConstruct.getResource("textures/entity/skull/enderman.png"));
    HEAD_TEXTURES.put(TinkerHeadType.STRAY, TConstruct.getResource("textures/entity/skull/stray.png"));
    HEAD_TEXTURES.put(TinkerHeadType.HUSK, Identifier.withDefaultNamespace("textures/entity/zombie/husk.png"));
    HEAD_TEXTURES.put(TinkerHeadType.DROWNED, TConstruct.getResource("textures/entity/skull/drowned.png"));
    HEAD_TEXTURES.put(TinkerHeadType.SPIDER, Identifier.withDefaultNamespace("textures/entity/spider/spider.png"));
    HEAD_TEXTURES.put(TinkerHeadType.CAVE_SPIDER, Identifier.withDefaultNamespace("textures/entity/spider/cave_spider.png"));
    HEAD_TEXTURES.put(TinkerHeadType.PIGLIN_BRUTE, Identifier.withDefaultNamespace("textures/entity/piglin/piglin_brute.png"));
    HEAD_TEXTURES.put(TinkerHeadType.ZOMBIFIED_PIGLIN, Identifier.withDefaultNamespace("textures/entity/piglin/zombified_piglin.png"));
  }

  /** Called by the TConstruct constructor on the client */
  public static void init(IEventBus modBus) {
    modBus.addListener(AddClientReloadListenersEvent.class, WorldClientEvents::addResourceListener);
    modBus.addListener(RegisterParticleProvidersEvent.class, WorldClientEvents::registerParticleFactories);
    modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, WorldClientEvents::registerLayers);
    modBus.addListener(EntityRenderersEvent.CreateSkullModels.class, WorldClientEvents::registerSkullModels);
    modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, WorldClientEvents::registerRenderers);
    modBus.addListener(FMLClientSetupEvent.class, WorldClientEvents::clientSetup);
    modBus.addListener(RegisterColorHandlersEvent.BlockTintSources.class, WorldClientEvents::registerBlockColorHandlers);
  }

  private static void addResourceListener(AddClientReloadListenersEvent event) {
    for (FoliageType type : FoliageType.values()) {
      event.addListener(TConstruct.getResource("slime_color/" + type.getSerializedName()), new SlimeColorReloadListener(type));
    }
  }

  private static void registerParticleFactories(RegisterParticleProvidersEvent event) {
    event.registerSpecial(TinkerWorld.skySlimeParticle.get(), new SlimeParticle.Factory(SlimeType.SKY));
    event.registerSpecial(TinkerWorld.enderSlimeParticle.get(), new SlimeParticle.Factory(SlimeType.ENDER));
    event.registerSpecial(TinkerWorld.terracubeParticle.get(), new SlimeParticle.Factory(Items.CLAY_BALL));
  }

  private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
    Supplier<LayerDefinition> normalHead = Lazy.of(SkullModel::createMobHeadLayer);
    Supplier<LayerDefinition> customHead = Lazy.of(() -> SkullModelHelper.createHeadLayer(0, 0, 32, 16));
    Supplier<LayerDefinition> headOverlayCustom = Lazy.of(() -> SkullModelHelper.createHeadHatLayer(0, 16, 32, 32));
    registerLayerDefinition(event, TinkerHeadType.BLAZE, normalHead);
    registerLayerDefinition(event, TinkerHeadType.ENDERMAN, customHead);
    registerLayerDefinition(event, TinkerHeadType.STRAY, headOverlayCustom);
    // zombie
    registerLayerDefinition(event, TinkerHeadType.HUSK, Lazy.of(() -> SkullModelHelper.createHeadLayer(0, 0, 64, 64)));
    registerLayerDefinition(event, TinkerHeadType.DROWNED, headOverlayCustom);
    // spiders
    Supplier<LayerDefinition> spiderHead = Lazy.of(() -> SkullModelHelper.createHeadLayer(32, 4, 64, 32));
    registerLayerDefinition(event, TinkerHeadType.SPIDER, spiderHead);
    registerLayerDefinition(event, TinkerHeadType.CAVE_SPIDER, spiderHead);
    // piglin
    Supplier<LayerDefinition> piglinHead = Lazy.of(() -> LayerDefinition.create(PiglinHeadModel.createHeadModel(), 64, 64));
    registerLayerDefinition(event, TinkerHeadType.PIGLIN_BRUTE, piglinHead);
    registerLayerDefinition(event, TinkerHeadType.ZOMBIFIED_PIGLIN, piglinHead);
    // crafted
    event.registerLayerDefinition(SkullModelHelper.FLUID_CANNON, headOverlayCustom);
  }

  private static void registerSkullModels(EntityRenderersEvent.CreateSkullModels event) {
    SkullModelHelper.HEAD_LAYERS.forEach((type, layer) -> {
      if (type.isPiglin()) {
        event.registerSkullModel(type, layer, PiglinHeadModel::new, HEAD_TEXTURES.get(type));
      } else {
        event.registerSkullModel(type, layer, HEAD_TEXTURES.get(type));
      }
    });
  }

  private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerEntityRenderer(TinkerWorld.skySlimeEntity.get(), TinkerSlimeRenderer.SKY_SLIME_FACTORY);
    event.registerEntityRenderer(TinkerWorld.enderSlimeEntity.get(), TinkerSlimeRenderer.ENDER_SLIME_FACTORY);
    event.registerEntityRenderer(TinkerWorld.terracubeEntity.get(), TerracubeRenderer::new);
  }

  private static void clientSetup(FMLClientSetupEvent event) {
    // slimeskull heads of the Tinkers skulls, the vanilla ones are in SlimeskullArmorModel#registerVanillaHeads
    event.enqueueWork(() -> {
      registerHeadModel(TinkerHeadType.BLAZE, MaterialIds.blaze);
      registerHeadModel(TinkerHeadType.ENDERMAN, MaterialIds.enderPearl);
      registerHeadModel(TinkerHeadType.STRAY, MaterialIds.ice);
      registerHeadModel(TinkerHeadType.HUSK, MaterialIds.iron);
      registerHeadModel(TinkerHeadType.DROWNED, MaterialIds.copper);
      registerHeadModel(TinkerHeadType.SPIDER, MaterialIds.string);
      registerHeadModel(TinkerHeadType.CAVE_SPIDER, MaterialIds.darkthread);
      registerHeadModel(TinkerHeadType.PIGLIN_BRUTE, MaterialIds.roseGold);
      registerHeadModel(TinkerHeadType.ZOMBIFIED_PIGLIN, MaterialIds.pigIron);
      // crafted
      SlimeskullArmorModel.registerHeadModel(MaterialIds.knightmetal, SkullModelHelper.FLUID_CANNON, TConstruct.getResource("textures/entity/skull/fluid_cannon.png"));
    });
  }

  /** Registers the slimeskull head of a Tinkers skull */
  private static void registerHeadModel(TinkerHeadType skull, MaterialId materialId) {
    ModelLayerLocation layer = SkullModelHelper.HEAD_LAYERS.get(skull);
    Identifier texture = HEAD_TEXTURES.get(skull);
    if (skull.isPiglin()) {
      SlimeskullArmorModel.registerHeadModel(materialId, modelSet -> new PiglinSkullModel(modelSet.bakeLayer(layer)), texture);
    } else {
      SlimeskullArmorModel.registerHeadModel(materialId, layer, texture);
    }
  }

  private static void registerBlockColorHandlers(RegisterColorHandlersEvent.BlockTintSources event) {
    for (FoliageType type : FoliageType.values()) {
      // slime grass
      register(event, slimeTint(type, null), TinkerWorld.vanillaSlimeGrass.get(type), TinkerWorld.earthSlimeGrass.get(type), TinkerWorld.skySlimeGrass.get(type),
               TinkerWorld.enderSlimeGrass.get(type), TinkerWorld.ichorSlimeGrass.get(type));
      // leaves are offset so they differ from the grass below
      register(event, slimeTint(type, SlimeColorizer.LOOP_OFFSET), TinkerWorld.slimeLeaves.get(type));
      // plants
      register(event, slimeTint(type, null), TinkerWorld.slimeFern.get(type), TinkerWorld.slimeTallGrass.get(type), TinkerWorld.pottedSlimeFern.get(type));
    }
    // vines
    register(event, slimeTint(FoliageType.SKY, SlimeColorizer.LOOP_OFFSET), TinkerWorld.skySlimeVine.get());
    register(event, slimeTint(FoliageType.ENDER, SlimeColorizer.LOOP_OFFSET), TinkerWorld.enderSlimeVine.get());
  }

  /** Registers a single tint source (tint index 0) for the given blocks */
  private static void register(RegisterColorHandlersEvent.BlockTintSources event, BlockTintSource source, Block... blocks) {
    event.register(List.of(source), blocks);
  }

  /**
   * Block colors for a slime type
   * @param type  Slime foliage color
   * @param add   Offset position
   * @return  Tint source, using the default color of the type without a position
   */
  private static BlockTintSource slimeTint(FoliageType type, @Nullable BlockPos add) {
    int color = ARGB.opaque(type.getColor());
    return new BlockTintSource() {
      @Override
      public int color(BlockState state) {
        return color;
      }

      @Override
      public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return ARGB.opaque(SlimeColorizer.getColorForPos(add != null ? pos.offset(add) : pos, type));
      }
    };
  }

  /** Register a head layer definition */
  private static void registerLayerDefinition(EntityRenderersEvent.RegisterLayerDefinitions event, TinkerHeadType head, Supplier<LayerDefinition> supplier) {
    event.registerLayerDefinition(SkullModelHelper.HEAD_LAYERS.get(head), supplier);
  }
}
