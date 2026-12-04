package slimeknights.tconstruct.library.client;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import slimeknights.mantle.client.render.MantleRenderTypes;
import slimeknights.tconstruct.TConstruct;

import java.util.Optional;

/**
 * Render types of Tinkers. Port 26.3: render types come from render pipelines; the 1.20.1 custom states are replaced by
 * the closest vanilla types, except the error block lines, which have their own pipeline without depth test (drawn
 * through walls like 1.20.1), registered in {@link #registerPipelines(RegisterRenderPipelinesEvent)}.
 */
public final class TinkerRenderTypes {
  private TinkerRenderTypes() {}

  /** Lines without depth test, translucent, 1.20.1 {@code ERROR_BLOCK} state */
  public static final RenderPipeline ERROR_BLOCK_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
    .withLocation(TConstruct.getResource("pipeline/error_block"))
    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
    .withDepthStencilState(Optional.empty())
    .build();

  /** Render type for the error block outline, 1.20.1 lines without depth test */
  public static final RenderType ERROR_BLOCK = RenderType.create(TConstruct.MOD_ID + "_error_block",
    RenderSetup.builder(ERROR_BLOCK_PIPELINE).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());

  /** Render type for fluids in the smeltery */
  public static final RenderType SMELTERY_FLUID = MantleRenderTypes.FLUID;

  /** Registers the pipelines of the render types, mod bus */
  public static void registerPipelines(RegisterRenderPipelinesEvent event) {
    event.registerPipeline(ERROR_BLOCK_PIPELINE);
  }
}
