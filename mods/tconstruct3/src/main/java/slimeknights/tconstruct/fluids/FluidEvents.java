package slimeknights.tconstruct.fluids;

import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import slimeknights.mantle.item.ConstantFluidContainerWrapper;

/**
 * Port 26.3: 1.20.1 handled two Forge events here. The furnace fuel of the blazing blood bucket is now the data map
 * {@code neoforge:furnace_fuels} (resources, with the world type condition); the powdered snow bucket fluid handler is
 * an item capability.
 */
public final class FluidEvents {
  private FluidEvents() {}

  public static void init(IEventBus modBus) {
    modBus.addListener(RegisterCapabilitiesEvent.class, FluidEvents::registerCapabilities);
  }

  private static void registerCapabilities(RegisterCapabilitiesEvent event) {
    event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new ConstantFluidContainerWrapper(new FluidStack(TinkerFluids.powderedSnow.get(), FluidType.BUCKET_VOLUME), access, Items.BUCKET.getDefaultInstance()), Items.POWDER_SNOW_BUCKET);
  }
}
