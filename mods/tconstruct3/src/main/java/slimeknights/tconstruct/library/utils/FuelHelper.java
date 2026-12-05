package slimeknights.tconstruct.library.utils;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Port 26.3: furnace burn time of an item (1.20.1 {@code ForgeHooks.getBurnTime(stack, recipeType)}). In 26.3 fuel is the
 * {@code minecraft:cooking_fuel} component, resolved in a loot context like the furnace does.
 */
public final class FuelHelper {
  private FuelHelper() {}

  /** Burn times the server sent (SyncFuelDurationsPacket), the client cannot resolve the loot providers itself */
  private static it.unimi.dsi.fastutil.objects.Object2IntMap<net.minecraft.world.item.Item> clientBurnTimes = it.unimi.dsi.fastutil.objects.Object2IntMaps.emptyMap();

  /** Sets the burn times received from the server */
  public static void setClientBurnTimes(it.unimi.dsi.fastutil.objects.Object2IntMap<net.minecraft.world.item.Item> burnTimes) {
    clientBurnTimes = burnTimes;
  }

  /**
   * Burn time in ticks, 0 if the item is no fuel. Without a server level or block entity, the time the server sent is used,
   * 200 ticks if it sent none.
   */
  public static int getBurnTime(ItemStack stack, @Nullable Level level, @Nullable BlockEntity be) {
    if (stack.isEmpty() || !stack.has(DataComponents.COOKING_FUEL)) {
      return 0;
    }
    if (!(level instanceof ServerLevel server) || be == null) {
      return clientBurnTimes.getOrDefault(stack.getItem(), 200);
    }
    LootContext context = new LootContext.Builder(new LootParams.Builder(server)
      .withParameter(LootContextParams.BLOCK_STATE, be.getBlockState())
      .withParameter(LootContextParams.BLOCK_ENTITY, be)
      .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(be.getBlockPos()))
      .withParameter(LootContextParams.CONTAINER, new SimpleContainer(stack))
      .create(LootContextParamSets.CONTAINER_PROCESS)).create(Optional.empty());
    return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
  }

  /** Crafting remainder of the stack, empty if none (1.20.1 {@code stack.getCraftingRemainingItem()}) */
  public static ItemStack remainder(ItemStack stack) {
    net.minecraft.world.item.ItemStackTemplate remainder = stack.getItem().getCraftingRemainder(stack);
    return remainder == null ? ItemStack.EMPTY : remainder.create();
  }
}
