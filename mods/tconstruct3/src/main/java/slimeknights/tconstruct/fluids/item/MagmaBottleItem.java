package slimeknights.tconstruct.fluids.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import slimeknights.mantle.item.ConstantFluidContainerWrapper;
import slimeknights.mantle.item.ContainerFoodItem;
import slimeknights.mantle.item.IFluidContainerItem;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.recipe.FluidValues;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Magma bottle instance, which lights the drinker on fire.
 * Port 26.3: drinking is the {@code minecraft:consumable} component, the container comes from {@link ContainerFoodItem}.
 */
public class MagmaBottleItem extends ContainerFoodItem implements IFluidContainerItem {
  private final int fireTime;
  public MagmaBottleItem(Properties props, int fireTime) {
    super(props.component(DataComponents.CONSUMABLE, Consumables.defaultDrink().build()));
    this.fireTime = fireTime;
  }

  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
    tooltip.add(Component.translatable(
      "potion.withDuration",
      Blocks.FIRE.getName(),
      StringUtil.formatTickDuration(fireTime * 20, 20f)
    ).withStyle(MobEffectCategory.HARMFUL.getTooltipFormatting()));
  }

  @Override
  public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
    living.igniteForSeconds(fireTime);
    return super.finishUsingItem(stack, level, living);
  }

  @Override
  public ResourceHandler<FluidResource> createFluidHandler(ItemStack stack, ItemAccess access) {
    return new ConstantFluidContainerWrapper(new FluidStack(TinkerFluids.magma.get(), FluidValues.BOTTLE), access);
  }
}
