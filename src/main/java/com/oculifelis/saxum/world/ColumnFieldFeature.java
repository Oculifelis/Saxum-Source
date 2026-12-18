package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A packed field of columns of uneven height, tallest in the middle: six-sided hearthrock columns. */
public class ColumnFieldFeature extends Feature<ColumnFieldFeature.Config> {
    public record Config(BlockStateProvider body, BlockStateProvider top, IntProvider radius, IntProvider height)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("body").forGetter(Config::body),
                BlockStateProvider.CODEC.fieldOf("top").forGetter(Config::top),
                IntProviders.codec(1, 6).fieldOf("radius").forGetter(Config::radius),
                IntProviders.codec(1, 16).fieldOf("height").forGetter(Config::height)).apply(i, Config::new));
    }

    public ColumnFieldFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int ground = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
        if (ground != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ())) return false;
        int r = c.radius().sample(random);
        int peak = c.height().sample(random);
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                if (d > r + 0.3F || random.nextInt(7) == 0) continue;
                int x = o.getX() + dx, z = o.getZ() + dz;
                int g = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (g != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) || Math.abs(g - ground) > 3) continue;
                int h = Math.max(1, peak - Math.round(d * 1.2F) + random.nextInt(3) - 1);
                for (int k = 1; k <= 3; k++) {
                    m.set(x, g - k, z);
                    if (level.getBlockState(m).isSolidRender() || level.getBlockState(m).hasBlockEntity()) break;
                    level.setBlock(m, c.body().getState(level, random, m), 2);
                }
                for (int k = 0; k < h; k++) {
                    m.set(x, g + k, z);
                    BlockState here = level.getBlockState(m);
                    if (level.isOutsideBuildHeight(m) || !here.canBeReplaced() || !here.getFluidState().isEmpty()) break;
                    level.setBlock(m, (k == h - 1 ? c.top() : c.body()).getState(level, random, m), 2);
                    n++;
                }
            }
        }
        return n > 0;
    }
}
