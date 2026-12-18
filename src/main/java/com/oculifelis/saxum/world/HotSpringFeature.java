package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.saxum.Saxum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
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
 * A small hot spring: a round pool of water with a rim of spring rock, a bed of heat below it and steam vents in the
 * rim. Placed only on fairly flat dry ground.
 */
public class HotSpringFeature extends Feature<HotSpringFeature.Config> {
    private static final TagKey<Block> REPLACEABLE = TagKey.create(Registries.BLOCK, Saxum.id("spring_replaceable"));

    public record Config(BlockState rim, BlockState heat, BlockState vent, IntProvider radius, int vents) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("rim").forGetter(Config::rim),
                BlockState.CODEC.fieldOf("heat").forGetter(Config::heat),
                BlockState.CODEC.fieldOf("vent").forGetter(Config::vent),
                IntProviders.codec(1, 5).fieldOf("radius").forGetter(Config::radius),
                Codec.intRange(0, 4).optionalFieldOf("vents", 1).forGetter(Config::vents)).apply(i, Config::new));
    }

    public HotSpringFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int r = c.radius().sample(random);
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                int x = o.getX() + dx;
                int z = o.getZ() + dz;
                int h = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (h != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z)) return false;
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
        }
        if (hi - lo > 2) return false;
        int water = lo - 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        if (!canCarve(level, o, r, water, hi, m)) return false;
        int ventsLeft = c.vents();
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + 1.2) continue;
                int x = o.getX() + dx;
                int z = o.getZ() + dz;
                for (int y = water + 1; y <= hi + 1; y++) level.setBlock(m.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                if (d > r + 0.2) {
                    boolean vent = ventsLeft > 0 && random.nextInt(6) == 0;
                    if (vent) ventsLeft--;
                    level.setBlock(m.set(x, water, z), vent ? c.vent() : c.rim(), 2);
                    level.setBlock(m.set(x, water - 1, z), c.rim(), 2);
                    continue;
                }
                int depth = d < r * 0.5 ? 2 : 1;
                for (int y = water - depth + 1; y <= water; y++) level.setBlock(m.set(x, y, z), Blocks.WATER.defaultBlockState(), 2);
                level.setBlock(m.set(x, water - depth, z), c.rim(), 2);
                level.setBlock(m.set(x, water - depth - 1, z), c.heat(), 2);
            }
        }
        return true;
    }

    private static boolean canCarve(WorldGenLevel level, BlockPos center, int radius, int water, int highest,
                                    BlockPos.MutableBlockPos cursor) {
        for (int dx = -radius - 1; dx <= radius + 1; dx++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > radius + 1.2) continue;
                int bottom = distance > radius + 0.2 ? water - 1 : water - (distance < radius * 0.5 ? 3 : 2);
                for (int y = bottom; y <= highest + 1; y++) {
                    BlockState state = level.getBlockState(cursor.set(center.getX() + dx, y, center.getZ() + dz));
                    if (state.hasBlockEntity() || !state.getFluidState().isEmpty()
                            || !(state.isAir() || state.canBeReplaced() || state.is(REPLACEABLE))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
