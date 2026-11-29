package slimeknights.mantle.fluid.compat;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import slimeknights.mantle.fluid.compat.IFluidHandler.FluidAction;

import java.util.function.Function;

/**
 * Port: offers a 1.20.1 style item fluid handler ({@link IFluidHandlerItem}, which changes its container stack) as a
 * NeoForge 26.3 item {@link ResourceHandler}. Every call builds the old handler on a copy of the stack in the access
 * (with the full count, the old handlers scale their capacity by the stack size) and swaps the changed container back
 * through {@link ItemAccess#exchange} in the transaction.
 * Register it with {@code slimeknights.mantle.item.IFluidContainerItem}.
 */
public class ItemFluidHandlerAdapter implements ResourceHandler<FluidResource> {
  private final ItemAccess access;
  private final Function<ItemStack, IFluidHandlerItem> factory;

  public ItemFluidHandlerAdapter(ItemAccess access, Function<ItemStack, IFluidHandlerItem> factory) {
    this.access = access;
    this.factory = factory;
  }

  /** Old handler on a copy of the current stack */
  private IFluidHandlerItem handler() {
    return factory.apply(access.getResource().toStack(Math.max(1, access.getAmount())));
  }

  @Override
  public int size() {
    return access.getResource().isEmpty() ? 0 : handler().getTanks();
  }

  @Override
  public FluidResource getResource(int index) {
    if (access.getResource().isEmpty()) {
      return FluidResource.EMPTY;
    }
    return FluidResource.of(handler().getFluidInTank(index));
  }

  @Override
  public long getAmountAsLong(int index) {
    if (access.getResource().isEmpty()) {
      return 0;
    }
    return handler().getFluidInTank(index).getAmount();
  }

  @Override
  public long getCapacityAsLong(int index, FluidResource resource) {
    if (access.getResource().isEmpty()) {
      return 0;
    }
    return handler().getTankCapacity(index);
  }

  @Override
  public boolean isValid(int index, FluidResource resource) {
    return !access.getResource().isEmpty() && (resource.isEmpty() || handler().isFluidValid(index, resource.toStack(1)));
  }

  /** Puts the changed container back into the access, true if it worked */
  private boolean exchange(ItemStack container, TransactionContext transaction) {
    int count = access.getAmount();
    if (container.isEmpty()) {
      return access.extract(access.getResource(), count, transaction) == count;
    }
    ItemResource changed = ItemResource.of(container);
    if (changed.equals(access.getResource())) {
      return true;
    }
    return access.exchange(changed, count, transaction) == count;
  }

  @Override
  public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
    TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
    if (access.getAmount() == 0) {
      return 0;
    }
    IFluidHandlerItem handler = handler();
    int filled = handler.fill(resource.toStack(amount), FluidAction.EXECUTE);
    if (filled > 0 && exchange(handler.getContainer(), transaction)) {
      return filled;
    }
    return 0;
  }

  @Override
  public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
    TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
    if (access.getAmount() == 0) {
      return 0;
    }
    IFluidHandlerItem handler = handler();
    FluidStack drained = handler.drain(resource.toStack(amount), FluidAction.EXECUTE);
    if (!drained.isEmpty() && exchange(handler.getContainer(), transaction)) {
      return drained.getAmount();
    }
    return 0;
  }
}
