package slimeknights.mantle.client.book.structure;

import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

//Stolen back from Blu stealing back boni's stolen code
public class StructureInfo implements Predicate<BlockPos> {

  /** Positions holding a block. Port (T6): a set of positions, the states live in the template level */
  public final Set<BlockPos> data = new HashSet<>();
  public final int structureHeight;
  public final int structureLength;
  public final int structureWidth;
  public final int maxBlockIndex;

  public int showLayer = -1;
  public int blockIndex;

  public StructureInfo(Collection<BlockPos> structure) {
    int structureHeight = 0;
    int structureWidth = 0;
    int structureLength = 0;

    for (BlockPos pos : structure) {
      structureHeight = Math.max(structureHeight, pos.getY() + 1);
      structureWidth = Math.max(structureWidth, pos.getZ() + 1);
      structureLength = Math.max(structureLength, pos.getX() + 1);
      data.add(pos.immutable());
    }

    this.maxBlockIndex = this.blockIndex = structureHeight * structureLength * structureWidth;
    this.structureHeight = structureHeight;
    this.structureLength = structureLength;
    this.structureWidth = structureWidth;
  }

  public void setShowLayer(int layer) {
    showLayer = layer;

    if (layer < 0)
      this.reset();
    else
      this.blockIndex = (layer + 1) * (this.structureLength * this.structureWidth) - 1;
  }

  public void reset() {
    this.blockIndex = this.maxBlockIndex;
  }

  public void step() {
    final int start = this.blockIndex;

    do {
      if (++this.blockIndex >= this.maxBlockIndex)
        this.blockIndex = 0;
    }
    while (this.isEmpty(this.blockIndex) && this.blockIndex != start);
  }

  private boolean isEmpty(int index) {
    int y = index / (this.structureLength * this.structureWidth);
    int r = index % (this.structureLength * this.structureWidth);
    int x = r / this.structureWidth;
    int z = r % this.structureWidth;

    return !this.data.contains(new BlockPos(x, y, z));
  }

  public int getLimiter() {
    return this.blockIndex;
  }

  @Override
  public boolean test(BlockPos blockPos) {
    int index = blockPos.getZ() + this.structureWidth * (blockPos.getX() + this.structureLength * blockPos.getY());
    return index <= this.getLimiter();
  }
}
