package slimeknights.tconstruct.gadgets.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.utils.CustomExplosion;

import javax.annotation.Nullable;

/**
 * Explosion of EFLNs. 1.20.1 broke all blocks in a sphere (overriding the block ray casts); 26.3 keeps the block part
 * of {@link net.minecraft.world.level.ServerExplosion} private, so this is the vanilla block shape with the EFLN damage.
 */
public class EFLNExplosion extends CustomExplosion {
  public EFLNExplosion(Level world, Vec3 location, float size, @Nullable Entity entity, float damage, @Nullable DamageSource source, float knockback, boolean causesFire, BlockInteraction mode) {
    super(world, location, size, entity, null, damage, source, knockback, null, causesFire, mode);
  }
}
