package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;

/**
 * Ore lodes: long ribbons of ore wandering through a province's host rock, wrapped in a gangue rock. The lodes come
 * from a grid seeded by the world seed (see {@link LodePath}); each call fills only the origin's own chunk, so lodes
 * run across chunk borders without seams. Placed once per chunk with no placement modifiers, from a
 * {@code saxum/province_ores} table so it runs only inside its province.
 * <ul>
 * <li>{@code host}: what the lode may replace (rule test, usually the province's band rock);</li>
 * <li>{@code ore} / {@code deep_ore}: the ore above / below y 0, with {@code ore_chance} of the core turned to ore;</li>
 * <li>{@code raw} with {@code raw_chance}: rare raw-metal blocks in the core;</li>
 * <li>{@code gangue} with {@code gangue_chance}: the rock in the core gaps and in a one-block shell round it;</li>
 * <li>{@code salt}: keeps two lode types of one province on separate courses;</li>
 * <li>{@code shape}: grid spacing, chance per cell, length, thickness and y range.</li>
 * </ul>
 * Drops come from each block's own loot table.
 */
public class LodeFeature extends Feature<LodeFeature.Config> {
    public static final MapCodec<LodePath.Params> PARAMS_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(8, 512).optionalFieldOf("spacing", 64).forGetter(LodePath.Params::spacing),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 0.5F).forGetter(LodePath.Params::chance),
            Codec.intRange(3, 96).optionalFieldOf("min_length", 20).forGetter(LodePath.Params::minLength),
            Codec.intRange(3, 96).optionalFieldOf("max_length", 60).forGetter(LodePath.Params::maxLength),
            Codec.floatRange(1.0F, 8.0F).optionalFieldOf("min_thickness", 2.0F).forGetter(LodePath.Params::minThickness),
            Codec.floatRange(1.0F, 8.0F).optionalFieldOf("max_thickness", 4.0F).forGetter(LodePath.Params::maxThickness),
            Codec.INT.fieldOf("min_y").forGetter(LodePath.Params::minY),
            Codec.INT.fieldOf("max_y").forGetter(LodePath.Params::maxY))
            .apply(i, LodePath.Params::new));

    public record Config(RuleTest host, BlockStateProvider ore, Optional<BlockStateProvider> deepOre, float oreChance,
            Optional<BlockStateProvider> raw, float rawChance, Optional<BlockStateProvider> gangue, float gangueChance,
            int salt, LodePath.Params shape) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                RuleTest.CODEC.fieldOf("host").forGetter(Config::host),
                BlockStateProvider.CODEC.fieldOf("ore").forGetter(Config::ore),
                BlockStateProvider.CODEC.optionalFieldOf("deep_ore").forGetter(Config::deepOre),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("ore_chance", 0.7F).forGetter(Config::oreChance),
                BlockStateProvider.CODEC.optionalFieldOf("raw").forGetter(Config::raw),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("raw_chance", 0.0F).forGetter(Config::rawChance),
                BlockStateProvider.CODEC.optionalFieldOf("gangue").forGetter(Config::gangue),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("gangue_chance", 0.6F).forGetter(Config::gangueChance),
                Codec.INT.optionalFieldOf("salt", 0).forGetter(Config::salt),
                PARAMS_CODEC.fieldOf("shape").forGetter(Config::shape))
                .apply(i, Config::new));
    }

    public LodeFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        Config c = ctx.config();
        RandomSource random = ctx.random();
        ChunkPos cp = ChunkPos.containing(ctx.origin());
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), x1 = x0 + 15, z1 = z0 + 15;
        int yLo = level.getMinY(), yHi = level.getMinY() + level.getHeight() - 1;
        List<LodePath> lodes = LodePath.near(level.getSeed(), c.salt(), c.shape(), x0, z0, x1, z1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (LodePath lode : lodes) {
            for (int x = Math.max(x0, lode.minX); x <= Math.min(x1, lode.maxX); x++) {
                for (int z = Math.max(z0, lode.minZ); z <= Math.min(z1, lode.maxZ); z++) {
                    for (int y = Math.max(yLo, lode.minY); y <= Math.min(yHi, lode.maxY); y++) {
                        float d = lode.surfaceDistance(x + 0.5F, y + 0.5F, z + 0.5F);
                        if (d > 1.0F) continue;
                        m.set(x, y, z);
                        BlockState here = level.getBlockState(m);
                        if (!c.host().test(here, random)) continue;
                        BlockState put = pick(c, d <= 0.0F, y, level, random, m);
                        if (put == null) continue;
                        level.setBlock(m, put, 2);
                        placed++;
                    }
                }
            }
        }
        return placed > 0;
    }

    /** What goes at one block of the lode: ore, raw block or gangue in the core, gangue (or nothing) in the shell. */
    private static BlockState pick(Config c, boolean core, int y, WorldGenLevel level, RandomSource random, BlockPos p) {
        if (core) {
            if (c.raw().isPresent() && random.nextFloat() < c.rawChance()) return c.raw().get().getState(level, random, p);
            if (random.nextFloat() < c.oreChance()) {
                BlockStateProvider ore = y < 0 && c.deepOre().isPresent() ? c.deepOre().get() : c.ore();
                return ore.getState(level, random, p);
            }
            return c.gangue().map(g -> g.getState(level, random, p)).orElse(null);
        }
        if (c.gangue().isPresent() && random.nextFloat() < c.gangueChance()) return c.gangue().get().getState(level, random, p);
        return null;
    }
}
