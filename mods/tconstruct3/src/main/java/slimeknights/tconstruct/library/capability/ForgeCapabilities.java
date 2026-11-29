package slimeknights.tconstruct.library.capability;

import slimeknights.mantle.fluid.compat.IFluidHandler;
import slimeknights.mantle.fluid.compat.IFluidHandlerItem;
import slimeknights.mantle.inventory.compat.IItemHandler;

/** Port: the Forge capabilities the smeltery uses, see {@link Capability} */
public final class ForgeCapabilities {
  private ForgeCapabilities() {}

  public static final Capability<IFluidHandler> FLUID_HANDLER = new Capability<>("fluid_handler");
  public static final Capability<IItemHandler> ITEM_HANDLER = new Capability<>("item_handler");
  public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM = new Capability<>("fluid_handler_item");
}
