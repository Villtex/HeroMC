package slimeknights.tconstruct.tools.modifiers.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.Optional;

/**
 * The three formulas of {@code minecraft:apply_bonus} for the Tinkers bonus functions.
 * <p>Port 26.3: {@code ApplyBonusCount.Formula} is private, so the formulas are repeated here with the same JSON
 * ({@code "formula"} and optional {@code "parameters"} with {@code extra}/{@code probability} or {@code bonusMultiplier}).
 */
public record BonusFormula(Identifier type, int extra, float probability, int bonusMultiplier) {
  public static final Identifier ORE_DROPS = Identifier.withDefaultNamespace("ore_drops");
  public static final Identifier BINOMIAL = Identifier.withDefaultNamespace("binomial_with_bonus_count");
  public static final Identifier UNIFORM = Identifier.withDefaultNamespace("uniform_bonus_count");

  private record Parameters(int extra, float probability, int bonusMultiplier) {
    static final Codec<Parameters> CODEC = RecordCodecBuilder.create(inst -> inst.group(
      Codec.INT.optionalFieldOf("extra", 0).forGetter(Parameters::extra),
      Codec.FLOAT.optionalFieldOf("probability", 0f).forGetter(Parameters::probability),
      Codec.INT.optionalFieldOf("bonusMultiplier", 1).forGetter(Parameters::bonusMultiplier)
    ).apply(inst, Parameters::new));
  }

  /** Fields {@code formula} and {@code parameters} */
  public static final MapCodec<BonusFormula> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
    Identifier.CODEC.validate(id -> id.equals(ORE_DROPS) || id.equals(BINOMIAL) || id.equals(UNIFORM)
      ? com.mojang.serialization.DataResult.success(id) : com.mojang.serialization.DataResult.error(() -> "Invalid formula id: " + id))
      .fieldOf("formula").forGetter(BonusFormula::type),
    Parameters.CODEC.optionalFieldOf("parameters").forGetter(f -> f.type.equals(ORE_DROPS) ? Optional.empty() : Optional.of(new Parameters(f.extra, f.probability, f.bonusMultiplier)))
  ).apply(inst, (type, params) -> {
    Parameters p = params.orElse(new Parameters(0, 0, 1));
    return new BonusFormula(type, p.extra(), p.probability(), p.bonusMultiplier());
  }));

  public static BonusFormula oreDrops() {
    return new BonusFormula(ORE_DROPS, 0, 0, 1);
  }

  /** Same results as the vanilla formulas */
  public int calculateNewCount(RandomSource random, int count, int level) {
    if (type.equals(BINOMIAL)) {
      for (int i = 0; i < level + extra; i++) {
        if (random.nextFloat() < probability) {
          count++;
        }
      }
      return count;
    }
    if (type.equals(UNIFORM)) {
      return count + random.nextInt(bonusMultiplier * level + 1);
    }
    // ore drops
    if (level > 0) {
      int bonus = random.nextInt(level + 2) - 1;
      if (bonus < 0) {
        bonus = 0;
      }
      return count * (bonus + 1);
    }
    return count;
  }
}
