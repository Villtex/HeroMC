package slimeknights.tconstruct.plugin.jei.util;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * 26.3 bridge for the crafting extensions of JEI 15: JEI 31 registers one {@link ICraftingCategoryExtension} per recipe
 * class that receives the {@link RecipeHolder}, Tinkers' extensions are built per recipe. This adapter builds the
 * extension of a recipe once (cached per recipe) and forwards every call to it.
 */
public final class CraftingExtension<R extends CraftingRecipe> implements ICraftingCategoryExtension<R> {
  /** Per recipe extension, same methods as the JEI 15 extension without the recipe argument */
  public interface Display {
    /** Width of the grid, 0 for shapeless */
    default int getWidth() {
      return 0;
    }

    /** Height of the grid, 0 for shapeless */
    default int getHeight() {
      return 0;
    }

    /** Inputs used by JEI for lookups that bypass {@link #setRecipe} */
    default List<Ingredient> getInputs() {
      return List.of();
    }

    void setRecipe(IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses);

    default void onDisplayedIngredientsUpdate(List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {}

    default void drawInfo(int recipeWidth, int recipeHeight, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {}

    default void getTooltip(ITooltipBuilder tooltip, double mouseX, double mouseY) {}

    default void createRecipeExtras(IRecipeExtrasBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {}
  }

  private final Function<R, ? extends Display> factory;
  private final Map<R, Display> cache = new WeakHashMap<>();

  public CraftingExtension(Function<R, ? extends Display> factory) {
    this.factory = factory;
  }

  /** Gets the display for the given recipe, null if the factory rejected it */
  @Nullable
  private Display get(RecipeHolder<R> holder) {
    R recipe = holder.value();
    if (cache.containsKey(recipe)) {
      return cache.get(recipe);
    }
    Display display = factory.apply(recipe);
    cache.put(recipe, display);
    return display;
  }

  @Override
  public boolean isHandled(RecipeHolder<R> holder) {
    return get(holder) != null;
  }

  @Override
  public List<SlotDisplay> getIngredients(RecipeHolder<R> holder) {
    Display display = get(holder);
    return display == null ? List.of() : display.getInputs().stream().map(Ingredient::display).toList();
  }

  @Override
  public int getWidth(RecipeHolder<R> holder) {
    Display display = get(holder);
    return display == null ? 0 : display.getWidth();
  }

  @Override
  public int getHeight(RecipeHolder<R> holder) {
    Display display = get(holder);
    return display == null ? 0 : display.getHeight();
  }

  @Override
  public void setRecipe(RecipeHolder<R> holder, IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {
    Display display = get(holder);
    if (display != null) {
      display.setRecipe(builder, craftingGridHelper, focuses);
    }
  }

  @Override
  public void onDisplayedIngredientsUpdate(RecipeHolder<R> holder, List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {
    Display display = get(holder);
    if (display != null) {
      display.onDisplayedIngredientsUpdate(recipeSlots, focuses);
    }
  }

  @Override
  public void drawInfo(RecipeHolder<R> holder, int recipeWidth, int recipeHeight, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
    Display display = get(holder);
    if (display != null) {
      display.drawInfo(recipeWidth, recipeHeight, graphics, mouseX, mouseY);
    }
  }

  @Override
  public void createRecipeExtras(RecipeHolder<R> holder, IRecipeExtrasBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {
    Display display = get(holder);
    if (display != null) {
      display.createRecipeExtras(builder, craftingGridHelper, focuses);
    }
  }

  @Override
  public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<R> holder, double mouseX, double mouseY) {
    Display display = get(holder);
    if (display != null) {
      display.getTooltip(tooltip, mouseX, mouseY);
    }
  }
}
