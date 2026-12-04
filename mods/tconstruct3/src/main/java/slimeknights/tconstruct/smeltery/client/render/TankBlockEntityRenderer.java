package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.tconstruct.library.client.RenderUtils;
import slimeknights.tconstruct.library.fluid.FluidTankAnimated;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;

import java.util.List;

/** Renders the fluid of a tank */
public class TankBlockEntityRenderer<T extends BlockEntity & ITankBlockEntity> implements BlockEntityRenderer<T, TankBlockEntityRenderer.State> {
  public TankBlockEntityRenderer(Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(T tile, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPos, crumbling);
    // Port (T3): always drawn here, the block models no longer bake the fluid (tankFluidModel has no effect)
    state.fluids = FluidCuboid.REGISTRY.get(tile.getBlockState(), List.of());
    FluidTankAnimated tank = tile.getTank();
    state.fluid = tank.getFluid().copy();
    state.capacity = tank.getCapacity();
    state.offset = RenderUtils.updateRenderOffset(tank, partialTicks);
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector buffer, CameraRenderState camera) {
    for (FluidCuboid fluid : state.fluids) {
      RenderUtils.renderFluidTank(matrices, buffer, fluid, state.fluid, state.offset, state.capacity, state.lightCoords, true);
    }
  }

  public static class State extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState {
    List<FluidCuboid> fluids = List.of();
    FluidStack fluid = FluidStack.EMPTY;
    int capacity;
    float offset;
  }
}
