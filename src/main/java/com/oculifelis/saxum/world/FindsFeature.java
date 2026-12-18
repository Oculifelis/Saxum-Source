package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.saxum.data.FindsDef;
import com.oculifelis.saxum.data.SaxumData;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Sets suspicious gravel into cave floors. Each try picks a spot between {@code min_y} and {@code max_y}; a raw rock
 * with air above and solid ground below is swapped for suspicious gravel holding that rock's finds table.
 */
public class FindsFeature extends Feature<FindsFeature.Config> {
    public record Config(int tries, int minY, int maxY) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 1024).fieldOf("tries").forGetter(Config::tries),
                Codec.INT.fieldOf("min_y").forGetter(Config::minY),
                Codec.INT.fieldOf("max_y").forGetter(Config::maxY)).apply(i, Config::new));
    }

    public FindsFeature(Codec<Config> codec) {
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
        int hi = Math.min(c.maxY(), level.getMaxY() - 2);
        if (hi <= lo) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int i = 0; i < c.tries(); i++) {
            m.set(x0 + random.nextInt(16), lo + random.nextInt(hi - lo), z0 + random.nextInt(16));
            if (place(level, m.immutable(), random)) placed++;
        }
        return placed > 0;
    }

    /** Swaps the rock at {@code pos} for suspicious gravel when it is a cave floor of a rock with finds. */
    public static boolean place(WorldGenLevel level, BlockPos pos, RandomSource random) {
        BlockState host = level.getBlockState(pos);
        Optional<Identifier> rock = SaxumData.rockOf(host.getBlock());
        if (rock.isEmpty()) return false;
        if (!level.getBlockState(pos.above()).isAir()) return false;
        if (level.isOutsideBuildHeight(pos.below()) || !level.getBlockState(pos.below()).isSolidRender()) return false; // gravel needs a solid floor
        Optional<FindsDef> finds = SaxumData.findsFor(rock.get());
        if (finds.isEmpty()) return false;
        level.setBlock(pos, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState(), 2);
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity be) {
            be.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, finds.get().lootTable()), random.nextLong());
        }
        return true;
    }
}
