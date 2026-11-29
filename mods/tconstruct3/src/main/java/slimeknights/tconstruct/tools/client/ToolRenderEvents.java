package slimeknights.tconstruct.tools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockBreakingRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.aoe.AreaOfEffectIterator.AOEMatchType;
import slimeknights.tconstruct.library.tools.definition.module.mining.IsEffectiveToolHook;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.utils.BlockSideHitListener;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.SortedSet;

/**
 * Renders the outlines and the breaking progress on the extra blocks of area of effect tools.
 * <p>Port 26.3: rendering is split into extracting a render state and submitting it. The outlines are a custom
 * block outline renderer added while the vanilla outline is extracted, the breaking progress is added to the
 * vanilla block breaking states of the level render state, so vanilla draws the crumbling texture.
 */
@EventBusSubscriber(modid = TConstruct.MOD_ID, value = Dist.CLIENT)
public class ToolRenderEvents {
  /** Maximum number of blocks from the iterator to render */
  private static final int MAX_BLOCKS = 60;

  /** Outline of one extra block */
  private record ExtraOutline(BlockPos pos, VoxelShape shape) {}

  /** Renders the outline on the extra blocks */
  @SubscribeEvent
  static void renderBlockHighlights(ExtractBlockOutlineRenderStateEvent event) {
    ClientLevel world = event.getLevel();
    Player player = Minecraft.getInstance().player;
    if (player == null) {
      return;
    }
    // must have the right tags
    ItemStack stack = player.getMainHandItem();
    if (stack.isEmpty() || !stack.is(TinkerTags.Items.MODIFIABLE)) {
      return;
    }
    // must not be broken, must be right interface
    ToolStack tool = ToolStack.from(stack);
    if (tool.isBroken()) {
      return;
    }
    BlockHitResult blockTrace = event.getHitResult();
    BlockState state = event.getBlockState();
    AOEMatchType matchType = AOEMatchType.BREAKING;
    // if we have any modifier that has an AOE interaction, make our match type more liberal
    if (tool.getModifiers().has(TinkerTags.Modifiers.AOE_INTERACTION)) {
      matchType = AOEMatchType.DISPLAY;
    } else if (!IsEffectiveToolHook.isEffective(tool, state)) {
      return;
    }
    UseOnContext context = new UseOnContext(world, player, InteractionHand.MAIN_HAND, stack, blockTrace);
    Iterator<BlockPos> extraBlocks = tool.getHook(ToolHooks.AOE_ITERATOR).getBlocks(tool, context, state, matchType).iterator();
    if (!extraBlocks.hasNext()) {
      return;
    }

    // collect the shapes now, the renderer runs later
    CollisionContext collision = event.getCollisionContext();
    List<ExtraOutline> outlines = new ArrayList<>();
    do {
      BlockPos pos = extraBlocks.next().immutable();
      if (world.getWorldBorder().isWithinBounds(pos)) {
        VoxelShape shape = world.getBlockState(pos).getShape(world, pos, collision);
        if (!shape.isEmpty()) {
          outlines.add(new ExtraOutline(pos, shape));
        }
      }
    } while (outlines.size() < MAX_BLOCKS && extraBlocks.hasNext());
    if (outlines.isEmpty()) {
      return;
    }
    float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    event.addCustomRenderer((renderState, collector, poseStack, levelRenderState) -> {
      Vec3 camera = levelRenderState.cameraRenderState.pos;
      int color = renderState.highContrast() ? -11010079 : ARGB.black(102);
      var renderType = renderState.highContrast() ? RenderTypes.linesDepthBias() : RenderTypes.linesTranslucent();
      for (ExtraOutline outline : outlines) {
        BlockPos pos = outline.pos;
        poseStack.pushPose();
        poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        collector.submitShapeOutline(poseStack, outline.shape, renderType, color, width, renderState.isTranslucent());
        poseStack.popPose();
      }
      // keep the vanilla outline of the targeted block
      return false;
    });
  }

  /** Renders the block damage process on the extra blocks */
  @SubscribeEvent
  static void renderBlockDamageProgress(ExtractLevelRenderStateEvent event) {
    // validate required variables are set
    Minecraft minecraft = Minecraft.getInstance();
    MultiPlayerGameMode controller = minecraft.gameMode;
    if (controller == null || !controller.isDestroying()) {
      return;
    }
    ClientLevel world = event.getLevel();
    Player player = minecraft.player;
    if (player == null || minecraft.getCameraEntity() == null) {
      return;
    }
    // must have the right tags
    ItemStack stack = player.getMainHandItem();
    if (stack.isEmpty() || !stack.is(TinkerTags.Items.HARVEST)) {
      return;
    }
    // must be targeting a block
    HitResult result = minecraft.hitResult;
    if (result == null || result.getType() != Type.BLOCK) {
      return;
    }
    // must not be broken, must be right interface
    ToolStack tool = ToolStack.from(stack);
    if (tool.isBroken()) {
      return;
    }
    // find breaking progress
    BlockHitResult blockTrace = (BlockHitResult)result;
    BlockPos target = blockTrace.getBlockPos();
    SortedSet<BlockDestructionProgress> progresses = world.destructionProgress().get(target.asLong());
    if (progresses == null || progresses.isEmpty()) {
      return;
    }
    int progress = progresses.last().getProgress();
    // determine extra blocks to highlight
    BlockState state = world.getBlockState(target);
    // must not be broken, and the tool definition must be effective
    if (!IsEffectiveToolHook.isEffective(tool, state)) {
      return;
    }
    UseOnContext context = new UseOnContext(world, player, InteractionHand.MAIN_HAND, stack, blockTrace.withDirection(BlockSideHitListener.getSideHit(player)));
    Iterator<BlockPos> extraBlocks = tool.getHook(ToolHooks.AOE_ITERATOR).getBlocks(tool, context, state, AOEMatchType.BREAKING).iterator();
    List<BlockBreakingRenderState> states = event.getRenderState().blockBreakingRenderStates;
    int rendered = 0;
    while (rendered < MAX_BLOCKS && extraBlocks.hasNext()) {
      BlockPos pos = extraBlocks.next().immutable();
      states.add(new BlockBreakingRenderState(pos, world.getBlockState(pos), progress));
      rendered++;
    }
  }
}
