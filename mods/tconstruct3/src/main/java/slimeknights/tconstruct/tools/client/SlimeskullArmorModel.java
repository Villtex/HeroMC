package slimeknights.tconstruct.tools.client;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.skull.SkullModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SkullBlock;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.data.listener.ISafeManagerReloadListener;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager.ArmorModel;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager.ArmorModelDispatcher;
import slimeknights.tconstruct.library.client.armor.ArmorRenderContext;
import slimeknights.tconstruct.library.client.armor.MultilayerArmorModel;
import slimeknights.tconstruct.library.client.armor.MultilayerArmorModel.WingsRenderer;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.TextureType;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.MaterialIdNBT;
import slimeknights.tconstruct.library.utils.SimpleCache;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;

/**
 * Model to render a slimeskull helmet with both the helmet and skull.
 * <p>Port (Teil 27h2): no longer a {@code Model} but the armor model dispatcher of the slimeskull. The skull is
 * submitted at the head of the entity model (like the vanilla {@code CustomHeadLayer}), the helmet layers slightly
 * larger around it. Vanilla heads are registered in {@link #registerVanillaHeads()}, the Tinkers heads (blaze, stray,
 * husk, spiders …) with their skull blocks in {@code WorldClientEvents} (Teil 27j).
 */
public final class SlimeskullArmorModel {
  private SlimeskullArmorModel() {}

  /** Cache of colors for materials */
  static final SimpleCache<MaterialVariantId,Integer> MATERIAL_COLOR_CACHE = new SimpleCache<>(mat ->
    MaterialRenderInfoLoader.INSTANCE.getRenderInfo(mat)
            .map(MaterialRenderInfo::vertexColor)
            .orElse(-1));
  /** Listener to clear caches */
  public static final ISafeManagerReloadListener RELOAD_LISTENER = manager -> {
    HEAD_MODELS = null;
    MATERIAL_COLOR_CACHE.clear();
  };

  /** Dispatcher of the slimeskull item */
  public static class Dispatcher extends ArmorModelDispatcher {
    private final Identifier name;
    private final SkullModelBase.State skullState = new SkullModelBase.State();

    public Dispatcher(Identifier name) {
      this.name = name;
    }

    @Override
    protected Identifier getName() {
      return name;
    }

    @Override
    public void render(ArmorRenderContext context, ItemStack stack, EquipmentSlot slot, @Nullable WingsRenderer wings) {
      PoseStack poseStack = context.poseStack();
      HumanoidModel<?> parent = context.parentModel();
      // skull
      MaterialId materialId = MaterialIdNBT.getMaterial(stack, 0).getId();
      if (parent != null && !materialId.equals(MaterialId.UNKNOWN)) {
        SkullModelBase skull = getHeadModel(materialId);
        Identifier texture = HEAD_TEXTURES.get(materialId);
        if (skull != null && texture != null) {
          int headColor;
          // if dyed, color is the dye
          ModifierId dyed = TinkerModifiers.dyed.getId();
          if (ModifierUtil.getModifierLevel(stack, dyed) > 0) {
            headColor = 0xFF000000 | ModifierUtil.getPersistentInt(stack, dyed.location(), -1);
          } else {
            // if not dyed, color is the material, fallback to no tint if missing
            MaterialVariantId material = MaterialIdNBT.getMaterial(stack, 1);
            headColor = MaterialId.UNKNOWN.equals(material) ? -1 : MATERIAL_COLOR_CACHE.apply(material);
          }
          skullState.animationPos = context.state() instanceof LivingEntityRenderState living ? living.wornHeadAnimationPos : 0;
          skullState.xRot = 0;
          skullState.yRot = 0;
          poseStack.pushPose();
          parent.root().translateAndRotate(poseStack);
          parent.getHead().translateAndRotate(poseStack);
          poseStack.scale(1.115f, 1.115f, 1.115f);
          context.collector().order(context.nextOrder()).submitModel(skull, skullState, poseStack, RenderTypes.entityCutoutZOffset(texture), context.light(), OverlayTexture.NO_OVERLAY, headColor, null, context.outlineColor());
          poseStack.popPose();
        }
      }
      // helmet, offset and resized to be around the head
      ArmorModel model = getModel(stack);
      if (model != ArmorModel.EMPTY) {
        poseStack.pushPose();
        poseStack.translate(0.0D, -0.025D, 0.0D);
        poseStack.scale(1.1f, 1.1f, 1.1f);
        MultilayerArmorModel.render(context, stack, TextureType.ARMOR, model, null);
        poseStack.popPose();
      }
    }
  }


