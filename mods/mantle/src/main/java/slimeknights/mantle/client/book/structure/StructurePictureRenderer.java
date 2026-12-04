package slimeknights.mantle.client.book.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.book.structure.level.TemplateLevel;

import javax.annotation.Nullable;

/**
 * Draws a book structure into its own texture (picture-in-picture), see {@link StructureRenderState}.
 * Port (T6): replaces the immediate block rendering of the 1.20 {@code StructureElement}. The blocks are tesselated
 * like vanilla does for moving blocks ({@code MovingBlockFeatureRenderer}): {@link ModelBlockRenderer} against the
 * template level (faces between blocks are culled), the quads go into the moving block render types of their layer.
 * Like the original the blocks are drawn fullbright.
 */
public class StructurePictureRenderer extends PictureInPictureRenderer<StructureRenderState> {
  private static final int FULL_BRIGHT = 0xF000F0;
  private static final ChunkSectionLayer[] LAYERS = {ChunkSectionLayer.SOLID, ChunkSectionLayer.CUTOUT, ChunkSectionLayer.TRANSLUCENT};

  /** Last drawn state, if the next one is equal the texture is reused */
  @Nullable
  private StructureRenderState lastState;
  private long lastErrorTime = -1;

  @Override
  public Class<StructureRenderState> getRenderStateClass() {
    return StructureRenderState.class;
  }

  @Override
  protected boolean textureIsReadyToBlit(StructureRenderState state) {
    return state.equals(this.lastState);
  }

  @Override
  protected float getTranslateY(int height, int guiScale) {
    // center of the picture, the original translated to the center of the element
    return height / 2f;
  }

  @Override
  protected void renderToTexture(StructureRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
    this.lastState = state;
    // picture space has Y down like the GUI, the structure Y up. A rotation instead of a mirror (scale 1, -1, 1), as a
    // mirror turns the faces inside out (back faces get culled)
    poseStack.rotate(new org.joml.Quaternionf().rotateX((float) Math.PI));
    poseStack.rotate(state.rotation());
    poseStack.translate(state.size().x() / -2f, state.size().y() / -2f, state.size().z() / -2f);

    Minecraft mc = Minecraft.getInstance();
    BlockStateModelSet models = mc.getModelManager().getBlockStateModelSet();
    ModelBlockRenderer blockRenderer = new ModelBlockRenderer(false, true, mc.getBlockColors());
    for (ChunkSectionLayer layer : LAYERS) {
      collector.submitCustomGeometry(poseStack, renderType(layer), (pose, buffer) -> tesselate(state, layer, pose, buffer, models, blockRenderer));
    }
  }

  /** Tesselates all blocks of the structure, keeping the quads of the given layer */
  private void tesselate(StructureRenderState state, ChunkSectionLayer layer, PoseStack.Pose pose, VertexConsumer buffer, BlockStateModelSet models, ModelBlockRenderer blockRenderer) {
    TemplateLevel level = state.level();
    PoseStack quadPose = new PoseStack();
    for (BlockPos pos : state.positions()) {
      BlockState blockState = level.getBlockState(pos);
      if (blockState.isAir() || blockState.getRenderShape() != RenderShape.MODEL) {
        continue;
      }
      try {
        blockRenderer.tesselateBlock((x, y, z, quad, instance) -> {
          if (quad.materialInfo().layer() == layer) {
            quadPose.pushPose();
            quadPose.mulPose(pose.pose());
            quadPose.translate(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
            instance.setLightCoords(FULL_BRIGHT);
            buffer.putBakedQuad(quadPose.last(), quad, instance);
            quadPose.popPose();
          }
        }, 0, 0, 0, level, pos, blockState, models.get(blockState), blockState.getSeed(pos));
      } catch (RuntimeException e) {
        // a broken model must not crash the book, log at most once a second like the original
        long now = System.currentTimeMillis();
        if (now > this.lastErrorTime + 1000) {
          Mantle.logger.error("Failed to draw {} at {} in a book structure", blockState, pos, e);
          this.lastErrorTime = now;
        }
      }
    }
  }

  private static RenderType renderType(ChunkSectionLayer layer) {
    return switch (layer) {
      case SOLID -> RenderTypes.solidMovingBlock();
      case CUTOUT -> RenderTypes.cutoutMovingBlock();
      case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
    };
  }

  @Override
  protected String getTextureLabel() {
    return "mantle book structure";
  }
}
