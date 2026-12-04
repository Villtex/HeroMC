package slimeknights.tconstruct.fluids;

import net.minecraft.resources.Identifier;
import slimeknights.mantle.fluid.texture.FluidTextureManager;
import slimeknights.mantle.registration.object.FlowingFluidObject;

/**
 * Port 26.3: the fluid render layer comes from the fluid model ({@link FluidTextureManager#setTranslucent}), the
 * {@code fluid_container} model loader is registered in {@code LibraryClientEvents} (Teil 27f2). The potion color of
 * the potion bucket is a tint of its item definition, the potion color of the fluid stack (JEI, tanks) a stack tint.
 */
public final class FluidClientEvents {
  private FluidClientEvents() {}

  /** Called from the mod constructor on the client */
  public static void init() {
    setTranslucent(TinkerFluids.honey);
    // slime
    setTranslucent(TinkerFluids.earthSlime);
    setTranslucent(TinkerFluids.skySlime);
    setTranslucent(TinkerFluids.enderSlime);
    // molten
    setTranslucent(TinkerFluids.moltenDiamond);
    setTranslucent(TinkerFluids.moltenEmerald);
    setTranslucent(TinkerFluids.moltenGlass);
    setTranslucent(TinkerFluids.liquidSoul);
    setTranslucent(TinkerFluids.moltenSoulsteel);
    setTranslucent(TinkerFluids.moltenAmethyst);
    // potion color of the fluid stack (1.20.1 client fluid type of the potion fluid), else the texture color (magenta)
    FluidTextureManager.setStackTint(TinkerFluids.potion.getId(), slimeknights.tconstruct.fluids.fluids.PotionFluidType::getTintColor);
  }

  private static void setTranslucent(FlowingFluidObject<?> fluid) {
    Identifier id = fluid.getId();
    FluidTextureManager.setTranslucent(id);
    FluidTextureManager.setTranslucent(id.withPrefix("flowing_"));
  }
}
