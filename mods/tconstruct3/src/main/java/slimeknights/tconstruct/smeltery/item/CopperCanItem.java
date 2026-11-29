package slimeknights.tconstruct.smeltery.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import slimeknights.mantle.fluid.compat.ItemFluidHandlerAdapter;
import slimeknights.mantle.item.IFluidContainerItem;
import slimeknights.tconstruct.library.tools.nbt.ToolDataComponents;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.recipe.FluidValues;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Fluid container holding 1 ingot of fluid
 */
public class CopperCanItem extends slimeknights.mantle.item.TooltipItem implements IFluidContainerItem {
  private static final String TAG_FLUID = "fluid";
  private static final String TAG_FLUID_TAG = "fluid_tag";

  public CopperCanItem(Properties properties) {
    super(properties);
  }

  @Override
  public ResourceHandler<FluidResource> createFluidHandler(ItemStack stack, ItemAccess access) {
    return new ItemFluidHandlerAdapter(access, CopperCanFluidHandler::new);
  }

  /** Port 26.3: filled containers leave the empty container in crafting (1.20.1 getCraftingRemainingItem) */
  @Nullable
  @Override
  public net.minecraft.world.item.ItemStackTemplate getCraftingRemainder(net.minecraft.world.item.ItemInstance stack) {
    return stack.getOrDefault(slimeknights.tconstruct.library.tools.nbt.ToolDataComponents.TANK.get(), net.neoforged.neoforge.fluids.SimpleFluidContent.EMPTY).getFluid() != Fluids.EMPTY ? new net.minecraft.world.item.ItemStackTemplate(this) : super.getCraftingRemainder(stack);
  }

  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flag) {
    Fluid fluid = getFluid(stack);
    if (fluid != Fluids.EMPTY) {
      MutableComponent text = getFluid(stack, FluidValues.INGOT).getHoverName().plainCopy();
      tooltip.add(Component.translatable(this.getDescriptionId() + ".contents", text).withStyle(ChatFormatting.GRAY));
      if (flag.isAdvanced()) {
        tooltip.add(Component.translatable(TankItem.FLUID_ID, Loadables.FLUID.getKey(fluid)).withStyle(ChatFormatting.DARK_GRAY));
      }
    } else {
      tooltip.add(Component.translatable(this.getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
  }

  /* Port 26.3: the fluid is the item component tconstruct3:tank (amount one ingot), 1.20.1 NBT fluid + fluid_tag */

  /** Removes the fluid from the given stack */
  public static void removeFluid(ItemStack stack) {
    stack.remove(ToolDataComponents.TANK.get());
  }

  /** Sets the fluid on the given stack */
  public static ItemStack setFluid(ItemStack stack, Identifier fluid) {
    Fluid value = BuiltInRegistries.FLUID.getValue(fluid);
    return setFluid(stack, new FluidStack(value, FluidValues.INGOT));
  }

  /** Sets the fluid on the given stack */
  public static ItemStack setFluid(ItemStack stack, FluidStack fluid) {
    if (fluid.isEmpty() || fluid.getFluid() == Fluids.EMPTY) {
      removeFluid(stack);
    } else {
      stack.set(ToolDataComponents.TANK.get(), SimpleFluidContent.copyOf(fluid.copyWithAmount(FluidValues.INGOT)));
    }
    return stack;
  }

  /** Gets the fluid from the given stack */
  public static Fluid getFluid(ItemStack stack) {
    return stack.getOrDefault(ToolDataComponents.TANK.get(), SimpleFluidContent.EMPTY).getFluid();
  }

  /** Gets the fluid with its components and the given amount, empty if none */
  public static FluidStack getFluid(ItemStack stack, int amount) {
    FluidStack fluid = stack.getOrDefault(ToolDataComponents.TANK.get(), SimpleFluidContent.EMPTY).copy();
    return fluid.isEmpty() ? FluidStack.EMPTY : fluid.copyWithAmount(amount);
  }

  /** Adds filled variants of the copper can to the given consumer */
  @SuppressWarnings("deprecation")
  public static void addFilledVariants(Consumer<ItemStack> output) {
    BuiltInRegistries.FLUID.listElements().filter(holder -> {
      Fluid fluid = holder.value();
      return fluid.isSource(fluid.defaultFluidState()) && !holder.is(TinkerTags.Fluids.HIDE_IN_CREATIVE_TANKS);
    }).forEachOrdered(holder -> {
      output.accept(CopperCanItem.setFluid(new ItemStack(TinkerSmeltery.copperCan), holder.key().identifier()));
    });
  }

  /**
   * Gets a string variant name for the given stack
   * @param stack  Stack instance to check
   * @return  String variant name
   */
  public static String getSubtype(ItemStack stack) {
    Fluid fluid = getFluid(stack);
    return fluid == Fluids.EMPTY ? "" : BuiltInRegistries.FLUID.getKey(fluid).toString();
  }
}
