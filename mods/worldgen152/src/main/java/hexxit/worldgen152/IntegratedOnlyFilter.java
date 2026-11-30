package hexxit.worldgen152;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/**
 * Placement modifier {@code {"type": "worldgen152:integrated_only"}} (Teil 27j): the feature is only placed in Hexxit
 * Integrated. The load condition {@code worldgen152:world_type} cannot decide worldgen data (the dimensions are loaded
 * after the worldgen registries), and Legacy keeps the vanilla End generator, so placed features of mods that belong to
 * Integrated only carry this filter.
 */
public final class IntegratedOnlyFilter implements PlacementFilter {
    public static final IntegratedOnlyFilter INSTANCE = new IntegratedOnlyFilter();
    public static final MapCodec<IntegratedOnlyFilter> CODEC = MapCodec.unit(INSTANCE);

    private IntegratedOnlyFilter() {}

    @Override
    public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return !HexxitWorldType.isLegacy(context.getLevel().getLevel().getServer());
    }

    @Override
    public MapCodec<? extends PlacementFilter> codec() {
        return CODEC;
    }
}
