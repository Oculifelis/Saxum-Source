package com.oculifelis.saxum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A gem crystal lantern: Fontalite foot, posts and cap round a glowing crystal. Stands or hangs like a lantern. */
public class CrystalLanternBlock extends LanternBlock {
    public static final MapCodec<CrystalLanternBlock> CODEC = simpleCodec(CrystalLanternBlock::new);
    private static final VoxelShape STANDING = shape(0);
    private static final VoxelShape HANGING_SHAPE = shape(3);

    public CrystalLanternBlock(Properties properties) {
        super(properties);
    }

    private static VoxelShape shape(int lift) {
        return Shapes.or(Block.box(4, lift, 4, 12, lift + 2, 12), Block.box(5, lift + 2, 5, 11, lift + 12, 11),
                Block.box(7, lift + 12, 7, 9, lift + 13, 9));
    }

    @Override
    public MapCodec<? extends LanternBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING;
    }
}
