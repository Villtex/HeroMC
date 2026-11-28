package slimeknights.tconstruct.fluids.fluids;

import net.minecraft.world.entity.LivingEntity;
import slimeknights.mantle.fluid.IInvertedFluidType;
import slimeknights.mantle.fluid.TextureFluidType;
import slimeknights.tconstruct.common.TinkerTags;

/** Fluid Type that does not affect slimes */
public class SlimeFluidType extends TextureFluidType {
  public SlimeFluidType(Properties properties) {
    super(properties);
  }

  @Override
  public boolean canDrownIn(LivingEntity entity) {
    return !entity.getType().builtInRegistryHolder().is(TinkerTags.EntityTypes.SLIMES);
  }

  /** Port 26.3: the inverted flowing texture comes from Mantle's fluid models through {@link IInvertedFluidType} */
  public static class Inverted extends SlimeFluidType implements IInvertedFluidType {
    public Inverted(Properties properties) {
      super(properties);
    }
  }
}
