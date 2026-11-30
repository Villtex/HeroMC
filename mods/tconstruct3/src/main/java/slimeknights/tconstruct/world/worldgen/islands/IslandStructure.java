package slimeknights.tconstruct.world.worldgen.islands;

import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.levelgen.feature.Feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import slimeknights.tconstruct.world.TinkerStructures;

import javax.annotation.Nullable;
import java.util.Optional;

/** Base logic for all island variants */
public class IslandStructure extends Structure {
  public static final com.mojang.serialization.MapCodec<IslandStructure> CODEC = RecordCodecBuilder.mapCodec(inst ->
    inst.group(settingsCodec(inst)).and(inst.group(
          IslandPlacement.CODEC.fieldOf("placement").forGetter(s -> s.placement),
          WeightedList.codec(Identifier.CODEC).fieldOf("templates").forGetter(s -> s.templates),
          WeightedList.codec(Feature.CODEC).fieldOf("trees").forGetter(s -> s.trees),
          BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("vines").forGetter(s -> s.vines),
          WeightedList.codec(BuiltInRegistries.BLOCK.byNameCodec()).fieldOf("grasses").forGetter(s -> s.grasses)))
        .apply(inst, IslandStructure::new));

  @Getter
  private final IslandPlacement placement;
  private final WeightedList<Identifier> templates;
  private final WeightedList<Holder<Feature>> trees;
  private final Optional<Block> vines;
  @Getter
  private final WeightedList<Block> grasses;

  public IslandStructure(StructureSettings settings, IslandPlacement placement, WeightedList<Identifier> templates, WeightedList<Holder<Feature>> trees, Optional<Block> vines, WeightedList<Block> grasses) {
    super(settings);
    this.placement = placement;
    this.templates = templates;
    this.trees = trees;
    this.vines = vines;
    this.grasses = grasses;
  }

  @Override
  public StructureType<?> type() {
    return TinkerStructures.island.get();
  }

  /** Gets the vines for this island */
  @Nullable
  public Block getVines() {
    return vines.orElse(null);
  }

  @Override
  public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
    // Hexxit: islands only in Hexxit Integrated (the Legacy End is the vanilla generator, structure sets cannot be gated by data)
    if (hexxit.worldgen152.HexxitWorldType.isLegacy(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer())) {
      return Optional.empty();
    }
    // get height
    // biome check
//    BlockPos targetPos = context.chunkPos().getMiddleBlockPosition(height);
//    if (!context.validBiome().test(generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(targetPos.getX()), QuartPos.fromBlock(targetPos.getY()), QuartPos.fromBlock(targetPos.getZ()), context.randomState().sampler()))) {
//      return Optional.empty();
//    }

    // find variant
    return onTopOfChunkCenter(context, Types.WORLD_SURFACE, builder -> this.generatePieces(builder, context));
  }

  private void generatePieces(StructurePiecesBuilder builder, Structure.GenerationContext context) {
    RandomSource random = context.random();
    Optional<Identifier> template = templates.getRandom(random);
    if (template.isPresent()) {
      Rotation rotation = Rotation.getRandom(random);
      int height = placement.getHeight(context.chunkPos(), context.chunkGenerator(), context.heightAccessor(), rotation, random, context.randomState());
      BlockPos targetPos = context.chunkPos().getMiddleBlockPosition(height);
      Mirror mirror = Util.getRandom(Mirror.values(), random);
      builder.addPiece(new IslandPiece(context.structureTemplateManager(), this, template.get(), targetPos, trees.getRandom(random).map(Holder::value).orElse(null), rotation, mirror));
    }
  }


}
