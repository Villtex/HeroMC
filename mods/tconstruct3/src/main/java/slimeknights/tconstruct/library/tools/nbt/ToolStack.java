package slimeknights.tconstruct.library.tools.nbt;

import com.google.common.collect.ImmutableSet;
import lombok.AccessLevel;
import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.modifiers.hook.build.ModifierTraitHook.TraitBuilder;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.context.ToolRebuildContext;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.definition.ToolDefinitionData;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.material.MissingMaterialsToolHook;
import slimeknights.tconstruct.library.tools.helper.TooltipUtil;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.utils.RestrictedCompoundTag;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Class handling parsing all tool related NBT
 */
public class ToolStack implements IToolStackView {
  /** Error messages for when there are not enough remaining modifiers */
  private static final String KEY_VALIDATE_SLOTS = TConstruct.makeTranslationKey("recipe", "modifier.validate_slots");

  // persistent NBT
  /** Tag for list of materials */
  public static final String TAG_MATERIALS = "tic_materials";
  /** Tag for extra arbitrary modifier data */
  public static final String TAG_PERSISTENT_MOD_DATA = "tic_persistent";
  /** Tag for recipe based modifier */
  public static final String TAG_UPGRADES = "tic_upgrades";
  /** Tag marking a tool as broken */
  public static final String TAG_BROKEN = "tic_broken";

  // volatile NBT
  /** Tag for calculated stats */
  public static final String TAG_STATS = "tic_stats";
  /** Tag for tool stat global multipliers */
  protected static final String TAG_MULTIPLIERS = "tic_multipliers";
  /** Tag for arbitrary modifier data rebuilt on stat rebuild */
  public static final String TAG_VOLATILE_MOD_DATA = "tic_volatile_data"; // TODO: consider dropping "_data" from the key for consistency
  /** Tag for merged modifiers of upgrades and traits */
  public static final String TAG_MODIFIERS = "tic_modifiers";

  // vanilla tags
  public static final String TAG_DAMAGE = "Damage";
  private static final String TAG_UNBREAKABLE = "Unbreakable";
  private static final String TAG_HIDE_FLAGS = "HideFlags";

  /** List of tags to disallow editing for the relevant modifier hooks, disallows all tags we touch. Ignores unbreakable as we only look at that tag for vanilla compat */
  private static final Set<String> RESTRICTED_TAGS = ImmutableSet.of(TAG_MATERIALS, TAG_STATS, TAG_MULTIPLIERS, TAG_PERSISTENT_MOD_DATA, TAG_VOLATILE_MOD_DATA, TAG_UPGRADES, TAG_MODIFIERS, TAG_BROKEN, TAG_DAMAGE, TAG_HIDE_FLAGS);

  /** Item representing this tool */
  @Getter
  private final Item item;
  /** Tool definition, describing part count and alike */
  @Getter
  private final ToolDefinition definition;
  /**
   * Item stack holding the data components of this tool (26.3; 1.20.1 held the NBT shared with the stack). For
   * {@link #from(ItemStack)} it is that stack, so every change is written into it right away, as before.
   */
  @Getter(AccessLevel.PROTECTED)
  private ItemStack stack;
  /** Public view of the internal NBT, to give to modifier hooks */
  private RestrictedCompoundTag restrictedNBT;

  // durability
  /** Current damage of the tool, -1 means unloaded */
  private int damage = -1;
  /** If true, tool is broken. Null means unloaded */
  @Nullable
  private Boolean broken;

  // tool data: these properties describe the tool
  /** Data object containing materials */
  @Nullable
  private MaterialNBT materials;
  /** Upgrades are modifiers that come from recipes. Abilities are included with these in NBT */
  @Nullable
  private ModifierNBT upgrades;
  /** Data object containing modifier data that persists on stat rebuild */
  @Nullable
  private ToolDataNBT persistentModData;

  // nbt cache: these values are calculated tool data
  /** Combination of modifiers from upgrades and material traits */
  @Nullable
  private ModifierNBT modifiers;
  /** Data object containing the original tool stats */
  @Nullable
  private StatsNBT stats;
  /** Data object containing stat multipliers for each stat */
  @Nullable
  private MultiplierNBT multipliers;
  /** Data object containing modifier data that is recreated when the modifier list changes */
  @Nullable
  private IModDataView volatileModData;

