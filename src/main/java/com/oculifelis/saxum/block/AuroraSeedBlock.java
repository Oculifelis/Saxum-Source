package com.oculifelis.saxum.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Polished shinite. Left under open night sky with an upright end rod on top, it soaks in the sky and turns into aurora
 * shinite before morning.
 */
public class AuroraSeedBlock extends Block {
    /** Chance per random tick; about six random ticks land in one night, so most blocks turn by morning. */
    public static final float CHANCE = 0.45F;
    private final Supplier<Block> aurora;

    public AuroraSeedBlock(Supplier<Block> aurora, Properties properties) {
        super(properties);
        this.aurora = aurora;
    }

    public static boolean ready(ServerLevel level, BlockPos pos) {
        BlockState rod = level.getBlockState(pos.above());
        return rod.is(Blocks.END_ROD) && rod.getValue(EndRodBlock.FACING) == Direction.UP && level.isDarkOutside()
                && level.canSeeSky(pos.above(2));
    }

    /** Turns the block if it is ready. Returns whether it did. */
    public boolean charge(ServerLevel level, BlockPos pos) {
        if (!ready(level, pos)) return false;
        level.setBlockAndUpdate(pos, aurora.get().defaultBlockState());
        return true;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < CHANCE) charge(level, pos);
    }
}
