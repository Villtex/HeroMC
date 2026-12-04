package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.client.render.RenderingHelper;
import slimeknights.tconstruct.smeltery.block.entity.ProxyTankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.tank.ProxyItemTank;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Renders the fluid and item of the proxy tank */
public class ProxyTankBlockEntityRenderer implements BlockEntityRenderer<ProxyTankBlockEntity, ProxyTankBlockEntityRenderer.State> {
  @SuppressWarnings("unused")  // nicer lambda
  public ProxyTankBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(ProxyTankBlockEntity proxyTank, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(proxyTank, state, partialTicks, cameraPos, crumbling);
    BlockState blockState = proxyTank.getBlockState();
    state.facing = blockState.getValue(HORIZONTAL_FACING);
    // Port (T3): always drawn here, the block models no longer bake the fluid (tankFluidModel has no effect)
    state.fluids = FluidCuboid.REGISTRY.get(blockState, List.of());
    state.renderItems = RenderItem.STATE_REGISTRY.get(blockState, List.of());
    ProxyItemTank<?> itemTank = proxyTank.getItemTank();
    state.fluid = itemTank.getFluidInTank(0).copy();
    state.capacity = itemTank.getTankCapacity(0);
    state.items.clear();
    for (int i = 0; i < state.renderItems.size(); i++) {
      state.items.add(RenderingHelper.resolveItem(itemTank.getStackInSlot(i), state.renderItems.get(i), proxyTank.getLevel(), i));
    }
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector buffer, CameraRenderState camera) {
    if (state.fluids.isEmpty() && state.renderItems.isEmpty()) {
      return;
    }
    boolean isRotated = RenderingHelper.applyRotation(matrices, state.facing);
    for (FluidCuboid cube : state.fluids) {
      FluidRenderer.renderScaledCuboid(matrices, buffer, cube, state.fluid, 0, state.capacity, state.lightCoords, true);
    }
    for (int i = 0; i < state.items.size(); i++) {
      RenderingHelper.renderItem(matrices, buffer, state.items.get(i), state.renderItems.get(i), state.lightCoords);
    }
    if (isRotated) {
      matrices.popPose();
    }
  }

  public static class State extends BlockEntityRenderState {
    Direction facing = Direction.NORTH;
    List<FluidCuboid> fluids = List.of();
    List<RenderItem> renderItems = List.of();
    final List<ItemStackRenderState> items = new ArrayList<>();
    FluidStack fluid = FluidStack.EMPTY;
    int capacity;
  }
}
