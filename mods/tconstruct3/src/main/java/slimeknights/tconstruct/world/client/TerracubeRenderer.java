package slimeknights.tconstruct.world.client;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.MagmaCubeModel;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.Slime;
import slimeknights.tconstruct.TConstruct;

/** Renderer of the terracube, a slime on the magma cube model. Port (Teil 27j) on the 26.3 cube mob renderer. */
public class TerracubeRenderer extends AbstractCubeMobRenderer<Slime, TinkerSlimeRenderState, MagmaCubeModel> {
  private static final Identifier TEXTURE = TConstruct.getResource("textures/entity/terracube.png");

  public TerracubeRenderer(EntityRendererProvider.Context context) {
    super(context, new MagmaCubeModel(context.bakeLayer(ModelLayers.MAGMA_CUBE)));
    addLayer(new SlimeArmorLayer<>(this, context, true));
  }

  @Override
  public TinkerSlimeRenderState createRenderState() {
    return new TinkerSlimeRenderState();
  }

  @Override
  public void extractRenderState(Slime entity, TinkerSlimeRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.headEquipment = entity.getItemBySlot(EquipmentSlot.HEAD).copy();
  }

  @Override
  public Identifier getTextureLocation(TinkerSlimeRenderState state) {
    return TEXTURE;
  }
}
