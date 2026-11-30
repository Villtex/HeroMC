package slimeknights.mantle.recipe.container;

import net.minecraft.world.item.ItemStack;

/**
 * Recipe input for recipes that take no items, such as fluid or entity recipes.
 */
public interface IEmptyContainer extends IRecipeContainer {
  /** Empty instance */
  IEmptyContainer EMPTY = new IEmptyContainer() {};

  @Deprecated
  @Override
  default ItemStack getItem(int index) {
    return ItemStack.EMPTY;
  }

  /**
   * Port 26.3: false, since {@code RecipeMap#getRecipesFor} skips empty inputs; these recipes match on fluids or
   * entities, not items.
   */
  @Override
  default boolean isEmpty() {
    return false;
  }

  @Deprecated
  @Override
  default int size() {
    return 0;
  }
}
