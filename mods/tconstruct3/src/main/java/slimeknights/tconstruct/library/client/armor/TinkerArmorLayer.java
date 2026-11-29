package slimeknights.tconstruct.library.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager.ArmorModelDispatcher;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.item.armor.ModifiableArmorItem;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Port (Teil 27h2): render layer drawing Tinkers armor. Replaces the 1.20.1 {@code getGenericArmorModel} hook: the
 * armor uses an empty equipment asset ({@link ModifiableArmorItem#EQUIPMENT_ASSET}), so the vanilla armor and wings
 * layers draw nothing and this layer draws the texture layers of the {@link ArmorModelManager} models. It is added to
 * every renderer with a {@link HumanoidArmorLayer} and uses the armor models of that layer.
 */
public class TinkerArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
  private final ArmorModelSet<HumanoidModel<S>> modelSet;
  private final ArmorModelSet<HumanoidModel<S>> babyModelSet;
  private final ElytraModel elytraModel;
  private final ElytraModel elytraBabyModel;

  public TinkerArmorLayer(RenderLayerParent<S, M> renderer, ArmorModelSet<HumanoidModel<S>> modelSet, ArmorModelSet<HumanoidModel<S>> babyModelSet, EntityModelSet models) {
    super(renderer);
    this.modelSet = modelSet;
    this.babyModelSet = babyModelSet;
    this.elytraModel = new ElytraModel(models.bakeLayer(ModelLayers.ELYTRA));
    this.elytraBabyModel = new ElytraModel(models.bakeLayer(ModelLayers.ELYTRA_BABY));
  }

  @Override
  public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
    ClientLevel level = Minecraft.getInstance().level;
    if (level == null) {
      return;
    }
    renderPiece(poseStack, collector, light, state, state.chestEquipment, EquipmentSlot.CHEST, level);
    renderPiece(poseStack, collector, light, state, state.legsEquipment, EquipmentSlot.LEGS, level);
    renderPiece(poseStack, collector, light, state, state.feetEquipment, EquipmentSlot.FEET, level);
    renderPiece(poseStack, collector, light, state, state.headEquipment, EquipmentSlot.HEAD, level);
  }

  /** Renders a single armor piece */
  private void renderPiece(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, ItemStack stack, EquipmentSlot slot, ClientLevel level) {
    ArmorModelDispatcher dispatcher = ArmorModelManager.getDispatcher(stack);
    if (dispatcher == null) {
      return;
    }
    HumanoidModel<S> model = (state.isBaby ? babyModelSet : modelSet).get(slot);
    ArmorRenderContext context = new ArmorRenderContext(model, state, poseStack, collector, light, state.outlineColor, level.registryAccess());
    context.setParentModel(getParentModel());
    MultilayerArmorModel.WingsRenderer wings = null;
    if (slot == EquipmentSlot.CHEST && ModifierUtil.checkVolatileFlag(stack, ModifiableArmorItem.ELYTRA)) {
      ElytraModel elytra = state.isBaby ? elytraBabyModel : elytraModel;
      wings = new MultilayerArmorModel.WingsRenderer() {
        @Override
        public void begin(ArmorRenderContext context) {
          context.poseStack().pushPose();
          context.poseStack().translate(0.0F, 0.0F, 0.125F);
          context.setModel(elytra, state);
        }

        @Override
        public void end(ArmorRenderContext context) {
          context.poseStack().popPose();
          context.setModel(model, state);
        }
      };
    }
    dispatcher.render(context, stack, slot, wings);
  }


  /* Registration */

  @Nullable
  private static Field layersField, modelSetField, babyModelSetField;

  /** Adds the layer to every renderer with a vanilla humanoid armor layer */
  public static void addLayers(EntityRenderersEvent.AddLayers event) {
    try {
      layersField = LivingEntityRenderer.class.getDeclaredField("layers");
      layersField.setAccessible(true);
      modelSetField = HumanoidArmorLayer.class.getDeclaredField("modelSet");
      modelSetField.setAccessible(true);
      babyModelSetField = HumanoidArmorLayer.class.getDeclaredField("babyModelSet");
      babyModelSetField.setAccessible(true);
    } catch (ReflectiveOperationException e) {
      TConstruct.LOG.error("Failed to find armor layer fields, Tinkers armor will not render", e);
      return;
    }
    EntityModelSet models = event.getEntityModels();
    int added = 0;
    List<EntityRenderer<?, ?>> renderers = new ArrayList<>();
    for (var type : event.getEntityTypes()) {
      renderers.add(event.getRenderer(type));
    }
    for (var skin : event.getSkins()) {
      renderers.add(event.getPlayerRenderer(skin));
      renderers.add(event.getMannequinRenderer(skin));
    }
    for (EntityRenderer<?, ?> renderer : renderers) {
      if (renderer instanceof LivingEntityRenderer<?, ?, ?> living && addLayer(living, models)) {
        added++;
      }
    }
    TConstruct.LOG.debug("Added Tinkers armor layer to {} renderers", added);
  }

  /** Adds the layer to the given renderer if it has a humanoid armor layer */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static boolean addLayer(LivingEntityRenderer<?, ?, ?> renderer, EntityModelSet models) {
    try {
      assert layersField != null && modelSetField != null && babyModelSetField != null;
      List<RenderLayer<?, ?>> layers = (List<RenderLayer<?, ?>>) layersField.get(renderer);
      for (RenderLayer<?, ?> layer : List.copyOf(layers)) {
        if (layer instanceof HumanoidArmorLayer<?, ?, ?> armor) {
          ArmorModelSet modelSet = (ArmorModelSet) modelSetField.get(armor);
          ArmorModelSet babyModelSet = (ArmorModelSet) babyModelSetField.get(armor);
          ((LivingEntityRenderer) renderer).addLayer(new TinkerArmorLayer((RenderLayerParent) renderer, modelSet, babyModelSet, models));
          return true;
        }
      }
    } catch (ReflectiveOperationException | ClassCastException e) {
      TConstruct.LOG.error("Failed to add Tinkers armor layer to {}", renderer, e);
    }
    return false;
  }
}
