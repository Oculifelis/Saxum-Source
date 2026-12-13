package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Giant crystal spears in cave air: a tapering prism of the crystal block that grows from a cave floor or ceiling,
 * leaning a little, with the pointed tip block on its end, and a few smaller spears round it. Each chunk takes up
 * to {@code tries} spots between {@code min_y} and {@code max_y} and grows one group at the first that fits.
 */
public class CrystalSpearFeature extends Feature<CrystalSpearFeature.Config> {
    public record Config(BlockState crystal, BlockState point, IntProvider length, int tries, float maxTilt, int minY,
            int maxY) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("crystal").forGetter(Config::crystal),
                BlockState.CODEC.fieldOf("point").forGetter(Config::point),
                IntProviders.codec(3, 20).fieldOf("length").forGetter(Config::length),
                Codec.intRange(1, 64).optionalFieldOf("tries", 16).forGetter(Config::tries),
                Codec.floatRange(0.0F, 1.2F).optionalFieldOf("max_tilt", 0.6F).forGetter(Config::maxTilt),
                Codec.INT.fieldOf("min_y").forGetter(Config::minY),
                Codec.INT.fieldOf("max_y").forGetter(Config::maxY)).apply(i, Config::new));
    }

    public CrystalSpearFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        int lo = Math.max(c.minY(), level.getMinY() + 2), hi = Math.min(c.maxY(), level.getMaxY() - 2);
        if (hi <= lo) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = 0; t < c.tries(); t++) {
            // Keep inside the middle of the chunk so the spear and its neighbours stay in the area being generated.
            m.set(x0 + 4 + random.nextInt(8), lo + random.nextInt(hi - lo), z0 + 4 + random.nextInt(8));
            if (!level.getBlockState(m).isAir()) continue;
            boolean up;
            BlockPos below = m.below(), above = m.above();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) up = true;
            else if (level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN)) up = false;
            else continue;
            int len = c.length().sample(random);
            if (!roomFor(level, m, up, len / 2)) continue;
            spear(level, random, c, m.immutable(), up, len, 1.0F);
            int extra = 1 + random.nextInt(3);
            for (int e = 0; e < extra; e++) {
                BlockPos s = m.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                BlockPos sup = up ? s.below() : s.above();
                if (level.getBlockState(s).isAir() && level.getBlockState(sup).isFaceSturdy(level, sup, up ? Direction.UP : Direction.DOWN)) {
                    spear(level, random, c, s, up, Math.max(3, Math.round(len * (0.35F + random.nextFloat() * 0.35F))), 0.6F);
                }
            }
            return true;
        }
        return false;
    }

    private static boolean roomFor(WorldGenLevel level, BlockPos from, boolean up, int n) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int i = 0; i < n; i++) {
            m.move(up ? Direction.UP : Direction.DOWN);
            if (!level.getBlockState(m).isAir()) return false;
        }
        return true;
    }

    private static void spear(WorldGenLevel level, RandomSource random, Config c, BlockPos base, boolean up, int len, float girth) {
        float yaw = random.nextFloat() * Mth.TWO_PI;
        float tilt = random.nextFloat() * c.maxTilt();
        float dx = Mth.sin(tilt) * Mth.cos(yaw), dz = Mth.sin(tilt) * Mth.sin(yaw), dy = Mth.cos(tilt) * (up ? 1 : -1);
        float r0 = girth * (0.9F + len * 0.09F);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        float ex = 0, ey = 0, ez = 0;
        // Start a block inside the support so the spear stands rooted in the rock.
        for (float s = -1.0F; s <= len; s += 0.5F) {
            float f = Math.max(0, s) / len;
            float r = Math.max(0.45F, r0 * (float) Math.pow(1.0F - f, 0.7F));
            float cx = base.getX() + 0.5F + dx * s, cy = base.getY() + 0.5F + dy * s, cz = base.getZ() + 0.5F + dz * s;
            int ri = (int) Math.ceil(r);
            boolean placedAny = false;
            for (int ox = -ri; ox <= ri; ox++) {
                for (int oy = -ri; oy <= ri; oy++) {
                    for (int oz = -ri; oz <= ri; oz++) {
                        float px = Mth.floor(cx) + ox + 0.5F - cx, py = Mth.floor(cy) + oy + 0.5F - cy, pz = Mth.floor(cz) + oz + 0.5F - cz;
                        // distance from the spear axis, not from the sample point, so the sides stay straight
                        float along = px * dx + py * dy + pz * dz;
                        float d2 = px * px + py * py + pz * pz - along * along;
                        if (d2 > r * r || Math.abs(along) > 0.5F) continue;
                        m.set(Mth.floor(cx) + ox, Mth.floor(cy) + oy, Mth.floor(cz) + oz);
                        if (level.isOutsideBuildHeight(m)) continue;
                        BlockState here = level.getBlockState(m);
                        if (here.hasBlockEntity() || here.getDestroySpeed(level, m) < 0) continue;
                        boolean root = s < 0.5F;
                        if (!root && !here.isAir() && !(here.canBeReplaced() && here.getFluidState().isEmpty())) continue;
                        if (root && here.isAir() && s < 0) continue;
                        level.setBlock(m, c.crystal(), 2);
                        placedAny = true;
                    }
                }
            }
            if (!placedAny && s > 1) break;   // ran into rock: stop here and cap it
            ex = cx + dx * 0.9F;
            ey = cy + dy * 0.9F;
            ez = cz + dz * 0.9F;
        }
        m.set(Mth.floor(ex), Mth.floor(ey), Mth.floor(ez));
        if (level.isOutsideBuildHeight(m) || !level.getBlockState(m).isAir()) return;
        Direction face = Direction.getApproximateNearest(dx, dy, dz);
        BlockPos sup = m.relative(face.getOpposite());
        if (!level.getBlockState(sup).is(c.crystal().getBlock())) {
            face = up ? Direction.UP : Direction.DOWN;
            sup = m.relative(face.getOpposite());
            if (!level.getBlockState(sup).is(c.crystal().getBlock())) return;
        }
        BlockState tip = c.point();
        if (tip.hasProperty(BlockStateProperties.FACING)) tip = tip.setValue(BlockStateProperties.FACING, face);
        level.setBlock(m, tip, 2);
    }
}
