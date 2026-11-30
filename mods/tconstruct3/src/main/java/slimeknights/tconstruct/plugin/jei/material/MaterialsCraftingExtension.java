package slimeknights.tconstruct.plugin.jei.material;

import slimeknights.tconstruct.plugin.jei.util.CraftingExtension;
import com.google.common.collect.Streams;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.plugin.jei.MantleJEIConstants;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.recipe.material.MaterialsCraftingTableRecipe;
import slimeknights.tconstruct.library.recipe.material.ShapelessMaterialsRecipe;
import slimeknights.tconstruct.library.tools.item.IModifiableDisplay;
import slimeknights.tconstruct.library.tools.nbt.MaterialIdNBT;
import slimeknights.tconstruct.plugin.jei.util.CategoryUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Common logic for {@link ShapedMaterialsExtension} and {@link ShapelessMaterialsRecipe} */
public abstract class MaterialsCraftingExtension<T extends CraftingRecipe & MaterialsCraftingTableRecipe> implements CraftingExtension.Display {
  private static final String RESULT_SLOT = "result";

  protected final T recipe;
  private final ItemStack plainResult;
  private final List<ItemStack> result;
  /** List of slot indices matching the first part to link to the output */
  @Nullable
  private final int[] outputLink;
  /** List of slot indices matching each part */
  private final List<int[]> partSlots;

  public MaterialsCraftingExtension(T recipe) {
    this.recipe = recipe;
    this.plainResult = getPlainResult();

    // if we have just the one part, set the output to match its material
    if (recipe.getPartCount() == 1) {
      Ingredient firstPart = recipe.getParts().get(0);
      this.result = Arrays.stream(CategoryUtil.getItems(firstPart)).map(variant -> {
        ItemStack stack = plainResult.copy();
        recipe.setMaterial(stack, MaterialRecipeCache.getMaterial(variant));
        return stack;
      }).toList();
      this.outputLink = getMaterialSlots(recipe, firstPart);
      this.partSlots = List.of();
      // otherwise, use a display material. allow display tool part if it has just 1 material
    } else {
      // just set a display tool, it should never be seen
      this.result = List.of(IModifiableDisplay.getDisplayStack(plainResult));
      this.outputLink = null;
      this.partSlots = recipe.getParts().stream().map(part -> getMaterialSlots(recipe, part)).toList();
    }
  }

  /** {@return Instance of the shapeless extension, or null if the recipe is invalid for display} */
  @Nullable
  public static MaterialsCraftingExtension<ShapelessMaterialsRecipe> shapeless(ShapelessMaterialsRecipe recipe) {
    // TODO 1.21: move this to ShapelessMaterialsExtension
    List<Ingredient> parts = recipe.getParts();
    for (int i = 0; i < recipe.getPartCount(); i++) {
      if (CategoryUtil.getItems(parts.get(i)).length == 0) {
        return null;
      }
    }
    return new ShapelessMaterialsExtension(recipe);
  }

  /** 26.3: result of the recipe without materials */
  protected abstract ItemStack getPlainResult();

  /** 26.3: grid inputs of the recipe, replaces {@code CraftingRecipe#getIngredients()} (empty ingredient for blank slots) */
  protected abstract List<Ingredient> getInputIngredients();

  @Override
  public List<Ingredient> getInputs() {
    return getInputIngredients();
  }

  /** Gets the material slots for the given recipe from {@link CraftingRecipe#getIngredients()} */
  protected int[] getMaterialSlots(T recipe, Ingredient firstPart) {
    return new int[] {0};
  }

  /** Gets a modifiable list of inputs to the given recipe */
  private List<List<ItemStack>> getInputStacks() {
    // using Collectors.toList to ensure we can mutate the list
    return getInputIngredients().stream().map(ingredient -> List.of(CategoryUtil.getItems(ingredient))).collect(Collectors.toList());
  }

  /** Sets the recipe in the builder */
  public static void setRecipe(CraftingExtension.Display self, IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, Object id, List<List<ItemStack>> inputStacks, List<ItemStack> result, ItemStack plainResult, @Nullable int[] materialSlots) {
    builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(plainResult);

    // shapeless needs its width and height set, but we also want to recover those sizes, so calculate it locally
    int width = self.getWidth();
    int height = self.getHeight();
    if (width <= 0 || height <= 0) {
      width = height = CategoryUtil.getShapelessSize(inputStacks.size());
      builder.setShapeless();
    }
    List<IRecipeSlotBuilder> inputs = craftingGridHelper.createAndSetInputs(builder, inputStacks, width, height);
    IRecipeSlotBuilder output = craftingGridHelper.createAndSetOutputs(builder, result).setSlotName(RESULT_SLOT);
    if (inputs.size() != 9) {
      TConstruct.LOG.error("Failed to create focus link for {} as the layout {} is not 3x3", id, builder.getClass().getName());
    } else if (materialSlots != null) {
      // apply focus links
      int fWidth = width;
      int fHeight = height;
      builder.createFocusLink(Streams.concat(
        Stream.of(output),
        Arrays.stream(materialSlots).mapToObj(i -> inputs.get(MantleJEIConstants.getCraftingIndex(i, fWidth, fHeight)))
      ).toArray(IRecipeSlotBuilder[]::new));
    }
  }

  @Override
  public void setRecipe(IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {
    List<List<ItemStack>> inputs = getInputStacks();

    // if we have a focused tool, use it to filter the inputs to match
    // we just assume the first 9 slots are inputs to avoid needing to make a new list
    ItemStack focus = CategoryUtil.getResultItemFocus(focuses);
    // if we have an output focus, set the input slots to match
    if (!focus.isEmpty()) {
      MaterialIdNBT materials = MaterialIdNBT.from(focus);
      // loop through finding all overrides to display, but skip any that are not present on the too
      int partCount = partSlots.size();
      for (int i = 0; i < partCount; i++) {
        // find all inputs matching the material
        MaterialVariantId material = materials.getMaterial(i);
        List<ItemStack> matchingStacks = Arrays.stream(CategoryUtil.getItems(recipe.getParts().get(i)))
          .filter(stack -> material.matchesVariant(MaterialRecipeCache.getMaterial(stack)))
          .toList();
        // if filtered to empty, just display the original stacks
        // this happens if the focus has materials that are not in this recipe
        if (!matchingStacks.isEmpty()) {
          for (int slot : partSlots.get(i)) {
            inputs.set(slot, matchingStacks);
          }
        }
      }
    }
    setRecipe(this, builder, craftingGridHelper, plainResult.getItem(), inputs, result, plainResult, outputLink);
  }

  @Override
  public void onDisplayedIngredientsUpdate(List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {
    // don't care if only 1 part
    if (partSlots.size() > 1) {
      IRecipeSlotDrawable resultSlot = CategoryUtil.findSlot(recipeSlots, RESULT_SLOT);
      if (resultSlot != null) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
          width = height = CategoryUtil.getShapelessSize(getInputIngredients().size());
        }
        // find input materials and use to set the output
        List<MaterialVariantId> variants = new ArrayList<>(partSlots.size());
        for (int[] partSlot : partSlots) {
          ItemStack stack = recipeSlots.get(MantleJEIConstants.getCraftingIndex(partSlot[0], width, height)).getDisplayedItemStack().orElse(ItemStack.EMPTY);
          variants.add(MaterialRecipeCache.getMaterial(stack));
        }
        variants.addAll(recipe.getExtraMaterials());
        resultSlot.createDisplayOverrides().addItemStack(new MaterialIdNBT(variants).updateStack(plainResult.copy()));
      }
    }
  }
}
