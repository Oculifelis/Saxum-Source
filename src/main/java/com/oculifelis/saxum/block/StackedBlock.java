package com.oculifelis.saxum.block;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * One block that picks its part from the same block above and below: a lone block, the bottom, the middle or the top
 * of a stack. Columns get a base and a capital this way, and spires taper to a tip.
 */
public class StackedBlock extends Block {
    public enum Part implements StringRepresentable {
        SINGLE, BASE, MIDDLE, TOP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    private final @Nullable Map<Part, VoxelShape> shapes;

    public StackedBlock(@Nullable Map<Part, VoxelShape> shapes, Properties properties) {
        super(properties);
        this.shapes = shapes;
        registerDefaultState(stateDefinition.any().setValue(PART, Part.SINGLE));
    }

    public StackedBlock(Properties properties) {
        this(null, properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    public Part partAt(BlockGetter level, BlockPos pos) {
        boolean up = level.getBlockState(pos.above()).is(this);
        boolean down = level.getBlockState(pos.below()).is(this);
        return up ? (down ? Part.MIDDLE : Part.BASE) : (down ? Part.TOP : Part.SINGLE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PART, partAt(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction dir, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (dir.getAxis() != Direction.Axis.Y) return state;
        return state.setValue(PART, partAt(level, pos));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes == null ? Shapes.block() : shapes.get(state.getValue(PART));
    }

    /** Builds a part-to-shape map from boxes in pixels, each row {x0, y0, z0, x1, y1, z1}. */
    public static Map<Part, VoxelShape> shapes(double[][] single, double[][] base, double[][] middle, double[][] top) {
        Map<Part, VoxelShape> m = new EnumMap<>(Part.class);
        m.put(Part.SINGLE, union(single));
        m.put(Part.BASE, union(base));
        m.put(Part.MIDDLE, union(middle));
        m.put(Part.TOP, union(top));
        return m;
    }

    public static VoxelShape union(double[][] boxes) {
        VoxelShape s = Shapes.empty();
        for (double[] b : boxes) s = Shapes.or(s, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        return s.optimize();
    }
}
