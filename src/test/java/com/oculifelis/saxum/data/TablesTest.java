package com.oculifelis.saxum.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The shipped datapack tables parse with their codecs and point at each other correctly. */
class TablesTest {
    static final Path DATA = Path.of("src/main/resources/data/saxum/saxum");

    static <T> Map<String, T> load(String folder, Codec<T> codec) throws IOException {
        Map<String, T> out = new HashMap<>();
        try (Stream<Path> files = Files.list(DATA.resolve(folder))) {
            for (Path p : files.toList()) {
                JsonElement json = JsonParser.parseString(Files.readString(p));
                T value = codec.parse(JsonOps.INSTANCE, json).getOrThrow(msg -> new AssertionError(p + ": " + msg));
                out.put(p.getFileName().toString().replace(".json", ""), value);
            }
        }
        return out;
    }

    @Test
    void rocksParse() throws IOException {
        Map<String, RockDef> rocks = load("rocks", RockDef.CODEC);
        assertEquals(18, rocks.size());
        for (Map.Entry<String, RockDef> e : rocks.entrySet()) {
            assertEquals("saxum:" + e.getKey(), e.getValue().blocks().get(0).toString(), "raw rock comes first");
            assertTrue(e.getValue().sample().isPresent());
        }
    }

    @Test
    void traitsReferencedExist() throws IOException {
        Map<String, TraitDef> traits = load("traits", TraitDef.CODEC);
        for (RockDef r : load("rocks", RockDef.CODEC).values()) {
            for (var t : r.traits()) assertTrue(traits.containsKey(t.getPath()), t.toString());
        }
    }

    @Test
    void provincesParseAndUseKnownRocks() throws IOException {
        Map<String, RockDef> rocks = load("rocks", RockDef.CODEC);
        Map<String, ProvinceDef> provinces = load("provinces", ProvinceDef.CODEC);
        assertEquals(8, provinces.size());
        for (Map.Entry<String, ProvinceDef> e : provinces.entrySet()) {
            ProvinceDef p = e.getValue();
            assertTrue(rocks.containsKey(p.mainRock().getPath()), e.getKey());
            assertFalse(p.bands().isEmpty(), e.getKey());
            for (BandDef b : p.bands()) {
                assertTrue(rocks.containsKey(b.block().getPath()), b.block().toString());
                assertTrue(b.minY() < b.maxY());
            }
            for (var f : p.extraFeatures()) {
                Path placed = Path.of("src/main/resources/data", f.getNamespace(), "worldgen/placed_feature", f.getPath() + ".json");
                assertTrue(Files.exists(placed), placed.toString());
            }
            assertTrue(p.weight() > 0);
        }
    }

    @Test
    void fossilSetsParseAndHaveRewards() throws IOException {
        Map<String, FossilSetDef> sets = load("fossil_sets", FossilSetDef.CODEC);
        assertEquals(5, sets.size());
        for (FossilSetDef s : sets.values()) {
            assertTrue(s.pieces().size() >= 3);
            var r = s.reward().orElseThrow();
            assertTrue(Files.exists(Path.of("src/main/resources/data", r.getNamespace(), "loot_table", r.getPath() + ".json")));
        }
    }

    @Test
    void worldSettingsParse() throws IOException {
        WorldSettings w = load("world", WorldSettings.CODEC).get("settings");
        assertTrue(w.cellSize() >= 64);
        assertEquals(List.of(600, 32), List.of(w.cellSize(), w.border()));
    }
}
