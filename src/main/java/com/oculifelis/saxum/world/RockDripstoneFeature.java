package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.saxum.block.RockDripstoneBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Hangs rock dripstone from cave ceilings and raises it from cave floors in one chunk. Each entry pairs a rock with its
 * dripstone; a spot only gets dripstone of the rock it touches. Columns are one to four blocks long, and a stalactite
 * often has a shorter stalagmite under it.
 */
public class RockDripstoneFeature extends Feature<RockDripstoneFeature.Config> {
    public record Entry(Block rock, Block dripstone) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("rock").forGetter(Entry::rock),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("dripstone").forGetter(Entry::dripstone)).apply(i, Entry::new));
    }

    public record Config(List<Entry> entries, int tries, int minY, int maxY) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Entry.CODEC.listOf().fieldOf("entries").forGetter(Config::entries),
                Codec.intRange(1, 1024).fieldOf("tries").forGetter(Config::tries),
                Codec.INT.fieldOf("min_y").forGetter(Config::minY),
                Codec.INT.fieldOf("max_y").forGetter(Config::maxY)).apply(i, Config::new));
    }

    private static final DripstoneThickness[][] COLUMN = {
            {DripstoneThickness.TIP},
            {DripstoneThickness.FRUSTUM, DripstoneThickness.TIP},
            {DripstoneThickness.BASE, DripstoneThickness.FRUSTUM, DripstoneThickness.TIP},
            {DripstoneThickness.BASE, DripstoneThickness.MIDDLE, DripstoneThickness.FRUSTUM, DripstoneThickness.TIP}};

    public RockDripstoneFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        int x0 = ctx.origin().getX() & ~15;
        int z0 = ctx.origin().getZ() & ~15;
        int lo = Math.max(c.minY(), level.getMinY() + 1);
        int hi = Math.min(c.maxY(), level.getMaxY() - 2);
        if (hi <= lo) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int i = 0; i < c.tries(); i++) {
            m.set(x0 + random.nextInt(16), lo + random.nextInt(hi - lo), z0 + random.nextInt(16));
            if (!level.getBlockState(m).isAir()) continue;
            Block above = level.getBlockState(m.above()).getBlock();
            Block below = level.getBlockState(m.below()).getBlock();
            for (Entry e : c.entries()) {
                if (e.rock() == above && e.dripstone() instanceof RockDripstoneBlock d) {
                    int len = column(level, m.immutable(), Direction.DOWN, d, 1 + random.nextInt(4));
                    if (len > 0) {
                        placed++;
                        if (random.nextInt(3) > 0) stalagmiteUnder(level, m.immutable().below(len), e, d, random, len);
                    }
                    break;
                }
                if (e.rock() == below && e.dripstone() instanceof RockDripstoneBlock d) {
                    if (column(level, m.immutable(), Direction.UP, d, 1 + random.nextInt(3)) > 0) placed++;
                    break;
                }
            }
        }
        return placed > 0;
    }

    /** Finds the floor under a stalactite tip and raises a stalagmite there when the floor is the same rock. */
    private static void stalagmiteUnder(WorldGenLevel level, BlockPos from, Entry e, RockDripstoneBlock d, RandomSource random, int len) {
        BlockPos.MutableBlockPos p = from.mutable();
        for (int i = 0; i < 12 && p.getY() > level.getMinY() + 1; i++) {
            p.move(Direction.DOWN);
            if (level.getBlockState(p).isAir()) continue;
            if (level.getBlockState(p).is(e.rock()) && i >= 2) {
                column(level, p.above(), Direction.UP, d, Math.min(1 + random.nextInt(Math.max(1, len)), i - 1));
            }
            return;
        }
    }

    /**
     * Places a column of {@code want} blocks starting at {@code start} and pointing {@code tip}, shortened to fit the
     * air there. Returns the length placed.
     */
    public static int column(WorldGenLevel level, BlockPos start, Direction tip, RockDripstoneBlock d, int want) {
        int len = 0;
        while (len < want && open(level, start.relative(tip, len))) len++;
        if (len < want && len > 0 && !open(level, start.relative(tip, len))) len--; // leave a gap before rock or the world's edge
        if (len <= 0) return 0;
        DripstoneThickness[] parts = COLUMN[len - 1];
        for (int i = 0; i < len; i++) {
            level.setBlock(start.relative(tip, i), d.part(tip, parts[i]), 2);
        }
        return len;
    }

    /** Air inside the world; the void air past the top and bottom also reads as air. */
    private static boolean open(WorldGenLevel level, BlockPos p) {
        return !level.isOutsideBuildHeight(p) && level.getBlockState(p).isAir();
    }
}
