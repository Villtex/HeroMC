package slimeknights.tconstruct.plugin.jei.material;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.tconstruct.library.recipe.material.ShapelessMaterialsRecipe;

import java.util.List;

/** Logic to show {@link ShapelessMaterialsRecipe} in JEI */
public class ShapelessMaterialsExtension extends MaterialsCraftingExtension<ShapelessMaterialsRecipe> {
  ShapelessMaterialsExtension(ShapelessMaterialsRecipe recipe) {
    super(recipe);
  }

  @Override
  protected ItemStack getPlainResult() {
    return recipe.result().create();
  }

  @Override
  protected List<Ingredient> getInputIngredients() {
    return recipe.getParts();
  }

  /** Gets the material slots for the given recipe */
  @Override
  protected int[] getMaterialSlots(ShapelessMaterialsRecipe recipe, Ingredient part) {
    List<Ingredient> ingredients = recipe.getParts();
    // map the given part to the index it will show in the real grid
    return new int[] { ingredients.indexOf(part) };
  }
}
