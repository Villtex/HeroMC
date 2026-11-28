package slimeknights.tconstruct.tables.block.entity.inventory;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import slimeknights.mantle.block.entity.MantleBlockEntity;
import slimeknights.mantle.inventory.compat.IItemHandlerModifiable;

/** Interface for tinker chest TEs. Port 26.3: saving through value output/input (implemented by Mantle's ItemStackHandler) */
public interface IChestItemHandler extends IItemHandlerModifiable, IScalingContainer {
  /** Sets the parent of this block */
  void setParent(MantleBlockEntity parent);

  /** Writes the items, without the size */
  void serializeItems(ValueOutput output);

  /** Reads the items, keeping the size */
  void deserializeItems(ValueInput input);
}
