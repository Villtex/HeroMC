package slimeknights.tconstruct.world.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.skull.DragonHeadModel;

/**
 * Recreation of {@link DragonHeadModel} but adjusted for slimeskulls.
 * <p>Port (Teil 27j): 26.3 models are submitted with their state, so the 1.20.1 translate and scale in
 * {@code renderToBuffer} is set on the root part in {@link #setupAnim}.
 */
public class DragonSkullModel extends DragonHeadModel {
  public DragonSkullModel(ModelPart root) {
    super(root);
  }

  @Override
  public void setupAnim(State state) {
    super.setupAnim(state);
    // 1.20.1: poseStack.translate(0, -0.25f, 0.075f); poseStack.scale(0.5f, 0.5f, 0.49f);
    ModelPart root = root();
    root.y += -0.25f * 16;
    root.z += 0.075f * 16;
    root.xScale = 0.5f;
    root.yScale = 0.5f;
    root.zScale = 0.49f;
  }
}
