package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * A drained lava tube: a long, gently winding tunnel with a flat floor through its host rock. Its roof and floor carry
 * the rock's pointed dripstone, a contained lava stream runs down part of the floor, nodules stud the walls, and where
 * the ground above is thin the roof has fallen in to make a skylight.
 */
public class LavaTubeFeature extends Feature<LavaTubeFeature.Config> {
    public record Config(BlockState host, BlockState dripDown, BlockState dripUp, BlockState nodule, IntProvider halfLength,
            IntProvider width, IntProvider height, float dripChance, float noduleChance, float lavaChance,
            int skylightDepth) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("host").forGetter(Config::host),
                BlockState.CODEC.fieldOf("drip_down").forGetter(Config::dripDown),
                BlockState.CODEC.fieldOf("drip_up").forGetter(Config::dripUp),
                BlockState.CODEC.fieldOf("nodule").forGetter(Config::nodule),
                IntProviders.codec(4, 22).fieldOf("half_length").forGetter(Config::halfLength),
                IntProviders.codec(1, 4).fieldOf("width").forGetter(Config::width),
                IntProviders.codec(2, 5).fieldOf("height").forGetter(Config::height),
                Codec.floatRange(0, 1).optionalFieldOf("drip_chance", 0.15F).forGetter(Config::dripChance),
                Codec.floatRange(0, 1).optionalFieldOf("nodule_chance", 0.03F).forGetter(Config::noduleChance),
                Codec.floatRange(0, 1).optionalFieldOf("lava_chance", 0.5F).forGetter(Config::lavaChance),
                Codec.intRange(0, 40).optionalFieldOf("skylight_depth", 20).forGetter(Config::skylightDepth))
                .apply(i, Config::new));
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState LAVA = Blocks.LAVA.defaultBlockState();

    public LavaTubeFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        if (!level.getBlockState(o).is(c.host().getBlock())) return false;

        // the centre line: walk both ways from the origin, turning slowly, never more than 22 blocks out
        int half = c.halfLength().sample(random);
        // keep every block the tube touches (walls, nodules, skylight rim) inside the origin chunk and its neighbours,
        // the only chunks a generating region can read and write
        int margin = c.width().maxInclusive() + 3;
        int chunkX = o.getX() & ~15, chunkZ = o.getZ() & ~15;
        int minX = chunkX - 16 + margin, maxX = chunkX + 31 - margin, minZ = chunkZ - 16 + margin, maxZ = chunkZ + 31 - margin;
        float angle = random.nextFloat() * Mth.TWO_PI;
        List<double[]> line = new ArrayList<>();
        for (int dir = -1; dir <= 1; dir += 2) {
            double x = o.getX() + 0.5, y = o.getY(), z = o.getZ() + 0.5;
            float a = angle + (dir < 0 ? Mth.PI : 0);
            for (int s = 0; s < half; s++) {
                line.add(new double[] {x, y, z});
                a += (random.nextFloat() - 0.5F) * 0.35F;
                x += Mth.cos(a);
                z += Mth.sin(a);
                if (random.nextInt(6) == 0) y += random.nextBoolean() ? 1 : -1;
                if (Math.abs(x - o.getX()) > 22 || Math.abs(z - o.getZ()) > 22) break;
                int fx = Mth.floor(x), fz = Mth.floor(z);
                if (fx < minX || fx > maxX || fz < minZ || fz > maxZ) break;
            }
        }
        int w = c.width().sample(random), h = c.height().sample(random);

        // carve: a flat-floored oval section around every point of the line, only through solid rock
        Set<BlockPos> air = new HashSet<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (double[] p : line) {
            int px = Mth.floor(p[0]), py = Mth.floor(p[1]), pz = Mth.floor(p[2]);
            for (int dx = -w; dx <= w; dx++) {
                for (int dz = -w; dz <= w; dz++) {
                    double r = (dx * dx + dz * dz) / (double) (w * w + 1);
                    if (r > 1.0) continue;
                    int top = py + (int) Math.round(h * Math.sqrt(1.0 - r));
                    for (int y = py; y <= top; y++) {
                        m.set(px + dx, y, pz + dz);
                        if (!carvable(level, m)) continue;
                        air.add(m.immutable());
                    }
                }
            }
        }
        if (air.size() < 20) return false;
        for (BlockPos p : air) level.setBlock(p, AIR, 2);

        // lava stream down the middle of part of the floor, kept in by rock on every side
        if (random.nextFloat() < c.lavaChance()) {
            int from = random.nextInt(Math.max(1, line.size() / 2)), to = Math.min(line.size(), from + 6 + random.nextInt(10));
            for (int s = from; s < to; s++) {
                double[] p = line.get(s);
                BlockPos q = new BlockPos(Mth.floor(p[0]), Mth.floor(p[1]) - 1, Mth.floor(p[2]));
                if (contained(level, q)) level.setBlock(q, LAVA, 2);
            }
        }

        for (BlockPos p : air) {
            BlockPos up = p.above(), down = p.below();
            // roof drips hang where there is rock above and air below
            if (!air.contains(up) && level.getBlockState(up).is(c.host().getBlock()) && air.contains(down)
                    && random.nextFloat() < c.dripChance()) {
                level.setBlock(p, c.dripDown(), 2);
            } else if (!air.contains(down) && level.getBlockState(down).is(c.host().getBlock()) && air.contains(up)
                    && random.nextFloat() < c.dripChance() * 0.6F) {
                level.setBlock(p, c.dripUp(), 2);
            }
            // nodules in the walls
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos wpos = p.relative(d);
                if (!air.contains(wpos) && level.getBlockState(wpos).is(c.host().getBlock())
                        && random.nextFloat() < c.noduleChance()) {
                    level.setBlock(wpos, c.nodule(), 2);
                }
            }
        }

        skylight(level, random, c, line, air);
        return true;
    }

    /** Where the rock over the roof is thin, the roof has fallen in: a ragged shaft up to the open air, rubble below. */
    private static void skylight(WorldGenLevel level, RandomSource random, Config c, List<double[]> line, Set<BlockPos> air) {
        if (c.skylightDepth() <= 0 || line.isEmpty()) return;
        double[] p = line.get(random.nextInt(line.size()));
        int x = Mth.floor(p[0]), z = Mth.floor(p[2]);
        int roof = Mth.floor(p[1]);
        while (air.contains(new BlockPos(x, roof + 1, z))) roof++;
        int surface = SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int ocean = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        if (surface != ocean || surface - roof > c.skylightDepth() || surface - roof < 3) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = roof + 1; y <= surface; y++) {
            int r = y > surface - 2 ? 2 : 1;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r + (random.nextInt(3) == 0 ? 1 : 0)) continue;
                    m.set(x + dx, y, z + dz);
                    if (carvable(level, m)) level.setBlock(m, AIR, 2);
                }
            }
        }
        // a heap of fallen roof on the floor below the hole
        int floorY = Mth.floor(p[1]);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                m.set(x + dx, floorY, z + dz);
                if (!level.isOutsideBuildHeight(m) && level.getBlockState(m).isAir() && (dx == 0 && dz == 0 || random.nextBoolean())) {
                    level.setBlock(m, c.host(), 2);
                }
            }
        }
    }

    private static boolean carvable(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || !s.getFluidState().isEmpty() || SaxumWorld.locked(level, p)) return false;
        if (!level.getFluidState(p.above()).isEmpty()) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!level.getFluidState(p.relative(d)).isEmpty()) return false;
        }
        return s.isSolidRender();
    }

    /** Lava only goes where rock surrounds it below and on all four sides, so it never spills. */
    private static boolean contained(WorldGenLevel level, BlockPos q) {
        if (SaxumWorld.locked(level, q)) return false;
        if (!level.getBlockState(q).isSolidRender() || !level.getBlockState(q.below()).isSolidRender()) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState n = level.getBlockState(q.relative(d));
            if (!n.isSolidRender() && !n.is(Blocks.LAVA)) return false;
        }
        return true;
    }
}
