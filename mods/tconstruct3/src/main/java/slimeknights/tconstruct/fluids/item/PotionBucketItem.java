package slimeknights.tconstruct.fluids.item;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import slimeknights.mantle.item.ConstantFluidContainerWrapper;
import slimeknights.mantle.item.IFluidContainerItem;

import java.util.function.Supplier;

/**
 * Bucket of potion fluid, drinkable. Port 26.3: drinking is the {@code minecraft:consumable} component (3x the time of
 * a bottle), the effects come from {@link PotionContents} as consume listener with 2.5x duration
 * ({@code minecraft:potion_duration_scale}), the bucket is returned through {@code minecraft:use_remainder}.
 */
public class PotionBucketItem extends PotionItem implements IFluidContainerItem {
  private final Supplier<? extends Fluid> supplier;
  public PotionBucketItem(Supplier<? extends Fluid> supplier, Properties builder) {
    super(builder
      .component(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
      .component(DataComponents.POTION_DURATION_SCALE, 2.5f)
      .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().consumeSeconds(4.8f).build())
      .usingConvertsTo(Items.BUCKET));
    this.supplier = supplier;
  }

  public Fluid getFluid() {
    return supplier.get();
  }

  @Override
  public Component getName(ItemStack stack) {
    PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    String potionName = contents.potion().map(potion -> potion.value().name()).orElse("empty");
    String bucketKey = getDescriptionId() + ".effect." + potionName;
    if (Language.getInstance().has(bucketKey)) {
      return Component.translatable(bucketKey);
    }
    // default to filling with the contents
    return Component.translatable(getDescriptionId() + ".contents", contents.getName("item.minecraft.potion.effect."));
  }

  @Override
  public ItemStack getDefaultInstance() {
    return PotionContents.createItemStack(this, Potions.AWKWARD);
  }

  @Override
  public ResourceHandler<FluidResource> createFluidHandler(ItemStack stack, ItemAccess access) {
    PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
    DataComponentPatch components = contents == null ? DataComponentPatch.EMPTY : DataComponentPatch.builder().set(DataComponents.POTION_CONTENTS, contents).build();
    return new ConstantFluidContainerWrapper(new FluidStack(getFluid(), FluidType.BUCKET_VOLUME, components), access, new ItemStack(Items.BUCKET));
  }
}
