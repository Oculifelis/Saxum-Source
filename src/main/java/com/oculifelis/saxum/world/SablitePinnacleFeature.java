package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A glittering Sablite spire on a Nether floor. Its sizes come from the config, picked by weight: needles, twin
 * needles, spires, broad towers, pinnacles with needles round their foot. The spire leans and wavers as it rises
 * and veins wind up round its face as smooth unbroken threads, swelling where they cross, sometimes forking, with
 * now and then a ring of a second ore round the waist. A skirt spreads round the foot. The feature scans down from
 * the placement height for a floor and keeps the spire under any ceiling along its whole lean.
 * <p>
 * Every block, size and vein setting is in the configured feature, so a datapack can retune or reskin it.
 */
public class SablitePinnacleFeature extends Feature<SablitePinnacleFeature.Config> {
    /** One size of spire. needles: small spires round the foot. twin_chance: a second, shorter spire beside it. */
    public record Size(int weight, IntProvider height, IntProvider radius, float taper, IntProvider needles,
            float twinChance) {
        public static final Codec<Size> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 1000).fieldOf("weight").forGetter(Size::weight),
                IntProviders.codec(3, 48).fieldOf("height").forGetter(Size::height),
                IntProviders.codec(1, 5).fieldOf("radius").forGetter(Size::radius),
                Codec.floatRange(0.3F, 0.95F).optionalFieldOf("taper", 0.85F).forGetter(Size::taper),
                IntProviders.codec(0, 8).optionalFieldOf("needles", ConstantInt.of(0)).forGetter(Size::needles),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("twin_chance", 0.0F).forGetter(Size::twinChance))
                .apply(i, Size::new));
    }

    /**
     * The veins. ore: the main thread; crossing: where two threads of ore meet; accent: the ore of some threads and
     * of the waist rings. count = base + per_radius x radius, plus up to one more.
     */
    public record Veins(BlockState ore, BlockState crossing, Optional<BlockState> accent, float accentChance,
            int base, float perRadius, float branchChance, float swellChance, float ringChance) {
        public static final Codec<Veins> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("ore").forGetter(Veins::ore),
                BlockState.CODEC.fieldOf("crossing").forGetter(Veins::crossing),
                BlockState.CODEC.optionalFieldOf("accent").forGetter(Veins::accent),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("accent_chance", 0.4F).forGetter(Veins::accentChance),
                Codec.intRange(0, 8).optionalFieldOf("base", 1).forGetter(Veins::base),
                Codec.floatRange(0.0F, 4.0F).optionalFieldOf("per_radius", 1.0F).forGetter(Veins::perRadius),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("branch_chance", 0.35F).forGetter(Veins::branchChance),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("swell_chance", 0.12F).forGetter(Veins::swellChance),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("ring_chance", 0.3F).forGetter(Veins::ringChance))
                .apply(i, Veins::new));
    }

    public record Config(BlockState body, List<Size> sizes, Veins veins, BlockStateProvider skirt, int skirtWidth,
            int maxReach) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("body").forGetter(Config::body),
                Size.CODEC.listOf().fieldOf("sizes").forGetter(Config::sizes),
                Veins.CODEC.fieldOf("veins").forGetter(Config::veins),
                BlockStateProvider.CODEC.fieldOf("skirt").forGetter(Config::skirt),
                Codec.intRange(0, 6).optionalFieldOf("skirt_width", 3).forGetter(Config::skirtWidth),
                Codec.intRange(4, 15).optionalFieldOf("max_reach", 13).forGetter(Config::maxReach))
                .apply(i, Config::new));
    }

    public SablitePinnacleFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        if (c.sizes().isEmpty()) return false;
        int floor = floorAt(level, o.getX(), o.getY(), o.getZ(), 32);
        if (floor == Integer.MIN_VALUE) return false;
        int[] weights = new int[c.sizes().size()];
        for (int k = 0; k < weights.length; k++) weights[k] = c.sizes().get(k).weight();
        Size size = c.sizes().get(SpireShape.pick(weights, random.nextInt(SpireShape.total(weights))));
        int height = size.height().sample(random);
        int radius = size.radius().sample(random);
        SpireShape.Path path = spire(level, random, c, o.getX(), floor, o.getZ(), height, radius, size.taper(), c.maxReach());
        if (path == null) return false;
        skirt(level, random, c, o.getX(), floor, o.getZ(), radius);
        // A twin: a shorter spire leaning off the same foot.
        if (size.twinChance() > 0 && random.nextFloat() < size.twinChance()) {
            float a = random.nextFloat() * Mth.TWO_PI;
            int d = radius + 1;
            int x = o.getX() + Math.round(Mth.cos(a) * d), z = o.getZ() + Math.round(Mth.sin(a) * d);
            int f = floorAt(level, x, floor + 3, z, 8);
            if (f != Integer.MIN_VALUE) spire(level, random, c, x, f, z, Math.max(4, path.height() * (5 + random.nextInt(3)) / 10), radius,
                    size.taper(), c.maxReach() - d);
        }
        // Needles round the foot of the big ones, kept inside the reach.
        int needles = size.needles().sample(random);
        for (int k = 0; k < needles; k++) {
            float a = random.nextFloat() * Mth.TWO_PI;
            int d = Math.min(radius + 2 + random.nextInt(3), c.maxReach() - 5);
            if (d <= radius) continue;
            int x = o.getX() + Math.round(Mth.cos(a) * d), z = o.getZ() + Math.round(Mth.sin(a) * d);
            int f = floorAt(level, x, floor + 3, z, 8);
            if (f != Integer.MIN_VALUE) spire(level, random, c, x, f, z, Math.min(4 + random.nextInt(6), Math.max(4, path.height() / 2)), 1,
                    0.85F, c.maxReach() - d);
        }
        return true;
    }

    /** The first floor below (x, from, z) within depth blocks, or Integer.MIN_VALUE if the start is not air or fluid comes first
     * (floors below y 0 are real floors). */
    private static int floorAt(WorldGenLevel level, int x, int from, int z, int depth) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, from, z);
        if (level.isOutsideBuildHeight(m) || !level.getBlockState(m).isAir()) return Integer.MIN_VALUE;
        for (int i = 0; i < depth; i++) {
            m.move(0, -1, 0);
            if (level.isOutsideBuildHeight(m)) return Integer.MIN_VALUE;
            BlockState s = level.getBlockState(m);
            if (!s.getFluidState().isEmpty()) return Integer.MIN_VALUE;
            if (s.isSolidRender()) return m.getY() + 1;
        }
        return Integer.MIN_VALUE;
    }

    /**
     * Builds one spire with its veins and returns its shape, or null when there is no room. The height is cut to
     * leave two blocks of air over the tip, checked along the leaning centre line, not only straight up.
     */
    private static SpireShape.Path spire(WorldGenLevel level, RandomSource random, Config c, int cx, int floor, int cz,
            int height, int radius, float taper, int maxReach) {
        float p1 = random.nextFloat() * Mth.TWO_PI, p2 = random.nextFloat() * Mth.TWO_PI;
        float leanA = random.nextFloat() * Mth.TWO_PI;
        float wanted = random.nextFloat() * 0.18F;
        SpireShape.Path path = SpireShape.path(height, radius, taper, leanA, SpireShape.clampLean(height, radius, taper, wanted, maxReach), p1, p2);
        int room = room(level, path, cx, floor, cz);
        if (room - 2 < height) {
            height = room - 2;
            if (height < 4) return null;
            path = SpireShape.path(height, radius, taper, leanA, SpireShape.clampLean(height, radius, taper, wanted, maxReach), p1, p2);
        }
        BlockState body = c.body();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -SpireShape.FOOT; dy < height; dy++) {
            int i = dy + SpireShape.FOOT;
            float ox = path.ox()[i], oz = path.oz()[i], rad = path.rad()[i];
            int ri = (int) Math.ceil(rad * 1.12F + Math.max(Math.abs(ox), Math.abs(oz)));
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    float fx = dx - ox, fz = dz - oz;
                    float a = (float) Mth.atan2(fz, fx);
                    float edge = rad * (1.0F + 0.12F * Mth.sin(3 * a + p1 + dy * 0.5F));
                    if (fx * fx + fz * fz > edge * edge) continue;
                    if (dy == height - 1 && (dx != Math.round(ox) || dz != Math.round(oz))) continue;
                    m.set(cx + dx, floor + dy, cz + dz);
                    if (level.isOutsideBuildHeight(m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (here.hasBlockEntity() || !here.getFluidState().isEmpty()) continue;
                    if (dy < 0 ? here.isAir() : !here.canBeReplaced()) continue;
                    level.setBlock(m, body, 2);
                }
            }
        }
        veins(level, random, c, path, cx, floor, cz, radius);
        return path;
    }

    /** Layers of air above the floor along the spire's centre line, up to its height plus two. */
    private static int room(WorldGenLevel level, SpireShape.Path path, int cx, int floor, int cz) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int last = path.layers() - 1;
        for (int dy = 0; dy < path.height() + 2; dy++) {
            int i = Math.min(dy + SpireShape.FOOT, last);
            m.set(cx + Math.round(path.ox()[i]), floor + dy, cz + Math.round(path.oz()[i]));
            if (level.isOutsideBuildHeight(m) || !level.getBlockState(m).isAir()) return dy;
        }
        return path.height() + 2;
    }

    // ---------------------------------------------------------------- veins
    private static void veins(WorldGenLevel level, RandomSource random, Config c, SpireShape.Path path, int cx, int floor,
            int cz, int radius) {
        Veins v = c.veins();
        int height = path.height();
        int count = v.base() + Math.round(v.perRadius() * radius) + random.nextInt(2);
        float spread = Mth.TWO_PI / Math.max(1, count);
        for (int k = 0; k < count; k++) {
            // Start points spread round the spire so threads do not bunch on one side.
            float start = k * spread + (random.nextFloat() - 0.5F) * spread * 0.6F;
            float turn = (random.nextBoolean() ? 1 : -1) * (0.12F + random.nextFloat() * 0.16F);
            float phase = random.nextFloat() * Mth.TWO_PI;
            BlockState ore = radius >= 2 && v.accent().isPresent() && random.nextFloat() < v.accentChance() ? v.accent().get() : v.ore();
            int from = random.nextInt(2);
            int to = height - 1 - random.nextInt(Math.max(1, height / 4));
            thread(level, random, c, path, cx, floor, cz, start, turn, phase, from, to, ore, true);
        }
        // Waist rings of the accent ore round the bigger spires.
        if (radius >= 2 && v.accent().isPresent() && random.nextFloat() < v.ringChance()) {
            int rings = 1 + (radius >= 3 && random.nextBoolean() ? 1 : 0);
            for (int k = 0; k < rings; k++) {
                int dy = 2 + random.nextInt(Math.max(1, height / 2));
                ring(level, c, path, cx, floor, cz, dy, v.accent().get());
            }
        }
    }

    /** One vein from layer from to layer to, joined face to face, with a chance to fork once. */
    private static void thread(WorldGenLevel level, RandomSource random, Config c, SpireShape.Path path, int cx, int floor,
            int cz, float start, float turn, float phase, int from, int to, BlockState ore, boolean mayFork) {
        Veins v = c.veins();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] prev = null;
        int forkAt = mayFork && random.nextFloat() < v.branchChance() ? from + 3 + random.nextInt(Math.max(1, (to - from) / 2)) : -1;
        for (int dy = from; dy < to; dy++) {
            float a = SpireShape.veinAngle(start, turn, 0.35F, phase, dy);
            int[] cell = surface(level, c, path, cx, floor, cz, dy, a);
            if (cell == null) {
                prev = null;
                continue;
            }
            if (prev != null) {
                // Walk this layer from under the last cell to the new one, so the thread never breaks at a corner.
                for (int[] j : SpireShape.join(prev[0], prev[1], cell[0], cell[1])) {
                    if (Math.abs(j[0] - cx) > 15 || Math.abs(j[1] - cz) > 15) break;
                    mark(level, c, m.set(j[0], floor + dy, j[1]), ore);
                }
            } else {
                mark(level, c, m.set(cell[0], floor + dy, cell[1]), ore);
            }
            // Now and then the thread swells a block wider along the face.
            if (random.nextFloat() < v.swellChance()) {
                float a2 = a + 0.5F / Math.max(1.0F, path.rad()[dy + SpireShape.FOOT]);
                int[] side = surface(level, c, path, cx, floor, cz, dy, a2);
                if (side != null) mark(level, c, m.set(side[0], floor + dy, side[1]), ore);
            }
            prev = cell;
            if (dy == forkAt) {
                int len = 3 + random.nextInt(4);
                float back = a - turn * dy;
                thread(level, random, c, path, cx, floor, cz, back, -turn * 1.4F, phase + 1.7F, dy, Math.min(to, dy + len), ore, false);
            }
        }
    }

    /** A ring of ore round layer dy of the spire, joined face to face all the way round. */
    private static void ring(WorldGenLevel level, Config c, SpireShape.Path path, int cx, int floor, int cz, int dy, BlockState ore) {
        if (dy < 0 || dy >= path.height() - 2) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int steps = 24;
        int[] first = null, prev = null;
        for (int s = 0; s <= steps; s++) {
            int[] cell = s == steps ? first : surface(level, c, path, cx, floor, cz, dy, s * Mth.TWO_PI / steps);
            if (cell == null) continue;
            if (first == null) first = cell;
            if (prev != null) {
                for (int[] j : SpireShape.join(prev[0], prev[1], cell[0], cell[1])) mark(level, c, m.set(j[0], floor + dy, j[1]), ore);
            } else {
                mark(level, c, m.set(cell[0], floor + dy, cell[1]), ore);
            }
            prev = cell;
        }
    }

    /** The outermost body block of layer dy in direction a from the spire's centre line, or null. */
    private static int[] surface(WorldGenLevel level, Config c, SpireShape.Path path, int cx, int floor, int cz, int dy, float a) {
        int i = dy + SpireShape.FOOT;
        if (i < 0 || i >= path.layers()) return null;
        float ox = path.ox()[i], oz = path.oz()[i];
        int reach = (int) Math.ceil(path.rad()[i] * 1.12F) + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] best = null;
        float cos = Mth.cos(a), sin = Mth.sin(a);
        for (float s = 0.0F; s <= reach; s += 0.5F) {
            int x = cx + Math.round(ox + cos * s), z = cz + Math.round(oz + sin * s);
            if (isSpire(c, level.getBlockState(m.set(x, floor + dy, z)))) {
                best = new int[] {x, z};
            } else if (best != null) {
                break;
            }
        }
        return best;
    }

    /** True for the body and for vein blocks already set in it, so a later vein still finds the true face. */
    private static boolean isSpire(Config c, BlockState s) {
        Veins v = c.veins();
        return s.is(c.body().getBlock()) || s.is(v.ore().getBlock()) || s.is(v.crossing().getBlock())
                || (v.accent().isPresent() && s.is(v.accent().get().getBlock()));
    }

    /** Sets a vein block into the body; where it meets the main ore it becomes the crossing block. */
    private static void mark(WorldGenLevel level, Config c, BlockPos pos, BlockState ore) {
        BlockState here = level.getBlockState(pos);
        if (here.is(c.body().getBlock())) {
            level.setBlock(pos, ore, 2);
        } else if (here.is(c.veins().ore().getBlock()) && ore == c.veins().ore()) {
            level.setBlock(pos, c.veins().crossing(), 2);
        }
    }

    // ---------------------------------------------------------------- skirt
    /** A skirt of loose rock round the foot, thinning outward. */
    private static void skirt(WorldGenLevel level, RandomSource random, Config c, int cx, int floor, int cz, int radius) {
        int sr = radius + c.skirtWidth();
        if (c.skirtWidth() <= 0) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -sr; dx <= sr; dx++) {
            for (int dz = -sr; dz <= sr; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                if (d > sr || d < radius || random.nextFloat() > 1.0F - d / sr * 0.8F) continue;
                m.set(cx + dx, floor - 1, cz + dz);
                for (int k = 0; k < 3 && level.getBlockState(m).isAir(); k++) m.move(0, -1, 0);
                BlockState here = level.getBlockState(m);
                if (!here.isSolidRender() || here.hasBlockEntity() || isSpire(c, here)) continue;
                if (!level.getBlockState(m.above()).isAir()) continue;
                level.setBlock(m, c.skirt().getState(level, random, m), 2);
            }
        }
    }
}
