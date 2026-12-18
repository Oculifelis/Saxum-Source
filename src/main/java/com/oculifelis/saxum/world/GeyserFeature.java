package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * An Ash Fields geyser: a low Terracite sinter mound around one geyser vent, a shallow ring pool round the mouth, a
 * stepped lip with polished Terracite accents and a skirt that fades into the ground. Placed only on dry, fairly level
 * ground; the feature finds the surface itself. The blocks come from the configured feature.
 */
public class GeyserFeature extends Feature<GeyserFeature.Config> {
    /** The mound rock, its polished accents, the vent, the heat block under the vent and the pool fluid. */
    public record Config(BlockState rock, BlockState accent, BlockState vent, BlockState heat, BlockState pool)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("rock").forGetter(Config::rock),
                BlockState.CODEC.fieldOf("accent").forGetter(Config::accent),
                BlockState.CODEC.fieldOf("vent").forGetter(Config::vent),
                BlockState.CODEC.fieldOf("heat").forGetter(Config::heat),
                BlockState.CODEC.fieldOf("pool").forGetter(Config::pool)).apply(i, Config::new));
    }

    public GeyserFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        Config c = ctx.config();
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX();
        int cz = o.getZ();
        int ground = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx, cz);
        if (ground != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, cx, cz)) return false;
        if (!level.getBlockState(new BlockPos(cx, ground - 1, cz)).isSolidRender()) return false;
        int r = 3 + random.nextInt(2);
        // dry and level enough: every column within the skirt stays within two blocks of the centre
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > (r + 0.5) * (r + 0.5)) continue;
                int g = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx + dx, cz + dz);
                if (g != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, cx + dx, cz + dz) || Math.abs(g - ground) > 2) return false;
            }
        }
        BlockState rock = c.rock();
        BlockState polished = c.accent();
        BlockState vent = c.vent();
        BlockState water = c.pool();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        float p1 = random.nextFloat() * Mth.TWO_PI;
        int top = ground;                       // the pool surface, one block above the old ground
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                float a = (float) Mth.atan2(dz, dx);
                double edge = r * (1.0 + 0.12 * Mth.sin(3 * a + p1));
                if (d > edge + 0.5) continue;
                int x = cx + dx;
                int z = cz + dz;
                int g = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                // rock footing up to the mound (a raised lip on part of the rim), clear air above it
                int raise = d < 1.6 ? top - 1 : d < 2.7 ? top + (random.nextFloat() < 0.45 ? 1 : 0) : top - 1;
                for (int y = Math.min(g, raise) - 2; y <= Math.max(g, raise + 1) + 2; y++) {
                    m.set(x, y, z);
                    if (blocked(level, m)) continue;
                    if (y <= raise) {
                        if (y >= g - 2 || !level.getBlockState(m).isSolidRender()) level.setBlock(m, rock, 2);
                    } else if (!level.getBlockState(m).isAir()) {
                        level.setBlock(m, air, 2);
                    }
                }
                if (d < 0.5) {
                    put(level, m.set(x, top, z), vent);
                    put(level, m.set(x, top - 1, z), rock);
                    put(level, m.set(x, top - 2, z), c.heat());
                    if (level.getBlockState(m.set(x, top, z)).is(vent.getBlock())) level.scheduleTick(m.immutable(), vent.getBlock(), 1);
                } else if (d < 1.6) {
                    put(level, m.set(x, top, z), water);
                    put(level, m.set(x, top - 1, z), polished);
                } else if (d < 2.7) {
                    put(level, m.set(x, top, z), random.nextFloat() < 0.3 ? polished : rock);
                } else if (random.nextFloat() < 0.18) {
                    BlockPos s = new BlockPos(x, raise, z);
                    if (!blocked(level, s)) level.setBlock(s, polished, 2);
                }
            }
        }
        return true;
    }

    private static boolean blocked(WorldGenLevel level, BlockPos p) {
        return SaxumWorld.locked(level, p);
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState s) {
        if (!blocked(level, p)) level.setBlock(p, s, 2);
    }
}
