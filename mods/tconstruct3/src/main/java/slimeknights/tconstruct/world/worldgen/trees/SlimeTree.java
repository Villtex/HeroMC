package slimeknights.tconstruct.world.worldgen.trees;

import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.grower.TreeGrower;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.TinkerStructures;
import slimeknights.tconstruct.world.block.FoliageType;

import java.util.Locale;

/** 26.3: tree growers are final data objects, this builds the one for each foliage type */
public final class SlimeTree {
  private SlimeTree() {}

  public static TreeGrower create(FoliageType foliageType) {
    WeightedList.Builder<net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.Feature>> trees = WeightedList.builder();
    switch (foliageType) {
      case EARTH -> trees.add(TinkerStructures.earthSlimeTree);
      case SKY -> trees.add(TinkerStructures.skySlimeTree);
      // 1.20.1: 85 % tall
      case ENDER -> trees.add(TinkerStructures.enderSlimeTreeTall, 85).add(TinkerStructures.enderSlimeTree, 15);
      case BLOOD -> trees.add(TinkerStructures.bloodSlimeFungus);
      case ICHOR -> trees.add(TinkerStructures.ichorSlimeFungus);
    }
    return new TreeGrower(TConstruct.MOD_ID + ":" + foliageType.name().toLowerCase(Locale.ROOT) + "_slime", WeightedList.of(), trees.build(), WeightedList.of(), null);
  }
}
