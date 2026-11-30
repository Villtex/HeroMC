package slimeknights.tconstruct.world.worldgen.trees;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement;
import net.minecraft.world.level.levelgen.feature.rootplacers.MangroveRootPlacement;
import net.minecraft.world.level.levelgen.feature.rootplacers.MangroveRootPlacer;
import net.minecraft.world.level.levelgen.feature.rootplacers.RootPlacerType;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import slimeknights.tconstruct.world.TinkerStructures;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Extension of {@link MangroveRootPlacer} to allow more root variants (26.3: the datagen builder is gone) */
public class ExtraRootVariantPlacer extends MangroveRootPlacer {
  public static final MapCodec<ExtraRootVariantPlacer> CODEC = RecordCodecBuilder.mapCodec(inst -> rootPlacerParts(inst).and(inst.group(
    MangroveRootPlacement.CODEC.fieldOf("mangrove_root_placement").forGetter(p -> p.placement),
    RootVariant.CODEC.listOf().fieldOf("root_variants").forGetter(p -> p.rootVariants))).apply(inst, ExtraRootVariantPlacer::new));

  private final MangroveRootPlacement placement;
  private final List<RootVariant> rootVariants;
  public ExtraRootVariantPlacer(IntProvider trunkOffset, Holder<BlockStateProvider> rootProvider, Optional<AboveRootPlacement> aboveRootPlacement, MangroveRootPlacement mangrovePlacement, List<RootVariant> rootVariants) {
    super(trunkOffset, rootProvider, aboveRootPlacement, mangrovePlacement);
    this.placement = mangrovePlacement;
    this.rootVariants = rootVariants;
  }

  @Override
  protected RootPlacerType<?> type() {
    return TinkerStructures.extraRootVariantPlacer.get();
  }

  @Override
  protected void placeRoot(WorldGenLevel level, BiConsumer<BlockPos,BlockState> placer, RandomSource random, BlockPos pos, TreeFeature tree) {
    for (RootVariant variant : rootVariants) {
      if (level.isStateAtPosition(pos, variant)) {
        placer.accept(pos, this.getPotentiallyWaterloggedState(level, pos, variant.state.value().getState(level, random, pos)));
        return;
      }
    }
    super.placeRoot(level, placer, random, pos, tree);
  }

  /** Variant of roots to replace in the tree */
  public record RootVariant(HolderSet<Block> holder, Holder<BlockStateProvider> state) implements Predicate<BlockState> {
    public static final com.mojang.serialization.Codec<RootVariant> CODEC = RecordCodecBuilder.create(inst -> inst.group(
      net.minecraft.core.registries.codec.RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("matches").forGetter(RootVariant::holder),
      BlockStateProvider.CODEC.fieldOf("state_provider").forGetter(RootVariant::state)).apply(inst, RootVariant::new));

    @Override
    public boolean test(BlockState state) {
      return state.is(holder);
    }
  }
}
