package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import com.mojang.blaze3d.platform.Transparency;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.client.render.RenderingHelper;
import slimeknights.tconstruct.library.client.RenderUtils;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.tank.CastingFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders casting tables and basins. Port (T3): the cooling item fades in and cools down from an orange tint like 1.20.1
 * ({@code CastingItemRenderTypeBuffer} wrapped the vertex buffer); here the quads of the resolved item get the color and
 * a translucent render type instead (special item renderers are drawn as they are).
 */
public class CastingBlockEntityRenderer implements BlockEntityRenderer<CastingBlockEntity, CastingBlockEntityRenderer.State> {
  public CastingBlockEntityRenderer(Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(CastingBlockEntity casting, State state, float partialTicks, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    BlockEntityRenderer.super.extractRenderState(casting, state, partialTicks, cameraPos, crumbling);
    BlockState blockState = casting.getBlockState();
    state.blockState = blockState;
    state.fluids = FluidCuboid.REGISTRY.get(blockState, List.of());
    state.renderItems = RenderItem.STATE_REGISTRY.get(blockState, List.of());

    // if the recipe is in progress, start fading the item away
    int timer = casting.getTimer();
    int totalTime = casting.getCoolingTime();
    int itemOpacity = 0;
    state.fluidOpacity = 0xFF;
    if (timer > 0 && totalTime > 0) {
      int opacity = (4 * 0xFF) * timer / totalTime;
      itemOpacity = opacity / 4;
      // fade fluid and temperature out during last 10%
      if (opacity > 3 * 0xFF) {
        state.fluidOpacity = (4 * 0xFF) - opacity;
      }
    }
    CastingFluidHandler tank = casting.getTank();
    state.fluid = tank.getFluid().copy();
    state.capacity = tank.getCapacity();

    state.input = null;
    state.output = null;
    if (!state.renderItems.isEmpty()) {
      int seed = (int) casting.getBlockPos().asLong();
      state.input = RenderingHelper.resolveItem(casting.getItem(0), state.renderItems.get(0), casting.getLevel(), seed);
      if (state.renderItems.size() >= 2) {
        ItemStack output = casting.getItem(1);
        if (itemOpacity > 0 && output.isEmpty()) {
          output = casting.getRecipeOutput();
        }
        state.output = RenderingHelper.resolveItem(output, state.renderItems.get(1), casting.getLevel(), seed + 1);
        if (itemOpacity > 0 && casting.getItem(1).isEmpty()) {
          applyCooling(state.output, itemOpacity, state.fluidOpacity);
        }
      }
    }
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector buffer, CameraRenderState camera) {
    if (state.fluids.isEmpty() && state.renderItems.isEmpty()) {
      return;
    }
    boolean isRotated = RenderingHelper.applyRotation(matrices, state.blockState);
    if (!state.fluid.isEmpty()) {
      // if full, start rendering with opacity for progress
      if (state.fluid.getAmount() == state.capacity) {
        for (FluidCuboid fluid : state.fluids) {
          RenderUtils.renderTransparentCuboid(matrices, buffer, fluid, state.fluid, state.fluidOpacity, state.lightCoords);
        }
      } else {
        for (FluidCuboid fluid : state.fluids) {
          FluidRenderer.renderScaledCuboid(matrices, buffer, fluid, state.fluid, 0, state.capacity, state.lightCoords, false);
        }
      }
    }
    if (state.input != null) {
      RenderingHelper.renderItem(matrices, buffer, state.input, state.renderItems.get(0), state.lightCoords);
    }
    if (state.output != null) {
      RenderingHelper.renderItem(matrices, buffer, state.output, state.renderItems.get(1), state.lightCoords);
    }
    if (isRotated) {
      matrices.popPose();
    }
  }

  /**
   * Tints and fades the quads of a cooling item, 1.20.1 {@code CastingItemRenderTypeBuffer}
   * @param item         Resolved item
   * @param alpha        Opacity of the item from 0 to 255, 255 is the end of the animation
   * @param temperature  Temperature of the item from 0 to 255, 0 is the end of the animation when the item is untinted
   */
  private static void applyCooling(ItemStackRenderState item, int alpha, int temperature) {
    alpha = Mth.clamp(alpha, 0, 0xFF);
    temperature = Mth.clamp(temperature, 0, 0xFF);
    // RGB based on temperature, fades from 0xB06020 tint to 0xFFFFFF
    int color = ARGB.color(alpha,
      0xFF - (temperature * (0xFF - 0xB0) / 0xFF),
      0xFF - (temperature * (0xFF - 0x60) / 0xFF),
      0xFF - (temperature * (0xFF - 0x20) / 0xFF));
    boolean translucent = alpha < 0xFF;
    for (int i = 0; i < item.activeLayerCount; i++) {
      ItemStackRenderState.LayerRenderState layer = item.layers[i];
      List<BakedQuad> quads = layer.quads.all();
      if (quads.isEmpty()) {
        continue;
      }
      List<BakedQuad> tinted = new ArrayList<>(quads.size());
      for (BakedQuad quad : quads) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        if (translucent) {
          info = BakedQuad.MaterialInfo.of(new Material.Baked(info.sprite(), true), Transparency.TRANSLUCENT, info.tintIndex(), info.shadeDirectionOverride(), info.lightEmission(), info.ambientOcclusion());
        }
        BakedColors old = quad.bakedColors();
        BakedColors colors = BakedColors.of(ARGB.multiply(old.color(0), color), ARGB.multiply(old.color(1), color), ARGB.multiply(old.color(2), color), ARGB.multiply(old.color(3), color));
        tinted.add(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
          quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), info, quad.bakedNormals(), colors));
      }
      layer.setQuads(ItemQuads.split(tinted));
    }
  }

  public static class State extends BlockEntityRenderState {
    BlockState blockState;
    List<FluidCuboid> fluids = List.of();
    List<RenderItem> renderItems = List.of();
    FluidStack fluid = FluidStack.EMPTY;
    int capacity;
    int fluidOpacity = 0xFF;
    ItemStackRenderState input, output;
  }
}
