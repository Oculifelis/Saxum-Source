package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.oculifelis.saxum.data.ProvinceDef;
import com.oculifelis.saxum.data.ProvinceOresDef;
import java.util.ArrayList;
import java.util.List;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Runs a province's extra ore features and places its fossils. Once per chunk, in the underground ore step. */
public class ProvinceExtrasFeature extends Feature<NoneFeatureConfiguration> {
    public ProvinceExtrasFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ProvinceMap map = SaxumData.map(level.getSeed());
        if (map == null) return false;
        ChunkPos cp = ChunkPos.containing(ctx.origin());
        int cx = cp.getMinBlockX() + 8;
        int cz = cp.getMinBlockZ() + 8;
        int pi = SaxumWorld.provinceAt(level, map, cx, cz);
        ProvinceDef p = SaxumData.derived().provinceList().get(pi);
        RandomSource random = ctx.random();
        boolean any = false;
        Registry<PlacedFeature> placed = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        BlockPos origin = new BlockPos(cp.getMinBlockX(), level.getMinY(), cp.getMinBlockZ());
        List<Identifier> run = new ArrayList<>(p.extraFeatures());
        run.addAll(p.compatFeatures());
        for (ProvinceOresDef o : SaxumData.oresFor(SaxumData.derived().provinceIds().get(pi))) run.addAll(o.features());
        for (Identifier id : run) {
            var f = placed.get(ResourceKey.create(Registries.PLACED_FEATURE, id));
            if (f.isPresent()) any |= f.get().value().place(level, ctx.chunkGenerator(), random, origin);
        }
        if (p.fossilBlock().isPresent() && p.fossilHost().isPresent() && random.nextDouble() < p.fossilChance()) {
            var fossil = BuiltInRegistries.BLOCK.getOptional(p.fossilBlock().get()).filter(b -> b != net.minecraft.world.level.block.Blocks.AIR);
            var host = BuiltInRegistries.BLOCK.getOptional(p.fossilHost().get()).filter(b -> b != net.minecraft.world.level.block.Blocks.AIR);
            if (fossil.isPresent() && host.isPresent()) any |= placeFossils(level, random, cp, fossil.get().defaultBlockState(), host.get());
        }
        return any;
    }

    /** Tries a few spots in the chunk and sets a small cluster of fossils into the host rock. */
    static boolean placeFossils(WorldGenLevel level, RandomSource random, ChunkPos cp, BlockState fossil, Block host) {
        int top = level.getMinY() + level.getHeight() - 1;
        for (int tries = 0; tries < 12; tries++) {
            int x = cp.getMinBlockX() + random.nextInt(16);
            int z = cp.getMinBlockZ() + random.nextInt(16);
            int y = level.getMinY() + 8 + random.nextInt(Math.max(1, Math.min(top, 100) - level.getMinY() - 8));
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).is(host)) continue;
            int n = 1 + random.nextInt(3);
            int placedCount = 0;
            BlockPos.MutableBlockPos m = pos.mutable();
            for (int i = 0; i < n * 4 && placedCount < n; i++) {
                m.set(pos.getX() + random.nextInt(3) - 1, pos.getY() + random.nextInt(3) - 1, pos.getZ() + random.nextInt(3) - 1);
                if (ChunkPos.containing(m).equals(cp) && level.getBlockState(m).is(host)) {
                    level.setBlock(m, fossil, 2);
                    placedCount++;
                }
            }
            return placedCount > 0;
        }
        return false;
    }
}
