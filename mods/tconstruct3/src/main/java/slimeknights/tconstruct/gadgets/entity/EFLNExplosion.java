package slimeknights.tconstruct.gadgets.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.utils.CustomExplosion;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom explosion logic for EFLNs, more spherical and less random, plus works underwater and more control over damage amount.
 * Loosely, the distinction between this and a regular explosion is this simply breaks all blocks within range if the power is high enough.
 * A normal explosion does a bunch of ray casts from the center, and those ray casts can be interrupted by blocks with high enough resistance (such as water).
 * <p>26.3 (T5): the block list of the vanilla explosion is replaced through {@link CustomExplosion#calculateHitBlocks}.
 */
public class EFLNExplosion extends CustomExplosion {
  public EFLNExplosion(Level world, Vec3 location, float size, @Nullable Entity entity, float damage, @Nullable DamageSource source, float knockback, boolean causesFire, BlockInteraction mode) {
    super(world, location, size, entity, null, damage, source, knockback, null, causesFire, mode);
  }

  @Override
  protected List<BlockPos> calculateHitBlocks(ServerExplosion explosion, List<BlockPos> vanilla) {
    // optimization: if we are not interacting with blocks, no need to calculate blocks
    if (blockInteraction == BlockInteraction.KEEP && !fire) {
      return vanilla;
    }

    // we do a sphere of a certain radius, and check if the blockpos is inside the radius
    float radiusSq = this.radius * this.radius;
    int range = (int)this.radius + 1;
    int cx = Mth.floor(location.x);
    int cy = Mth.floor(location.y);
    int cz = Mth.floor(location.z);
    ExplosionDamageCalculator calculator = blockCalculator();

    List<BlockPos> list = new ArrayList<>();
    for (int x = -range; x < range; ++x) {
      for (int y = -range; y < range; ++y) {
        for (int z = -range; z < range; ++z) {
          int distance = x * x + y * y + z * z;
          // inside the sphere?
          if (distance <= radiusSq) {
            BlockPos blockpos = new BlockPos(cx + x, cy + y, cz + z);
            // no air blocks, nothing outside the world
            if (!level.isInWorldBounds(blockpos) || level.isEmptyBlock(blockpos)) {
              continue;
            }

            // explosion "strength" at the current position
            float strength = this.radius * (1f - distance / radiusSq);
            BlockState blockstate = level.getBlockState(blockpos);
            FluidState fluid = level.getFluidState(blockpos);
            // vanilla calculator: max of block and fluid resistance, adjusted by the source entity
            float power = calculator.getBlockExplosionResistance(explosion, level, blockpos, blockstate, fluid).orElse(0f);
            strength -= (power + 0.3F) * 0.3F;

            if (strength > 0.0F && calculator.shouldBlockExplode(explosion, level, blockpos, blockstate, strength)) {
              list.add(blockpos);
            }
          }
        }
      }
    }
    return list;
  }
}
