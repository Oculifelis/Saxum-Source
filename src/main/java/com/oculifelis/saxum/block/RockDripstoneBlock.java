package com.oculifelis.saxum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A pointed dripstone made of one Saxum rock. It stacks, tapers and merges like vanilla pointed dripstone, hurts on a
 * fall onto a stalagmite tip and breaks when it loses its support. It does not grow or fill cauldrons. A stalactite tip
 * can show a drip particle.
 */
public class RockDripstoneBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> TIP_DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    public static final EnumProperty<DripstoneThickness> THICKNESS = BlockStateProperties.DRIPSTONE_THICKNESS;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE_TIP_MERGE = Block.column(6.0, 0.0, 16.0);
    private static final VoxelShape SHAPE_TIP_UP = Block.column(6.0, 0.0, 11.0);
    private static final VoxelShape SHAPE_TIP_DOWN = Block.column(6.0, 5.0, 16.0);
    private static final VoxelShape SHAPE_FRUSTUM = Block.column(8.0, 0.0, 16.0);
    private static final VoxelShape SHAPE_MIDDLE = Block.column(10.0, 0.0, 16.0);
    private static final VoxelShape SHAPE_BASE = Block.column(12.0, 0.0, 16.0);

    private final @Nullable SimpleParticleType drip;

    public RockDripstoneBlock(@Nullable SimpleParticleType drip, Properties properties) {
        super(properties);
        this.drip = drip;
        registerDefaultState(stateDefinition.any().setValue(TIP_DIRECTION, Direction.UP)
                .setValue(THICKNESS, DripstoneThickness.TIP).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIP_DIRECTION, THICKNESS, WATERLOGGED);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return validPlacement(level, pos, state.getValue(TIP_DIRECTION));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction dir, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (dir.getAxis() != Direction.Axis.Y) return state;
        Direction tip = state.getValue(TIP_DIRECTION);
        if (dir == tip.getOpposite() && !canSurvive(state, level, pos)) {
            ticks.scheduleTick(pos, this, tip == Direction.DOWN ? 2 : 1);
            return state;
        }
        return state.setValue(THICKNESS, thickness(level, pos, tip, state.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if (state.getValue(TIP_DIRECTION) == Direction.UP && state.getValue(THICKNESS) == DripstoneThickness.TIP) {
            entity.causeFallDamage(fallDistance + 2.5, 2.0F, level.damageSources().stalagmite());
        } else {
            super.fallOn(level, state, pos, entity, fallDistance);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (drip == null || state.getValue(TIP_DIRECTION) != Direction.DOWN || state.getValue(THICKNESS) != DripstoneThickness.TIP
                || state.getValue(WATERLOGGED) || random.nextFloat() >= 0.02F) return;
        Vec3 o = state.getOffset(pos);
        level.addParticle(drip, pos.getX() + 0.5 + o.x, pos.getY() + 0.25, pos.getZ() + 0.5 + o.z, 0, 0, 0);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        LevelReader level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Direction want = ctx.getNearestLookingVerticalDirection().getOpposite();
        Direction tip = validPlacement(level, pos, want) ? want : validPlacement(level, pos, want.getOpposite()) ? want.getOpposite() : null;
        if (tip == null) return null;
        return defaultBlockState().setValue(TIP_DIRECTION, tip)
                .setValue(THICKNESS, thickness(level, pos, tip, !ctx.isSecondaryUseActive()))
                .setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
    }

    /** The state for a column part placed by worldgen, before its neighbours are known. */
    public BlockState part(Direction tip, DripstoneThickness thickness) {
        return defaultBlockState().setValue(TIP_DIRECTION, tip).setValue(THICKNESS, thickness);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = switch (state.getValue(THICKNESS)) {
            case TIP_MERGE -> SHAPE_TIP_MERGE;
            case TIP -> state.getValue(TIP_DIRECTION) == Direction.DOWN ? SHAPE_TIP_DOWN : SHAPE_TIP_UP;
            case FRUSTUM -> SHAPE_FRUSTUM;
            case MIDDLE -> SHAPE_MIDDLE;
            case BASE -> SHAPE_BASE;
        };
        return shape.move(state.getOffset(pos));
    }

    @Override
    protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    @Override
    protected float getMaxHorizontalOffset() {
        return 2.0F / 16.0F;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    private boolean validPlacement(LevelReader level, BlockPos pos, Direction tip) {
        BlockPos behind = pos.relative(tip.getOpposite());
        BlockState b = level.getBlockState(behind);
        return b.isFaceSturdy(level, behind, tip) || pointing(b, tip);
    }

    private boolean pointing(BlockState s, Direction tip) {
        return s.is(this) && s.getValue(TIP_DIRECTION) == tip;
    }

    private DripstoneThickness thickness(LevelReader level, BlockPos pos, Direction tip, boolean merge) {
        Direction base = tip.getOpposite();
        BlockState front = level.getBlockState(pos.relative(tip));
        if (pointing(front, base)) {
            return !merge && front.getValue(THICKNESS) != DripstoneThickness.TIP_MERGE ? DripstoneThickness.TIP : DripstoneThickness.TIP_MERGE;
        }
        if (!pointing(front, tip)) return DripstoneThickness.TIP;
        DripstoneThickness f = front.getValue(THICKNESS);
        if (f == DripstoneThickness.TIP || f == DripstoneThickness.TIP_MERGE) return DripstoneThickness.FRUSTUM;
        return pointing(level.getBlockState(pos.relative(base)), tip) ? DripstoneThickness.MIDDLE : DripstoneThickness.BASE;
    }
}
