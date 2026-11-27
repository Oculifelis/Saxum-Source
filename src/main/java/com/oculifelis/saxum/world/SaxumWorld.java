package com.oculifelis.saxum.world;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** World-side helpers for provinces. Provinces exist only in the overworld. */
public final class SaxumWorld {
    public static final TagKey<Block> BAND_REPLACEABLE = TagKey.create(Registries.BLOCK, Saxum.id("band_replaceable"));

    private SaxumWorld() {}

    /** The province index at a position, or -1 outside the overworld or with no provinces loaded. */
    public static int provinceAt(ServerLevel level, int x, int z) {
        if (level.dimension() != Level.OVERWORLD) return -1;
        return provinceAt(level.getSeed(), x, z);
    }

    public static int provinceAt(long seed, int x, int z) {
        ProvinceMap map = SaxumData.map(seed);
        return map == null ? -1 : map.sample(x, z).province();
    }
}
