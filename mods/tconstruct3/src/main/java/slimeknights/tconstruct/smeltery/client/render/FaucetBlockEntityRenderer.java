package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.client.render.MantleRenderTypes;
import slimeknights.mantle.client.render.RenderingHelper;
import slimeknights.tconstruct.smeltery.block.FaucetBlock;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;

import javax.annotation.Nullable;
import java.util.List;

/** Renders the fluid pouring out of a faucet */
public class FaucetBlockEntityRenderer implements BlockEntityRenderer<FaucetBlockEntity, FaucetBlockEntityRenderer.State> {
  public FaucetBlockEntityRenderer(Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(FaucetBlockEntity faucet, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(faucet, state, partialTicks, cameraPos, crumbling);
    FluidStack renderFluid = faucet.getRenderFluid();
    state.level = faucet.getLevel();
    state.fluids = List.of();
    if (!faucet.isPouring() || renderFluid.isEmpty() || state.level == null) {
      return;
    }
    state.fluids = FluidCuboid.REGISTRY.get(faucet.getBlockState(), List.of());
    state.direction = faucet.getBlockState().getValue(FaucetBlock.FACING);
    state.fluid = renderFluid.copy();
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
    if (state.fluids.isEmpty() || state.level == null) {
      return;
    }
    Level level = state.level;
    BlockPos pos = state.blockPos;
    Direction direction = state.direction;
    FluidStack fluid = state.fluid;
    FluidModel model = FluidRenderer.getModel(fluid);
    TextureAtlasSprite still = model.stillMaterial().sprite();
    TextureAtlasSprite flowing = model.flowingMaterial().sprite();
    int color = FluidRenderer.getColor(model, fluid);
    int light = FluidRenderer.withBlockLight(state.lightCoords, fluid.getFluid().getFluidType().getLightLevel(fluid));
    List<FluidCuboid> fluids = state.fluids;
    collector.submitCustomGeometry(matrices, MantleRenderTypes.FLUID, (pose, buffer) -> {
      PoseStack local = new PoseStack();
      local.last().set(pose);
      boolean isRotated = RenderingHelper.applyRotation(local, direction);
      for (FluidCuboid cube : fluids) {
        FluidRenderer.renderCuboid(local, buffer, cube, 0, still, flowing, color, light, false);
      }
      // render into the block(s) below
      RenderingHelper.renderFaucetFluids(level, pos, direction, local, buffer, still, flowing, color, light);
      if (isRotated) {
        local.popPose();
      }
    });
  }

  /** 1.20.1 {@code FaucetBlockEntity#getRenderBoundingBox}: the fluid reaches one block down */
  @Override
  public AABB getRenderBoundingBox(FaucetBlockEntity faucet) {
    BlockPos pos = faucet.getBlockPos();
    return new AABB(pos.getX(), pos.getY() - 1, pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
  }

  public static class State extends BlockEntityRenderState {
    @Nullable Level level;
    List<FluidCuboid> fluids = List.of();
    Direction direction = Direction.DOWN;
    FluidStack fluid = FluidStack.EMPTY;
  }
}
