package slimeknights.tconstruct.shared;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import slimeknights.mantle.registration.RegistryObject;
import slimeknights.mantle.registration.deferred.PotionDeferredRegister;
import slimeknights.mantle.registration.deferred.PotionDeferredRegister.PotionType;
import slimeknights.mantle.registration.object.EnumObject;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerEffect;
import slimeknights.tconstruct.common.TinkerModule;
import slimeknights.tconstruct.library.utils.AttributeIds;
import slimeknights.tconstruct.shared.effect.AntigravityEffect;
import slimeknights.tconstruct.shared.effect.ReturningEffect;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Handles registration for all status effects and potions in the mod.
 * Teil 27h: the effects of the modifiers (bleeding, magnetic, self destructing, repulsive) are registered here again; brewing needs the congealed slime of Teil 27j (TODO 27j).
 */
public final class TinkerEffects extends TinkerModule {
  private static final PotionDeferredRegister POTIONS = new PotionDeferredRegister(TConstruct.MOD_ID);

  private static Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute(RegistryObject<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
    return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute.get());
  }

  private static Identifier id(String uuid) {
    return AttributeIds.of(UUID.fromString(uuid));
  }

  // slimy potions
  public static final RegistryObject<TinkerEffect> experienced = MOB_EFFECTS.register("experienced", () -> new TinkerEffect(MobEffectCategory.BENEFICIAL, 0x82c873, true).addAttributeModifier(attribute(TinkerAttributes.EXPERIENCE_MULTIPLIER), id("ccffb654-9988-451e-9539-f74934274df1"), 0.25f, Operation.ADD_MULTIPLIED_BASE));
  public static final RegistryObject<TinkerEffect> ricochet = MOB_EFFECTS.register("ricochet", () -> new TinkerEffect(MobEffectCategory.NEUTRAL, 0x01cbcd, true).addAttributeModifier(attribute(TinkerAttributes.KNOCKBACK_MULTIPLIER), id("58a4bc13-366f-4f76-82f5-705451498c24"), 0.5f, Operation.ADD_MULTIPLIED_BASE));
  public static final RegistryObject<TinkerEffect> enderference = MOB_EFFECTS.register("enderference", () -> new TinkerEffect(MobEffectCategory.HARMFUL, 0xD37CFF, true));
  /** Projectile persistent data key to allow ranged modifiers to hit endermen. */
  public static final Identifier ENDERFERENCE_KEY = TConstruct.getResource("enderference");

  // slimy cakes
  public static final RegistryObject<TinkerEffect> bouncy = MOB_EFFECTS.register("bouncy", () -> new TinkerEffect(MobEffectCategory.BENEFICIAL, 0x71AC63, true).addAttributeModifier(attribute(TinkerAttributes.BOUNCY), id("5de036ed-bc47-4965-9348-64c3ab5c8ae8"), 1, Operation.ADD_VALUE));
  public static final RegistryObject<TinkerEffect> doubleJump = MOB_EFFECTS.register("double_jump", () -> new TinkerEffect(MobEffectCategory.BENEFICIAL, 0xA99B87, true).addAttributeModifier(attribute(TinkerAttributes.JUMP_COUNT), id("9863601a-9d4a-4708-b348-4bf9fe6c0bbd"), 1, Operation.ADD_VALUE));
  public static final RegistryObject<AntigravityEffect> antigravity = MOB_EFFECTS.register("antigravity", AntigravityEffect::new);
  public static final RegistryObject<ReturningEffect> returning = MOB_EFFECTS.register("returning", ReturningEffect::new);

  // modifier effects (Teil 27h)
  public static final RegistryObject<slimeknights.tconstruct.tools.modifiers.effect.BleedingEffect> bleeding = MOB_EFFECTS.register("bleeding", slimeknights.tconstruct.tools.modifiers.effect.BleedingEffect::new);
  public static final RegistryObject<slimeknights.tconstruct.tools.modifiers.effect.MagneticEffect> magnetic = MOB_EFFECTS.register("magnetic", slimeknights.tconstruct.tools.modifiers.effect.MagneticEffect::new);
  public static final RegistryObject<TinkerEffect> selfDestructing = MOB_EFFECTS.register("self_destructing", slimeknights.tconstruct.tools.modifiers.traits.skull.SelfDestructiveModifier.SelfDestructiveEffect::new);
  public static final RegistryObject<slimeknights.tconstruct.tools.modifiers.effect.RepulsiveEffect> repulsive = MOB_EFFECTS.register("repulsive", slimeknights.tconstruct.tools.modifiers.effect.RepulsiveEffect::new);
  public static final RegistryObject<TinkerEffect> pierce = MOB_EFFECTS.register("pierce", () -> new TinkerEffect(MobEffectCategory.HARMFUL, 0xD1D37A, true).addAttributeModifier(Attributes.ARMOR, id("cd45be7c-c86f-4a7e-813b-42a44a054f44"), -1, Operation.ADD_VALUE));
  // damage boost
  public static final RegistryObject<TinkerEffect> conductive = MOB_EFFECTS.register("conductive", () -> new TinkerEffect(MobEffectCategory.HARMFUL, 0xF2D500, true));
  public static final RegistryObject<TinkerEffect> venom = MOB_EFFECTS.register("venom", () -> new TinkerEffect(MobEffectCategory.HARMFUL, 0xA2935E, true));

  // potions
  public static final EnumObject<PotionType,Potion> experiencedPotion = POTIONS.registerTypes(experienced).withStrong().withLong().build();
  public static final EnumObject<PotionType,Potion> ricochetPotion = POTIONS.registerTypes(ricochet).withStrong().withLong().build();
  public static final EnumObject<PotionType,Potion> levitationPotion = POTIONS.registerTypes("levitation", () -> MobEffects.LEVITATION.value(), 15 * 20, 0).withStrong().withLong(40 * 20, 0).build();
  public static final EnumObject<PotionType,Potion> enderferencePotion = POTIONS.registerTypes(enderference, 90 * 20, 0).withLong().build();

  public TinkerEffects(IEventBus modBus) {
    POTIONS.register(modBus);
  }

  /** Holder of an effect, for {@link LivingEntity#hasEffect(Holder)} */
  public static Holder<MobEffect> holder(RegistryObject<? extends MobEffect> effect) {
    return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.get());
  }

  /** Checks if the given entity can be hit considering enderman enderference */
  public static boolean canHitWithProjectile(@Nullable LivingEntity living) {
    return living == null || living.getType() != EntityTypes.ENDERMAN || living.hasEffect(holder(enderference));
  }

  /** Checks if the given entity needs special casing for enderference */
  public static boolean needsEnderferenceOverride(@Nullable Entity entity) {
    return entity instanceof LivingEntity living && needsEnderferenceOverride(living);
  }

  /** Checks if the given entity needs special casing for enderference */
  public static boolean needsEnderferenceOverride(@Nullable LivingEntity living) {
    return living != null && living.getType() == EntityTypes.ENDERMAN && living.hasEffect(holder(enderference));
  }
}
