package slimeknights.mantle.fluid;

import com.google.common.collect.Maps;
import it.unimi.dsi.fastutil.shorts.Short2BooleanMap;
import it.unimi.dsi.fastutil.shorts.Short2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

import java.util.Map;

/**
 * Fluid where up is down and down is up.
 * Port 26.3: the helpers of {@code FlowingFluid} that 1.20.1 had protected are private now (and the spread context
 * looks for holes below), so this keeps its own copies with up and down swapped.
 */
public abstract class InvertedFluid extends BaseFlowingFluid {
  protected InvertedFluid(Properties properties) {
    super(properties);
  }

  /* Helpers (copies of the private ones in FlowingFluid) */

  private boolean affectsFlow(FluidState fluid) {
    return fluid.isEmpty() || fluid.getType().isSame(this);
  }

  private boolean isSourceBlockOfThisType(FluidState state) {
    return state.getType().isSame(this) && state.isSource();
  }

  private static boolean canPassThroughWall(Direction direction, BlockGetter level, BlockPos sourcePos, BlockState sourceState, BlockPos targetPos, BlockState targetState) {
    VoxelShape targetShape = targetState.getCollisionShape(level, targetPos);
    if (targetShape == Shapes.block()) {
      return false;
    }
    VoxelShape sourceShape = sourceState.getCollisionShape(level, sourcePos);
    if (sourceShape == Shapes.block()) {
      return false;
    }
    if (sourceShape == Shapes.empty() && targetShape == Shapes.empty()) {
      return true;
    }
    return !Shapes.mergedFaceOccludes(sourceShape, targetShape, direction);
  }

  private static boolean canHoldAnyFluid(BlockState state) {
    Block block = state.getBlock();
    return block instanceof LiquidBlockContainer || state.is(BlockTags.WASHED_AWAY_BY_FLUIDS);
  }

