package slimeknights.tconstruct.library.recipe.casting;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.mantle.util.RegistryHelper;
import slimeknights.tconstruct.common.recipe.RecipeCacheInvalidator;
import slimeknights.tconstruct.common.recipe.RecipeCacheInvalidator.DuelSidedListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Lookup for items which are castable and other relevant information.
 */
public class CastingRecipeLookup {
  /** Set of all castable items */
  /** Port 26.3: castable outputs whose item is only known once their stack is built */
  private static final List<ItemOutput> PENDING = java.util.Collections.synchronizedList(new ArrayList<>());
  private static final Map<Item,Boolean> CASTABLE_ITEMS = new ConcurrentHashMap<>();
  /** List of tags that represent castable items */
  private static final List<TagKey<Item>> CASTABLE_TAGS = new ArrayList<>();
  /** Function to evaluate whether something is castable */
  private static final Function<Item,Boolean> COMPUTE_CASTABLE = item -> {
    for (TagKey<Item> tag : CASTABLE_TAGS) {
      if (RegistryHelper.contains(tag, item)) {
        return true;
      }
    }
    return false;
  };
  /** Cache invalidator */
  private static final DuelSidedListener INVALIDATOR = RecipeCacheInvalidator.addDuelSidedListener(() -> {
    CASTABLE_ITEMS.clear();
    CASTABLE_TAGS.clear();
    PENDING.clear();
  });

  private CastingRecipeLookup() {}

  /** Marks the given item as castable */
  public static void registerCastable(ItemLike item) {
    INVALIDATOR.checkClear();
    CASTABLE_ITEMS.put(item.asItem(), true);
  }

  /** Marks the given tag as castable */
  public static void registerCastable(TagKey<Item> tag) {
    INVALIDATOR.checkClear();
    CASTABLE_TAGS.add(tag);
  }

  /** Marks the given item output as castable */
  public static void registerCastable(ItemOutput output) {
    TagKey<Item> tag = output.getTag();
    if (tag != null) {
      registerCastable(tag);
    } else if (!output.isEmpty()) {
      // Port 26.3: no item stacks while recipes load, lazy outputs resolve on the first lookup
      Item item = output.getItem();
      if (item != null) {
        registerCastable(item);
      } else {
        INVALIDATOR.checkClear();
        PENDING.add(output);
      }
    }
  }

  /** Checks if the given item is castable */
  public static boolean isCastable(ItemLike item) {
    if (!PENDING.isEmpty()) {
      for (ItemOutput output : PENDING) {
        CASTABLE_ITEMS.put(output.get().getItem(), true);
      }
      PENDING.clear();
    }
    return CASTABLE_ITEMS.computeIfAbsent(item.asItem(), COMPUTE_CASTABLE);
  }
}
