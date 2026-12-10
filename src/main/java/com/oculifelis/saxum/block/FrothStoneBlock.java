package com.oculifelis.saxum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** Pumice light enough to float: with a water source above, it swaps places with the water and rises. */
public class FrothStoneBlock extends Block {
    public static final int RISE_DELAY = 4;

    public FrothStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        level.scheduleTick(pos, this, RISE_DELAY);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        level.scheduleTick(pos, this, RISE_DELAY);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos up = pos.above();
        if (level.getBlockState(up).is(Blocks.WATER) && level.getFluidState(up).isSource()) {
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            level.setBlockAndUpdate(up, state);
        }
    }
}
