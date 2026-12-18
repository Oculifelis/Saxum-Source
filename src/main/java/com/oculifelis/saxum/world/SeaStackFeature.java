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
 * A chalk sea stack: a tall Cretite pillar standing in shallow sea off a coast, the stump of a cliff the waves cut
 * away. Its foot sits on the sea floor, a wave-cut notch narrows it at the water line, its sides are knobbly and its
 * top flat, often with turf left on it. Sometimes a low broken stump stands beside it. Placed only in shallow water
 * with land close by; the feature finds the sea floor itself. The blocks come from the configured feature.
 */
public class SeaStackFeature extends Feature<SeaStackFeature.Config> {
    /** The stack rock, the rubble near the water line, the turf on top and the plant that grows on the turf. */
    public record Config(BlockState rock, BlockState rubble, BlockState turf, BlockState plant) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("rock").forGetter(Config::rock),
                BlockState.CODEC.fieldOf("rubble").forGetter(Config::rubble),
                BlockState.CODEC.fieldOf("turf").forGetter(Config::turf),
                BlockState.CODEC.fieldOf("plant").forGetter(Config::plant)).apply(i, Config::new));
    }

    public SeaStackFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        Config config = ctx.config();
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX(), cz = o.getZ();
        int floor = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx, cz);
        int surface = SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
        int depth = surface - floor;
        if (depth < 1 || depth > 9) return false;
        if (!level.getBlockState(new BlockPos(cx, surface - 1, cz)).is(Blocks.WATER)) return false;
        if (!landNear(level, cx, cz, surface)) return false;
        int r = 1 + random.nextInt(3);
        int above = 5 + random.nextInt(6) + r * 3;
        boolean grass = r >= 2 && random.nextInt(3) > 0;
        stack(level, random, config, cx, cz, floor, surface, r, above, grass);
        if (random.nextInt(3) == 0) {
            float a = random.nextFloat() * Mth.TWO_PI;
            int d = r + 3 + random.nextInt(3);
            int sx = cx + Math.round(Mth.cos(a) * d), sz = cz + Math.round(Mth.sin(a) * d);
            int sf = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, sx, sz);
            int ss = SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
            // The stump stands in the same shallows: open water over it, not a wet patch or plants on the shore.
            if (ss - sf >= 1 && ss - sf <= 9 && ss == surface && level.getBlockState(new BlockPos(sx, ss - 1, sz)).is(Blocks.WATER)) stack(level, random, config, sx, sz, sf, ss, 1, 1 + random.nextInt(4), false);
        }
        return true;
    }

    /** True when dry land at or above sea level lies within about a dozen blocks, so stacks stay off open sea. */
    private static boolean landNear(WorldGenLevel level, int cx, int cz, int sea) {
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12;
            for (int d = 4; d <= 14; d += 2) {
                int x = cx + Math.round(Mth.cos(a) * d), z = cz + Math.round(Mth.sin(a) * d);
                if (!SaxumWorld.reachable(level, x, z)) continue;   // past the generating region
                int g = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (g >= sea && g == SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z)) return true;
            }
        }
        return false;
    }

    private static void stack(WorldGenLevel level, RandomSource random, Config config, int cx, int cz, int floor, int sea, int r, int above, boolean grass) {
        BlockState chalk = config.rock();
        BlockState rubble = config.rubble();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        float p1 = random.nextFloat() * Mth.TWO_PI, p2 = random.nextFloat() * Mth.TWO_PI;
        int top = sea + above;
        float leanX = (random.nextFloat() - 0.5F) * 0.12F, leanZ = (random.nextFloat() - 0.5F) * 0.12F;
        for (int y = floor - 2; y < top; y++) {
            int dy = y - floor;
            float rr = r + 0.45F;
            if (y < floor + 1) rr += 1.0F;                      // a skirt of rubble on the sea floor
            if (Math.abs(y - sea) <= 1) rr -= 0.5F;             // the wave-cut notch
            if (y >= top - 2) rr -= 0.3F;
            float ox = leanX * dy, oz = leanZ * dy;
            int ri = (int) Math.ceil(rr + 1);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    float a = (float) Mth.atan2(dz, dx);
                    float edge = rr * (1.0F + 0.14F * Mth.sin(2 * a + p1 + y * 0.45F) + 0.1F * Mth.sin(3 * a + p2 - y * 0.3F));
                    float fx = dx - ox, fz = dz - oz;
                    if (fx * fx + fz * fz > edge * edge) continue;
                    m.set(cx + dx, y, cz + dz);
                    if (level.isOutsideBuildHeight(m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (here.hasBlockEntity()) continue;
                    if (y < floor && here.isSolidRender()) continue;
                    if (y >= sea && !here.canBeReplaced()) continue;
                    boolean low = y <= sea + 1;
                    level.setBlock(m, low && random.nextFloat() < 0.35F ? rubble : chalk, 2);
                }
            }
        }
        if (grass) {
            float rr = r - 0.3F;
            int ri = (int) Math.ceil(rr);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > rr * rr) continue;
                    int x = cx + dx + Math.round(leanX * (top - 1 - floor)), z = cz + dz + Math.round(leanZ * (top - 1 - floor));
                    m.set(x, top - 1, z);
                    if (level.getBlockState(m).is(chalk.getBlock()) && level.getBlockState(m.above()).isAir()) {
                        level.setBlock(m, config.turf(), 2);
                        if (random.nextInt(3) == 0) level.setBlock(m.above(), config.plant(), 2);
                    }
                }
            }
        }
    }

}
