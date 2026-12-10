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

    /** Outlined lepidite forms tile only if every variant keeps the same 1 px frame; only the 14x14 inside may change. */
    @Test
    void outlinedLepiditeVariantsShareTheirFrame() throws IOException {
        Path dir = ASSETS.resolve("textures/block");
        for (String base : List.of("polished_lepidite", "chiseled_lepidite", "lepidite_pillar", "lepidite_pillar_top",
                "lepidite_tiles", "lepidite_bricks", "cracked_lepidite_bricks", "mossy_lepidite_bricks")) {
            var first = javax.imageio.ImageIO.read(dir.resolve(base + ".png").toFile());
            int w = first.getWidth();
            int n = 0;
            for (int i = 1; Files.exists(dir.resolve(base + "_" + i + ".png")); i++, n++) {
                var img = javax.imageio.ImageIO.read(dir.resolve(base + "_" + i + ".png").toFile());
                for (int y = 0; y < w; y++) {
                    for (int x = 0; x < w; x++) {
                        if (x != 0 && y != 0 && x != w - 1 && y != w - 1) continue;
                        assertEquals(first.getRGB(x, y), img.getRGB(x, y), base + "_" + i + " frame pixel " + x + "," + y);
                    }
                }
            }
            if (!base.startsWith("chiseled_")) assertTrue(n > 0, base + " has no variants");   // chiseled is one texture, like vanilla
        }
    }

    static final Pattern VARIANT = Pattern.compile("^(.*?)(?:_(\\d+))?(_emissive|_glow)?\\.png$");
    static final Pattern OUTLINED = Pattern.compile("^(polished_.+|chiseled_.+|.+_bricks|.+_tiles|.+_pillar|.+_pillar_top)$");

    /** Outlined texture sets mod-wide: set name -> variant files in order, only sets with variant 0 and at least one more. */
    static java.util.Map<String, List<Path>> outlinedSets() throws IOException {
        Path dir = ASSETS.resolve("textures/block");
        java.util.Map<String, java.util.TreeMap<Integer, Path>> found = new java.util.TreeMap<>();
        try (Stream<Path> s = Files.list(dir)) {
            for (Path p : s.toList()) {
                Matcher m = VARIANT.matcher(p.getFileName().toString());
                if (!m.matches() || !OUTLINED.matcher(m.group(1)).matches()) continue;
                String set = m.group(1) + (m.group(3) == null ? "" : m.group(3));
                found.computeIfAbsent(set, k -> new java.util.TreeMap<>()).put(m.group(2) == null ? 0 : Integer.parseInt(m.group(2)), p);
            }
        }
        java.util.Map<String, List<Path>> sets = new java.util.TreeMap<>();
        found.forEach((set, v) -> {
            if (v.size() > 1 && v.firstKey() == 0 && v.lastKey() == v.size() - 1) sets.put(set, List.copyOf(v.values()));
        });
        return sets;
    }

    /**
     * Outlined forms (polished, chiseled, bricks, cracked and mossy bricks, tiles, pillar sides and ends) tile only if every
     * variant keeps variant 0's 1 px outer ring, frame by frame; only the centred 14x14 may change.
     */
    @Test
    void outlinedVariantsShareTheirFrame() throws IOException {
        var sets = outlinedSets();
        assertTrue(sets.size() > 50, "only " + sets.size() + " outlined sets found");
        List<String> bad = new ArrayList<>();
        for (var e : sets.entrySet()) {
            var first = javax.imageio.ImageIO.read(e.getValue().get(0).toFile());
            int w = first.getWidth();
            for (Path p : e.getValue().subList(1, e.getValue().size())) {
                var img = javax.imageio.ImageIO.read(p.toFile());
                if (img.getWidth() != w || img.getHeight() != first.getHeight()) {
                    bad.add(p.getFileName() + " has a different size from " + e.getKey());
                    continue;
                }
                int off = 0;
                for (int y = 0; y < img.getHeight(); y++) {
                    int fy = y % w;
                    for (int x = 0; x < w; x++) {
                        if (x != 0 && fy != 0 && x != w - 1 && fy != w - 1) continue;
                        if (first.getRGB(x, y) != img.getRGB(x, y)) off++;
                    }
                }
                if (off > 0) bad.add(p.getFileName() + " outer ring differs from " + e.getKey() + " in " + off + " px");
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** No outlined variant is a turned or mirrored copy of another, or the same texture again. */
    @Test
    void outlinedVariantsAreNeverTurnedCopies() throws IOException {
        List<String> bad = new ArrayList<>();
        for (var e : outlinedSets().entrySet()) {
            if (e.getKey().endsWith("_emissive") || e.getKey().endsWith("_glow")) continue;
            List<java.awt.image.BufferedImage> imgs = new ArrayList<>();
            for (Path p : e.getValue()) imgs.add(javax.imageio.ImageIO.read(p.toFile()));
            int w = imgs.get(0).getWidth();
            int frames = imgs.get(0).getHeight() / w;
            for (int k = 1; k < imgs.size(); k++) {
                for (int j = 0; j < k; j++) {
                    var a = imgs.get(k);
                    var b = imgs.get(j);
                    if (a.getHeight() != b.getHeight()) continue;
                    int diff = 0;
                    int[] same = new int[7];
                    for (int f = 0; f < frames; f++) {
                        for (int y = 1; y < w - 1; y++) {
                            for (int x = 1; x < w - 1; x++) {
                                int pa = a.getRGB(x, f * w + y);
                                if (pa != b.getRGB(x, f * w + y)) diff++;
                                int[][] turns = {{w - 1 - x, y}, {x, w - 1 - y}, {y, w - 1 - x}, {w - 1 - x, w - 1 - y},
                                        {w - 1 - y, x}, {y, x}, {w - 1 - y, w - 1 - x}};
                                for (int t = 0; t < 7; t++) {
                                    if (pa == b.getRGB(turns[t][0], f * w + turns[t][1])) same[t]++;
                                }
                            }
                        }
                    }
                    String a1 = e.getValue().get(k).getFileName().toString(), b1 = e.getValue().get(j).getFileName().toString();
                    if (diff < 5) bad.add(a1 + " is the same as " + b1);
                    for (int t = 0; t < 7; t++) {
                        if (same[t] >= 160 * frames) bad.add(a1 + " is a turned or mirrored copy of " + b1);
                    }
                }
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
