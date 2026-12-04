package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.client.render.RenderingHelper;
import slimeknights.tconstruct.library.client.RenderUtils;
import slimeknights.tconstruct.library.fluid.FluidTankAnimated;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity.ITankInventoryBlockEntity;

import java.util.ArrayList;
import java.util.List;

/** Renders the tank fluid and the items of melters and alloyers */
public class TankInventoryBlockEntityRenderer<T extends BlockEntity & ITankInventoryBlockEntity> implements BlockEntityRenderer<T, TankInventoryBlockEntityRenderer.State> {
  private final EnumProperty<Direction> directionProperty;
  public TankInventoryBlockEntityRenderer(EnumProperty<Direction> directionProperty) {
    this.directionProperty = directionProperty;
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(T melter, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(melter, state, partialTicks, cameraPos, crumbling);
    BlockState blockState = melter.getBlockState();
    state.facing = blockState.getValue(directionProperty);
    // Port (T3): always drawn here, the block models no longer bake the fluid (tankFluidModel has no effect)
    state.fluids = FluidCuboid.REGISTRY.get(blockState, List.of());
    state.renderItems = RenderItem.STATE_REGISTRY.get(blockState, List.of());
    FluidTankAnimated tank = melter.getTank();
    state.fluid = tank.getFluid().copy();
    state.capacity = tank.getCapacity();
    state.offset = RenderUtils.updateRenderOffset(tank, partialTicks);
    state.items.clear();
    int seed = (int) melter.getBlockPos().asLong();
    for (int i = 0; i < state.renderItems.size(); i++) {
      state.items.add(RenderingHelper.resolveItem(melter.getItemHandler().getStackInSlot(i), state.renderItems.get(i), melter.getLevel(), seed + i));
    }
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector buffer, CameraRenderState camera) {
    if (state.fluids.isEmpty() && state.renderItems.isEmpty()) {
      return;
    }
    boolean isRotated = RenderingHelper.applyRotation(matrices, state.facing);
    for (FluidCuboid fluid : state.fluids) {
      RenderUtils.renderFluidTank(matrices, buffer, fluid, state.fluid, state.offset, state.capacity, state.lightCoords, true);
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
    float offset;
  }
}
