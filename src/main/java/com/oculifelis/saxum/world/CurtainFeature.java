package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A flowstone curtain: a thin wavy sheet hanging from a cave ceiling, longest in the middle. */
public class CurtainFeature extends Feature<CurtainFeature.Config> {
    public record Config(BlockStateProvider block, IntProvider length, IntProvider drop) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                IntProviders.codec(2, 16).fieldOf("length").forGetter(Config::length),
                IntProviders.codec(1, 10).fieldOf("drop").forGetter(Config::drop)).apply(i, Config::new));
    }

    public CurtainFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int ceil = ceiling(level, o.getX(), o.getY(), o.getZ(), 16);
        if (ceil == Integer.MIN_VALUE) return false;
        boolean alongX = random.nextBoolean();
        int len = c.length().sample(random);
        int drop = c.drop().sample(random);
        float ph = random.nextFloat() * Mth.TWO_PI;
        int half = len / 2;
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = -half; t <= half; t++) {
            int side = Math.round(Mth.sin(t * 0.7F + ph) * 1.2F);
            int x = o.getX() + (alongX ? t : side), z = o.getZ() + (alongX ? side : t);
            int top = ceiling(level, x, ceil, z, 3);
            if (top == Integer.MIN_VALUE) continue;
            float edge = 1.0F - Math.abs(t) / (half + 1.0F);
            int h = Math.max(1, Math.round(drop * Mth.sqrt(edge)) + random.nextInt(2));
            for (int k = 0; k < h; k++) {
                m.set(x, top - k, z);
                if (!level.getBlockState(m).isAir()) break;
                level.setBlock(m, c.block().getState(level, random, m), 2);
                n++;
            }
        }
        return n > 0;
    }

    /** The y of the highest open block under a solid ceiling within reach of y, or MIN_VALUE. */
    private static int ceiling(WorldGenLevel level, int x, int y, int z, int reach) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int k = 0; k <= reach; k++) {
            for (int s : new int[] {k, -k}) {
                m.set(x, y + s, z);
                if (level.isOutsideBuildHeight(m) || level.isOutsideBuildHeight(m.getY() + 1)) continue;
                if (level.getBlockState(m).isAir() && level.getBlockState(m.above()).isSolidRender()) return m.getY();
                if (k == 0) break;
            }
        }
        return Integer.MIN_VALUE;
    }
}
