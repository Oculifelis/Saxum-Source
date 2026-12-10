package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Dresses cave air in one chunk: crystals on ceilings, fossils on floors. Each try picks a spot between {@code min_y}
 * and {@code max_y} and places only into air touching a sturdy face. Blocks with a facing point away from that face.
 */
public class CaveDressingFeature extends Feature<CaveDressingFeature.Config> {
    public record Config(BlockStateProvider block, int tries, boolean ceiling, int minY, int maxY) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                Codec.intRange(1, 1024).fieldOf("tries").forGetter(Config::tries),
                Codec.BOOL.optionalFieldOf("ceiling", false).forGetter(Config::ceiling),
                Codec.INT.fieldOf("min_y").forGetter(Config::minY),
                Codec.INT.fieldOf("max_y").forGetter(Config::maxY)).apply(i, Config::new));
    }

    public CaveDressingFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        int x0 = ctx.origin().getX() & ~15;
        int z0 = ctx.origin().getZ() & ~15;
        int lo = Math.max(c.minY(), level.getMinY() + 1);
        int hi = Math.min(c.maxY(), level.getMaxY() - 1);
        if (hi <= lo) return false;
        Direction face = c.ceiling() ? Direction.UP : Direction.DOWN;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int i = 0; i < c.tries(); i++) {
            m.set(x0 + random.nextInt(16), lo + random.nextInt(hi - lo), z0 + random.nextInt(16));
            if (!level.getBlockState(m).isAir()) continue;
            BlockPos support = m.relative(face);
            if (!level.getBlockState(support).isFaceSturdy(level, support, face.getOpposite())) continue;
            BlockState s = c.block().getState(level, random, m);
            if (s.hasProperty(BlockStateProperties.FACING)) s = s.setValue(BlockStateProperties.FACING, face.getOpposite());
            if (!s.canSurvive(level, m)) continue;
            level.setBlock(m, s, 2);
            placed++;
        }
        return placed > 0;
    }
}