  private static boolean canHoldSpecificFluid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
    return !(state.getBlock() instanceof LiquidBlockContainer container) || container.canPlaceLiquid(null, level, pos, state, fluid);
  }

  private static boolean canHoldFluid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
    return canHoldAnyFluid(state) && canHoldSpecificFluid(level, pos, state, fluid);
  }

  private boolean canMaybePassThrough(BlockGetter level, BlockPos sourcePos, BlockState sourceState, Direction direction, BlockPos testPos, BlockState testState, FluidState testFluid) {
    return !this.isSourceBlockOfThisType(testFluid) && canHoldAnyFluid(testState) && canPassThroughWall(direction, level, sourcePos, sourceState, testPos, testState);
  }

  private boolean canPassThrough(BlockGetter level, Fluid fluid, BlockPos sourcePos, BlockState sourceState, Direction direction, BlockPos testPos, BlockState testState, FluidState testFluid) {
    return this.canMaybePassThrough(level, sourcePos, sourceState, direction, testPos, testState, testFluid) && canHoldSpecificFluid(level, testPos, testState, fluid);
  }

  private int sourceNeighborCount(LevelReader level, BlockPos pos) {
    int count = 0;
    for (Direction direction : Direction.Plane.HORIZONTAL) {
      if (this.isSourceBlockOfThisType(level.getFluidState(pos.relative(direction)))) {
        count++;
      }
    }
    return count;
  }

  /** Inverted: a hole is above */
  private boolean isWaterHole(BlockGetter level, BlockPos pos, BlockState block, BlockPos spreadPos, BlockState spreadBlock) {
    return canPassThroughWall(Direction.UP, level, pos, block, spreadPos, spreadBlock)
      && (spreadBlock.getFluidState().getType().isSame(this) || canHoldFluid(level, spreadPos, spreadBlock, this.getFlowing()));
  }

  private static short getCacheKey(BlockPos origin, BlockPos pos) {
    int x = pos.getX() - origin.getX();
    int z = pos.getZ() - origin.getZ();
    return (short)((x + 128 & 0xFF) << 8 | z + 128 & 0xFF);
  }


  /* Behavior */

  @Override
  public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState fluid) {
    double xHeight = 0.0D;
    double zHeight = 0.0D;
    BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

    for (Direction direction : Direction.Plane.HORIZONTAL) {
      mutable.setWithOffset(pos, direction);
      FluidState sideFluid = level.getFluidState(mutable);
      if (this.affectsFlow(sideFluid)) {
        float sideHeight = sideFluid.getOwnHeight();
        float deltaHeight = 0.0F;
        if (sideHeight == 0.0F) {
          if (!level.getBlockState(mutable).is(BlockTags.BLOCKS_FLUID_FLOW)) {
            BlockPos above = mutable.above();
            FluidState aboveFluid = level.getFluidState(above);
            if (this.affectsFlow(aboveFluid)) {
              sideHeight = aboveFluid.getOwnHeight();
              if (sideHeight > 0.0F) {
                deltaHeight = fluid.getOwnHeight() - sideHeight + 0.8888889F;
              }
            }
          }
        } else if (sideHeight > 0.0F) {
          deltaHeight = fluid.getOwnHeight() - sideHeight;
        }

        if (deltaHeight != 0.0F) {
          xHeight += direction.getStepX() * deltaHeight;
          zHeight += direction.getStepZ() * deltaHeight;
        }
      }
    }

    Vec3 vector = new Vec3(xHeight, 0.0D, zHeight);
    if (fluid.getValue(FALLING)) {
      for (Direction direction : Direction.Plane.HORIZONTAL) {
        mutable.setWithOffset(pos, direction);
        if (this.isSolidFace(level, mutable, direction) || this.isSolidFace(level, mutable.below(), direction)) {
          vector = vector.normalize().add(0.0D, 6.0D, 0.0D);
          break;
        }
      }
    }

    return vector.normalize();
  }

  @Override
  protected boolean isSolidFace(BlockGetter level, BlockPos neighbor, Direction side) {
    BlockState block = level.getBlockState(neighbor);
    FluidState fluid = level.getFluidState(neighbor);
    return !fluid.getType().isSame(this) && (side == Direction.DOWN || !(block.getBlock() instanceof IceBlock) && block.isFaceSturdy(level, neighbor, side));
  }

  @Override
  protected void spread(ServerLevel level, BlockPos pos, BlockState block, FluidState fluid) {
    // recreation that swaps downs for ups
    if (!fluid.isEmpty()) {
      BlockPos above = pos.above();
      BlockState aboveBlock = level.getBlockState(above);
      FluidState aboveFluid = aboveBlock.getFluidState();
      if (this.canMaybePassThrough(level, pos, block, Direction.UP, above, aboveBlock, aboveFluid)) {
        FluidState newAbove = this.getNewLiquid(level, above, aboveBlock);
        Fluid newAboveType = newAbove.getType();
        if (aboveFluid.canBeReplacedWith(level, above, newAboveType, Direction.UP) && canHoldSpecificFluid(level, above, aboveBlock, newAboveType)) {
          this.spreadTo(level, above, aboveBlock, Direction.UP, newAbove);
          if (this.sourceNeighborCount(level, pos) >= 3) {
            this.spreadToSides(level, pos, fluid, block);
          }
          return;
        }
      }
      if (fluid.isSource() || !this.isWaterHole(level, pos, block, above, aboveBlock)) {
        this.spreadToSides(level, pos, fluid, block);
      }
    }
  }

  private void spreadToSides(ServerLevel level, BlockPos pos, FluidState fluid, BlockState block) {
    int neighbor = fluid.getAmount() - this.getDropOff(level);
    if (fluid.getValue(FALLING)) {
      neighbor = 7;
    }
    if (neighbor > 0) {
      for (Map.Entry<Direction, FluidState> entry : this.getSpread(level, pos, block).entrySet()) {
        BlockPos side = pos.relative(entry.getKey());
        this.spreadTo(level, side, level.getBlockState(side), entry.getKey(), entry.getValue());
      }
    }
  }

  @Override
  protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState block) {
    int maxSide = 0;
    int sourceSides = 0;

    for (Direction direction : Direction.Plane.HORIZONTAL) {
      BlockPos side = pos.relative(direction);
      BlockState sideBlock = level.getBlockState(side);
      FluidState sideFluid = sideBlock.getFluidState();
      if (sideFluid.getType().isSame(this) && canPassThroughWall(direction, level, pos, block, side, sideBlock)) {
        if (sideFluid.isSource() && EventHooks.canCreateFluidSource(level, side, sideBlock)) {
          sourceSides++;
        }
        maxSide = Math.max(maxSide, sideFluid.getAmount());
      }
    }

    if (sourceSides >= 2 && this.canConvertToSource(level.getFluidState(pos), level, pos)) {
      BlockState aboveBlock = level.getBlockState(pos.above());
      FluidState aboveFluid = aboveBlock.getFluidState();
      if (aboveBlock.isSolid() || this.isSourceBlockOfThisType(aboveFluid)) {
        return this.getSource(false);
      }
    }

    BlockPos below = pos.below();
    BlockState belowBlock = level.getBlockState(below);
    FluidState belowFluid = belowBlock.getFluidState();
    if (!belowFluid.isEmpty() && belowFluid.getType().isSame(this) && canPassThroughWall(Direction.DOWN, level, pos, block, below, belowBlock)) {
      return this.getFlowing(8, true);
    }
    int newHeight = maxSide - this.getDropOff(level);
    return newHeight <= 0 ? Fluids.EMPTY.defaultFluidState() : this.getFlowing(newHeight, false);
  }

  /** Slope search with holes above instead of below */
  private int getInvertedSlopeDistance(LevelReader level, BlockPos spreadPos, int distance, Direction direction, BlockState spreadBlock, BlockPos sourcePos,
                                       Short2ObjectMap<BlockState> stateCache, Short2BooleanMap holeCache) {
    int minSlope = 1000;
    for (Direction horizontal : Direction.Plane.HORIZONTAL) {
      if (horizontal != direction) {
        BlockPos side = spreadPos.relative(horizontal);
        short key = getCacheKey(sourcePos, side);
        BlockState sideBlock = stateCache.computeIfAbsent(key, k -> level.getBlockState(side));
        FluidState sideFluid = sideBlock.getFluidState();
        if (this.canPassThrough(level, this.getFlowing(), spreadPos, spreadBlock, horizontal, side, sideBlock, sideFluid)) {
          boolean isHole = holeCache.computeIfAbsent(key, k -> {
            BlockPos above = side.above();
            return this.isWaterHole(level, side, sideBlock, above, level.getBlockState(above));
          });
          if (isHole) {
            return distance;
          }
          if (distance < this.getSlopeFindDistance(level)) {
            int slopeDistance = this.getInvertedSlopeDistance(level, side, distance + 1, horizontal.getOpposite(), sideBlock, sourcePos, stateCache, holeCache);
            if (slopeDistance < minSlope) {
              minSlope = slopeDistance;
            }
          }
        }
      }
    }
    return minSlope;
  }

  @Override
  protected Map<Direction, FluidState> getSpread(ServerLevel level, BlockPos pos, BlockState block) {
    int minDistance = 1000;
    Map<Direction, FluidState> spread = Maps.newEnumMap(Direction.class);
    Short2ObjectMap<BlockState> stateCache = new Short2ObjectOpenHashMap<>();
    Short2BooleanMap holeCache = new Short2BooleanOpenHashMap();

    for (Direction direction : Direction.Plane.HORIZONTAL) {
      BlockPos side = pos.relative(direction);
      short key = getCacheKey(pos, side);
      BlockState sideBlock = stateCache.computeIfAbsent(key, k -> level.getBlockState(side));
      FluidState sideFluid = sideBlock.getFluidState();
      if (this.canMaybePassThrough(level, pos, block, direction, side, sideBlock, sideFluid)) {
        FluidState newFluid = this.getNewLiquid(level, side, sideBlock);
        if (canHoldSpecificFluid(level, side, sideBlock, newFluid.getType())) {
          boolean isHole = holeCache.computeIfAbsent(key, k -> {
            BlockPos above = side.above();
            return this.isWaterHole(level, side, sideBlock, above, level.getBlockState(above));
          });
          int distance = isHole ? 0 : this.getInvertedSlopeDistance(level, side, 1, direction.getOpposite(), sideBlock, pos, stateCache, holeCache);
          if (distance < minDistance) {
            spread.clear();
          }
          if (distance <= minDistance) {
            if (sideFluid.canBeReplacedWith(level, side, newFluid.getType(), direction)) {
              spread.put(direction, newFluid);
            }
            minDistance = distance;
          }
        }
      }
    }
    return spread;
  }

  public static class Flowing extends InvertedFluid {
    public Flowing(Properties properties) {
      super(properties);
      this.registerDefaultState(this.getStateDefinition().any().setValue(LEVEL, 7));
    }

    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
      super.createFluidStateDefinition(builder);
      builder.add(LEVEL);
    }

    @Override
    public int getAmount(FluidState state) {
      return state.getValue(LEVEL);
    }

    @Override
    public boolean isSource(FluidState state) {
      return false;
    }
  }

  public static class Source extends InvertedFluid {
    public Source(Properties properties) {
      super(properties);
    }

    @Override
    public int getAmount(FluidState state) {
      return 8;
    }

    @Override
    public boolean isSource(FluidState state) {
      return true;
    }
  }
}
