package slimeknights.mantle.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;

import java.util.function.Supplier;

/** Log block that can be stripped */
public class StrippableLogBlock extends RotatedPillarBlock {
  private final Supplier<? extends Block> stripped;
  public StrippableLogBlock(Supplier<? extends Block> stripped, Properties properties) {
    super(properties);
    this.stripped = stripped;
  }

  // Port: 26.3 has no ItemAbility/getToolModifiedState for stripping; axes strip through the data map
  // neoforge:transformables (tconstruct3: data/neoforge/data_maps/block/transformables.json, one entry per log/wood).
  // The stripped supplier is only kept for API compatibility.
  public Block getStripped() {
    return stripped.get();
  }
}
