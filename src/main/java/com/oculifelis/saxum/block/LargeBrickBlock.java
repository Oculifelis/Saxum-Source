package com.oculifelis.saxum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Bricks bigger than one block. Each block shows the part of a three-wide, two-high brick pattern that its place in the
 * world grid lands on, so a wall of them reads as large cut stones.
 */
public class LargeBrickBlock extends Block {
    public static final IntegerProperty GX = IntegerProperty.create("gx", 0, 2);
    public static final IntegerProperty GY = IntegerProperty.create("gy", 0, 1);
    public static final IntegerProperty GZ = IntegerProperty.create("gz", 0, 2);

    public LargeBrickBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GX, 0).setValue(GY, 0).setValue(GZ, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GX, GY, GZ);
    }

    public BlockState at(BlockPos pos) {
        return defaultBlockState().setValue(GX, Math.floorMod(pos.getX(), 3)).setValue(GY, Math.floorMod(pos.getY(), 2))
                .setValue(GZ, Math.floorMod(pos.getZ(), 3));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return at(context.getClickedPos());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide()) return;
        BlockState want = at(pos);
        if (state != want) level.setBlock(pos, want, Block.UPDATE_CLIENTS);
    }
}
