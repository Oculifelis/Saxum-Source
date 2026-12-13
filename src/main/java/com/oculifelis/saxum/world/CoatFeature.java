package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
 * Turns the exposed faces of a rock into a weathered skin: tafoni honeycomb, flowstone on cave walls, ripple marks on
 * cave floors, yellow crust on pitchblende. Only target blocks that touch open air on the chosen side change.
 */
public class CoatFeature extends Feature<CoatFeature.Config> {
    public record Config(List<Block> targets, BlockStateProvider block, IntProvider radius, String side, float chance)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("targets").forGetter(Config::targets),
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                IntProviders.codec(1, 8).fieldOf("radius").forGetter(Config::radius),
                Codec.STRING.optionalFieldOf("side", "any").forGetter(Config::side),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 0.8F).forGetter(Config::chance))
                .apply(i, Config::new));
    }

    public CoatFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        return coat(ctx.level(), ctx.random(), ctx.origin(), ctx.config());
    }

    static boolean coat(WorldGenLevel level, RandomSource random, BlockPos o, Config c) {
        int r = c.radius().sample(random);
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                    if (level.isOutsideBuildHeight(m)) continue;
                    BlockState here = level.getBlockState(m);
                    if (!c.targets().contains(here.getBlock())) continue;
                    if (!exposed(level, m, c.side())) continue;
                    if (random.nextFloat() > c.chance()) continue;
                    level.setBlock(m, c.block().getState(level, random, m), 2);
                    n++;
                }
            }
        }
        return n > 0;
    }

    static boolean open(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.canBeReplaced();
    }

    private static boolean exposed(WorldGenLevel level, BlockPos p, String side) {
        return switch (side) {
            case "floor" -> open(level, p.above());
            case "ceiling" -> open(level, p.below());
            case "wall" -> {
                for (Direction d : Direction.Plane.HORIZONTAL) if (open(level, p.relative(d))) yield true;
                yield false;
            }
            default -> {
                for (Direction d : Direction.values()) if (open(level, p.relative(d))) yield true;
                yield false;
            }
        };
    }
}
