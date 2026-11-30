package slimeknights.tconstruct.gadgets.block;

import slimeknights.mantle.inventory.compat.IItemHandler;
import slimeknights.mantle.inventory.compat.ItemHandlerHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;

public class DropperRailBlock extends RailBlock {

  public DropperRailBlock(Properties properties) {
    super(properties);
  }

  @Override
  public void onMinecartPass(BlockState state, Level world, BlockPos pos, AbstractMinecart cart) {
    // 26.3: hopper minecarts are containers; the block below through Mantle's item handler lookup
    if (!(cart instanceof Hopper) || !(cart instanceof net.minecraft.world.Container container)) {
      return;
    }
    IItemHandler itemHandlerTE = slimeknights.mantle.inventory.compat.ItemHandlers.getBlockHandler(world, pos.below(), Direction.UP).orElse(null);
    if (itemHandlerTE == null) {
      return;
    }
    IItemHandler itemHandlerCart = new slimeknights.mantle.inventory.compat.InvWrapper(container);

    for (int i = 0; i < itemHandlerCart.getSlots(); i++) {
      ItemStack itemStack = itemHandlerCart.extractItem(i, 1, true);
      if (itemStack.isEmpty()) {
        continue;
      }
      if (ItemHandlerHelper.insertItem(itemHandlerTE, itemStack, true).isEmpty()) {
        itemStack = itemHandlerCart.extractItem(i, 1, false);
        ItemHandlerHelper.insertItem(itemHandlerTE, itemStack, false);
        break;
      }
    }
  }

}
