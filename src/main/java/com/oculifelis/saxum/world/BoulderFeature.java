package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.oculifelis.saxum.data.ProvinceDef;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Small surface boulders of a province's main rock, so the land shows what lies under it. */
public class BoulderFeature extends Feature<NoneFeatureConfiguration> {
    public BoulderFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ProvinceMap map = SaxumData.map(level.getSeed());
        if (map == null) return false;
        RandomSource random = ctx.random();
        ChunkPos cp = ChunkPos.containing(ctx.origin());
        int x = cp.getMinBlockX() + 3 + random.nextInt(10);
        int z = cp.getMinBlockZ() + 3 + random.nextInt(10);
        ProvinceDef p = SaxumData.derived().provinceList().get(SaxumWorld.provinceAt(level, map, x, z));
        if (p.boulderBlock().isEmpty() || random.nextDouble() >= p.boulderChance()) return false;
        int y = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        BlockPos ground = new BlockPos(x, y - 1, z);
        BlockState below = level.getBlockState(ground);
        if (!below.is(BlockTags.DIRT) && !below.is(BlockTags.BASE_STONE_OVERWORLD) && !below.is(BlockTags.SAND)) return false;
        if (!level.getFluidState(ground.above()).isEmpty()) return false;
        var block = BuiltInRegistries.BLOCK.getOptional(p.boulderBlock().get()).filter(b -> b != net.minecraft.world.level.block.Blocks.AIR);
        if (block.isEmpty()) return false;   // unknown or disabled block id
        BlockState rock = block.get().defaultBlockState();
        float r = 1.0F + random.nextFloat() * 1.2F;
        int ri = (int) Math.ceil(r);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dy = -1; dy <= ri; dy++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    float dd = dx * dx + dy * dy * 1.6F + dz * dz;
                    if (dd > r * r + random.nextFloat() * 0.6F) continue;
                    m.set(x + dx, y + dy, z + dz);
                    BlockState here = level.getBlockState(m);
                    if (here.isAir() || here.canBeReplaced() || here.is(BlockTags.DIRT) || here.is(BlockTags.BASE_STONE_OVERWORLD)) {
                        level.setBlock(m, rock, 2);
                    }
                }
            }
        }
        return true;
    }
}