  /* Creating */
  private ToolStack(Item item, ToolDefinition definition, ItemStack stack) {
    this.item = item;
    this.definition = definition;
    this.stack = stack;
  }

  /**
   * Creates a new tool stack from item and a stack holding its components
   * @param item        Item instance
   * @param definition  Item tool definition
   * @param stack       Stack with the tool data components, used directly (not copied)
   * @return  Tool stack instance
   */
  public static ToolStack from(Item item, ToolDefinition definition, ItemStack stack) {
    return new ToolStack(item, definition, stack);
  }

  /**
   * Creates a tool stack from an item stack
   * @param stack    Base stack
   * @param copyNbt  If true, the components are copied from the stack
   * @return  Tool stack
   */
  private static ToolStack from(ItemStack stack, boolean copyNbt) {
    Item item = stack.getItem();
    ToolDefinition definition = item instanceof IModifiable mod
                                ? mod.getToolDefinition()
                                : ToolDefinition.EMPTY;
    if (definition == ToolDefinition.EMPTY && !copyNbt && !stack.isEmpty()) {
      switch (Config.COMMON.logInvalidToolStack.get()) {
        case STACKTRACE ->
          TConstruct.LOG.warn("Tool stack constructed using non-modifiable tool, this may cause issues as it has no tool data. Stacktrace can be disabled in config.", new Exception("Stack trace"));
        case WARNING ->
          TConstruct.LOG.warn("Tool stack constructed using non-modifiable tool, this may cause issues as it has no tool data. To debug this issue or disable the warning, use logInvalidToolStack in the config.");
      }
    }
    return from(item, definition, copyNbt ? stack.copy() : stack);
  }

  /**
   * Creates a tool stack from the given item stack, not copying NBT
   * @param stack  Stack
   * @return  Tool stack
   */
  public static ToolStack from(ItemStack stack) {
    return from(stack, false);
  }

  /**
   * Creates a tool stack from the given item stack without the warning for items that are no tools. Port (T3): for
   * item models, which also draw other items with a Tinkers item model (component {@code item_model}).
   * @param stack  Stack, not copied
   * @return  Tool stack
   */
  public static ToolStack fromRendering(ItemStack stack) {
    Item item = stack.getItem();
    return from(item, item instanceof IModifiable mod ? mod.getToolDefinition() : ToolDefinition.EMPTY, stack);
  }

  /**
   * Creates a tool stack from the given item stack, copying the NBT
   * @param stack  Stack
   * @return  Tool stack
   */
  public static ToolStack copyFrom(ItemStack stack) {
    return from(stack, true);
  }

  /**
   * Creates a new tool stack for a completely new tool
   * @param item        Item
   * @param definition  Tool definition
   * @param materials  Materials list
   * @return  Tool stack
   */
  public static ToolStack createTool(Item item, ToolDefinition definition, MaterialNBT materials) {
    ToolStack tool = from(item, definition, new ItemStack(item));
    // set cached to empty, saves a NBT lookup or two
    tool.damage = 0;
    tool.broken = false;
    tool.upgrades = ModifierNBT.EMPTY;
    // update the materials, this will also rebuild the stats
    tool.setMaterials(materials);
    return tool;
  }

  /**
   * Creates a copy of this tool to prevent modifications to the original.
   * Will copy over cached parsed NBT when possible, making this more efficient than calling {@link #copyFrom(ItemStack)}.
   * @return  Copy of this tool
   */
  public ToolStack copy() {
    ToolStack tool = from(item, definition, stack.copy());
    // copy over relevant loaded data
    tool.damage = this.damage;
    tool.broken = this.broken;
    tool.materials = this.materials;
    tool.upgrades = this.upgrades;
    tool.modifiers = this.modifiers;
    tool.stats = this.stats;
    // skipping mod data as those are mutable, so not safe to share the same instance
    return tool;
  }

  /** Clears all cached data, used with capabilities to prevent cached data from being out of sync due to external changes */
  public void clearCache() {
    this.damage = -1;
    this.broken = null;
    this.materials = null;
    this.upgrades = null;
    this.modifiers = null;
    this.stats = null;
    this.multipliers = null;
    this.volatileModData = null;
    this.persistentModData = null;
  }

  /** Updates the tool stack instance to match the given item stack */
  @Internal
  public void refreshTag(ItemStack stack) {
    this.stack = stack;
    clearCache();
  }

