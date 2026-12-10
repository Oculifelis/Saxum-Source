package com.oculifelis.saxum.block;

import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Spring rock that grows from warm water. On a random tick, by the accreting trait's chance, it turns a still water
 * source beside or above it into more of itself, as long as a heat source lies below within six blocks.
 */
public class AccretingRockBlock extends Block {
    public static final int HEAT_DEPTH = 6;

    public AccretingRockBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() >= SaxumData.trait(this, SaxumData.ACCRETING)) return;
        grow(state, level, pos, random);
    }

    /** Tries one growth step now; returns true when a water source turned into rock. */
    public static boolean grow(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Direction d = Direction.values()[1 + random.nextInt(5)];
        BlockPos target = pos.relative(d);
        if (!level.getBlockState(target).is(Blocks.WATER) || !level.getFluidState(target).isSource()) return false;
        if (level.getFluidState(target.above()).is(FluidTags.WATER)) return false;
        if (!heated(level, target)) return false;
        level.setBlockAndUpdate(target, state);
        return true;
    }

    /** True when a block tagged saxum:heat_sources lies in the 3x3 column up to six blocks below. */
    public static boolean heated(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy <= HEAT_DEPTH; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    m.set(pos.getX() + dx, pos.getY() - dy, pos.getZ() + dz);
                    if (level.getBlockState(m).is(SaxumTags.HEAT_SOURCES)) return true;
                }
            }
        }
        return false;
    }
}
