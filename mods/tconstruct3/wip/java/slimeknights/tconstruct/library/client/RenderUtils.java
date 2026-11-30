package slimeknights.tconstruct.library.client;

import com.mojang.blaze3d.vertex.PoseStack;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import slimeknights.mantle.client.model.fluid.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.client.render.MantleRenderTypes;
import slimeknights.tconstruct.library.fluid.FluidTankAnimated;

/**
 * Port 26.3: render helpers for the submit pipeline. The 1.20.1 shader helpers ({@code bindTexture}, {@code setup},
 * {@code setColorRGBA}) are gone, screens pass the color to their blit calls.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RenderUtils {
  /**
   * Adds a fluid cuboid with transparency
   * @param matrices  Matrix stack instance
   * @param buffer    Submit collector
   * @param fluid     Fluid to render
   * @param opacity   Fluid opacity to blend in
   * @param light     Quad lighting
   * @param cube      Fluid cuboid instance
   */
  public static void renderTransparentCuboid(PoseStack matrices, SubmitNodeCollector buffer, FluidCuboid cube, FluidStack fluid, int opacity, int light) {
    // nothing to render? skip
    if (opacity < 0 || fluid.isEmpty()) {
      return;
    }
    FluidModel model = FluidRenderer.getModel(fluid);
    TextureAtlasSprite still = model.stillMaterial().sprite();
    TextureAtlasSprite flowing = model.flowingMaterial().sprite();
    FluidType fluidType = fluid.getFluid().getFluidType();
    boolean isGas = fluidType.isLighterThanAir();
    int lightF = FluidRenderer.withBlockLight(light, fluidType.getLightLevel(fluid));

    // add in fluid opacity if given
    int color = FluidRenderer.getColor(model, fluid);
    if (opacity < 0xFF) {
      // alpha is top 8 bits, multiply by opacity and divide out remainder
      int alpha = ((color >> 24) & 0xFF) * opacity / 0xFF;
      // clear bits in color and or in the new alpha
      color = (color & 0xFFFFFF) | (alpha << 24);
    }
    int colorF = color;
    buffer.submitCustomGeometry(matrices, MantleRenderTypes.FLUID, (pose, consumer) ->
      FluidRenderer.renderCuboid(pose.pose(), consumer, cube, still, flowing, cube.getFromScaled(), cube.getToScaled(), colorF, lightF, isGas));
  }

  /**
   * Updates the animation offset of the tank, call while extracting the render state.
   * @return  Offset to render the fluid with
   */
  public static float updateRenderOffset(FluidTankAnimated tank, float partialTicks) {
    if (tank.getFluid().isEmpty() || tank.getCapacity() <= 0) {
      tank.setRenderOffset(0);
      return 0;
    }
    float offset = tank.getRenderOffset();
    if (offset > 1.2f || offset < -1.2f) {
      offset = offset - ((offset / 12f + 0.1f) * partialTicks);
      tank.setRenderOffset(offset);
    } else {
      tank.setRenderOffset(0);
      offset = 0;
    }
    return offset;
  }

  /**
   * Add textured quads for a fluid tank
   * @param matrices  Matrix stack instance
   * @param buffer    Submit collector
   * @param cube      Fluid cuboid instance
   * @param fluid     Fluid in the tank
   * @param offset    Offset from {@link #updateRenderOffset(FluidTankAnimated, float)}
   * @param capacity  Tank capacity
   * @param light     Quad lighting
   * @param flipGas   If true, flips gas cubes
   */
  public static void renderFluidTank(PoseStack matrices, SubmitNodeCollector buffer, FluidCuboid cube, FluidStack fluid, float offset, int capacity, int light, boolean flipGas) {
    if (!fluid.isEmpty() && capacity > 0) {
      FluidRenderer.renderScaledCuboid(matrices, buffer, cube, fluid, offset, capacity, light, flipGas);
    }
  }

  public static int alpha(int c) {
    return (c >> 24) & 0xFF;
  }

  public static int red(int c) {
    return (c >> 16) & 0xFF;
  }

  public static int green(int c) {
    return (c >> 8) & 0xFF;
  }

  public static int blue(int c) {
    return (c) & 0xFF;
  }
}
