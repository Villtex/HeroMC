package legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import legendgear.LegendGear;
import legendgear.block.StarstoneBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * TileEntityStarstoneRender: a shell of drifting rainbow (chaosrainbow2.png at 60 % alpha, full bright) over every face
 * of the starstone that is not covered by an opaque block. The texture scrolls diagonally (8 and 11 second cycles),
 * offset by the block's position, and is drawn slightly in front of the faces (glPolygonOffset in 1.5.2).
 */
public class StarstoneRenderer implements BlockEntityRenderer<StarstoneBlockEntity, StarstoneRenderer.State> {
    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentEmissive(LegendGear.id("textures/entity/chaosrainbow2.png"));
    private static final float OUT = 0.002F;

    public StarstoneRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        int faces;
        int offset;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StarstoneBlockEntity stone, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(stone, state, partialTicks, camera, crumbling);
        BlockPos pos = stone.getBlockPos();
        Level level = stone.getLevel();
        state.faces = 0;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (level == null || !level.getBlockState(n).isSolidRender()) {
                state.faces |= 1 << d.ordinal();
            }
        }
        int sp = 64;
        state.offset = ((pos.getX() + pos.getZ() + pos.getY()) % sp + sp) % sp;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.faces == 0) {
            return;
        }
        long time = System.currentTimeMillis();
        float phase = (time % 8000L) / 8000.0F;
        float uphase = (time % 11000L) / 11000.0F;
        float u = state.offset / 64.0F - uphase;
        float v = state.offset / 64.0F + phase;
        float ds = 0.015625F;
        float dsu = 0.03125F;
        int faces = state.faces;
        float lo = -OUT;
        float hi = 1.0F + OUT;
        collector.submitCustomGeometry(pose, RENDER_TYPE, (p, b) -> {
            if ((faces & 1 << Direction.UP.ordinal()) != 0) {
                quad(b, p, 0, 1, 0, lo, hi, lo, u + dsu, v + ds, lo, hi, hi, u + dsu * 2, v + ds * 2, hi, hi, hi, u + dsu * 3, v + ds * 3,
                        hi, hi, lo, u + dsu * 2, v + ds * 2);
            }
            if ((faces & 1 << Direction.DOWN.ordinal()) != 0) {
                quad(b, p, 0, -1, 0, lo, lo, lo, u, v, hi, lo, lo, u + dsu, v + ds, hi, lo, hi, u + dsu * 2, v + ds * 2,
                        lo, lo, hi, u + dsu, v + ds);
            }
            if ((faces & 1 << Direction.WEST.ordinal()) != 0) {
                quad(b, p, -1, 0, 0, lo, lo, hi, u + dsu, v + ds, lo, hi, hi, u + dsu * 2, v + ds * 2, lo, hi, lo, u + dsu, v + ds,
                        lo, lo, lo, u, v);
            }
            if ((faces & 1 << Direction.EAST.ordinal()) != 0) {
                quad(b, p, 1, 0, 0, hi, hi, lo, u + dsu * 2, v + ds * 2, hi, hi, hi, u + dsu * 3, v + ds * 3, hi, lo, hi, u + dsu * 2, v + ds * 2,
                        hi, lo, lo, u + dsu, v + ds);
            }
            if ((faces & 1 << Direction.SOUTH.ordinal()) != 0) {
                quad(b, p, 0, 0, 1, hi, lo, hi, u + dsu * 2, v + ds * 2, hi, hi, hi, u + dsu * 3, v + ds * 3, lo, hi, hi, u + dsu * 2, v + ds * 2,
                        lo, lo, hi, u + dsu, v + ds);
            }
            if ((faces & 1 << Direction.NORTH.ordinal()) != 0) {
                quad(b, p, 0, 0, -1, lo, hi, lo, u + dsu, v + ds, hi, hi, lo, u + dsu * 2, v + ds * 2, hi, lo, lo, u + dsu, v + ds,
                        lo, lo, lo, u, v);
            }
        });
    }

    private static void quad(VertexConsumer b, PoseStack.Pose p, float nx, float ny, float nz, float... v) {
        for (int i = 0; i < 4; i++) {
            int o = i * 5;
            b.addVertex(p, v[o], v[o + 1], v[o + 2]).setColor(1.0F, 1.0F, 1.0F, 0.6F).setUv(v[o + 3], v[o + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, nx, ny, nz);
        }
    }
}
