package com.oculifelis.saxum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every model, texture and name the assets refer to exists. */
class AssetsTest {
    static final Path ASSETS = Path.of("src/main/resources/assets/saxum");
    static final Pattern REF = Pattern.compile("\"saxum:((?:block|item)/[a-z0-9_/]+)\"");

    static List<Path> json(Path dir) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(".json")).toList();
        }
    }

    static String id(Path p) {
        return p.getFileName().toString().replace(".json", "");
    }

    @Test
    void blockstateAndItemModelsExist() throws IOException {
        List<String> missing = new ArrayList<>();
        for (Path dir : List.of(ASSETS.resolve("blockstates"), ASSETS.resolve("items"))) {
            for (Path p : json(dir)) {
                Matcher m = REF.matcher(Files.readString(p));
                while (m.find()) {
                    if (!Files.exists(ASSETS.resolve("models/" + m.group(1) + ".json"))) missing.add(p.getFileName() + " -> " + m.group(1));
                }
            }
        }
        assertTrue(missing.isEmpty(), String.join("\n", missing));
    }

    @Test
    void modelTexturesExist() throws IOException {
        List<String> missing = new ArrayList<>();
        for (Path p : json(ASSETS.resolve("models"))) {
            JsonObject tex = JsonParser.parseString(Files.readString(p)).getAsJsonObject().getAsJsonObject("textures");
            if (tex == null) continue;
            for (var e : tex.entrySet()) {
                String v = e.getValue().getAsString();
                if (!v.startsWith("saxum:")) continue;
                if (!Files.exists(ASSETS.resolve("textures/" + v.substring(6) + ".png"))) missing.add(p.getFileName() + " -> " + v);
            }
        }
        assertTrue(missing.isEmpty(), String.join("\n", missing));
    }

    @Test
    void everyItemHasAName() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"))).getAsJsonObject();
        List<String> missing = new ArrayList<>();
        for (Path p : json(ASSETS.resolve("items"))) {
            String id = id(p);
            boolean block = Files.exists(ASSETS.resolve("blockstates/" + id + ".json"));
            String key = (block ? "block.saxum." : "item.saxum.") + id;
            if (!lang.has(key)) missing.add(key);
        }
        assertTrue(missing.isEmpty(), String.join("\n", missing));
        assertEquals(json(ASSETS.resolve("blockstates")).size(),
                json(ASSETS.resolve("blockstates")).stream().filter(p -> lang.has("block.saxum." + id(p))).count());
    }

    @Test
    void langTextStaysPlain() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"))).getAsJsonObject();
        Pattern bad = Pattern.compile("(?i)\\b(you|your|i|we|our)\\b|—");
        for (var e : lang.entrySet()) {
            JsonElement v = e.getValue();
            assertFalse(bad.matcher(v.getAsString()).find(), e.getKey() + ": " + v.getAsString());
        }
    }

    @Test
    void animatedTexturesHaveWholeFrames() throws IOException {
        try (Stream<Path> s = Files.walk(ASSETS.resolve("textures/block"))) {
            for (Path meta : s.filter(p -> p.toString().endsWith(".png.mcmeta")).toList()) {
                Path png = Path.of(meta.toString().replace(".mcmeta", ""));
                assertTrue(Files.exists(png), png.toString());
                var img = javax.imageio.ImageIO.read(png.toFile());
                assertEquals(0, img.getHeight() % img.getWidth(), png.toString());
            }
        }
    }
}
