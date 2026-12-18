package com.oculifelis.saxum.world;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * World-side helpers for provinces. Provinces exist only in the overworld. A column whose surface biome has the same
 * id as a province (the saxum:&lt;province&gt; biomes placed by biome slices) belongs to that province; every other
 * column takes its province from the province grid.
 */
public final class SaxumWorld {
    public static final TagKey<Block> BAND_REPLACEABLE = TagKey.create(Registries.BLOCK, Saxum.id("band_replaceable"));

    private SaxumWorld() {}

    /**
     * The surface height at a column from a worldgen heightmap ({@code *_WG}). Worldgen heightmaps exist only while a
     * chunk generates; on a finished chunk (a feature placed by command) the matching final heightmap answers instead.
     * A column in a chunk the level cannot hand out (outside the generating region, or not loaded) gives the bottom
     * of the world, so callers treat it as no ground and never ask the region for a chunk out of its bounds.
     */
    public static int height(LevelReader level, Heightmap.Types type, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return level.getMinY();
        if (level.getChunk(x >> 4, z >> 4) instanceof LevelChunk) {
            if (type == Heightmap.Types.OCEAN_FLOOR_WG) type = Heightmap.Types.OCEAN_FLOOR;
            else if (type == Heightmap.Types.WORLD_SURFACE_WG) type = Heightmap.Types.WORLD_SURFACE;
        }
        return level.getHeight(type, x, z);
    }

    /**
     * True where a feature must leave the block alone: outside the build height, a block entity, a block tagged
     * minecraft:features_cannot_replace, or an unbreakable block such as bedrock.
     */
    public static boolean locked(LevelReader level, BlockPos p) {
        if (level.isOutsideBuildHeight(p)) return true;
        net.minecraft.world.level.block.state.BlockState s = level.getBlockState(p);
        return s.hasBlockEntity() || s.is(net.minecraft.tags.BlockTags.FEATURES_CANNOT_REPLACE) || s.getDestroySpeed(level, p) < 0;
    }

    /** True when the level can hand out the chunk holding a column. */
    public static boolean reachable(LevelReader level, int x, int z) {
        return level.hasChunk(x >> 4, z >> 4);
    }

    /** The province index at a position, or -1 outside the overworld or with no provinces loaded. */
    public static int provinceAt(ServerLevel level, int x, int z) {
        if (level.dimension() != Level.OVERWORLD) return -1;
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int y = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
        Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y - 1),
                QuartPos.fromBlock(z), rs.sampler());
        int p = provinceOfBiome(b);
        return p >= 0 ? p : provinceAt(level.getSeed(), x, z);
    }

    /** The grid province at a position, ignoring biomes. */
    public static int provinceAt(long seed, int x, int z) {
        ProvinceMap map = SaxumData.map(seed);
        return map == null ? -1 : map.sample(x, z).province();
    }

    /** The province at a position during world generation: the surface biome first, then the grid sample. */
    public static int provinceAt(LevelReader level, ProvinceMap map, int x, int z) {
        int y = height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int p = provinceOfBiome(level.getBiome(new BlockPos(x, y - 1, z)));
        return p >= 0 ? p : map.sample(x, z).province();
    }

    /** The province of a column of a generating chunk: its surface biome first, then {@code grid}. */
    public static int provinceAt(ChunkAccess chunk, int x, int z, int grid) {
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        y = Math.max(chunk.getMinY(), Math.min(chunk.getMaxY(), y));
        int p = provinceOfBiome(chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)));
        return p >= 0 ? p : grid;
    }

    /** The province index a biome stands for, or -1 when no province shares its id. */
    public static int provinceOfBiome(Holder<Biome> biome) {
        var key = biome.unwrapKey();
        if (key.isEmpty()) return -1;
        var id = key.get().identifier();
        if (!id.getNamespace().equals(Saxum.MODID) && SaxumData.provinces().get(id) == null) return -1;
        return SaxumData.derived().provinceIds().indexOf(id);
    }
}
