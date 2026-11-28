package slimeknights.tconstruct.tables.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** Dyeable chest block. Port 26.3: the color is the dyed color component, copied to the block entity by its components */
public class TinkersChestBlockItem extends BlockItem {
  public TinkersChestBlockItem(Block blockIn, Properties builder) {
    super(blockIn, builder);
  }
}
