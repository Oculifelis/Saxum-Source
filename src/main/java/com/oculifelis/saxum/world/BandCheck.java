package com.oculifelis.saxum.world;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.data.SaxumData;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * Dev check, on only with {@code -Dsaxum.bandcheck=true}: while the server starts (before "Done"), counts band rock in the
 * chunks around spawn and in a line of chunks running east, and logs one summary line.
 */
@EventBusSubscriber(modid = Saxum.MODID)
public final class BandCheck {
    private BandCheck() {}

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent event) {
        if (!Boolean.getBoolean("saxum.bandcheck")) return;
        ServerLevel level = event.getServer().overworld();
        BlockPos spawn = level.getRespawnData().pos();
        Map<String, Integer> counts = new TreeMap<>();
        Map<String, Integer> provinces = new TreeMap<>();
        int chunks = 0;
        int cx0 = spawn.getX() >> 4, cz0 = spawn.getZ() >> 4;
        for (int i = 0; i < 17; i++) {
            if (i == 9) Saxum.LOG.info("Saxum band check (spawn): {} chunks, provinces {}, rock {}", chunks, provinces, counts);
            int cx = cx0 + (i < 9 ? i % 3 - 1 : (i - 8) * 48);
            int cz = cz0 + (i < 9 ? i / 3 - 1 : 0);
            LevelChunk chunk = level.getChunk(cx, cz);
            chunks++;
            int p = SaxumWorld.provinceAt(level, (cx << 4) + 8, (cz << 4) + 8);
            String pname = p < 0 ? "none" : SaxumData.derived().provinceIds().get(p).getPath();
            provinces.merge(pname, 1, Integer::sum);
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x += 2) {
                for (int z = 0; z < 16; z += 2) {
                    for (int y = level.getMinY(); y < 120; y++) {
                        m.set((cx << 4) + x, y, (cz << 4) + z);
                        Identifier id = BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(m).getBlock());
                        if (id.getNamespace().equals(Saxum.MODID)) counts.merge(id.getPath(), 1, Integer::sum);
                    }
                }
            }
        }
        Saxum.LOG.info("Saxum band check: {} chunks, provinces {}, rock {}", chunks, provinces, counts);
    }
}
