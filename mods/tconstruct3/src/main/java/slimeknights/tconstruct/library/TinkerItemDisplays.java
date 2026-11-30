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
  /** Used by the melter and smeltery for display of items its melting (Teil 27i) */
  public static final ItemDisplayContext MELTER = ItemDisplayContext.valueOf("TCONSTRUCT3_MELTER");
  /** Used by the part builder, crafting station, tinkers station, and tinker anvil */
  public static final ItemDisplayContext TABLE = ItemDisplayContext.valueOf("TCONSTRUCT3_TABLE");
  /** Used by the casting table for item rendering */
  public static final ItemDisplayContext CASTING_TABLE = ItemDisplayContext.valueOf("TCONSTRUCT3_CASTING_TABLE");
  /** Used by the casting basin for item rendering */
  public static final ItemDisplayContext CASTING_BASIN = ItemDisplayContext.valueOf("TCONSTRUCT3_CASTING_BASIN");
  /** Used by the fluid cannon for display of the item in front */
  public static final ItemDisplayContext FLUID_CANNON = ItemDisplayContext.valueOf("TCONSTRUCT3_FLUID_CANNON");
}
