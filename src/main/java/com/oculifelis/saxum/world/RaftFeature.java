package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A ragged raft of floating rock on the surface of open water: pumice rafts of froth stone. */
public class RaftFeature extends Feature<RaftFeature.Config> {
    public record Config(BlockStateProvider block, IntProvider radius) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                IntProviders.codec(1, 7).fieldOf("radius").forGetter(Config::radius)).apply(i, Config::new));
    }

    public RaftFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos o = ctx.origin();
        int surface = SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ());
        if (surface <= SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ())) return false;
        int y = surface - 1;
        int r = ctx.config().radius().sample(random);
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r * r) continue;
                if (d2 > (r - 1) * (r - 1) && random.nextInt(3) != 0) continue;
                if (random.nextInt(6) == 0) continue;
                m.set(o.getX() + dx, y, o.getZ() + dz);
                if (!level.getFluidState(m).is(FluidTags.WATER) || !level.getFluidState(m).isSource()) continue;
                if (!level.getBlockState(m.above()).isAir()) continue;
                level.setBlock(m, ctx.config().block().getState(level, random, m), 2);
                n++;
            }
        }
        return n > 0;
    }
}
