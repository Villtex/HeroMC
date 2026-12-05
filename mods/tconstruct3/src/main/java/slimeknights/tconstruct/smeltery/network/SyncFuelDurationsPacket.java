package slimeknights.tconstruct.smeltery.network;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import slimeknights.mantle.network.NetworkEvent.Context;
import slimeknights.mantle.network.packet.IThreadsafePacket;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.library.utils.FuelHelper;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.HeaterBlockEntity;

/**
 * Port 26.3: furnace burn times are a server-only loot provider ({@code minecraft:cooking_fuel}), so the client cannot
 * resolve them. The server resolves them for a heater and sends them, so JEI shows the real solid fuel durations.
 */
public class SyncFuelDurationsPacket implements IThreadsafePacket {
  private final Object2IntMap<Item> durations;

  public SyncFuelDurationsPacket(Object2IntMap<Item> durations) {
    this.durations = durations;
  }

  public SyncFuelDurationsPacket(FriendlyByteBuf buffer) {
    int size = buffer.readVarInt();
    durations = new Object2IntOpenHashMap<>(size);
    for (int i = 0; i < size; i++) {
      Item item = BuiltInRegistries.ITEM.byId(buffer.readVarInt());
      durations.put(item, buffer.readVarInt());
    }
  }

  @Override
  public void encode(FriendlyByteBuf buffer) {
    buffer.writeVarInt(durations.size());
    for (Object2IntMap.Entry<Item> entry : durations.object2IntEntrySet()) {
      buffer.writeVarInt(BuiltInRegistries.ITEM.getId(entry.getKey()));
      buffer.writeVarInt(entry.getIntValue());
    }
  }

  @Override
  public void handleThreadsafe(Context context) {
    FuelHelper.setClientBurnTimes(durations);
  }

  /** Resolves the burn time of every fuel item in a heater (no fast cooking) */
  private static Object2IntMap<Item> computeDurations(ServerLevel level) {
    HeaterBlockEntity heater = new HeaterBlockEntity(BlockPos.ZERO, TinkerSmeltery.searedHeater.get().defaultBlockState());
    Object2IntMap<Item> durations = new Object2IntOpenHashMap<>();
    for (Item item : BuiltInRegistries.ITEM) {
      if (item.components().has(DataComponents.COOKING_FUEL)) {
        try {
          int time = FuelHelper.getBurnTime(new ItemStack(item), level, heater);
          if (time > 0) {
            durations.put(item, time);
          }
        } catch (RuntimeException e) {
          TConstruct.LOG.error("Failed to get burn time of {}", item, e);
        }
      }
    }
    return durations;
  }

  /** Sends the burn times on login and on reload */
  public static void onDatapackSync(OnDatapackSyncEvent event) {
    ServerLevel level = event.getPlayerList().getServer().overworld();
    SyncFuelDurationsPacket packet = new SyncFuelDurationsPacket(computeDurations(level));
    if (event.getPlayer() != null) {
      TinkerNetwork.getInstance().sendTo(packet, event.getPlayer());
    } else {
      TinkerNetwork.getInstance().sendToAll(packet);
    }
  }
}
