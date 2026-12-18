package com.oculifelis.saxum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A floor mosaic whose picture spans {@code size} by {@code size} blocks. Each block shows the piece that its place in the
 * world grid lands on, so a laid floor joins into one picture.
 */
public class MosaicBlock extends Block {
    public static final IntegerProperty PX = IntegerProperty.create("px", 0, 2);
    public static final IntegerProperty PZ = IntegerProperty.create("pz", 0, 2);
    private final int size;

    public MosaicBlock(int size, Properties properties) {
        super(properties);
        this.size = size;
        registerDefaultState(stateDefinition.any().setValue(PX, 0).setValue(PZ, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PX, PZ);
    }

    public BlockState at(BlockPos pos) {
        return defaultBlockState().setValue(PX, Math.floorMod(pos.getX(), size)).setValue(PZ, Math.floorMod(pos.getZ(), size));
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
