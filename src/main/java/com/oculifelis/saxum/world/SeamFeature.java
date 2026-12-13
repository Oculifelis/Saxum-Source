package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A thin wavy sheet through a host rock: garnet schist, starfield glitter, ember
 * seams in shale. Tilt 0 keeps the sheet flat like bedding; tilt 1 lets it cut at any angle like a vein. Density thins
 * it into scattered pieces (fossils, garnets); extra sets a second block now and then (pyrite cubes in quartz veins).
 */
public class SeamFeature extends Feature<SeamFeature.Config> {
    public record Config(List<Block> targets, BlockStateProvider block, IntProvider radius, float thickness, float tilt,
            float density, Optional<BlockStateProvider> extra, float extraChance) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("targets").forGetter(Config::targets),
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                IntProviders.codec(2, 12).fieldOf("radius").forGetter(Config::radius),
                Codec.floatRange(0.5F, 6.0F).optionalFieldOf("thickness", 1.2F).forGetter(Config::thickness),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("tilt", 0.2F).forGetter(Config::tilt),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("density", 1.0F).forGetter(Config::density),
                BlockStateProvider.CODEC.optionalFieldOf("extra").forGetter(Config::extra),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("extra_chance", 0.0F).forGetter(Config::extraChance))
                .apply(i, Config::new));
    }

    public SeamFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int r = c.radius().sample(random);
        float ny = 1.0F - c.tilt() * random.nextFloat();
        float s = Mth.sqrt(Math.max(0.0F, 1.0F - ny * ny));
        float phi = random.nextFloat() * Mth.TWO_PI;
        float nx = s * Mth.cos(phi), nz = s * Mth.sin(phi);
        float amp = 0.6F + random.nextFloat() * 1.2F;
        float freq = 0.25F + random.nextFloat() * 0.35F;
        float ph = random.nextFloat() * Mth.TWO_PI;
        float half = c.thickness() / 2.0F;
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                float wave = amp * Mth.sin(freq * dx + ph) * Mth.cos(freq * 0.8F * dz + ph * 0.5F);
                for (int dy = -r; dy <= r; dy++) {
                    int d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 > r * r) continue;
                    float dist = dx * nx + dy * ny + dz * nz + wave;
                    if (Math.abs(dist) > half) continue;
                    if (d2 > r * r * 0.5F && random.nextFloat() < 0.5F) continue;
                    if (c.density() < 1.0F && random.nextFloat() > c.density()) continue;
                    m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                    if (level.isOutsideBuildHeight(m)) continue;
                    if (!c.targets().contains(level.getBlockState(m).getBlock())) continue;
                    BlockStateProvider pick = c.extra().isPresent() && random.nextFloat() < c.extraChance()
                            ? c.extra().get() : c.block();
                    level.setBlock(m, pick.getState(level, random, m), 2);
                    n++;
                }
            }
        }
        return n > 0;
    }
}
