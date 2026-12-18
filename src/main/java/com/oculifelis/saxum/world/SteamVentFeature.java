package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Sets a steam vent into the ground, ringed by hot rock. On the surface it uses the dry ground at the placed column.
 * Underground it looks for a cave floor between {@code min_y} and {@code max_y}.
 */
public class SteamVentFeature extends Feature<SteamVentFeature.Config> {
    public record Config(BlockState vent, BlockStateProvider rim, boolean surface, int tries, int minY, int maxY) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("vent").forGetter(Config::vent),
                BlockStateProvider.CODEC.fieldOf("rim").forGetter(Config::rim),
                Codec.BOOL.optionalFieldOf("surface", true).forGetter(Config::surface),
                Codec.intRange(1, 256).optionalFieldOf("tries", 1).forGetter(Config::tries),
                Codec.INT.optionalFieldOf("min_y", -54).forGetter(Config::minY),
                Codec.INT.optionalFieldOf("max_y", 40).forGetter(Config::maxY)).apply(i, Config::new));
    }

    public SteamVentFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        if (c.surface()) {
            int y = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
            if (y != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ())) return false;
            BlockPos ground = new BlockPos(o.getX(), y - 1, o.getZ());
            if (!level.getBlockState(ground).isSolidRender()) return false;
            set(level, random, c, ground);
            return true;
        }
        int x0 = o.getX() & ~15;
        int z0 = o.getZ() & ~15;
        int lo = Math.max(c.minY(), level.getMinY() + 2);
        int hi = Math.min(c.maxY(), level.getMaxY() - 1);
        if (hi <= lo) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < c.tries(); i++) {
            m.set(x0 + 2 + random.nextInt(12), lo + random.nextInt(hi - lo), z0 + 2 + random.nextInt(12));
            if (!level.getBlockState(m).isAir()) continue;
            BlockPos ground = m.below();
            if (!level.getBlockState(ground).isSolidRender() || SaxumWorld.locked(level, ground)) continue;
            set(level, random, c, ground);
            return true;
        }
        return false;
    }

    private static void set(WorldGenLevel level, RandomSource random, Config c, BlockPos ground) {
        level.setBlock(ground, c.vent(), 2);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = ground.relative(d);
            if (level.getBlockState(p).isSolidRender() && !SaxumWorld.locked(level, p)) level.setBlock(p, c.rim().getState(level, random, p), 2);
        }
        BlockPos under = ground.below();
        if (level.getBlockState(under).isSolidRender() && !SaxumWorld.locked(level, under)) level.setBlock(under, c.rim().getState(level, random, under), 2);
    }
}
