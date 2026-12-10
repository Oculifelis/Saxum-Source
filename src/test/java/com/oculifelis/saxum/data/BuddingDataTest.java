package com.oculifelis.saxum.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The budding crystals ship their files, the geodes carry them, and the quartz geode stays in the Nether. */
class BuddingDataTest {
    static final Path RES = Path.of("src/main/resources");
    static final List<String> CRYSTALS = List.of("olivine", "calcite", "quartz", "pyrite");

    static JsonObject json(String path) throws IOException {
        return JsonParser.parseString(Files.readString(RES.resolve(path))).getAsJsonObject();
    }

    @Test
    void everyStageHasItsFiles() {
        for (String c : CRYSTALS) {
            for (String id : List.of("budding_" + c, "small_" + c + "_bud", "medium_" + c + "_bud", "large_" + c + "_bud")) {
                for (String f : List.of("assets/saxum/blockstates/" + id + ".json", "assets/saxum/items/" + id + ".json",
                        "assets/saxum/models/block/" + id + ".json", "data/saxum/loot_table/blocks/" + id + ".json",
                        "assets/saxum/textures/block/" + id + ".png")) {
                    assertTrue(Files.exists(RES.resolve(f)), "missing " + f);
                }
            }
        }
    }

    @Test
    void geodesCarryTheirBuddingBlock() throws IOException {
        var expect = java.util.Map.of("quartz_geode", "saxum:budding_quartz", "chalk_downs_geode", "saxum:budding_quartz",
                "calcite_geode", "saxum:budding_calcite", "folded_belt_geode", "saxum:budding_pyrite",
                "old_shield_geode", "saxum:budding_pyrite",
                "deep_root_geode", "saxum:budding_olivine", "green_scar_geode", "saxum:budding_olivine",
                "old_seabed_geode", "minecraft:budding_amethyst");
        for (var e : expect.entrySet()) {
            JsonObject cfg = json("data/saxum/worldgen/configured_feature/extra/" + e.getKey() + ".json").getAsJsonObject("config");
            assertEquals(e.getValue(), cfg.getAsJsonObject("blocks").getAsJsonObject("alternate_inner_layer_provider")
                    .getAsJsonObject("state").get("Name").getAsString(), e.getKey());
            assertTrue(cfg.get("use_alternate_layer0_chance").getAsDouble() > 0, e.getKey() + " places budding blocks");
            assertEquals(4, cfg.getAsJsonObject("blocks").getAsJsonArray("inner_placements").size(), e.getKey() + " bud stages");
        }
    }

    @Test
    void quartzGeodeIsNetherOnly() throws IOException {
        JsonObject mod = json("data/saxum/neoforge/biome_modifier/quartz_geode_nether.json");
        assertEquals("#minecraft:is_nether", mod.get("biomes").getAsString());
        assertEquals("saxum:extra/quartz_geode", mod.get("features").getAsString());
        for (Path p : (Iterable<Path>) Files.list(RES.resolve("data/saxum/saxum/provinces"))::iterator) {
            assertFalse(Files.readString(p).contains("saxum:extra/quartz_geode\""), p.getFileName() + " lists the quartz geode");
        }
        JsonObject blocks = json("data/saxum/worldgen/configured_feature/extra/quartz_geode.json").getAsJsonObject("config")
                .getAsJsonObject("blocks");
        assertEquals("minecraft:blackstone", blocks.getAsJsonObject("outer_layer_provider").getAsJsonObject("state").get("Name").getAsString());
        var ys = json("data/saxum/worldgen/placed_feature/extra/quartz_geode.json").getAsJsonArray("placement");
        boolean biomeFilter = false;
        for (var m : ys) {
            if (m.getAsJsonObject().get("type").getAsString().equals("minecraft:biome")) biomeFilter = true;
            if (m.getAsJsonObject().get("type").getAsString().equals("minecraft:height_range")) {
                var h = m.getAsJsonObject().getAsJsonObject("height");
                assertTrue(h.getAsJsonObject("min_inclusive").get("absolute").getAsInt() >= 0, "Nether floor");
                assertTrue(h.getAsJsonObject("max_inclusive").get("absolute").getAsInt() < 128, "Nether roof");
            }
        }
        assertTrue(biomeFilter, "biome filter");
    }
}
