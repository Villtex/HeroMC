package slimeknights.mantle.fluid.compat;

import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.fluid.compat.IFluidHandler.FluidAction;

/** Port of Forge 1.20.1's {@code IFluidTank} (gone in NeoForge 26.3): a single fluid tank. */
public interface IFluidTank {
  FluidStack getFluid();

  int getFluidAmount();

  int getCapacity();

  boolean isFluidValid(FluidStack stack);

  int fill(FluidStack resource, FluidAction action);

  FluidStack drain(int maxDrain, FluidAction action);

  FluidStack drain(FluidStack resource, FluidAction action);
}
