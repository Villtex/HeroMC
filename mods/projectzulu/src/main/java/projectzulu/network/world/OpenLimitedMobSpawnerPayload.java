package projectzulu.network.world;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import projectzulu.ProjectZulu;

/** Server to client: open the limited mob spawner editor (openGui(…, GuiID.MobSpawner, …) of BlockLimitedMobSpawner). */
public record OpenLimitedMobSpawnerPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<OpenLimitedMobSpawnerPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ProjectZulu.MOD_ID, "open_limited_mob_spawner"));
    public static final StreamCodec<ByteBuf, OpenLimitedMobSpawnerPayload> CODEC = BlockPos.STREAM_CODEC.map(OpenLimitedMobSpawnerPayload::new,
            OpenLimitedMobSpawnerPayload::pos);

    @Override
    public Type<OpenLimitedMobSpawnerPayload> type() {
        return TYPE;
    }
}
