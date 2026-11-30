package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.fluid.compat.IFluidHandler;
import slimeknights.tconstruct.smeltery.block.entity.GaugeBlockEntity;

import java.util.List;

/** Renderer for the obsidian gauge block */
public class GaugeBlockEntityRenderer implements BlockEntityRenderer<GaugeBlockEntity, GaugeBlockEntityRenderer.State> {
  public GaugeBlockEntityRenderer(Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(GaugeBlockEntity tile, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPos, crumbling);
    state.fluids = FluidCuboid.REGISTRY.get(tile.getBlockState(), List.of());
    IFluidHandler tank = tile.getTank();
    state.fluid = !state.fluids.isEmpty() && tank.getTanks() > 0 ? tank.getFluidInTank(0).copy() : FluidStack.EMPTY;
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector buffer, CameraRenderState camera) {
    FluidRenderer.renderCuboids(matrices, buffer, state.fluids, state.fluid, state.lightCoords);
  }

  public static class State extends BlockEntityRenderState {
    List<FluidCuboid> fluids = List.of();
    FluidStack fluid = FluidStack.EMPTY;
  }
}