  /* Head models */

  /** Map of all skull factories */
  private static final Map<MaterialId,Function<EntityModelSet,? extends SkullModelBase>> HEAD_MODEL_FACTORIES = new HashMap<>();
  /** Map of texture for the skull textures */
  private static final Map<MaterialId,Identifier> HEAD_TEXTURES = new HashMap<>();

  /** Registers a head model and texture, using the default skull model */
  public static void registerHeadModel(MaterialId materialId, ModelLayerLocation headModel, Identifier texture) {
    registerHeadModel(materialId, modelSet -> new SkullModel(modelSet.bakeLayer(headModel)), texture);
  }

  /** Registers a head model and texture using the vanilla model of a skull type */
  public static void registerHeadModel(MaterialId materialId, SkullBlock.Type type) {
    registerHeadModel(materialId, modelSet -> SkullBlockRenderer.createModel(modelSet, type), SkullBlockRenderer.SKIN_BY_TYPE.get(type));
  }

  /** Registers a head model and texture, using a custom skull model */
  public static void registerHeadModel(MaterialId materialId, Function<EntityModelSet,? extends SkullModelBase> headFunction, Identifier texture) {
    if (HEAD_MODEL_FACTORIES.containsKey(materialId)) {
      throw new IllegalArgumentException("Duplicate head model " + materialId);
    }
    HEAD_MODEL_FACTORIES.put(materialId, headFunction);
    HEAD_TEXTURES.put(materialId, texture);
  }

  /** Registers the heads of the vanilla skulls (1.20.1 {@code WorldClientEvents#clientSetup}) */
  public static void registerVanillaHeads() {
    registerHeadModel(MaterialIds.dragonScale, modelSet -> new slimeknights.tconstruct.world.client.DragonSkullModel(modelSet.bakeLayer(net.minecraft.client.model.geom.ModelLayers.DRAGON_SKULL)), SkullBlockRenderer.SKIN_BY_TYPE.get(SkullBlock.Types.DRAGON));
    registerHeadModel(MaterialIds.gunpowder, SkullBlock.Types.CREEPER);
    registerHeadModel(MaterialIds.bone, SkullBlock.Types.SKELETON);
    registerHeadModel(MaterialIds.necroticBone, SkullBlock.Types.WITHER_SKELETON);
    registerHeadModel(MaterialIds.leather, SkullBlock.Types.ZOMBIE);
    registerHeadModel(MaterialIds.gold, modelSet -> new slimeknights.tconstruct.world.client.PiglinSkullModel(modelSet.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PIGLIN_HEAD)), SkullBlockRenderer.SKIN_BY_TYPE.get(SkullBlock.Types.PIGLIN));
  }

  /** Map of baked head models, if null it is not currently computed */
  @Nullable
  private static Map<MaterialId, SkullModelBase> HEAD_MODELS;

  /** Gets the head model for the given material */
  @Nullable
  private static SkullModelBase getHeadModel(MaterialId materialId) {
    if (HEAD_MODELS == null) {
      // vanilla rebakes these a lot, so figure we should at least do it every resource reload
      EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
      ImmutableMap.Builder<MaterialId,SkullModelBase> models = ImmutableMap.builder();
      for (Entry<MaterialId,Function<EntityModelSet,? extends SkullModelBase>> entry : HEAD_MODEL_FACTORIES.entrySet()) {
        SkullModelBase model = entry.getValue().apply(modelSet);
        if (model != null) {
          models.put(entry.getKey(), model);
        }
      }
      HEAD_MODELS = models.build();
    }
    return HEAD_MODELS.get(materialId);
  }
}
