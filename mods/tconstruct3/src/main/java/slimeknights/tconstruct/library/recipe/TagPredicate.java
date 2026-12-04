package slimeknights.tconstruct.library.recipe;

import net.neoforged.neoforge.fluids.FluidStack;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import slimeknights.mantle.data.loadable.common.NBTLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/** Extended implementation of {@link net.minecraft.advancements.predicates.NbtPredicate} that supports syncing over the network */
public record TagPredicate(@Nullable CompoundTag tag) implements Predicate<CompoundTag> {
  /** Loadable instance */
  public static final RecordLoadable<TagPredicate> LOADABLE = NBTLoadable.ALLOW_STRING.flatXmap(TagPredicate::new, p -> p.tag);
  /** Instance that matches any NBT */
  public static final TagPredicate ANY = new TagPredicate(null);

  @Override
  public boolean test(@Nullable CompoundTag toTest) {
    return NbtUtils.compareNbt(this.tag, toTest, true);
  }

  /** Teil 27e: matches the fluid; 26.3 fluids have components instead of NBT, see {@link #legacyTag(FluidStack)} */
  public boolean test(FluidStack fluid) {
    return tag == null || test(legacyTag(fluid));
  }

  /**
   * NBT of a fluid in the form of 1.20.1 for the predicates in the data: {@code minecraft:custom_data} at the root,
   * the potion as {@code Potion}, the bottle type of Create's potion fluid as {@code Bottle} ({@code REGULAR},
   * {@code SPLASH}, {@code LINGERING}). Tinkers' own potion fluid has no bottle type.
   */
  public static CompoundTag legacyTag(FluidStack fluid) {
    CompoundTag nbt = new CompoundTag();
    net.minecraft.world.item.component.CustomData custom = fluid.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
    if (custom != null) {
      nbt.merge(custom.copyTag());
    }
    net.minecraft.world.item.alchemy.PotionContents potion = fluid.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
    if (potion != null) {
      potion.potion().flatMap(net.minecraft.core.Holder::unwrapKey).ifPresent(key -> nbt.putString("Potion", key.identifier().toString()));
    }
    String bottle = bottleType(fluid);
    if (bottle != null) {
      nbt.putString("Bottle", bottle);
    }
    return nbt;
  }

  /** Create's bottle type component, looked up by ID so Create is not needed at compile time */
  private static final net.minecraft.resources.Identifier CREATE_BOTTLE_TYPE = net.minecraft.resources.Identifier.fromNamespaceAndPath("create", "potion_fluid_bottle_type");

  /** Bottle type of the fluid in the 1.20.1 form, or null if it has none */
  @Nullable
  private static String bottleType(FluidStack fluid) {
    net.minecraft.core.component.DataComponentType<?> type = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(CREATE_BOTTLE_TYPE);
    if (type == null) {
      return null;
    }
    return encodeName(type, fluid);
  }

  private static <T> String encodeName(net.minecraft.core.component.DataComponentType<T> type, FluidStack fluid) {
    T value = fluid.get(type);
    if (value == null) {
      return null;
    }
    if (value instanceof Enum<?> e) {
      return e.name().toUpperCase(java.util.Locale.ROOT);
    }
    com.mojang.serialization.Codec<T> codec = type.codec();
    if (codec == null) {
      return null;
    }
    return codec.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, value).result()
      .filter(tag -> tag instanceof net.minecraft.nbt.StringTag)
      .map(tag -> ((net.minecraft.nbt.StringTag) tag).value().toUpperCase(java.util.Locale.ROOT))
      .orElse(null);
  }
}
