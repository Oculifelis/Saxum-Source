package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A volcanic pipe: a narrow column of pipe rock rising from deep down, thinning upward and stopping short of the
 * surface, with ore scattered through it.
 */
public class PipeFeature extends Feature<PipeFeature.Config> {
    public record Config(BlockState rock, BlockStateProvider ore, float oreChance, int radius, int minY, int belowSurface) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("rock").forGetter(Config::rock),
                BlockStateProvider.CODEC.fieldOf("ore").forGetter(Config::ore),
                Codec.floatRange(0.0F, 1.0F).fieldOf("ore_chance").forGetter(Config::oreChance),
                Codec.intRange(1, 4).fieldOf("radius").forGetter(Config::radius),
                Codec.INT.fieldOf("min_y").forGetter(Config::minY),
                Codec.intRange(0, 64).optionalFieldOf("below_surface", 6).forGetter(Config::belowSurface)).apply(i, Config::new));
    }

    public PipeFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        int x = (ctx.origin().getX() & ~15) + 4 + random.nextInt(8);
        int z = (ctx.origin().getZ() & ~15) + 4 + random.nextInt(8);
        int bottom = Math.max(c.minY(), level.getMinY() + 1);
        int top = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z) - c.belowSurface();
        if (top <= bottom + 8) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double wx = 0;
        double wz = 0;
        int placed = 0;
        for (int y = bottom; y < top; y++) {
            float t = (float) (y - bottom) / (top - bottom);
            float r = c.radius() * (1.0F - 0.6F * t) + 0.3F;
            wx = Math.max(-2, Math.min(2, wx + (random.nextFloat() - 0.5F) * 0.3F));
            wz = Math.max(-2, Math.min(2, wz + (random.nextFloat() - 0.5F) * 0.3F));
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    m.set(x + (int) Math.round(wx) + dx, y, z + (int) Math.round(wz) + dz);
                    BlockState here = level.getBlockState(m);
                    if (here.isAir() || !here.getFluidState().isEmpty() || here.is(Blocks.BEDROCK)
                            || here.is(BlockTags.FEATURES_CANNOT_REPLACE) || here.hasBlockEntity()) continue;
                    BlockState s = random.nextFloat() < c.oreChance() ? c.ore().getState(level, random, m) : c.rock();
                    level.setBlock(m, s, 2);
                    placed++;
                }
            }
        }
        return placed > 0;
    }
}
