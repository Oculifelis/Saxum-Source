package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Surface landforms from the geology plan, one shape per config:
 * <ul>
 * <li>sinkhole: a funnel dropping into a flooded shaft, walls of the host rock;</li>
 * <li>pavement: bare limestone cut into clints by narrow grikes with moss and ferns in them;</li>
 * <li>scree: an apron of broken rock spilling down a slope;</li>
 * <li>cone: a stepped spring cone with a pool on top;</li>
 * <li>dome: an exfoliation dome peeling in curved sheets;</li>
 * <li>tower: a spring pool with knobbly travertine towers rising out of it and a crust round its rim;</li>
 * <li>arch: a free-standing natural arch whose span runs along a random axis;</li>
 * <li>erratic: a rounded boulder of foreign rock left on the land by old ice, sometimes with a smaller one beside it.</li>
 * </ul>
 * {@code block} is the main rock, {@code accent} the second material (wall dressing, grike floor, loose slabs, cone
 * banding, dome sheets, tower crust, arch weathering, erratic lichen), {@code fill} the fluid or plant (sinkhole water, grike fern, cone and tower pools).
 */
public class LandformFeature extends Feature<LandformFeature.Config> {
    public enum Shape implements StringRepresentable {
        SINKHOLE, PAVEMENT, SCREE, CONE, DOME, TOWER, ARCH, ERRATIC;

