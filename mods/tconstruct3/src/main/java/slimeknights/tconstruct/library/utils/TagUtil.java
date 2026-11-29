package slimeknights.tconstruct.library.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

/** Helpers related to Tag */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TagUtil {
  /* Helper functions */

  /**
   * Reads a block position from Tag
   * @param parent  Parent tag
   * @param key     Position key
   * @param offset  Amount to offset position by
   * @return  Block position, or null if invalid or missing
   */
  @Nullable
  public static BlockPos readOptionalPos(CompoundTag parent, String key, BlockPos offset) {
    if (slimeknights.mantle.util.TagHelper.contains(parent, key, Tag.TAG_COMPOUND)) {
      BlockPos pos = slimeknights.mantle.util.TagHelper.readPos(parent.getCompoundOrEmpty(key));
      return pos == null ? null : pos.offset(offset);
    }
    return null;
  }

  /** Port 26.3: {@link #readOptionalPos(CompoundTag, String, BlockPos)} from block entity data, same compound form */
  @Nullable
  public static BlockPos readOptionalPos(ValueInput input, String key, BlockPos offset) {
    return input.read(key, CompoundTag.CODEC).map(slimeknights.mantle.util.TagHelper::readPos).map(pos -> pos.offset(offset)).orElse(null);
  }

  /** Port 26.3: writes a position in the 1.20.1 compound form ({@code X}, {@code Y}, {@code Z}) */
  public static void writePos(ValueOutput output, String key, BlockPos pos) {
    output.store(key, CompoundTag.CODEC, slimeknights.mantle.util.TagHelper.writePos(pos));
  }

  /**
   * Checks if the given tag is a numeric type
   * @param tag  Tag to check
   * @return  True if the type matches
   */
  public static boolean isNumeric(Tag tag) {
    byte type = tag.getId();
    return type == Tag.TAG_BYTE || type == Tag.TAG_SHORT || type == Tag.TAG_INT || type == Tag.TAG_LONG || type == Tag.TAG_FLOAT || type == Tag.TAG_DOUBLE;
  }
}
