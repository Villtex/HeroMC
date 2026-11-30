package slimeknights.tconstruct.library.client;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import slimeknights.mantle.client.render.MantleRenderTypes;

/**
 * Render types of Tinkers. Port 26.3: render types come from render pipelines, the 1.20.1 custom states are replaced by
 * the closest vanilla types (the error block lines are no longer drawn through walls).
 */
public final class TinkerRenderTypes {
  private TinkerRenderTypes() {}

  /** Render type for the error block outline, 1.20.1 lines without depth test */
  public static final RenderType ERROR_BLOCK = RenderTypes.LINES_TRANSLUCENT_NO_DEPTH_WRITE;

  /** Render type for fluids in the smeltery */
  public static final RenderType SMELTERY_FLUID = MantleRenderTypes.FLUID;
}
