package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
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
 * A tapering stack of rock on dry ground: chalk stacks, slate tors, marble outcrops, basalt columns. The placement
 * picks the column and this feature finds the surface itself.
 */
public class SpireFeature extends Feature<SpireFeature.Config> {
    public record Config(BlockStateProvider block, IntProvider height, IntProvider radius, float taper) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                IntProviders.codec(1, 48).fieldOf("height").forGetter(Config::height),
                IntProviders.codec(0, 4).fieldOf("radius").forGetter(Config::radius),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("taper", 0.8F).forGetter(Config::taper)).apply(i, Config::new));
    }

    public SpireFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
        if (ground != level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ())) return false;
        BlockState below = level.getBlockState(new BlockPos(o.getX(), ground - 1, o.getZ()));
        if (!below.isSolidRender()) return false;
        int height = c.height().sample(random);
        int radius = c.radius().sample(random);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy < height; dy++) {
            float t = dy <= 0 ? 0 : (float) dy / height;
            float r = radius * (1.0F - t * c.taper()) + 0.35F;
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    if (dy == height - 1 && (dx != 0 || dz != 0) && random.nextBoolean()) continue;
                    m.set(o.getX() + dx, ground + dy, o.getZ() + dz);
                    BlockState here = level.getBlockState(m);
                    if (here.hasBlockEntity() || !here.getFluidState().isEmpty()) continue;
                    if (dy < 0 ? here.isAir() : !here.canBeReplaced()) continue;
                    level.setBlock(m, c.block().getState(level, random, m), 2);
                }
            }
        }
        return true;
    }
}
