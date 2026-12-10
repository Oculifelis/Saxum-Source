package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Natural uranium glass. Where quartz-rich ground ({@code hosts}) lies over a shallow uranium body, a lightning strike
 * fuses a tube of the ground into glass running down toward the ore, with a few glass nodules beside it. Runs on the
 * surface block below the origin; nothing happens unless that block is a host.
 */
public class UraniumGlassFeature extends Feature<UraniumGlassFeature.Config> {
    public record Config(BlockStateProvider ore, BlockStateProvider glass, TagKey<Block> hosts, IntProvider tubeLength,
                         IntProvider oreDepth, int nodules) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("ore").forGetter(Config::ore),
                BlockStateProvider.CODEC.fieldOf("glass").forGetter(Config::glass),
                TagKey.codec(Registries.BLOCK).fieldOf("hosts").forGetter(Config::hosts),
                IntProviders.codec(1, 16).fieldOf("tube_length").forGetter(Config::tubeLength),
                IntProviders.codec(1, 16).fieldOf("ore_depth").forGetter(Config::oreDepth),
                Codec.intRange(0, 16).optionalFieldOf("nodules", 2).forGetter(Config::nodules)).apply(i, Config::new));
    }

    public UraniumGlassFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos top = ctx.origin().below();
        if (!level.getBlockState(top).is(c.hosts())) return false;
        // the uranium body under the strike
        int len = c.tubeLength().sample(random);
        BlockPos oreAt = top.below(len + c.oreDepth().sample(random));
        if (oreAt.getY() <= level.getMinY() + 1) return false;
        int ore = 0;
        for (int i = 0; i < 4; i++) {
            BlockPos p = oreAt.offset(random.nextInt(3) - 1, random.nextInt(2), random.nextInt(3) - 1);
            BlockState here = level.getBlockState(p);
            if (here.hasBlockEntity() || !here.getFluidState().isEmpty()
                    || !(here.is(c.hosts()) || here.is(BlockTags.BASE_STONE_OVERWORLD))) continue;
            if (level.setBlock(p, c.ore().getState(level, random, p), 2)) ore++;
        }
        if (ore == 0) return false;
        // the fused tube, only through host ground
        BlockPos.MutableBlockPos m = top.mutable();
        int glass = 0;
        for (int i = 0; i < len; i++) {
            if (!level.getBlockState(m).is(c.hosts())) break;
            level.setBlock(m, c.glass().getState(level, random, m), 2);
            glass++;
            m.move(0, -1, 0);
        }
        for (int i = 0; i < c.nodules() && glass > 0; i++) {
            BlockPos p = top.offset(random.nextInt(5) - 2, -random.nextInt(glass), random.nextInt(5) - 2);
            if (level.getBlockState(p).is(c.hosts())) level.setBlock(p, c.glass().getState(level, random, p), 2);
        }
        return true;
    }
}
