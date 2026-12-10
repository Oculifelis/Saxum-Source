package com.oculifelis.saxum.block;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A six-sided column stub, four pixels to a full block tall. Using another on it makes it taller, like sea pickles. */
public class HexColumnBlock extends Block {
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 1, 4);
    private static final VoxelShape[] SHAPES = new VoxelShape[5];

    static {
        for (int h = 1; h <= 4; h++) {
            SHAPES[h] = StackedBlock.union(new double[][] {
                    {4, 0, 1, 12, h * 4, 15}, {2, 0, 3, 14, h * 4, 13}, {1, 0, 5, 15, h * 4, 11}});
        }
    }

    public HexColumnBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HEIGHT, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEIGHT);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState there = context.getLevel().getBlockState(context.getClickedPos());
        if (there.is(this)) return there.setValue(HEIGHT, Math.min(4, there.getValue(HEIGHT) + 1));
        return defaultBlockState();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && state.getValue(HEIGHT) < 4
                || super.canBeReplaced(state, context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(HEIGHT)];
    }
}
