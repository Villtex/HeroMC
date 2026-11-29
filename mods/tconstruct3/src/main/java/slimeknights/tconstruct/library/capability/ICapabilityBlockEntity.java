package slimeknights.tconstruct.library.capability;

import net.minecraft.core.Direction;
import slimeknights.tconstruct.library.utils.LazyOptional;

import javax.annotation.Nullable;

/**
 * Port: block entity with the 1.20.1 capability methods. Register it for other mods with
 * {@link TinkerCapabilities#registerFluid}/{@link TinkerCapabilities#registerItem}.
 */
public interface ICapabilityBlockEntity {
  /** Capability on the given side, empty if not supported */
  <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side);

  /** Capability without a side */
  default <T> LazyOptional<T> getCapability(Capability<T> capability) {
    return getCapability(capability, null);
  }
}
