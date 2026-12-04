package projectzulu.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import projectzulu.network.world.OpenLimitedMobSpawnerPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import projectzulu.ZuluWorld;

/**
 * BlockLimitedMobSpawner (Project Zulu|Dungeon, id 956): looks like the vanilla spawner, drops nothing but 15 to 43
 * experience, and spawns until its limit is reached ({@link LimitedMobSpawnerBlockEntity}). A player in creative
 * mode opens the editor with a right click (GuiLimitedMobSpawner, {@code projectzulu.client.world.LimitedMobSpawnerScreen});
 * a spawn egg still sets the mob like on the vanilla spawner.
 */
public class LimitedMobSpawnerBlock extends BaseEntityBlock {
    public LimitedMobSpawnerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LimitedMobSpawnerBlockEntity(pos, state);
    }

    /** A spawn egg goes on to the item (sets the mob), anything else opens the editor in creative mode. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (stack.getItem() instanceof SpawnEggItem) {
            return InteractionResult.PASS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** onBlockActivated: creative players get the editor. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isCreative()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof LimitedMobSpawnerBlockEntity) {
            PacketDistributor.sendToPlayer(serverPlayer, new OpenLimitedMobSpawnerPayload(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ZuluWorld.LIMITED_MOB_SPAWNER_ENTITY.get(),
                level.isClientSide() ? LimitedMobSpawnerBlockEntity::clientTick : LimitedMobSpawnerBlockEntity::serverTick);
    }

    /** dropBlockAsItemWithChance: 15 + rand(15) + rand(15) experience. */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (dropExperience) {
            RandomSource random = level.getRandom();
            this.popExperience(level, pos, 15 + random.nextInt(15) + random.nextInt(15));
        }
    }
}
