package slimeknights.tconstruct.world.worldgen.trees.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;

/**
 * Huge fungus with a ground tag instead of a ground block. 26.3: vanilla's fungus is a final record, so this one checks
 * the tag and hands the actual ground state to a vanilla fungus.
 */
public record SlimeFungusFeature(TagKey<Block> groundTag, BlockState stemState, BlockState hatState, BlockState decorState, BlockPredicate replaceableBlocks, boolean planted) implements Feature {
  public static final MapCodec<SlimeFungusFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
    TagKey.codec(Registries.BLOCK).fieldOf("valid_base").forGetter(SlimeFungusFeature::groundTag),
    BlockState.CODEC.fieldOf("stem_state").forGetter(SlimeFungusFeature::stemState),
    BlockState.CODEC.fieldOf("hat_state").forGetter(SlimeFungusFeature::hatState),
    BlockState.CODEC.fieldOf("decor_state").forGetter(SlimeFungusFeature::decorState),
    BlockPredicate.CODEC.fieldOf("replaceable_blocks").forGetter(SlimeFungusFeature::replaceableBlocks),
    Codec.BOOL.optionalFieldOf("planted", false).forGetter(SlimeFungusFeature::planted)
  ).apply(instance, SlimeFungusFeature::new));

  @Override
  public MapCodec<SlimeFungusFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
    BlockState ground = level.getBlockState(pos.below());
    if (!ground.is(groundTag)) {
      return false;
    }
    return new HugeFungusFeature(ground, stemState, hatState, decorState, replaceableBlocks, planted).place(level, generator, random, pos);
  }
}
