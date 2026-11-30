package slimeknights.tconstruct.world.item;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;

/** Head item for enderman head, which counts as a pumpkin on the head */
public class EndermanHeadItem extends StandingAndWallBlockItem {
  public EndermanHeadItem(Block pBlock, Block pWallBlock, Direction pAttachmentDirection, Properties pProperties) {
    super(pBlock, pWallBlock, pAttachmentDirection, pProperties);
  }

  // 26.3: isEnderMask is gone, endermen check the item tag minecraft:gaze_disguise_equipment (see TODO.md)
}
