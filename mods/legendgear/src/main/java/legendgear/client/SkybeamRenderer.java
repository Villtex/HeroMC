package legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import legendgear.LegendGear;
import legendgear.block.SkybeamBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * TileEntitySkybeamRender: eight rising rainbow light strips (beam.png, added onto the sky) around the powered skybeam
 * block, up to 60 blocks high; each strip starts a cycle of two seconds an eighth later than the one before and fades
 * while it grows. The strips spread with the beam's power and always face the camera.
 */
public class SkybeamRenderer implements BlockEntityRenderer<SkybeamBlockEntity, SkybeamRenderer.State> {
    private static final RenderType RENDER_TYPE = LGRenderTypes.additive(LegendGear.id("textures/entity/beam.png"));

    public SkybeamRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        float power;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SkybeamBlockEntity beam, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(beam, state, partialTicks, camera, crumbling);
        state.power = beam.powerlevel * 1.0F / SkybeamBlockEntity.MAX_POWER;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.power <= 0.0F) {
            return;
        }
        float phase = (System.currentTimeMillis() % 2000L) / 2000.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        for (int i = 0; i < 8; i++) {
            pose.pushPose();
            pose.translate((float) Math.cos(Math.PI * 3.0 / 4.0 * i) * 0.5F * state.power, 0.0F,
                    (float) Math.sin(Math.PI * 3.0 / 4.0 * i) * 0.5F * state.power);
            pose.rotate(Axis.YP.rotationDegrees(180.0F - camera.yRot));
            float[] c = FallingStarRenderer.rainbow(phase * 2.0F);
            int color = (int) (0.5F * (1.0F - phase) * 255.0F) << 24 | (int) (c[0] * 255) << 16 | (int) (c[1] * 255) << 8 | (int) (c[2] * 255);
            float w = 2.0F;
            float h = 60.0F * phase * state.power;
            collector.submitCustomGeometry(pose, RENDER_TYPE, (p, buffer) -> {
                FallingStarRenderer.vertex(buffer, p, color, -w, h, 0.0F, 0.0F);
                FallingStarRenderer.vertex(buffer, p, color, w, h, 1.0F, 0.0F);
                FallingStarRenderer.vertex(buffer, p, color, w, 0.0F, 1.0F, 1.0F);
                FallingStarRenderer.vertex(buffer, p, color, -w, 0.0F, 0.0F, 1.0F);
            });
            phase += 0.125F;
            if (phase > 1.0F) {
                phase--;
            }
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(SkybeamBlockEntity beam) {
        return new AABB(beam.getBlockPos()).inflate(3.0, 0.0, 3.0).expandTowards(0.0, 61.0, 0.0);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
