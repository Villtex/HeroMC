package slimeknights.tconstruct.library.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import slimeknights.mantle.fluid.compat.FluidHandlers;
import slimeknights.mantle.fluid.compat.IFluidHandler;
import slimeknights.mantle.inventory.compat.IItemHandler;
import slimeknights.mantle.inventory.compat.ItemHandlers;
import slimeknights.tconstruct.library.utils.LazyOptional;

import javax.annotation.Nullable;

/**
 * Port: capability lookups of the 1.20.1 smeltery. Tinkers block entities answer with their own {@link LazyOptional}
 * (keeps the invalidation listeners of drains, ducts, faucets and fuel modules); other blocks go through NeoForge's
 * block capabilities, wrapped into an optional that is never invalidated (callers look up again on neighbor updates).
 */
public final class TinkerCapabilities {
  private TinkerCapabilities() {}

  /** 1.20.1 {@code be.getCapability(capability, side)} */
  @SuppressWarnings("unchecked")
  public static <T> LazyOptional<T> get(@Nullable BlockEntity be, Capability<T> capability, @Nullable Direction side) {
    if (be == null) {
      return LazyOptional.empty();
    }
    if (be instanceof ICapabilityBlockEntity provider) {
      return provider.getCapability(capability, side);
    }
    Level level = be.getLevel();
    if (level == null) {
      return LazyOptional.empty();
    }
    BlockPos pos = be.getBlockPos();
    if (capability == ForgeCapabilities.FLUID_HANDLER) {
      return (LazyOptional<T>) LazyOptional.ofNullable(level.getCapability(Capabilities.Fluid.BLOCK, pos, be.getBlockState(), be, side)).lazyMap(FluidHandlers::asFluidHandler);
    }
    if (capability == ForgeCapabilities.ITEM_HANDLER) {
      return (LazyOptional<T>) LazyOptional.ofNullable(level.getCapability(Capabilities.Item.BLOCK, pos, be.getBlockState(), be, side)).lazyMap(ItemHandlers::asItemHandler);
    }
    return LazyOptional.empty();
  }

  /** 1.20.1 {@code be.getCapability(capability)} */
  public static <T> LazyOptional<T> get(@Nullable BlockEntity be, Capability<T> capability) {
    return get(be, capability, null);
  }

  /** 1.20.1 {@code stack.getCapability(FLUID_HANDLER_ITEM)}: works on a copy, see {@link FluidHandlers#getItemHandler} */
  @SuppressWarnings("unchecked")
  public static <T> LazyOptional<T> get(ItemStack stack, Capability<T> capability) {
    if (capability == ForgeCapabilities.FLUID_HANDLER_ITEM) {
      return (LazyOptional<T>) FluidHandlers.getItemHandler(stack).map(LazyOptional::ofNullable).orElse(LazyOptional.empty());
    }
    return LazyOptional.empty();
  }

  /** Tells NeoForge's capability caches that the capabilities of the block entity changed */
  public static void invalidate(BlockEntity be) {
    if (be.getLevel() != null && !be.getLevel().isClientSide()) {
      be.getLevel().invalidateCapabilities(be.getBlockPos());
    }
  }

  /** Offers the fluid capability of the block entities to other mods */
  public static <B extends BlockEntity & ICapabilityBlockEntity> void registerFluid(RegisterCapabilitiesEvent event, BlockEntityType<? extends B> type) {
    event.registerBlockEntity(Capabilities.Fluid.BLOCK, type, (be, side) -> {
      IFluidHandler handler = be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
      return handler == null ? null : FluidHandlers.asResourceHandler(handler);
    });
  }

  /** Offers the item capability of the block entities to other mods */
  public static <B extends BlockEntity & ICapabilityBlockEntity> void registerItem(RegisterCapabilitiesEvent event, BlockEntityType<? extends B> type) {
    event.registerBlockEntity(Capabilities.Item.BLOCK, type, (be, side) -> {
      IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
      return handler == null ? null : ItemHandlers.asResourceHandler(handler);
    });
  }
}
