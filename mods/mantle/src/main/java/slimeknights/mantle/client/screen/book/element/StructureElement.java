package slimeknights.mantle.client.screen.book.element;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import slimeknights.mantle.client.book.structure.StructureInfo;
import slimeknights.mantle.client.book.structure.StructureRenderState;
import slimeknights.mantle.client.book.structure.level.TemplateLevel;
import slimeknights.mantle.client.screen.book.BookScreen;

import java.util.Map;

/**
 * Rotatable 3D view of a structure on a book page.
 * Port (T6): the blocks are drawn by {@link slimeknights.mantle.client.book.structure.StructurePictureRenderer} into a
 * picture-in-picture texture; this element only hands over the state. The rotation is a quaternion instead of a
 * {@code Transformation} (same start angles, same drag speeds as the original).
 */
public class StructureElement extends SizedBookElement {

  public boolean canTick = false;

  public float scale;
  public final Quaternionf rotation;
  public final StructureInfo renderInfo;
  public final TemplateLevel structureWorld;
  private final Vector3f size;

  public long lastStep = -1;

  public StructureElement(int x, int y, int width, int height, Vec3i templateSize, Map<BlockPos, BlockState> structure) {
    super(x, y, width, height);

    this.scale = 100f / Math.max(templateSize.getX(), Math.max(templateSize.getY(), templateSize.getZ()));
    float sx = (float) width / (float) BookScreen.PAGE_WIDTH;
    float sy = (float) height / (float) BookScreen.PAGE_HEIGHT;
    this.scale *= Math.min(sx, sy);

    this.renderInfo = new StructureInfo(structure.keySet());
    this.structureWorld = new TemplateLevel(structure, renderInfo.structureHeight, renderInfo);
    this.size = new Vector3f(renderInfo.structureLength, renderInfo.structureHeight, renderInfo.structureWidth);

    // original: Transformation with left rotation 25 degrees around X and right rotation -45 degrees around Y
    this.rotation = new Quaternionf().rotateX((float) Math.toRadians(25)).rotateY((float) Math.toRadians(-45));
  }

  @Override
  public void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks, Font fontRenderer) {
    long currentTime = System.currentTimeMillis();
    if (this.lastStep < 0) {
      this.lastStep = currentTime;
    } else if (this.canTick && currentTime - this.lastStep > 200) {
      this.renderInfo.step();
      this.lastStep = currentTime;
    }
    if (!this.canTick) {
      this.renderInfo.reset();
    }

    // the picture is placed in screen space, so the page pose (translation and scale) is applied here
    Vector2f min = graphics.pose().transformPosition(this.x, this.y, new Vector2f());
    Vector2f max = graphics.pose().transformPosition(this.x + this.width, this.y + this.height, new Vector2f());
    float poseScale = this.width == 0 ? 1 : (max.x - min.x) / this.width;
    graphics.submitPictureInPictureRenderState(new StructureRenderState(
      this.structureWorld, this.renderInfo.data, this.renderInfo.getLimiter(), this.rotation, this.size,
      Math.round(min.x), Math.round(min.y), Math.round(max.x), Math.round(max.y), this.scale * poseScale, graphics.peekScissorStack()));
  }

  @Override
  public void mouseDragged(double clickX, double clickY, double mouseX, double mouseY, double lastX, double lastY, int button) {
    double dx = mouseX - lastX;
    double dy = mouseY - lastY;
    // original: forRotation(dx * 80 / 104, dy * 0.8).compose(additionalTransform), so the new rotation applies last
    Vector3f axis = new Vector3f((float) (dy * 0.8), (float) (dx * 80D / 104), 0);
    float length = axis.length();
    if (length < 1e-6f) {
      return;
    }
    float angle = (float) Math.toRadians(length);
    axis.div(length);
    new Quaternionf(new AxisAngle4f(angle, axis)).mul(this.rotation, this.rotation);
  }
}
