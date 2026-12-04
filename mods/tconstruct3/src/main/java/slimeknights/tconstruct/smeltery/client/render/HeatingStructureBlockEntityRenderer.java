package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Quaternionf;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.library.TinkerItemDisplays;
import slimeknights.tconstruct.library.client.TinkerRenderTypes;
import slimeknights.tconstruct.smeltery.block.controller.ControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModuleInventory;
import slimeknights.tconstruct.smeltery.block.entity.multiblock.HeatingStructureMultiblock.StructureData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders the fluids, items and the error block of a smeltery or foundry.
 * Port (T3): the limit {@code maxSmelteryItemQuads} counts the quads of the resolved item models like 1.20.1 (items drawn
 * by special renderers count as {@value #SPECIAL_QUADS} quads).
 */
public class HeatingStructureBlockEntityRenderer implements BlockEntityRenderer<HeatingStructureBlockEntity, HeatingStructureBlockEntityRenderer.State> {
  private static final float ITEM_SCALE = 15f/16f;
  /** Quads counted for an item layer drawn by a special renderer, which has no quads to count (1.20.1: 100) */
  private static final int SPECIAL_QUADS = 100;

  public HeatingStructureBlockEntityRenderer(Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(HeatingStructureBlockEntity smeltery, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(smeltery, state, partialTicks, cameraPos, crumbling);
    state.errorPos = null;
    state.valid = false;
    state.items.clear();
    state.fluids = List.of();
    Level world = smeltery.getLevel();
    if (world == null) return;
    StructureData structure = smeltery.getStructure();
    boolean structureValid = smeltery.getBlockState().getValue(ControllerBlock.IN_STRUCTURE) && structure != null;
    state.valid = structureValid;

    // erroring block, done whether in the structure or not
    BlockPos errorPos = smeltery.getErrorPos();
    Minecraft mc = Minecraft.getInstance();
    if (errorPos != null && mc.player != null) {
      boolean highlightError = smeltery.isHighlightError();
      if ((!structureValid && highlightError) || smeltery.showDebugBlockBorder(mc.player)) {
        BlockPos pos = smeltery.getBlockPos();
        BlockPos playerPos = mc.player.blockPosition();
        int dx = playerPos.getX() - pos.getX();
        int dz = playerPos.getZ() - pos.getZ();
        if ((dx * dx + dz * dz) < 512) {
          state.errorPos = errorPos.subtract(pos);
          state.highlightError = highlightError;
        }
      }
    }
    if (!structureValid) {
      return;
    }

    BlockPos pos = smeltery.getBlockPos();
    BlockPos minPos = structure.getMinInside();
    BlockPos maxPos = structure.getMaxInside();
    state.minOffset = minPos.subtract(pos);
    state.minPos = minPos;
    state.maxPos = maxPos;
    state.fluids = smeltery.getTank().getFluids().stream().map(FluidStack::copy).toList();
    state.tankCapacity = smeltery.getTank().getCapacity();
    state.fluidLight = net.minecraft.util.LightCoordsUtil.getLightCoords(world, minPos);

    // items
    int xd = 1 + maxPos.getX() - minPos.getX();
    int zd = 1 + maxPos.getZ() - minPos.getZ();
    int layer = xd * zd;
    Direction facing = smeltery.getBlockState().getValue(ControllerBlock.FACING);
    state.itemRotation = Axis.YP.rotationDegrees(-90.0F * (float)facing.get2DDataValue());
    MeltingModuleInventory inventory = smeltery.getMeltingInventory();
    int max = Config.CLIENT.maxSmelteryItemQuads.get();
    if (max != 0) {
      int quads = 0;
      for (int i = 0; i < inventory.getSlots(); i++) {
        ItemStack stack = inventory.getStackInSlot(i);
        if (!stack.isEmpty()) {
          int height = i / layer;
          int layerIndex = i % layer;
          int offsetX = layerIndex % xd;
          int offsetZ = layerIndex / xd;
          ItemStackRenderState itemState = new ItemStackRenderState();
          mc.getItemModelResolver().updateForTopItem(itemState, stack, TinkerItemDisplays.MELTER, world, null, i);
          state.items.add(new RenderedItem(itemState, offsetX, height, offsetZ, net.minecraft.util.LightCoordsUtil.getLightCoords(world, minPos.offset(offsetX, height, offsetZ))));
          if (max != -1) {
            quads += countQuads(itemState);
            if (quads > max) {
              break;
            }
          }
        }
      }
    }
  }

  /** Counts the quads of a resolved item */
  private static int countQuads(ItemStackRenderState item) {
    int quads = 0;
    for (int i = 0; i < item.activeLayerCount; i++) {
      int layer = item.layers[i].quads.all().size();
      quads += layer == 0 ? SPECIAL_QUADS : layer;
    }
    return quads;
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector buffer, CameraRenderState camera) {
    if (state.errorPos != null) {
      // color will be yellow if the structure is valid (expanding), red if invalid
      matrices.pushPose();
      matrices.translate(state.errorPos.getX(), state.errorPos.getY(), state.errorPos.getZ());
      int color = state.valid ? 0x80FFFF00 : 0x80FF0000;
      buffer.submitShapeOutline(matrices, Shapes.block(), state.highlightError ? TinkerRenderTypes.ERROR_BLOCK : RenderTypes.LINES, color, 2.0f, false);
      matrices.popPose();
    }
    if (!state.valid) {
      return;
    }
    matrices.pushPose();
    matrices.translate(state.minOffset.getX(), state.minOffset.getY(), state.minOffset.getZ());
    // tank fluids, use minPos for brightness
    if (!state.fluids.isEmpty()) {
      List<FluidStack> fluids = state.fluids;
      BlockPos minPos = state.minPos, maxPos = state.maxPos;
      int capacity = state.tankCapacity, light = state.fluidLight;
      buffer.submitCustomGeometry(matrices, TinkerRenderTypes.SMELTERY_FLUID, (pose, consumer) -> {
        PoseStack local = new PoseStack();
        local.last().set(pose);
        SmelteryTankRenderer.renderFluids(local, consumer, fluids, capacity, minPos, maxPos, light);
      });
    }
    for (RenderedItem item : state.items) {
      matrices.pushPose();
      matrices.translate(item.x + 0.5f, item.y + 0.5f, item.z + 0.5f);
      matrices.rotate(state.itemRotation);
      matrices.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
      item.state.submit(matrices, buffer, item.light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);
      matrices.popPose();
    }
    matrices.popPose();
  }

  @Override
  public boolean shouldRenderOffScreen() {
    return true;
  }

  /** 1.20.1 {@code HeatingStructureBlockEntity#getRenderBoundingBox} */
  @Override
  public AABB getRenderBoundingBox(HeatingStructureBlockEntity smeltery) {
    return smeltery.getRenderBounds();
  }

  private record RenderedItem(ItemStackRenderState state, int x, int y, int z, int light) {}

  public static class State extends BlockEntityRenderState {
    boolean valid;
    @Nullable BlockPos errorPos;
    boolean highlightError;
    BlockPos minOffset = BlockPos.ZERO, minPos = BlockPos.ZERO, maxPos = BlockPos.ZERO;
    List<FluidStack> fluids = List.of();
    int tankCapacity;
    int fluidLight;
    Quaternionf itemRotation = new Quaternionf();
    final List<RenderedItem> items = new ArrayList<>();
  }
}