  /** Creates an item stack from this tool stack */
  public ItemStack createStack(int size) {
    return stack.copyWithCount(size);
  }

  /** Creates an item stack from this tool stack */
  public ItemStack createStack() {
    return createStack(1);
  }

  /**
   * Sets the tool data on the given stack
   * @param stack  Stack instance
   * @return  Stack
   */
  public ItemStack updateStack(ItemStack stack) {
    return updateStack(stack, true);
  }

  /**
   * Sets the tool data on the given stack: all components of this tool replace those of the stack
   * @param stack    Stack instance
   * @param copyNBT  If false, this tool stack writes into the given stack from now on (1.20.1 shared the NBT)
   * @return  Stack
   */
  public ItemStack updateStack(ItemStack stack, boolean copyNBT) {
    if (stack.getItem() != item) {
      throw new IllegalArgumentException("Wrong item in stack");
    }
    if (stack != this.stack) {
      copyComponents(this.stack, stack);
    }
    if (!copyNBT) {
      this.stack = stack;
    }
    return stack;
  }

  /** Replaces the component patch of {@code to} with the one of {@code from} (same item) */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void copyComponents(ItemStack from, ItemStack to) {
    DataComponentPatch patch = from.getComponentsPatch();
    // reset what the source does not change, then apply its changes
    for (DataComponentType<?> type : java.util.List.copyOf(to.getComponentsPatch().keySet())) {
      if (!patch.isPatched(type)) {
        Object prototype = to.getPrototype().get(type);
        if (prototype != null) {
          to.set((DataComponentType) type, prototype);
        } else {
          to.remove(type);
        }
      }
    }
    to.applyComponents(patch);
  }

  /** Creates a stack a copy of the given stack */
  public ItemStack copyStack(ItemStack stack) {
    return updateStack(stack.copy(), true);
  }

  /** Creates a stack a copy of the given stack with size no greater than the passed amount */
  public ItemStack copyStack(ItemStack stack, int size) {
    return updateStack(stack.copyWithCount(size), true);
  }

