package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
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

/**
 * Rimmed pools: hot-spring terraces stepping downhill, rimstone pools on cave floors, tar seeps with bones in them,
 * crater ponds on pipe tops. Each pool is a basin of fill inside a raised lip of rim rock, lined underneath.
 */
public class PoolFeature extends Feature<PoolFeature.Config> {
    public record Config(BlockStateProvider rim, BlockState fill, Optional<BlockStateProvider> extra, float extraChance,
            IntProvider radius, int steps, boolean cave) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("rim").forGetter(Config::rim),
                BlockState.CODEC.fieldOf("fill").forGetter(Config::fill),
                BlockStateProvider.CODEC.optionalFieldOf("extra").forGetter(Config::extra),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("extra_chance", 0.0F).forGetter(Config::extraChance),
                IntProviders.codec(1, 6).fieldOf("radius").forGetter(Config::radius),
                Codec.intRange(1, 5).optionalFieldOf("steps", 1).forGetter(Config::steps),
                Codec.BOOL.optionalFieldOf("cave", false).forGetter(Config::cave))
                .apply(i, Config::new));
    }

    public PoolFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int y0;
        if (c.cave()) {
            y0 = Integer.MIN_VALUE;
            BlockPos.MutableBlockPos m = o.mutable();
            for (int k = 0; k < 24 && !level.isOutsideBuildHeight(m.getY() - 1); k++, m.move(0, -1, 0)) {
                if (level.getBlockState(m).isAir() && level.getBlockState(m.below()).isSolidRender()) {
                    y0 = m.getY() - 1;
                    break;
                }
            }
            if (y0 == Integer.MIN_VALUE || y0 >= SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ()) - 4) return false;
        } else {
            int ground = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
            if (ground != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ())) return false;
            if (!level.getBlockState(new BlockPos(o.getX(), ground - 1, o.getZ())).isSolidRender()) return false;
            y0 = ground - 1;
        }
        int r = c.radius().sample(random);
        float a = random.nextFloat() * Mth.TWO_PI;
        float sx = Mth.cos(a) * r * 1.7F, sz = Mth.sin(a) * r * 1.7F;
        for (int i = c.steps() - 1; i >= 0; i--) {
            basin(level, random, c, o.getX() + Math.round(sx * i), y0 - i, o.getZ() + Math.round(sz * i), r);
        }
        return true;
    }

    private static void basin(WorldGenLevel level, RandomSource random, Config c, int cx, int y, int cz, int r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int ri = r + 1;
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                if (d > r + 0.5F) continue;
                int x = cx + dx, z = cz + dz;
                if (blocked(level, m.set(x, y, z))) continue;
                if (d <= r - 0.5F) {
                    boolean extra = c.extra().isPresent() && random.nextFloat() < c.extraChance();
                    level.setBlock(m, extra ? c.extra().get().getState(level, random, m) : c.fill(), 2);
                    for (int k = 1; k <= 3; k++) {
                        m.set(x, y + k, z);
                        if (!blocked(level, m) && !level.getBlockState(m).isAir()) level.setBlock(m, AIR, 2);
                    }
                    m.set(x, y - 1, z);
                    if (!blocked(level, m) && !level.getBlockState(m).isSolidRender()) level.setBlock(m, c.rim().getState(level, random, m), 2);
                } else {
                    level.setBlock(m, c.rim().getState(level, random, m), 2);
                    m.set(x, y + 1, z);
                    if (!blocked(level, m)) level.setBlock(m, c.rim().getState(level, random, m), 2);
                    for (int k = 1; k <= 4; k++) {
                        m.set(x, y - k, z);
                        if (level.getBlockState(m).isSolidRender() || blocked(level, m)) break;
                        level.setBlock(m, c.rim().getState(level, random, m), 2);
                    }
                }
            }
        }
    }

    private static final BlockState AIR = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

    private static boolean blocked(WorldGenLevel level, BlockPos p) {
        return SaxumWorld.locked(level, p);
    }
}
