package slimeknights.tconstruct.world.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.events.teleport.EnderSlimeTeleportEvent;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.utils.TeleportHelper;
import slimeknights.tconstruct.library.utils.TeleportHelper.ITeleportEventFactory;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.world.TinkerWorld;

public class EnderSlimeEntity extends TravelersPlateSlimeEntity {
  /** Predicate for this ender slime to allow teleporting */
  private final ITeleportEventFactory teleportPredicate = (entity, x, y, z) -> new EnderSlimeTeleportEvent(entity, x, y, z, this);

  public EnderSlimeEntity(EntityType<? extends EnderSlimeEntity> type, Level worldIn) {
    super(type, worldIn);
  }

  @Override
  protected ParticleOptions getParticleType() {
    return TinkerWorld.enderSlimeParticle.get();
  }

  /** 26.3: doEnchantDamageEffects is gone, copy of {@code AbstractCubeMob#dealDamage} that teleports the target after a hit */
  @Override
  protected void dealDamage(LivingEntity target) {
    if (this.level() instanceof net.minecraft.server.level.ServerLevel level && this.isAlive() && this.doTeamsAllowDamage(target)
        && this.isWithinMeleeAttackRange(target) && this.hasLineOfSight(target)) {
      DamageSource damageSource = this.damageSources().mobAttack(this);
      if (target.hurtServer(level, damageSource, this.getAttackDamage())) {
        this.playSound(net.minecraft.sounds.SoundEvents.SLIME_ATTACK, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
        net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(level, target, damageSource);
        TeleportHelper.randomNearbyTeleport(target, teleportPredicate);
      }
    }
  }

  @Override
  protected void actuallyHurt(net.minecraft.server.level.ServerLevel serverLevel, DamageSource damageSrc, float damageAmount) {
    float oldHealth = getHealth();
    super.actuallyHurt(serverLevel, damageSrc, damageAmount);
    if (isAlive() && getHealth() < oldHealth) {
      TeleportHelper.randomNearbyTeleport(this, teleportPredicate);
    }
  }

  @Override
  protected MaterialId getPlating() {
    return MaterialIds.knightmetal;
  }
}
