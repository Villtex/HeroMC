package projectzulu.network.world;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import projectzulu.ProjectZulu;
import projectzulu.world.LimitedMobSpawnerBlockEntity;

/**
 * Client to server: the saved data of a limited mob spawner as the editor left it (PacketManagerMobSpawner: position
 * and the whole tile entity NBT, which the server read with readFromNBT). The original trusted any client; here only
 * a player in creative mode within reach of the block may change it.
 */
public record LimitedMobSpawnerEditPayload(BlockPos pos, CompoundTag data) implements CustomPacketPayload {
    public static final Type<LimitedMobSpawnerEditPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ProjectZulu.MOD_ID, "limited_mob_spawner_edit"));
    public static final StreamCodec<ByteBuf, LimitedMobSpawnerEditPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LimitedMobSpawnerEditPayload::pos,
            ByteBufCodecs.COMPOUND_TAG, LimitedMobSpawnerEditPayload::data,
            LimitedMobSpawnerEditPayload::new);

    @Override
    public Type<LimitedMobSpawnerEditPayload> type() {
        return TYPE;
    }

    public static void handle(LimitedMobSpawnerEditPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isCreative() || !player.isWithinBlockInteractionRange(payload.pos(), 4.0)) {
            return;
        }
        if (player.level().getBlockEntity(payload.pos()) instanceof LimitedMobSpawnerBlockEntity spawner) {
            spawner.applyEditorData(payload.data());
        }
    }
}
