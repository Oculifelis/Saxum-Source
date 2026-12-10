package com.oculifelis.saxum.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A flat glowing lichen on one face of a block. {@link #FACING} points at the block it grows on. Patches on the same
 * surface join: a side flag is set where the next block along that surface holds the same lichen on the same face.
 */
public class LichenBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Which quarter of the two-by-two block lichen picture this block shows, from its place on the surface. */
    public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 3);
    public static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, BlockStateProperties.NORTH,
            Direction.EAST, BlockStateProperties.EAST, Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST,
            BlockStateProperties.WEST, Direction.UP, BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN);
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.DOWN, Block.box(0, 0, 0, 16, 1, 16), Direction.UP, Block.box(0, 15, 0, 16, 16, 16),
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 1), Direction.SOUTH, Block.box(0, 0, 15, 16, 16, 16),
            Direction.WEST, Block.box(0, 0, 0, 1, 16, 16), Direction.EAST, Block.box(15, 0, 0, 16, 16, 16));

    public LichenBlock(Properties properties) {
        super(properties);
        BlockState s = stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(TILE, 0);
        for (BooleanProperty p : SIDES.values()) s = s.setValue(p, false);
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TILE);
        SIDES.values().forEach(builder::add);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public BlockState connect(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState s = defaultBlockState().setValue(FACING, facing).setValue(TILE, tile(pos, facing));
        for (Direction d : Direction.values()) {
            if (d.getAxis() == facing.getAxis()) continue;
            BlockState n = level.getBlockState(pos.relative(d));
            s = s.setValue(SIDES.get(d), n.is(this) && n.getValue(FACING) == facing);
        }
        return s;
    }

    /** Bit 0 from the first in-plane axis (x, or z on an x-facing wall), bit 1 from the second (z on floors, else y). */
    public static int tile(BlockPos pos, Direction facing) {
        int a = facing.getAxis() == Direction.Axis.X ? pos.getZ() : pos.getX();
        int b = facing.getAxis() == Direction.Axis.Y ? pos.getZ() : pos.getY();
        return (a & 1) + 2 * (b & 1);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction f = state.getValue(FACING);
        BlockPos on = pos.relative(f);
        return level.getBlockState(on).isFaceSturdy(level, on, f.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = connect(context.getLevel(), context.getClickedPos(), context.getClickedFace().getOpposite());
        return s.canSurvive(context.getLevel(), context.getClickedPos()) ? s : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction dir, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        Direction f = state.getValue(FACING);
        if (dir == f) return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
        if (dir.getAxis() == f.getAxis()) return state;
        return state.setValue(SIDES.get(dir), neighbourState.is(this) && neighbourState.getValue(FACING) == f);
    }

    @Override
    protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        int t = tile(pos, state.getValue(FACING));
        if (state.getValue(TILE) != t) level.setBlock(pos, state.setValue(TILE, t), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.getItemInHand().is(asItem());
    }
}
