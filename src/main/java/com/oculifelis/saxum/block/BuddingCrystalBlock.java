package com.oculifelis.saxum.block;

import com.oculifelis.saxum.registry.SaxumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * A budding crystal block that grows its own small, medium and large buds and then a cluster on a random tick, exactly
 * like budding amethyst. {@code crystal} is the name the bud blocks share: {@code small_<crystal>_bud},
 * {@code medium_<crystal>_bud}, {@code large_<crystal>_bud} and {@code <crystal>_cluster}.
 */
public class BuddingCrystalBlock extends AmethystBlock {
    public static final int GROWTH_CHANCE = 5;
    private static final Direction[] DIRECTIONS = Direction.values();

    private final String crystal;

    public BuddingCrystalBlock(String crystal, Properties properties) {
        super(properties);
        this.crystal = crystal;
    }

    public String crystal() {
        return crystal;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(GROWTH_CHANCE) != 0) return;
        grow(level, pos, DIRECTIONS[random.nextInt(DIRECTIONS.length)]);
    }

    /** Advances the bud on one side of this block by one stage; returns true when something changed. */
    public boolean grow(ServerLevel level, BlockPos pos, Direction direction) {
        BlockPos target = pos.relative(direction);
        BlockState there = level.getBlockState(target);
        Block next = null;
        if (canClusterGrowAtState(there)) {
            next = SaxumBlocks.get("small_" + crystal + "_bud");
        } else if (there.is(SaxumBlocks.get("small_" + crystal + "_bud")) && there.getValue(AmethystClusterBlock.FACING) == direction) {
            next = SaxumBlocks.get("medium_" + crystal + "_bud");
        } else if (there.is(SaxumBlocks.get("medium_" + crystal + "_bud")) && there.getValue(AmethystClusterBlock.FACING) == direction) {
            next = SaxumBlocks.get("large_" + crystal + "_bud");
        } else if (there.is(SaxumBlocks.get("large_" + crystal + "_bud")) && there.getValue(AmethystClusterBlock.FACING) == direction) {
            next = SaxumBlocks.get(crystal + "_cluster");
        }
        if (next == null) return false;
        level.setBlockAndUpdate(target, next.defaultBlockState()
                .setValue(AmethystClusterBlock.FACING, direction)
                .setValue(AmethystClusterBlock.WATERLOGGED, there.getFluidState().getType() == Fluids.WATER));
        return true;
    }

    public static boolean canClusterGrowAtState(BlockState state) {
        return state.isAir() || (state.is(Blocks.WATER) && state.getFluidState().getAmount() == 8);
    }
}
