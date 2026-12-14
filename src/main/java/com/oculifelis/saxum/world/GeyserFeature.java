package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.oculifelis.saxum.Saxum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * An Ash Fields geyser: a low Terracite sinter mound around one geyser vent, a shallow ring pool round the mouth, a
 * stepped lip with polished Terracite accents and a skirt that fades into the ground. Placed only on dry, fairly level
 * ground; the feature finds the surface itself.
 */
public class GeyserFeature extends Feature<NoneFeatureConfiguration> {
    public GeyserFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static BlockState block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Saxum.id(path)).defaultBlockState();
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX();
        int cz = o.getZ();
        int ground = height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx, cz);
        if (ground != height(level, Heightmap.Types.WORLD_SURFACE_WG, cx, cz)) return false;
        if (!level.getBlockState(new BlockPos(cx, ground - 1, cz)).isSolidRender()) return false;
        int r = 3 + random.nextInt(2);
        // dry and level enough: every column within the skirt stays within two blocks of the centre
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > (r + 0.5) * (r + 0.5)) continue;
                int g = height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx + dx, cz + dz);
                if (g != height(level, Heightmap.Types.WORLD_SURFACE_WG, cx + dx, cz + dz) || Math.abs(g - ground) > 2) return false;
            }
        }
        BlockState rock = block("terracite");
        BlockState polished = block("polished_terracite");
        BlockState vent = block("geyser_vent");
        BlockState water = Blocks.WATER.defaultBlockState();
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
                int g = height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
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
                    level.setBlock(m.set(x, top, z), vent, 2);
                    level.setBlock(m.set(x, top - 1, z), rock, 2);
                    level.setBlock(m.set(x, top - 2, z), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
                    level.scheduleTick(new BlockPos(x, top, z), vent.getBlock(), 1);
                } else if (d < 1.6) {
                    level.setBlock(m.set(x, top, z), water, 2);
                    level.setBlock(m.set(x, top - 1, z), polished, 2);
                } else if (d < 2.7) {
                    level.setBlock(m.set(x, top, z), random.nextFloat() < 0.3 ? polished : rock, 2);
                } else if (random.nextFloat() < 0.18) {
                    BlockPos s = new BlockPos(x, raise, z);
                    if (!blocked(level, s)) level.setBlock(s, polished, 2);
                }
            }
        }
        return true;
    }

    private static boolean blocked(WorldGenLevel level, BlockPos p) {
        return level.isOutsideBuildHeight(p) || level.getBlockState(p).hasBlockEntity();
    }

    /** Worldgen heightmaps while the chunk generates; the final ones once it is done (placed by command). */
    private static int height(WorldGenLevel level, Heightmap.Types wg, int x, int z) {
        boolean done = level.getChunk(x >> 4, z >> 4) instanceof LevelChunk;
        Heightmap.Types t = !done ? wg : wg == Heightmap.Types.OCEAN_FLOOR_WG ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.WORLD_SURFACE;
        return level.getHeight(t, x, z);
    }
}
