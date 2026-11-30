package slimeknights.tconstruct.world.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.Slime;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.entity.ArmoredSlimeEntity;

/**
 * Renderer of the sky and ender slime.
 * <p>Port (Teil 27j): 26.3's {@code SlimeOuterLayer} always uses the vanilla slime texture, so this renderer has its
 * own outer layer using the texture of the slime.
 */
public class TinkerSlimeRenderer extends AbstractCubeMobRenderer<Slime, TinkerSlimeRenderState, SlimeModel> {
  public static final Factory SKY_SLIME_FACTORY = new Factory(TConstruct.getResource("textures/entity/sky_slime.png"), TConstruct.getResource("textures/entity/steel_slime.png"));
  public static final Factory ENDER_SLIME_FACTORY = new Factory(TConstruct.getResource("textures/entity/ender_slime.png"), TConstruct.getResource("textures/entity/knightmetal_slime.png"));

  private final Identifier slime, metal;
  public TinkerSlimeRenderer(EntityRendererProvider.Context context, Identifier slime, Identifier metal) {
    super(context, new SlimeModel(context.bakeLayer(ModelLayers.SLIME)));
    this.slime = slime;
    this.metal = metal;
    addLayer(new OuterLayer(this, new SlimeModel(context.bakeLayer(ModelLayers.SLIME_OUTER))));
    addLayer(new SlimeArmorLayer<>(this, context, false));
  }

  @Override
  public TinkerSlimeRenderState createRenderState() {
    return new TinkerSlimeRenderState();
  }

  @Override
  public void extractRenderState(Slime entity, TinkerSlimeRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.metal = entity instanceof ArmoredSlimeEntity armored && armored.isMetal();
    state.headEquipment = entity.getItemBySlot(EquipmentSlot.HEAD).copy();
  }

  @Override
  protected void scale(TinkerSlimeRenderState state, PoseStack poseStack) {
    this.downscaleSlightly(poseStack);
    super.scale(state, poseStack);
  }

  @Override
  public Identifier getTextureLocation(TinkerSlimeRenderState state) {
    if (state.metal) {
      return metal;
    }
    return slime;
  }

  /** Outer layer of the slime, like the vanilla one but with the texture of this renderer */
  private class OuterLayer extends RenderLayer<TinkerSlimeRenderState, SlimeModel> {
    private final SlimeModel model;

    private OuterLayer(RenderLayerParent<TinkerSlimeRenderState, SlimeModel> renderer, SlimeModel model) {
      super(renderer);
      this.model = model;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, TinkerSlimeRenderState state, float yRot, float xRot) {
      boolean glowingInvisible = state.appearsGlowing() && state.isInvisible;
      if (!state.isInvisible || glowingInvisible) {
        Identifier texture = getTextureLocation(state);
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        collector.order(1).submitModel(model, state, poseStack, glowingInvisible ? RenderTypes.outline(texture) : RenderTypes.entityTranslucent(texture), light, overlay, state.outlineColor);
      }
    }
  }

  /** Renderer factory for a slime texture and a metal texture */
  public record Factory(Identifier slime, Identifier metal) implements EntityRendererProvider<Slime> {
    @Override
    public EntityRenderer<Slime, ?> create(Context context) {
      return new TinkerSlimeRenderer(context, slime, metal);
    }
  }
}
