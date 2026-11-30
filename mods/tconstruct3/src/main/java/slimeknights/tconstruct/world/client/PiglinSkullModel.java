package slimeknights.tconstruct.world.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.skull.PiglinHeadModel;

/**
 * Extension of {@link PiglinHeadModel} to adjust scale for slimeskulls.
 * <p>Port (Teil 27j): the scale is set on the root part in {@link #setupAnim}.
 */
public class PiglinSkullModel extends PiglinHeadModel {
  public PiglinSkullModel(ModelPart root) {
    super(root);
  }

  @Override
  public void setupAnim(State state) {
    super.setupAnim(state);
    ModelPart root = root();
    root.xScale = 0.97f;
    root.yScale = 0.97f;
    root.zScale = 0.97f;
  }
}
