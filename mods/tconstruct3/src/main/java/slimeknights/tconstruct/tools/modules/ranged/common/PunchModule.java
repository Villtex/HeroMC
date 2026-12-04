package slimeknights.tconstruct.tools.modules.ranged.common;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.json.LevelingValue;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.entity.ProjectileWithKnockback;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

import javax.annotation.Nullable;
import java.util.List;

/** Module implementing the punch modifier */
public record PunchModule(LevelingValue amount, ModifierCondition<IToolStackView> condition) implements ModifierModule, ProjectileLaunchModifierHook.NoShooter, ConditionalModule<IToolStackView> {
  private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.<PunchModule>defaultHooks(ModifierHooks.PROJECTILE_LAUNCH, ModifierHooks.PROJECTILE_SHOT);
  public static final RecordLoadable<PunchModule> LOADER = RecordLoadable.create(LevelingValue.LOADABLE.directField(PunchModule::amount), ModifierCondition.TOOL_FIELD, PunchModule::new);

  /** Entity data key for the knockback of vanilla arrows (1.20.1 {@code AbstractArrow#setKnockback}) */
  public static final String ARROW_KNOCKBACK = slimeknights.tconstruct.TConstruct.MOD_ID + ":punch";

  /**
   * Applies the punch knockback of an arrow after it hurt a target, as vanilla {@code AbstractArrow#doKnockback}.
   * Also covers enderference, which hurts with the arrow as direct entity.
   */
  public static void onArrowHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
    if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow && !arrow.level().isClientSide()) {
      int knockback = arrow.getPersistentData().getIntOr(ARROW_KNOCKBACK, 0);
      if (knockback > 0) {
        LivingEntity target = event.getEntity();
        double resistance = Math.max(0, 1 - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
        net.minecraft.world.phys.Vec3 push = arrow.getDeltaMovement().multiply(1, 0, 1).normalize().scale(knockback * 0.6 * resistance);
        if (push.lengthSqr() > 0) {
          target.push(push.x, 0.1, push.z);
        }
      }
    }
  }

  @Override
  public RecordLoadable<PunchModule> getLoader() {
    return LOADER;
  }

  @Override
  public List<ModuleHook<?>> getDefaultHooks() {
    return DEFAULT_HOOKS;
  }

  @Override
  public void onProjectileShoot(IToolStackView tool, ModifierEntry modifier, @Nullable LivingEntity shooter, ItemStack ammo, Projectile projectile, @Nullable AbstractArrow arrow, ModDataNBT persistentData, boolean primary) {
    if (condition.matches(tool, modifier)) {
      float amount = this.amount.compute(modifier.getEffectiveLevel());
      if (amount > 0) {
        // Port 26.3: arrows have no knockback field (punch is an enchantment effect) -> entity data, applied in onArrowHurt
        if (arrow != null) {
          arrow.getPersistentData().putInt(ARROW_KNOCKBACK, (int) amount);
        } else if (projectile instanceof ProjectileWithKnockback withKnockback) {
          withKnockback.addKnockback(amount);
        }
      }
    }
  }
}
