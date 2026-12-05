package legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import legendgear.block.PedestalBlockEntity;
import legendgear.block.SwordPedestalBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * TileEntityPedestalRender: the sword stuck in the pedestal, its flat icon tip down (rotated 135 degrees), 0.9 above
 * the block's bottom, across the pedestal's long side. The glint of enchanted swords comes with the item model.
 */
public class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public PedestalRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float yaw;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PedestalBlockEntity pedestal, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(pedestal, state, partialTicks, camera, crumbling);
        // (metadata & 2) == 0 -> yaw 90
        state.yaw = pedestal.getBlockState().getValue(SwordPedestalBlock.ALONG_X) ? 0.0F : 90.0F;
        this.itemModelResolver.updateForTopItem(state.item, pedestal.contents, ItemDisplayContext.NONE, pedestal.getLevel(), null,
                (int) pedestal.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.9F, 0.5F);
        pose.rotate(Axis.YP.rotationDegrees(state.yaw));
        pose.rotate(Axis.ZP.rotationDegrees(135.0F));
        // renderItemIn2D drew the icon mirrored (its back towards +z): turned once more, the tip points down
        pose.rotate(Axis.YP.rotationDegrees(180.0F));
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
