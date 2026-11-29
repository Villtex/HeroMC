package slimeknights.mantle.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import slimeknights.mantle.util.RetexturedHelper;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Port: block item of a retextured block. 26.3 blocks have no tooltip method, so the texture tooltip of 1.20.1
 * {@code RetexturedBlock#appendHoverText} moves to the item.
 */
public class RetexturedBlockItem extends BlockTooltipItem {
  public RetexturedBlockItem(Block block, Properties properties) {
    super(block, properties);
  }

  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
    super.appendHoverText(stack, worldIn, tooltip, flagIn);
    RetexturedHelper.addTooltip(stack, tooltip, flagIn);
  }
}
