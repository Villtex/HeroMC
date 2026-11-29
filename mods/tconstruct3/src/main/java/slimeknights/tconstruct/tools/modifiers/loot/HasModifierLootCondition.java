package slimeknights.tconstruct.tools.modifiers.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;

/** Condition to check if a held tool has the given modifier (Port 26.3: codec) */
public record HasModifierLootCondition(ModifierId modifier) implements LootItemCondition {
  public static final MapCodec<HasModifierLootCondition> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
    Identifier.CODEC.xmap(ModifierId::new, ModifierId::location).fieldOf("modifier").forGetter(HasModifierLootCondition::modifier)
  ).apply(inst, HasModifierLootCondition::new));

  @Override
  public boolean test(LootContext context) {
    ItemStack tool = context.getOptional(LootContextParams.TOOL) instanceof ItemStack toolStack ? toolStack : null;
    return tool != null && tool.is(TinkerTags.Items.MODIFIABLE) && ModifierUtil.getModifierLevel(tool, modifier) > 0;
  }

  @Override
  public MapCodec<HasModifierLootCondition> codec() {
    return CODEC;
  }
}