        public static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Config(Shape shape, BlockStateProvider block, Optional<BlockStateProvider> accent, float accentChance,
            Optional<BlockState> fill, IntProvider radius, IntProvider depth, boolean coast) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Shape.CODEC.fieldOf("shape").forGetter(Config::shape),
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                BlockStateProvider.CODEC.optionalFieldOf("accent").forGetter(Config::accent),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("accent_chance", 0.3F).forGetter(Config::accentChance),
                BlockState.CODEC.optionalFieldOf("fill").forGetter(Config::fill),
                IntProviders.codec(1, 10).fieldOf("radius").forGetter(Config::radius),
                IntProviders.codec(1, 24).optionalFieldOf("depth", net.minecraft.util.valueproviders.ConstantInt.of(4))
                        .forGetter(Config::depth),
                Codec.BOOL.optionalFieldOf("coast", false).forGetter(Config::coast))
                .apply(i, Config::new));
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public LandformFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos o = ctx.origin();
        int ground = height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
        if (ground != height(level, Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ())) return false;
        if (!level.getBlockState(new BlockPos(o.getX(), ground - 1, o.getZ())).isSolidRender()) return false;
        Config c = ctx.config();
        RandomSource random = ctx.random();
        return switch (c.shape()) {
            case SINKHOLE -> sinkhole(level, random, c, o.getX(), ground, o.getZ());
            case PAVEMENT -> pavement(level, random, c, o.getX(), ground, o.getZ());
            case SCREE -> scree(level, random, c, o.getX(), ground, o.getZ());
            case CONE -> cone(level, random, c, o.getX(), ground, o.getZ());
            case DOME -> dome(level, random, c, o.getX(), ground, o.getZ());
            case TOWER -> tower(level, random, c, o.getX(), ground, o.getZ());
            case ARCH -> arch(level, random, c, o.getX(), ground, o.getZ());
            case ERRATIC -> erratic(level, random, c, o.getX(), ground, o.getZ());
        };
    }

    private static int groundAt(WorldGenLevel level, int x, int z) {
        return height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
    }

    private static boolean blocked(WorldGenLevel level, BlockPos p) {
        return level.isOutsideBuildHeight(p) || level.getBlockState(p).hasBlockEntity();
    }

    /** Wobbly outline: the radius each way round, from two low sine harmonics. */
    private static float rim(float r, float a, float p1, float p2) {
        return r * (1.0F + 0.16F * Mth.sin(2 * a + p1) + 0.1F * Mth.sin(3 * a + p2));
    }

    // ---------------------------------------------------------------- sinkhole
    private static boolean sinkhole(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int r = c.radius().sample(random);
        int depth = c.depth().sample(random);
        // Needs fairly level, solid ground and enough rock under it.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (Math.abs(groundAt(level, cx + d.getStepX() * r, cz + d.getStepZ() * r) - ground) > 3) return false;
        }
        if (level.isOutsideBuildHeight(ground - depth - 2)) return false;
        float p1 = random.nextFloat() * Mth.TWO_PI, p2 = random.nextFloat() * Mth.TWO_PI;
        float shaft = Math.max(1.5F, r * 0.45F);
        int bottom = ground - depth;
        int water = c.fill().isPresent() ? 2 + random.nextInt(3) : 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int ri = r + 2;
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                float edge = rim(r, (float) Mth.atan2(dz, dx), p1, p2);
                if (d > edge) continue;
                int x = cx + dx, z = cz + dz;
                int top = groundAt(level, x, z);
                // Funnel: steep shaft in the middle, sloping ring out to the rim.
                int floor = d <= shaft ? bottom : ground - 1 - Math.round((depth - 1) * (1.0F - (d - shaft) / (edge - shaft)) * 0.55F);
                for (int y = top + 2; y > floor; y--) {
                    m.set(x, y, z);
                    if (blocked(level, m)) continue;
                    BlockState s = level.getBlockState(m);
                    if (y > top - 1 && !s.canBeReplaced()) continue;
                    if (!s.isAir()) level.setBlock(m, AIR, 2);
                }
            }
        }
        // Line the cut faces with host rock (dirt and gravel walls look wrong) and dress some with the accent.
        for (int dx = -ri - 1; dx <= ri + 1; dx++) {
            for (int dz = -ri - 1; dz <= ri + 1; dz++) {
                int x = cx + dx, z = cz + dz;
                for (int y = ground - 1; y >= bottom - 1; y--) {
                    m.set(x, y, z);
                    BlockState s = level.getBlockState(m);
                    if (s.isAir() || !s.getFluidState().isEmpty() || blocked(level, m)) continue;
                    if (!touchesAir(level, m)) continue;
                    boolean soil = !s.isSolidRender() || s.is(net.minecraft.tags.BlockTags.DIRT)
                            || s.is(Blocks.GRAVEL) || s.is(Blocks.SAND);
                    if (y >= ground - 2 && s.is(net.minecraft.tags.BlockTags.DIRT) && level.getBlockState(m.above()).isAir()) continue;
                    if (c.accent().isPresent() && y < ground - 2 && random.nextFloat() < c.accentChance()) {
                        level.setBlock(m, c.accent().get().getState(level, random, m), 2);
                    } else if (soil) {
                        level.setBlock(m, c.block().getState(level, random, m), 2);
                    }
                }
            }
        }
        // Flood the bottom of the shaft, sealing any cave the shaft broke into so the water stays put.
        if (water > 0) {
            BlockState fill = c.fill().get();
            int si = (int) Math.ceil(shaft) + 1;
            for (int y = bottom + 1; y <= bottom + water; y++) {
                for (int dx = -si; dx <= si; dx++) {
                    for (int dz = -si; dz <= si; dz++) {
                        m.set(cx + dx, y, cz + dz);
                        if (!level.getBlockState(m).isAir() || blocked(level, m)) continue;
                        seal(level, random, c, m);
                        level.setBlock(m, fill, 2);
                    }
                }
            }
        }
        return true;
    }

    private static boolean touchesAir(WorldGenLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(p.relative(d)).isAir()) return true;
        }
        return false;
    }

    private static void seal(WorldGenLevel level, RandomSource random, Config c, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (d == Direction.UP) continue;
            BlockPos q = p.relative(d);
            if (blocked(level, q)) continue;
            BlockState s = level.getBlockState(q);
            if (s.isAir() && d != Direction.DOWN && Math.abs(q.getX() - p.getX()) + Math.abs(q.getZ() - p.getZ()) > 0) {
                // A neighbour that is air outside the shaft is a cave: wall it off.
                if (!insideCarve(level, q)) level.setBlock(q, c.block().getState(level, random, q), 2);
            } else if (d == Direction.DOWN && (s.isAir() || !s.getFluidState().isEmpty() && !s.getFluidState().isSource())) {
                level.setBlock(q, c.block().getState(level, random, q), 2);
            }
        }
    }

    /** Air with open sky above it belongs to the sinkhole; air under rock is a cave. */
    private static boolean insideCarve(WorldGenLevel level, BlockPos q) {
        return q.getY() >= height(level, Heightmap.Types.WORLD_SURFACE_WG, q.getX(), q.getZ());
    }

    // ---------------------------------------------------------------- pavement
    private static boolean pavement(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int r = c.radius().sample(random);
        float p1 = random.nextFloat() * Mth.TWO_PI, p2 = random.nextFloat() * Mth.TWO_PI;
        int sx = 3 + random.nextInt(2), sz = 2 + random.nextInt(2);
        int ox = random.nextInt(sx), oz = random.nextInt(sz);
        boolean alongX = random.nextBoolean();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int ri = r + 2;
        int placed = 0;
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                if (d > rim(r, (float) Mth.atan2(dz, dx), p1, p2)) continue;
                int x = cx + dx, z = cz + dz;
                int top = groundAt(level, x, z);
                if (Math.abs(top - ground) > 1 || top != height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) && top != ground) continue;
                int y = ground - 1;
                // Clints are long blocks; joints run straight one way and staggered the other.
                int a = alongX ? dx : dz, b = alongX ? dz : dx;
                int row = Math.floorDiv(b + oz, sz);
                boolean cross = Math.floorMod(b + oz, sz) == 0;
                boolean joint = Math.floorMod(a + ox + (row & 1) * 2, sx) == 0;
                for (int k = 0; k <= 2; k++) {
                    m.set(x, y + 1 + k, z);
                    if (blocked(level, m)) continue;
                    BlockState s = level.getBlockState(m);
                    if (!s.isAir() && s.canBeReplaced() && s.getFluidState().isEmpty()) level.setBlock(m, AIR, 2);
                }
                if (top > ground) {
                    m.set(x, ground, z);
                    if (!blocked(level, m)) level.setBlock(m, AIR, 2);
                }
                if (cross || joint) {
                    int g = 1 + (random.nextFloat() < 0.4F ? 1 : 0);
                    for (int k = 0; k < g; k++) {
                        m.set(x, y - k, z);
                        if (!blocked(level, m)) level.setBlock(m, AIR, 2);
                    }
                    m.set(x, y - g, z);
                    if (!blocked(level, m)) {
                        BlockState floor = c.accent().isPresent() ? c.accent().get().getState(level, random, m)
                                : c.block().getState(level, random, m);
                        level.setBlock(m, floor, 2);
                        if (c.fill().isPresent() && random.nextFloat() < c.accentChance()) {
                            m.set(x, y - g + 1, z);
                            if (c.fill().get().canSurvive(level, m)) level.setBlock(m, c.fill().get(), 2);
                        }
                    }
                } else {
                    for (int k = 0; k <= 1; k++) {
                        m.set(x, y - k, z);
                        if (!blocked(level, m)) level.setBlock(m, c.block().getState(level, random, m), 2);
                    }
                }
                placed++;
            }
        }
        return placed > 0;
    }

    // ---------------------------------------------------------------- scree
    private static boolean scree(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int r = c.radius().sample(random);
        // Find downhill.
        Direction down = null;
        int drop = 1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int g = ground - groundAt(level, cx + d.getStepX() * r, cz + d.getStepZ() * r);
            if (g > drop) {
                drop = g;
                down = d;
            }
        }
        if (down == null) return false;
        int len = r * 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int along = 0; along <= len; along++) {
            float half = 1.0F + (float) along / len * r * 0.9F;
            int hi = (int) Math.ceil(half);
            for (int side = -hi; side <= hi; side++) {
                float e = Math.abs(side) / half;
                if (e > 1.0F || random.nextFloat() < e * e * 0.7F) continue;
                int x = cx + down.getStepX() * along + down.getClockWise().getStepX() * side;
                int z = cz + down.getStepZ() * along + down.getClockWise().getStepZ() * side;
                int top = groundAt(level, x, z);
                if (top != height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z)) continue;
                m.set(x, top - 1, z);
                if (blocked(level, m) || !level.getBlockState(m).isSolidRender()) continue;
                level.setBlock(m, c.block().getState(level, random, m), 2);
                m.set(x, top - 2, z);
                if (!blocked(level, m) && level.getBlockState(m).isSolidRender() && random.nextBoolean()) {
                    level.setBlock(m, c.block().getState(level, random, m), 2);
                }
                m.set(x, top, z);
                BlockState above = level.getBlockState(m);
                if (!blocked(level, m) && above.canBeReplaced() && above.getFluidState().isEmpty()) {
                    // Loose blocks lie thicker toward the foot of the slope.
                    float loose = c.accentChance() * (0.4F + (float) along / len);
                    if (c.accent().isPresent() && random.nextFloat() < loose) {
                        level.setBlock(m, c.accent().get().getState(level, random, m), 2);
                    } else if (!above.isAir()) {
                        level.setBlock(m, AIR, 2);
                    }
                }
                placed++;
            }
        }
        return placed > 0;
    }

    // ---------------------------------------------------------------- spring cone
    private static boolean cone(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int h = c.depth().sample(random);
        int r = Math.max(h, c.radius().sample(random));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy < h; dy++) {
            float t = dy <= 0 ? 0 : (float) dy / h;
            float rr = Math.max(1.6F, r * (1.0F - t) + 0.4F);
            int ri = (int) Math.ceil(rr);
            // Banded travertine: whole rings of the accent now and then.
            boolean band = c.accent().isPresent() && dy > 0 && random.nextFloat() < c.accentChance();
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > rr * rr) continue;
                    m.set(cx + dx, ground + dy, cz + dz);
                    if (blocked(level, m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (!here.getFluidState().isEmpty()) continue;
                    if (dy < 0 ? here.isAir() : !here.canBeReplaced()) continue;
                    level.setBlock(m, band ? c.accent().get().getState(level, random, m) : c.block().getState(level, random, m), 2);
                }
            }
        }
        if (c.fill().isPresent()) {
            m.set(cx, ground + h - 1, cz);
            if (!blocked(level, m)) level.setBlock(m, c.fill().get(), 2);
            m.set(cx, ground + h, cz);
            if (!blocked(level, m) && level.getBlockState(m).canBeReplaced()) level.setBlock(m, AIR, 2);
        }
        return true;
    }

    // ---------------------------------------------------------------- spring towers
    private static boolean tower(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int r = c.radius().sample(random);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (Math.abs(groundAt(level, cx + d.getStepX() * (r + 1), cz + d.getStepZ() * (r + 1)) - ground) > 2) return false;
        }
        float p1 = random.nextFloat() * Mth.TWO_PI, p2 = random.nextFloat() * Mth.TWO_PI;
        int surface = ground - 1;           // water level, one below the old ground
        int floor = surface - 1 - random.nextInt(2);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int ri = r + 2;
        // Basin: rock floor, water, a raised crust round the edge.
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                float edge = rim(r, (float) Mth.atan2(dz, dx), p1, p2);
                if (d > edge + 1.3F) continue;
                int x = cx + dx, z = cz + dz;
                boolean lip = d > edge;
                int bottom = lip ? surface - 2 : floor - 1;
                int top = lip ? surface + (d < edge + 0.7F && random.nextFloat() < 0.6F ? 1 : 0) : surface;
                for (int y = bottom; y <= ground + 2; y++) {
                    m.set(x, y, z);
                    if (blocked(level, m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (y > top) {
                        if (here.canBeReplaced() && !here.isAir() && here.getFluidState().isEmpty()) level.setBlock(m, AIR, 2);
                        continue;
                    }
                    if (lip || y < floor) {
                        if (lip && y < groundAt(level, x, z) - 1 && !here.isAir()) continue;   // keep buried ground as it is
                        boolean crust = c.accent().isPresent() && (y >= surface) && random.nextFloat() < c.accentChance();
                        level.setBlock(m, crust ? c.accent().get().getState(level, random, m) : c.block().getState(level, random, m), 2);
                    } else if (y == floor && random.nextFloat() < 0.5F) {
                        level.setBlock(m, c.block().getState(level, random, m), 2);
                    } else {
                        level.setBlock(m, c.fill().orElse(AIR), 2);
                    }
                }
            }
        }
        // Towers: knobbly columns that rise from the pool floor, the tallest near the middle.
        int n = 2 + random.nextInt(4);
        for (int t = 0; t < n; t++) {
            float a = random.nextFloat() * Mth.TWO_PI;
            float dist = t == 0 ? random.nextFloat() * 1.5F : 1.0F + random.nextFloat() * Math.max(1.0F, r - 2.0F);
            int tx = cx + Math.round(Mth.cos(a) * dist), tz = cz + Math.round(Mth.sin(a) * dist);
            int h = Math.max(2, Math.round(c.depth().sample(random) * (t == 0 ? 1.0F : 0.4F + random.nextFloat() * 0.5F)));
            float base = (t == 0 ? 1.9F : 1.2F) + random.nextFloat() * 0.6F;
            for (int y = floor - 1; y <= surface + h; y++) {
                float f = (float) (y - floor) / (surface + h - floor);
                float rr = Math.max(0.5F, base * (1.0F - 0.55F * f) + 0.35F * Mth.sin(y * 1.3F + a * 3));
                int rc = (int) Math.ceil(rr);
                for (int dx = -rc; dx <= rc; dx++) {
                    for (int dz = -rc; dz <= rc; dz++) {
                        if (dx * dx + dz * dz > rr * rr + 0.3F) continue;
                        m.set(tx + dx, y, tz + dz);
                        if (blocked(level, m)) continue;
                        BlockState here = level.getBlockState(m);
                        if (!here.canBeReplaced() && here.getFluidState().isEmpty() && y > surface) continue;
                        boolean crust = c.accent().isPresent() && y > surface && random.nextFloat() < c.accentChance() * 0.5F;
                        level.setBlock(m, crust ? c.accent().get().getState(level, random, m) : c.block().getState(level, random, m), 2);
                    }
                }
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- natural arch
    /**
     * A free-standing arch: radius is the half span, depth the height of the opening. The rib is an elliptical ring
     * along the span axis, thick at the feet and thinner at the crown, with legs that reach down to the ground.
     */
    private static boolean arch(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int half = c.radius().sample(random);
        int h = c.depth().sample(random);
        float ang = random.nextFloat() * Mth.PI;
        float ux = Mth.cos(ang), uz = Mth.sin(ang);
        // Both feet need ground near the middle's height; a hollow underneath is fine.
        int footA = groundAt(level, Math.round(cx + ux * half), Math.round(cz + uz * half));
        int footB = groundAt(level, Math.round(cx - ux * half), Math.round(cz - uz * half));
        if (Math.abs(footA - ground) > 4 || Math.abs(footB - ground) > 4) return false;
        if (level.isOutsideBuildHeight(ground + h + 6)) return false;
        if (c.coast() && !nearWater(level, cx, cz, half + 3, half + 10)) return false;
        float rib = 1.6F + half * 0.12F;          // rib thickness at the crown
        float width = 1.4F + random.nextFloat() * 0.8F;   // half width across the span
        float p1 = random.nextFloat() * Mth.TWO_PI;
        int base = Math.min(ground, Math.min(footA, footB)) - 2;
        int ext = half + (int) Math.ceil(rib * 2) + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ext; dx <= ext; dx++) {
            for (int dz = -ext; dz <= ext; dz++) {
                float u = dx * ux + dz * uz;          // along the span
                float v = -dx * uz + dz * ux;         // across it
                float wv = width * (1.0F + 0.25F * Mth.sin(u * 0.7F + p1));
                if (Math.abs(v) > wv + rib * 0.5F) continue;
                int x = cx + dx, z = cz + dz;
                for (int y = base; y <= ground + h + (int) Math.ceil(rib) + 1; y++) {
                    float dy = y - ground;
                    float t = Math.max(0.0F, Math.min(1.0F, dy / h));
                    float th = rib * (1.6F - 0.6F * t);  // thicker low down
                    float inner = (u / half) * (u / half) + (dy / h) * (dy / h);
                    float ou = half + th, oy = h + th * 0.8F;
                    float outer = (u / ou) * (u / ou) + (dy / oy) * (dy / oy);
                    boolean solid;
                    if (dy < 0) solid = Math.abs(u) >= half - 0.5F && Math.abs(u) <= half + th;   // legs into the ground
                    else solid = outer <= 1.0F && inner > 1.0F;
                    if (!solid) continue;
                    // Rounded cross-section: narrower across the top of the rib.
                    float across = wv * (dy > h * 0.6F ? 0.8F : 1.0F);
                    if (Math.abs(v) > across + (random.nextFloat() < 0.3F ? 0.6F : 0.0F)) continue;
                    m.set(x, y, z);
                    if (blocked(level, m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (!here.getFluidState().isEmpty()) continue;
                    if (!here.canBeReplaced() && !here.is(net.minecraft.tags.BlockTags.DIRT)
                            && !here.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) continue;
                    boolean worn = c.accent().isPresent() && random.nextFloat() < c.accentChance();
                    level.setBlock(m, worn ? c.accent().get().getState(level, random, m) : c.block().getState(level, random, m), 2);
                }
            }
        }
        return true;
    }

    /** True when open water lies somewhere on a ring between the two distances (a sea or lake shore). */
    private static boolean nearWater(WorldGenLevel level, int cx, int cz, int from, int to) {
        for (int k = 0; k < 16; k++) {
            float a = k * Mth.TWO_PI / 16;
            for (int d = from; d <= to; d += 2) {
                int x = cx + Math.round(Mth.cos(a) * d), z = cz + Math.round(Mth.sin(a) * d);
                if (height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) > height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z) + 1)
                    return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- glacial erratic
    /**
     * A rounded boulder of foreign rock sitting a little sunk into the ground; one in three has a smaller one beside it.
     * The accent dresses the upper surface (moss or lichen).
     */
    private static boolean erratic(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        if (!level.getFluidState(new BlockPos(cx, ground, cz)).isEmpty()) return false;
        BlockState rock = c.block().getState(level, random, new BlockPos(cx, ground, cz));
        float r = c.radius().sample(random) + random.nextFloat() * 0.6F;
        boulder(level, random, c, rock, cx, ground, cz, r);
        if (random.nextInt(3) == 0) {
            float a = random.nextFloat() * Mth.TWO_PI;
            float r2 = Math.max(1.2F, r * 0.5F);
            int bx = cx + Math.round(Mth.cos(a) * (r + r2)), bz = cz + Math.round(Mth.sin(a) * (r + r2));
            boulder(level, random, c, rock, bx, groundAt(level, bx, bz), bz, r2);
        }
        return true;
    }

    private static void boulder(WorldGenLevel level, RandomSource random, Config c, BlockState rock, int cx, int ground,
            int cz, float r) {
        float sq = 0.75F + random.nextFloat() * 0.2F;   // a little flattened
        float p1 = random.nextFloat() * Mth.TWO_PI, p2 = random.nextFloat() * Mth.TWO_PI;
        int sink = Math.max(1, Math.round(r * 0.3F));
        int cy = ground - sink + Math.round(r * sq);
        int ri = (int) Math.ceil(r * 1.3F);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                float edge = rim(r, (float) Mth.atan2(dz, dx), p1, p2);
                for (int y = ground - sink - 1; y <= cy + ri; y++) {
                    float yy = (y - cy) / sq;
                    float d = Mth.sqrt(dx * dx + dz * dz + yy * yy);
                    if (d > edge + random.nextFloat() * 0.35F) continue;
                    m.set(cx + dx, y, cz + dz);
                    if (blocked(level, m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (!here.getFluidState().isEmpty()) continue;
                    if (!here.canBeReplaced() && !here.is(net.minecraft.tags.BlockTags.DIRT)
                            && !here.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) continue;
                    boolean top = y > cy && c.accent().isPresent() && random.nextFloat() < c.accentChance();
                    level.setBlock(m, top ? c.accent().get().getState(level, random, m) : rock, 2);
                }
            }
        }
    }

    // ---------------------------------------------------------------- exfoliation dome
    private static boolean dome(WorldGenLevel level, RandomSource random, Config c, int cx, int ground, int cz) {
        int r = c.radius().sample(random);
        float squash = 0.55F + random.nextFloat() * 0.15F;
        int base = ground - Math.max(1, r / 3);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int top = (int) Math.ceil(r * squash);
        for (int dy = 0; dy <= top; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    float yy = dy / squash;
                    float d = Mth.sqrt(dx * dx + dz * dz + yy * yy);
                    if (d > r + 0.3F) continue;
                    m.set(cx + dx, base + dy, cz + dz);
                    if (blocked(level, m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (!here.getFluidState().isEmpty()) continue;
                    if (base + dy >= groundAt(level, m.getX(), m.getZ()) && !here.canBeReplaced()) continue;
                    boolean shell = d > r - 1.1F;
                    // Peeled sheets: the outer skin is missing in patches near the top.
                    if (shell && dy > top / 2 && random.nextFloat() < 0.18F) continue;
                    BlockState s = shell && c.accent().isPresent() && random.nextFloat() < c.accentChance()
                            ? c.accent().get().getState(level, random, m) : c.block().getState(level, random, m);
                    level.setBlock(m, s, 2);
                }
            }
        }
        return true;
    }

    /**
     * The worldgen heightmaps only exist while a chunk generates; a finished chunk (a feature placed by command)
     * keeps the final ones instead.
     */
    private static int height(WorldGenLevel level, Heightmap.Types wg, int x, int z) {
        boolean done = level.getChunk(x >> 4, z >> 4) instanceof net.minecraft.world.level.chunk.LevelChunk;
        Heightmap.Types t = !done ? wg : wg == Heightmap.Types.OCEAN_FLOOR_WG ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.WORLD_SURFACE;
        return level.getHeight(t, x, z);
    }

}
