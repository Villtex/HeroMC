package slimeknights.tconstruct.common.json;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * {@code tconstruct3:tag_not_empty} ({@code "registry"}, {@code "tag"}): true when the tag has entries. 1.20.1 marked it
 * for removal and the data no longer uses it (Teil 27d), but the books still do (Teil 27k: pages of armor and tools
 * that only show when their tag is filled).
 */
public record TagNotEmptyCondition(TagKey<?> tag) implements ICondition {
  public static final MapCodec<TagNotEmptyCondition> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
    Identifier.CODEC.optionalFieldOf("registry", Identifier.withDefaultNamespace("item")).forGetter(c -> c.tag.registry().identifier()),
    Identifier.CODEC.fieldOf("tag").forGetter(c -> c.tag.location())
  ).apply(inst, (registry, tag) -> new TagNotEmptyCondition(TagKey.create(ResourceKey.<Registry<Object>>createRegistryKey(registry), tag))));

  @SuppressWarnings({"unchecked", "rawtypes"})
  @Override
  public boolean test(IContext context) {
    return !context.getTag((TagKey) tag).isEmpty();
  }

  @Override
  public MapCodec<? extends ICondition> codec() {
    return CODEC;
  }

}