  /**
   * Gets a restricted view of the custom data of the tool (26.3: {@code minecraft:custom_data}, the Tinkers data are
   * components). Changes are written back into the stack.
   * @return  Custom data of the tool
   */
  public RestrictedCompoundTag getRestrictedNBT() {
    if (restrictedNBT == null) {
      CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
      restrictedNBT = new RestrictedCompoundTag(data.copyTag(), RESTRICTED_TAGS, tag -> {
        if (tag.isEmpty()) {
          stack.remove(DataComponents.CUSTOM_DATA);
        } else {
          stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
      });
    }
    return restrictedNBT;
  }

  @Override
  public boolean isSameStack(ItemStack stack) {
    // tool stacks write into their stack unless copied, so changes are mirrored
    return this.stack == stack;
  }


  /* Durability */

  /**
   * Checks if this tool is currently broken
   * @return  True if broken
   */
  @Override
  public boolean isBroken() {
    if (broken == null) {
      broken = stack.has(ToolDataComponents.BROKEN.get());
    }
    return broken;
  }

  @Override
  public boolean isUnbreakable() {
    return stack.has(DataComponents.UNBREAKABLE);
  }

  /**
   * Sets the broken state on the tool
   * @param broken  New broken value
   */
  protected void setBrokenRaw(boolean broken) {
    this.broken = broken;
    if (broken) {
      stack.set(ToolDataComponents.BROKEN.get(), Unit.INSTANCE);
    } else {
      stack.remove(ToolDataComponents.BROKEN.get());
    }
  }

  /**
   * Breaks the tool
   */
  protected void breakTool() {
    setDamage(getStats().getInt(ToolStats.DURABILITY));
  }

  /**
   * Gets damage, ignoring broken checks
   * @return  Damage ignoring broken state
   */
  protected int getDamageRaw() {
    if (damage == -1) {
      damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
    }
    return damage;
  }

  /**
   * Gets the tools current damage from NBT
   * @return  Current damage
   */
  @Override
  public int getDamage() {
    // if broken, return full damage
    int durability = getStats().getInt(ToolStats.DURABILITY);
    if (isBroken()) {
      return durability;
    }
    // ensure we never return a number larger than max
    return Math.min(getDamageRaw(), durability - 1);
  }

  /**
   * Gets the current durability remaining for this tool
   * @return  Tool durability
   */
  @Override
  public int getCurrentDurability() {
    if (isBroken()) {
      return 0;
    }
    // ensure we never return a number smaller than 0
    return Math.max(0, getStats().getInt(ToolStats.DURABILITY) - getDamageRaw());
  }

  /**
   * Sets the tools damage
   * @param  damage  New damage
   */
  @Override
  public void setDamage(int damage) {
    int durability = getStats().getInt(ToolStats.DURABILITY);
    if (damage >= durability) {
      damage = Math.max(0, durability);
      setBrokenRaw(true);
    } else {
      setBrokenRaw(false);
    }
    this.damage = damage;
    stack.set(DataComponents.DAMAGE, damage);
  }

  /* Stats */

  /**
   * Gets the tool stats if parsed, or parses from NBT if not yet parsed
   * @return stats
   */
  @Override
  public StatsNBT getStats() {
    if (stats == null) {
      stats = stack.getOrDefault(ToolDataComponents.STATS.get(), StatsNBT.EMPTY);
    }
    return stats;
  }

  /**
   * Sets the tool stats, and stores it in NBT
   * @param stats  Stats instance
   */
  protected void setStats(StatsNBT stats) {
    this.stats = stats;
    stack.set(ToolDataComponents.STATS.get(), stats);
    // vanilla durability (bar, isDamageableItem) reads max damage and damage components
    int durability = stats.getInt(ToolStats.DURABILITY);
    if (durability > 0) {
      stack.set(DataComponents.MAX_DAMAGE, durability);
      if (!stack.has(DataComponents.DAMAGE)) {
        stack.set(DataComponents.DAMAGE, 0);
      }
    } else {
      stack.remove(DataComponents.MAX_DAMAGE);
    }
    // if we no longer have enough durability, decrease the damage and mark it broken
    int newMax = getStats().getInt(ToolStats.DURABILITY);
    if (getDamageRaw() >= newMax) {
      setDamage(newMax);
    }
  }

  @Override
  public MultiplierNBT getMultipliers() {
    if (multipliers == null) {
      multipliers = stack.getOrDefault(ToolDataComponents.MULTIPLIERS.get(), MultiplierNBT.EMPTY);
    }
    return multipliers;
  }

  /**
   * Sets the tool multipliers, and stores it in NBT
   * @param multipliers  Stats instance
   */
  protected void setMultipliers(MultiplierNBT multipliers) {
    if (multipliers.getContainedStats().isEmpty()) {
      this.multipliers = MultiplierNBT.EMPTY;
      stack.remove(ToolDataComponents.MULTIPLIERS.get());
    } else {
      this.multipliers = multipliers;
      stack.set(ToolDataComponents.MULTIPLIERS.get(), multipliers);
    }
  }


  /* Materials */

  @Override
  public MaterialNBT getMaterials() {
    if (!getDefinition().hasMaterials()) {
      return MaterialNBT.EMPTY;
    }
    if (materials == null) {
      materials = stack.getOrDefault(ToolDataComponents.MATERIALS.get(), MaterialNBT.EMPTY);
    }
    return materials;
  }

  /**
   * Sets the materials without updating the tool stats
   * @param materials  New materials
   */
  protected void setMaterialsRaw(MaterialNBT materials) {
    this.materials = materials;
    if (materials == MaterialNBT.EMPTY) {
      stack.remove(ToolDataComponents.MATERIALS.get());
    } else {
      stack.set(ToolDataComponents.MATERIALS.get(), materials);
    }
  }

  /**
   * Sets the materials on this tool stack, updating tool stats
   * @param materials  New materials NBT
   */
  public void setMaterials(MaterialNBT materials) {
    setMaterialsRaw(materials);
    rebuildStats();
  }

  /**
   * Replaces the material at the given index
   * @param index        Index to replace
   * @param replacement  New material
   * @throws IndexOutOfBoundsException  If the index is invalid
   */
  public void replaceMaterial(int index, MaterialVariant replacement) {
    setMaterials(getMaterials().replaceMaterial(index, replacement));
  }

  /**
   * Replaces the material at the given index
   * @param index        Index to replace
   * @param replacement  New material
   * @throws IndexOutOfBoundsException  If the index is invalid
   */
  public void replaceMaterial(int index, MaterialVariantId replacement) {
    setMaterials(getMaterials().replaceMaterial(index, replacement));
  }


  /* Modifiers */

  /**
   * Gets a list of modifiers added from recipes.
   * In general you should use {@link #getModifiers()} when performing modifier actions to include traits.
   * @return  Recipe modifier list
   */
  @Override
  public ModifierNBT getUpgrades() {
    if (upgrades == null) {
      upgrades = stack.getOrDefault(ToolDataComponents.UPGRADES.get(), ModifierNBT.EMPTY);
    }
    return upgrades;
  }

  /**
   * Updates the upgrades list on the tool
   * @param modifiers  New upgrades
   */
  public void setUpgrades(ModifierNBT modifiers) {
    this.upgrades = modifiers;
    stack.set(ToolDataComponents.UPGRADES.get(), modifiers);
    rebuildStats();
  }

  /**
   * Adds a single modifier to this tool
   * @param modifier  Modifier to add
   * @param level     Level to add
   */
  public void addModifier(ModifierId modifier, int level) {
    if (level <= 0) {
      throw new IllegalArgumentException("Invalid level, must be above 0");
    }
    setUpgrades(getUpgrades().withModifier(modifier, level));
  }

  /**
   * Adds a single modifier to this tool
   * @param modifier  Modifier to add
   * @param amount    Amount to add
   * @param needed    Amount needed for a full level
   */
  public void addModifierAmount(ModifierId modifier, int amount, int needed) {
    if (needed <= 0) {
      throw new IllegalArgumentException("Invalid needed, must be above 0");
    }
    if (amount > 0) {
      setUpgrades(getUpgrades().addAmount(modifier, amount, needed));
    }
  }

  /**
   * Removes a single modifier to this tool
   * @param modifier  Modifier to remove
   * @param level     Level to remove
   */
  public void removeModifier(ModifierId modifier, int level) {
    if (level <= 0) {
      throw new IllegalArgumentException("Invalid level, must be above 0");
    }
    ModifierNBT newModifiers = getUpgrades().withoutModifier(modifier, level);
    this.upgrades = newModifiers;
    stack.set(ToolDataComponents.UPGRADES.get(), newModifiers);
    rebuildStats();
  }

  @Override
  public ModifierNBT getModifiers() {
    if (modifiers == null) {
      modifiers = stack.getOrDefault(ToolDataComponents.MODIFIERS.get(), ModifierNBT.EMPTY);
    }
    return modifiers;
  }

  /**
   * Updates the list of all modifiers in NBT, called in {@link #rebuildStats()}
   * @param modifiers  New modifiers
   */
  protected void setModifiers(ModifierNBT modifiers) {
    this.modifiers = modifiers;
    stack.set(ToolDataComponents.MODIFIERS.get(), modifiers);
  }


  /* Data */

  @Override
  public ToolDataNBT getPersistentData() {
    if (persistentModData == null) {
      // 26.3: a copy of the component, written back after every change
      CompoundTag tag = stack.get(ToolDataComponents.PERSISTENT_DATA.get());
      ToolDataNBT data = ToolDataNBT.readFromNBT(tag == null ? new CompoundTag() : tag.copy());
      data.setChangeListener(() -> {
        CompoundTag copy = data.getCopy();
        if (copy.isEmpty()) {
          stack.remove(ToolDataComponents.PERSISTENT_DATA.get());
        } else {
          stack.set(ToolDataComponents.PERSISTENT_DATA.get(), copy);
        }
      });
      persistentModData = data;
    }
    return persistentModData;
  }

  @Override
  public IModDataView getVolatileData() {
    if (volatileModData == null) {
      CompoundTag tag = stack.get(ToolDataComponents.VOLATILE_DATA.get());
      volatileModData = tag == null ? IModDataView.EMPTY : ToolDataNBT.readFromNBT(tag.copy());
    }
    return volatileModData;
  }

  /** Volatile flag of {@code ModifiableArmorItem#ELYTRA} */
  private static final net.minecraft.resources.Identifier ELYTRA_FLAG = slimeknights.tconstruct.TConstruct.getResource("elyta");

  protected void setVolatileModData(ToolDataNBT modData) {
    CompoundTag data = modData.getData();
    if (data.isEmpty()) {
      volatileModData = IModDataView.EMPTY;
      stack.remove(ToolDataComponents.VOLATILE_DATA.get());
    } else {
      volatileModData = modData;
      stack.set(ToolDataComponents.VOLATILE_DATA.get(), data.copy());
    }
    // Port 26.3: the rarity is a component (1.20.1 Item#getRarity read the volatile data)
    if (stack.getItem() instanceof IModifiable) {
      int rarity = data.getIntOr(slimeknights.tconstruct.library.modifiers.modules.build.RarityModule.RARITY.toString(), 0);
      net.minecraft.world.item.Rarity[] values = net.minecraft.world.item.Rarity.values();
      stack.set(DataComponents.RARITY, values[net.minecraft.util.Mth.clamp(rarity, 0, values.length - 1)]);
    }
    // Port 26.3: elytra flight is the glider component (1.20.1 ModifiableArmorItem#canElytraFly), only on chestplates
    net.minecraft.world.item.equipment.Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
    if (stack.getItem() instanceof IModifiable && equippable != null && equippable.slot() == net.minecraft.world.entity.EquipmentSlot.CHEST) {
      if (data.getBooleanOr(ELYTRA_FLAG.toString(), false) && !isBroken()) {
        stack.set(DataComponents.GLIDER, net.minecraft.util.Unit.INSTANCE);
      } else {
        stack.remove(DataComponents.GLIDER);
      }
    }
  }


  /* Utilities */

  @Nullable
  public Component tryValidate() {
    // first check slot counts
    for (SlotType slotType : SlotType.getAllSlotTypes()) {
      if (getFreeSlots(slotType) < 0) {
        return Component.translatable(KEY_VALIDATE_SLOTS, slotType.getDisplayName());
      }
    }
    // next, ensure modifiers validate
    Component result;
    for (ModifierEntry entry : getModifiers()) {
      result = entry.getHook(ModifierHooks.VALIDATE).validate(this, entry);
      if (result != null) {
        return result;
      }
    }
    // some validations should only run if the modifier was crafted on the tool
    for (ModifierEntry entry : getUpgrades()) {
      result = entry.getHook(ModifierHooks.VALIDATE_UPGRADE).validate(this, entry);
      if (result != null) {
        return result;
      }
    }
    return null;
  }

  /** Called on inventory tick to ensure the tool has all required data including materials and starting slots, prevents tools with no stats from existing */
  public void ensureHasData() {
    // if we try initializing before datapacks load we will get garbage data
    if (definition.isDataLoaded()) {
      // check if missing materials; either means we have none or too few
      MissingMaterialsToolHook missingMaterials = definition.getHook(ToolHooks.MISSING_MATERIALS);
      MaterialNBT storedMaterials = stack.get(ToolDataComponents.MATERIALS.get());
      boolean needsMaterials = definition.hasMaterials() && (storedMaterials == null || missingMaterials.needsMaterials(definition, storedMaterials.size()));
      // build data if we either lack data (signified by no stats) or we lack materials but expect them
      if (needsMaterials || !isInitialized(stack)) {
        // randomize materials if missing
        if (needsMaterials) {
          setMaterialsRaw(missingMaterials.fillMaterials(definition, getMaterials(), RandomSource.create()));
        }
        rebuildStats();
      }
    }
  }

  /**
   * Recalculates any relevant cached data. Called after either the materials or modifiers list changes
   */
  public void rebuildStats() {
    // quick safety checks: to rebuild stats we need
    // * tool definition (contains stats and traits)
    // * material registry (to fetch material stats and traits)
    // * modifier registry (run relevant modifier hooks)
    // * item tags (control tool behaviors in various places)
    // if any of these are missing, attempting to rebuild stats may corrupt the tool's state (persistent data, damage, broken)
    if (!definition.isDataLoaded() || !MaterialRegistry.isFullyLoaded() || !ModifierManager.INSTANCE.isDynamicModifiersLoaded() || !TinkerTags.isTagsLoaded()) {
      return;
    }

    // add tool slots to volatile data, ensures it is there even from an empty tool, and properly updates on datapack update
    ToolDefinitionData toolData = getDefinitionData();

    // first, determine the list of modifiers, this is done in a couple stages
    // we start by cloning upgrades and adding tool traits and material traits
    MaterialNBT materials = getMaterials();
    ModifierNBT.Builder modBuilder = ModifierNBT.builder();
    modBuilder.add(getUpgrades());
    toolData.getHook(ToolHooks.TOOL_TRAITS).addTraits(definition, materials, modBuilder);
    ModifierNBT beforeTraits = modBuilder.build();

    // temporary context while we add modifier traits, will recreate if we have modifiers
    // clear out volatile data, mostly affects the volatile data hook
    ToolRebuildContext context = new ToolRebuildContext(item, definition, materials, getUpgrades(), beforeTraits, getPersistentData());

    // if we have modifiers, apply modifier traits, saves creating some builders if empty
    List<ModifierEntry> modifierList = Collections.emptyList();
    if (beforeTraits.isEmpty()) {
      // if no modifiers, just clear modifiers
      setModifiers(ModifierNBT.EMPTY);
    } else {
      modBuilder = ModifierNBT.builder();
      TraitBuilder traitBuilder = new TraitBuilder(context, modBuilder);
      traitBuilder.add(beforeTraits);

      // set the final modifier list on the tool
      ModifierNBT allMods = modBuilder.build();
      setModifiers(allMods);
      modifierList = allMods.getModifiers();
      // context for further modifier hooks
      context = context.withModifiers(allMods);
    }

    // build volatile data first, it's a parameter to the other hooks
    ToolDataNBT volatileData = new ToolDataNBT();
    toolData.getHook(ToolHooks.VOLATILE_DATA).addVolatileData(context, volatileData);
    for (ModifierEntry entry : modifierList) {
      entry.getHook(ModifierHooks.VOLATILE_DATA).addVolatileData(context, entry, volatileData);
    }
    setVolatileModData(volatileData);

    // regular stats last so we can include volatile data
    ModifierStatsBuilder statBuilder = ModifierStatsBuilder.builder();
    toolData.getHook(ToolHooks.TOOL_STATS).addToolStats(context, statBuilder);
    for (ModifierEntry entry : modifierList) {
      entry.getHook(ModifierHooks.TOOL_STATS).addToolStats(context, entry, statBuilder);
    }
    setStats(statBuilder.build());
    setMultipliers(statBuilder.buildMultipliers());

    // finally, update raw data, called last to make the parameters more convenient mostly, plus no other hooks should be responding to this data
    for (ModifierEntry entry : modifierList) {
      entry.getHook(ModifierHooks.RAW_DATA).addRawData(this, entry, getRestrictedNBT());
    }
  }


  /* Static helpers */

  public static boolean isInitialized(ItemStack stack) {
    return stack.has(ToolDataComponents.STATS.get());
  }

  public static void ensureInitialized(ItemStack stack) {
    if (stack.getItem() instanceof IModifiable modifiable) {
      ensureInitialized(stack, modifiable.getToolDefinition());
    }
  }

  public static void ensureInitialized(ItemStack stack, ToolDefinition toolDefinition) {
    // must be loaded
    if (!toolDefinition.isDataLoaded()) {
      return;
    }
    // already initialized? nothing to do
    if (isInitialized(stack)) {
      return;
    }
    // time to initialize
    ToolStack.from(stack).ensureHasData();
  }

  /** Resolves material redirects and rebuilds the stats (1.20.1 {@code verifyTagAfterLoad} of the tool item) */
  public static void verifyTag(ItemStack stack, ToolDefinition definition) {
    // display tools are never used, do nothing for them
    if (stack.has(ToolDataComponents.DISPLAY.get())) {
      return;
    }

    // resolve all material redirects
    MaterialNBT materials = stack.get(ToolDataComponents.MATERIALS.get());
    boolean hasMaterials = MaterialRegistry.isFullyLoaded() && materials != null;
    if (hasMaterials) {
      MaterialIdNBT stored = MaterialIdNBT.readFromNBT(materials.serializeToNBT());
      MaterialIdNBT resolved = stored.resolveRedirects();
      if (resolved != stored) {
        stack.set(ToolDataComponents.MATERIALS.get(), MaterialNBT.readFromNBT(resolved.serializeToNBT()));
      }
    }
    // only rebuild stats if we either have materials, or we don't need materials
    if (definition.isDataLoaded() && (hasMaterials || !definition.hasMaterials())) {
      ToolStack.from(stack.getItem(), definition, stack).rebuildStats();
    }
  }
}
