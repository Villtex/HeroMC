package slimeknights.tconstruct.shared;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import slimeknights.mantle.registration.RegistryObject;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.world.block.FoliageType;

import java.util.List;
import java.util.function.Supplier;

/**
 * Port 26.3: food effects are consume effects of the {@code minecraft:consumable} component, no longer part of
 * {@link FoodProperties}. Each food of 1.20.1 is a {@link Food}: the food properties plus the consumable, built on
 * use (the effects are registry entries, so only after registration) with {@link Food#apply(Item.Properties)}.
 */
@SuppressWarnings("WeakerAccess")
public final class TinkerFood {
  private TinkerFood() {}

  /** Food properties and consumable of an item */
  public record Food(FoodProperties food, Supplier<Consumable> consumable) {
    /** Sets food and consumable on the properties */
    public Item.Properties apply(Item.Properties props) {
      return props.food(food, consumable.get());
    }

    /** Effects applied when eating (cakes apply them themselves) */
    public List<MobEffectInstance> effects() {
      return consumable.get().onConsumeEffects().stream()
        .filter(effect -> effect instanceof ApplyStatusEffectsConsumeEffect)
        .flatMap(effect -> ((ApplyStatusEffectsConsumeEffect) effect).effects().stream())
        .toList();
    }
  }

  private static FoodProperties props(int nutrition, float saturation, boolean always) {
    FoodProperties.Builder builder = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
    return (always ? builder.alwaysEdible() : builder).build();
  }

  @SafeVarargs
  private static Supplier<Consumable> consumable(boolean drink, float seconds, Supplier<MobEffectInstance>... effects) {
    return () -> {
      Consumable.Builder builder = (drink ? Consumables.defaultDrink() : Consumables.defaultFood()).consumeSeconds(seconds);
      for (Supplier<MobEffectInstance> effect : effects) {
        builder.onConsume(new ApplyStatusEffectsConsumeEffect(effect.get(), 1.0f));
      }
      return builder.build();
    };
  }

  private static Supplier<MobEffectInstance> effect(Holder<MobEffect> effect, int duration, int amplifier) {
    return () -> new MobEffectInstance(effect, duration, amplifier);
  }

  private static Supplier<MobEffectInstance> effect(RegistryObject<? extends MobEffect> effect, int duration, int amplifier) {
    return () -> new MobEffectInstance(TinkerEffects.holder(effect), duration, amplifier);
  }

  @SafeVarargs
  private static Food food(int nutrition, float saturation, boolean always, float seconds, Supplier<MobEffectInstance>... effects) {
    return new Food(props(nutrition, saturation, always), consumable(false, seconds, effects));
  }

  @SafeVarargs
  private static Food bottle(Supplier<MobEffectInstance>... effects) {
    return new Food(props(0, 0, true), consumable(true, 1.6f, effects));
  }

  /** Bacon. What more is there to say? */
  public static final Food BACON = food(4, 0.6F, false, 1.6f);

  /** Cheese is used for both the block and the ingot, eating the block returns 3 ingots */
  public static final Food CHEESE = food(3, 0.4F, false, 1.6f);

  /** For the modifier */
  public static final Food JEWELED_APPLE = food(4, 1.2F, true, 1.6f, effect(MobEffects.HASTE, 1200, 0), effect(MobEffects.RESISTANCE, 2400, 0));

  /* Cake block is set up to take food as a parameter */
  public static final Food EARTH_CAKE = food(1, 0.3f, true, 1.6f, effect(TinkerEffects.bouncy, 30 * 20, 0));
  public static final Food SKY_CAKE   = food(1, 0.2f, true, 1.6f, effect(TinkerEffects.doubleJump, 30 * 20, 0));
  public static final Food ICHOR_CAKE = food(1, 0.3f, true, 1.6f, effect(TinkerEffects.antigravity, 30 * 20, 0));
  public static final Food ENDER_CAKE = food(1, 0.4f, true, 0.8f, effect(TinkerEffects.returning, 30 * 20, 0));  // fast
  public static final Food MAGMA_CAKE = food(2, 0.2f, true, 1.6f, effect(MobEffects.FIRE_RESISTANCE, 30 * 20, 0));
  // regen is 50 ticks per half heart, so this heals 3 per slice
  public static final Food BLOOD_CAKE = food(2, 0.2f, true, 1.6f, effect(MobEffects.REGENERATION, 3 * 50, 0));

  public static final Food EARTH_BOTTLE = bottle(effect(TinkerEffects.experienced, 120 * 20, 0), effect(MobEffects.SLOWNESS, 120 * 20, 1));
  public static final Food SKY_BOTTLE   = bottle(effect(TinkerEffects.ricochet, 120 * 20, 0), effect(MobEffects.SLOWNESS, 120 * 20, 1));
  public static final Food ICHOR_BOTTLE = bottle(effect(MobEffects.LEVITATION, 10 * 20, 0), effect(MobEffects.SLOWNESS, 10 * 20, 1));
  public static final Food ENDER_BOTTLE = bottle(effect(TinkerEffects.enderference, 60 * 20, 0), effect(MobEffects.SLOWNESS, 60 * 20, 1));
  // 250 is 10 poison damage
  public static final Food VENOM_BOTTLE = bottle(effect(MobEffects.STRENGTH, 30 * 20, 0), effect(MobEffects.POISON, 250, 0));

  public static final Food MEAT_SOUP = new Food(props(8, 0.6f, false), consumable(false, 1.6f));

  /** Gets the cake for the given slime type */
  public static Food getCake(FoliageType slime) {
    return switch (slime) {
      default -> EARTH_CAKE;
      case SKY -> SKY_CAKE;
      case ICHOR -> ICHOR_CAKE;
      case BLOOD -> BLOOD_CAKE;
      case ENDER -> ENDER_CAKE;
    };
  }

  /** Gets the bottle for the given slime type */
  public static Food getBottle(SlimeType slime) {
    return switch (slime) {
      default -> EARTH_BOTTLE;
      case SKY -> SKY_BOTTLE;
      case ICHOR -> ICHOR_BOTTLE;
      case ENDER -> ENDER_BOTTLE;
    };
  }
}
