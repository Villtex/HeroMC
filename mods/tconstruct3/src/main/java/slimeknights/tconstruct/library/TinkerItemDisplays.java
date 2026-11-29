package slimeknights.tconstruct.library;

import net.minecraft.world.item.ItemDisplayContext;

/**
 * Custom transform types used for tinkers item rendering.
 * <p>Port (Teil 27h2): the contexts are NeoForge enum extensions ({@code META-INF/enumextensions.json}), the JSON name
 * is {@code tconstruct3:<name>} in model {@code display} blocks. Only {@link #THROWN} is used so far; the table,
 * melter, casting and fluid cannon contexts follow with their renderers (27i).
 */
public final class TinkerItemDisplays {
  private TinkerItemDisplays() {}

  /** Used by throwing to allow adjusting the tool position, falls back to {@link ItemDisplayContext#FIXED} */
  public static final ItemDisplayContext THROWN = ItemDisplayContext.valueOf("TCONSTRUCT3_THROWN");
}
