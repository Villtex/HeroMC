package slimeknights.tconstruct.tools.modifiers.loot;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Boosts drop rates based on modifier level (Port 26.3: codec instead of the JSON serializer) */
public class ModifierBonusLootFunction extends LootItemConditionalFunction {
  public static final MapCodec<ModifierBonusLootFunction> CODEC = RecordCodecBuilder.mapCodec(inst -> commonFields(inst).and(inst.group(
    Identifier.CODEC.xmap(ModifierId::new, ModifierId::location).fieldOf("modifier").forGetter(f -> f.modifier),
    BonusFormula.MAP_CODEC.forGetter(f -> f.formula),
    Codec.BOOL.optionalFieldOf("include_base", true).forGetter(f -> f.includeBase)
  )).apply(inst, ModifierBonusLootFunction::new));

  /** Modifier ID to use for multiplier bonus */
  private final ModifierId modifier;
  /** Formula to apply */
  private final BonusFormula formula;
  /** If true, considers level 1 as bonus, if false considers level 1 as no bonus */
  private final boolean includeBase;

  protected ModifierBonusLootFunction(Optional<Holder<LootItemCondition>> conditions, ModifierId modifier, BonusFormula formula, boolean includeBase) {
    super(conditions);
    this.modifier = modifier;
    this.formula = formula;
    this.includeBase = includeBase;
  }

  @Override
  public MapCodec<ModifierBonusLootFunction> codec() {
    return CODEC;
  }

  @Override
  public Set<ContextKey<?>> getReferencedContextParams() {
    return ImmutableSet.of(LootContextParams.TOOL);
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    ItemStack tool = context.getOptional(LootContextParams.TOOL) instanceof ItemStack toolStack ? toolStack : null;
    if (tool == null) {
      return stack;
    }
    int level = ModifierUtil.getModifierLevel(tool, modifier);
    if (!includeBase) {
      level--;
    }
    if (level > 0) {
      stack.setCount(formula.calculateNewCount(context.getRandom(), stack.getCount(), level));
    }
    return stack;
  }
}
