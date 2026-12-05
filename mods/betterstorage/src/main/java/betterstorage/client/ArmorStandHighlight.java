package betterstorage.client;

import betterstorage.block.ArmorStandBlock;
import betterstorage.block.ArmorStandBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

/**
 * ClientProxy.drawBlockHighlight: looking at an armor stand where a click would do something, the outline is a box
 * around the slot under the cursor (half a block high, 2/16 in from the sides) instead of the block outline.
 */
final class ArmorStandHighlight {
    private ArmorStandHighlight() {
    }

    static void onHighlight(ExtractBlockOutlineRenderStateEvent event) {
        BlockState state = event.getBlockState();
        Player player = Minecraft.getInstance().player;
        if (player == null || !(state.getBlock() instanceof ArmorStandBlock)) {
            return;
        }
        ClientLevel level = event.getLevel();
        BlockHitResult hit = event.getHitResult();
        BlockPos lower = ArmorStandBlock.isUpper(state) ? hit.getBlockPos().below() : hit.getBlockPos();
        if (!(level.getBlockEntity(lower) instanceof ArmorStandBlockEntity stand)) {
            return;
        }
        int slot = ArmorStandBlock.slot(hit, lower);
        ItemStack item = stand.armor.get(slot);
        ItemStack holding = player.getMainHandItem();
        ItemStack armor = player.getItemBySlot(ArmorStandBlock.SLOTS[slot]);
        if (player.isShiftKeyDown()) {
            if (!holding.isEmpty() || item.isEmpty() && armor.isEmpty() || !armor.isEmpty() && !ArmorStandBlock.isValidArmor(armor, slot)) {
                return;
            }
        } else if ((item.isEmpty() || !holding.isEmpty()) && (holding.isEmpty() || !ArmorStandBlock.isValidArmor(holding, slot))) {
            return;
        }
        VoxelShape box = Shapes.box(0.125, slot / 2.0, 0.125, 0.875, slot / 2.0 + 0.5, 0.875);
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        event.addCustomRenderer((renderState, collector, poseStack, levelRenderState) -> {
            Vec3 camera = levelRenderState.cameraRenderState.pos;
            int color = renderState.highContrast() ? -11010079 : ARGB.black(102);
            var renderType = renderState.highContrast() ? RenderTypes.linesDepthBias() : RenderTypes.linesTranslucent();
            poseStack.pushPose();
            poseStack.translate(lower.getX() - camera.x, lower.getY() - camera.y, lower.getZ() - camera.z);
            collector.submitShapeOutline(poseStack, box, renderType, color, width, renderState.isTranslucent());
            poseStack.popPose();
            // event.setCanceled(true): no outline of the block itself
            return true;
        });
    }
}
