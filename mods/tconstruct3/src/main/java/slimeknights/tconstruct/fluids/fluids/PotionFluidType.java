package slimeknights.tconstruct.fluids.fluids;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.fluid.TextureFluidType;
import slimeknights.tconstruct.fluids.TinkerFluids;

import javax.annotation.Nullable;

/**
 * Fluid type of the potion fluid. Port 26.3: the potion is the {@code minecraft:potion_contents} component of the
 * fluid stack (1.20.1 {@code Potion} NBT), the tint of the fluid by stack is set in {@code FluidClientEvents}.
 */
public class PotionFluidType extends TextureFluidType {
  public PotionFluidType(Properties properties) {
    super(properties);
  }

  /** Potion contents of the stack, empty if none */
  public static PotionContents getContents(FluidStack stack) {
    return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
  }

  @Override
  public String getDescriptionId(FluidStack stack) {
    return getContents(stack).potion().map(potion -> "item.minecraft.potion.effect." + potion.value().name()).orElse(getDescriptionId());
  }

  @Override
  public ItemStack getBucket(FluidStack fluidStack) {
    ItemStack itemStack = new ItemStack(fluidStack.getFluid().getBucket());
    itemStack.applyComponents(fluidStack.getComponentsPatch());
    return itemStack;
  }

  /** Tint of a potion fluid stack, falls back to the tint of the texture (1.20.1 client fluid type) */
  public static int getTintColor(FluidStack stack, int fallback) {
    PotionContents contents = getContents(stack);
    if (contents.customColor().isPresent()) {
      return contents.customColor().get() | 0xFF000000;
    }
    if (contents.potion().isEmpty() && !contents.customEffects().iterator().hasNext()) {
      return fallback;
    }
    return contents.getColor() | 0xFF000000;
  }

  /** Components for the given potion */
  private static DataComponentPatch components(@Nullable Holder<Potion> potion) {
    if (potion == null) {
      return DataComponentPatch.EMPTY;
    }
    return DataComponentPatch.builder().set(DataComponents.POTION_CONTENTS, new PotionContents(potion)).build();
  }

  @Nullable
  private static Holder<Potion> holder(@Nullable ResourceKey<Potion> potion) {
    return potion == null ? null : BuiltInRegistries.POTION.get(potion).orElse(null);
  }

  /** Creates a fluid stack for the given potion */
  public static FluidStack potionFluid(@Nullable ResourceKey<Potion> potion, int size) {
    return new FluidStack(TinkerFluids.potion.get(), size, components(holder(potion)));
  }

  /** Creates a fluid stack for the given potion */
  public static FluidStack potionFluid(@Nullable Holder<Potion> potion, int size) {
    return new FluidStack(TinkerFluids.potion.get(), size, components(potion));
  }

  /** Creates a potion bucket for the given potion */
  public static ItemStack potionBucket(@Nullable ResourceKey<Potion> potion) {
    return potionBucket(holder(potion));
  }

  /** Creates a potion bucket for the given potion */
  public static ItemStack potionBucket(@Nullable Holder<Potion> potion) {
    ItemStack stack = new ItemStack(TinkerFluids.potion);
    if (potion != null) {
      stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
    }
    return stack;
  }
}
