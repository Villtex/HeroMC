package slimeknights.mantle.client.book.structure.level;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Block getter holding the blocks of a book structure.
 * Port (T6): the original (after Immersive Engineering) was a whole fake {@code Level} with chunks and a chunk source,
 * needed by the 1.20 block renderer. 26.3 tesselates block models against a {@link BlockAndTintGetter}, so the
 * template is just a map of positions to states. Blocks hidden by the build animation ({@code shouldShow}) read as air,
 * so their neighbours are not culled. Block entities are not created: the original only drew the block models too.
 */
public class TemplateLevel implements BlockAndTintGetter {
  private final Map<BlockPos, BlockState> blocks;
  private final Predicate<BlockPos> shouldShow;
  private final int height;
  @Nullable
  private Holder<Biome> biome;

  public TemplateLevel(Map<BlockPos, BlockState> blocks, int height, Predicate<BlockPos> shouldShow) {
    this.blocks = new HashMap<>(blocks);
    this.height = Math.max(1, height);
    this.shouldShow = shouldShow;
  }

  @Override
  public BlockState getBlockState(BlockPos pos) {
    if (this.shouldShow.test(pos)) {
      BlockState state = this.blocks.get(pos);
      if (state != null) {
        return state;
      }
    }
    return Blocks.AIR.defaultBlockState();
  }

  @Override
  public FluidState getFluidState(BlockPos pos) {
    return getBlockState(pos).getFluidState();
  }

  @Nullable
  @Override
  public BlockEntity getBlockEntity(BlockPos pos) {
    return null;
  }

  @Override
  public int getHeight() {
    return this.height;
  }

  @Override
  public int getMinY() {
    return 0;
  }

  @Override
  public CardinalLighting cardinalLighting() {
    return CardinalLighting.DEFAULT;
  }

  @Override
  public LevelLightEngine getLightEngine() {
    return LevelLightEngine.EMPTY;
  }

  /** Grass and leaves are tinted like in plains, as the original's fake level used the plains biome */
  @Override
  public int getBlockTint(BlockPos pos, ColorResolver color) {
    if (this.biome == null) {
      var level = Minecraft.getInstance().level;
      if (level == null) {
        return -1;
      }
      this.biome = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
    }
    return color.getColor(this.biome.value(), pos.getX(), pos.getZ());
  }
}
