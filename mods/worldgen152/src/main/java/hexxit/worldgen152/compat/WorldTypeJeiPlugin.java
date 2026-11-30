package hexxit.worldgen152.compat;

import hexxit.worldgen152.HexxitWorldType;
import hexxit.worldgen152.WorldGen152;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Teil 27k: hides ingredients and recipe categories of namespaces that belong to the other world type
 * ({@link HexxitWorldType#exclusiveNamespace}) – Tinkers 1.4.3 outside Hexxit Legacy, Tinkers 3.12.1 in Legacy – and
 * brings them back when the world type known to the client changes.
 */
@JeiPlugin
public class WorldTypeJeiPlugin implements IModPlugin {
    private static IJeiRuntime runtime;
    private static final Map<IIngredientType<?>, List<?>> REMOVED = new LinkedHashMap<>();
    private static final List<IRecipeType<?>> HIDDEN = new ArrayList<>();
    private static boolean listening;

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(WorldGen152.MOD_ID, "world_type");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        if (!listening) {
            listening = true;
            HexxitWorldType.onClientChange(legacy -> Minecraft.getInstance().execute(WorldTypeJeiPlugin::apply));
        }
        runtime = jeiRuntime;
        REMOVED.clear();
        HIDDEN.clear();
        // only after every plugin's onRuntimeAvailable: Tinkers 3.12.1 removes modifier crystals and adds table variants,
        // filled tanks and potion fluids at runtime; hiding before that would show the added ones and re-add the
        // removed ones on the next world type change (Teil 27k)
        Minecraft.getInstance().schedule(WorldTypeJeiPlugin::apply);
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        REMOVED.clear();
        HIDDEN.clear();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void apply() {
        IJeiRuntime jei = runtime;
        if (jei == null) {
            return;
        }
        IIngredientManager ingredients = jei.getIngredientManager();
        IRecipeManager recipes = jei.getRecipeManager();
        // first undo what the last world type hid
        REMOVED.forEach((type, list) -> ingredients.addIngredientsAtRuntime((IIngredientType) type, (Collection) list));
        REMOVED.clear();
        HIDDEN.forEach(recipes::unhideRecipeCategory);
        HIDDEN.clear();
        for (IIngredientType<?> type : ingredients.getRegisteredIngredientTypes()) {
            hide(ingredients, type);
        }
        recipes.createRecipeCategoryLookup().includeHidden().get()
                .map(category -> category.getRecipeType())
                .filter(type -> HexxitWorldType.hiddenOnClient(type.getUid().getNamespace()))
                .forEach(type -> {
                    recipes.hideRecipeCategory(type);
                    HIDDEN.add(type);
                });
    }

    private static <V> void hide(IIngredientManager ingredients, IIngredientType<V> type) {
        IIngredientHelper<V> helper = ingredients.getIngredientHelper(type);
        List<V> hidden = new ArrayList<>();
        for (V ingredient : ingredients.getAllIngredients(type)) {
            Identifier id;
            try {
                id = helper.getIdentifier(ingredient);
            } catch (RuntimeException e) {
                continue;
            }
            if (HexxitWorldType.hiddenOnClient(id.getNamespace())
                    || ingredient instanceof net.minecraft.world.item.ItemStack stack && HexxitWorldType.hiddenOnClient(stack)) {
                hidden.add(ingredient);
            }
        }
        if (!hidden.isEmpty()) {
            ingredients.removeIngredientsAtRuntime(type, hidden);
            REMOVED.put(type, hidden);
        }
    }
}
