package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.oculifelis.saxum.data.SaxumData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Fills a chunk's stone with the rock bands of its province (a province biome on the surface wins over the grid). Runs once per chunk in raw generation, before ores,
 * and edits only that chunk's sections. Sections with no replaceable stone are skipped.
 */
public class BandFeature extends Feature<NoneFeatureConfiguration> {
    public BandFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        ProvinceMap map = SaxumData.map(seed);
        if (map == null) return false;
        SaxumData.Derived d = SaxumData.derived();
        ChunkPos cp = ChunkPos.containing(ctx.origin());
        ChunkAccess chunk = level.getChunk(cp.x(), cp.z());
        return fill(chunk, seed, map, d.bands(), d.bandRocks(), cp.getMinBlockX(), cp.getMinBlockZ());
    }

    /** Fills one chunk. Returns true when any block changed. */
    public static boolean fill(ChunkAccess chunk, long seed, ProvinceMap map, List<List<BandSampler.Band>> bands,
                               List<BlockState> rocks, int x0, int z0) {
        int minY = chunk.getMinY();
        int height = chunk.getHeight();
        int[][] columns = new int[256][];
        boolean any = false;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15);
            int z = z0 + (i >> 4);
            ProvinceMap.Sample s = map.sample(x, z);
            List<BandSampler.Band> b = bands.get(SaxumWorld.provinceAt(chunk, x, z, s.province()));
            if (b.isEmpty()) continue;
            int[] col = new int[height];
            BandSampler.column(b, seed, x, z, s.foldAngle(), minY, col);
            columns[i] = col;
            any = true;
        }
        if (!any) return false;
        boolean changed = false;
        LevelChunkSection[] sections = chunk.getSections();
        for (int si = 0; si < sections.length; si++) {
            LevelChunkSection section = sections[si];
            if (section.hasOnlyAir() || !section.maybeHas(st -> st.is(SaxumWorld.BAND_REPLACEABLE))) continue;
            int baseY = (chunk.getMinSectionY() + si) << 4;
            for (int ly = 0; ly < 16; ly++) {
                int yi = baseY + ly - minY;
                for (int i = 0; i < 256; i++) {
                    int[] col = columns[i];
                    if (col == null) continue;
                    int rock = col[yi];
                    if (rock < 0) continue;
                    int lx = i & 15;
                    int lz = i >> 4;
                    BlockState old = section.getBlockState(lx, ly, lz);
                    if (!old.is(SaxumWorld.BAND_REPLACEABLE)) continue;
                    section.setBlockState(lx, ly, lz, rocks.get(rock), false);
                    changed = true;
                }
            }
        }
        if (changed) chunk.markUnsaved();
        return changed;
    }
}
