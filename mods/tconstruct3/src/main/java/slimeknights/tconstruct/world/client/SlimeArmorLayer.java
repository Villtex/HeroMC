package slimeknights.tconstruct.world.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.SkullBlock;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager.ArmorModelDispatcher;
import slimeknights.tconstruct.library.client.armor.ArmorRenderContext;

import java.util.function.Function;

/**
 * Renders the helmet of a slime. Generics do not match to use the vanilla armor layer, so this reimplements parts of
 * {@link HumanoidArmorLayer} and {@link CustomHeadLayer}.
 * <p>Port (Teil 27j): the helmet is drawn with the head model of the player armor set: Tinkers armor through its
 * {@link ArmorModelManager} dispatcher, other armor through the {@link EquipmentLayerRenderer} (dye, trims and foil are
 * handled there), skulls with the skull model of their type and other items as head items.
 */
public class SlimeArmorLayer<S extends TinkerSlimeRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
  private final HumanoidModel<HumanoidRenderState> armorModel;
  private final EquipmentLayerRenderer equipmentRenderer;
  private final Function<SkullBlock.Type, SkullModelBase> skullModels;
  /** Humanoid state for the armor model, never changed so it can be shared by all slimes */
  private final HumanoidRenderState humanoidState = new HumanoidRenderState();
  private final boolean lavaSlime;

  public SlimeArmorLayer(RenderLayerParent<S, M> renderer, EntityRendererProvider.Context context, boolean lavaSlime) {
    super(renderer);
    EntityModelSet modelSet = context.getModelSet();
    this.armorModel = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, modelSet, HumanoidModel<HumanoidRenderState>::new).head();
    this.equipmentRenderer = context.getEquipmentRenderer();
    this.skullModels = Util.memoize(type -> SkullBlockRenderer.createModel(modelSet, type));
    this.lavaSlime = lavaSlime;
  }

  @Override
  public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
    ItemStack helmet = state.headEquipment;
    if (helmet.isEmpty()) {
      return;
    }
    poseStack.pushPose();
    if (lavaSlime) {
      poseStack.translate(0, 1.5 - 0.425 * Math.max(state.squish, 0), 0);
    } else {
      poseStack.translate(0, 1.5, 0);
    }
    poseStack.scale(0.9f, 0.9f, 0.9f);
    ArmorModelDispatcher dispatcher = ArmorModelManager.getDispatcher(helmet);
    Equippable equippable = helmet.get(DataComponents.EQUIPPABLE);
    if (dispatcher != null) {
      // Tinkers armor
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
        ArmorRenderContext context = new ArmorRenderContext(armorModel, humanoidState, poseStack, collector, light, state.outlineColor, level.registryAccess());
        context.setParentModel(armorModel);
        dispatcher.render(context, helmet, EquipmentSlot.HEAD, null);
      }
    } else if (equippable != null && equippable.slot() == EquipmentSlot.HEAD && equippable.assetId().isPresent()) {
      // vanilla style armor
      equipmentRenderer.renderLayers(EquipmentClientInfo.LayerType.HUMANOID, equippable.assetId().get(), armorModel, humanoidState, helmet, poseStack, collector, light, state.outlineColor);
    } else if (state.wornHeadType != null) {
      // skull blocks, 1.20.1 flipped twice and rotated by 180 degrees which ends up as a plain scale
      SkullModelBase skull = skullModels.apply(state.wornHeadType);
      if (skull != null) {
        poseStack.scale(CustomHeadLayer.SKULL_SCALE, CustomHeadLayer.SKULL_SCALE, CustomHeadLayer.SKULL_SCALE);
        SkullBlockRenderer.submitSkull(state.wornHeadAnimationPos, poseStack, collector, light, skull, SkullBlockRenderer.getSkullRenderType(state.wornHeadType, null), state.outlineColor, null);
      }
    } else if (!state.headItem.isEmpty()) {
      // other items, such as pumpkins
      CustomHeadLayer.translateToHead(poseStack, CustomHeadLayer.Transforms.DEFAULT);
      state.headItem.submit(poseStack, collector, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
    poseStack.popPose();
  }
}
