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
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The lode tables: every lode is gated by the lodes group, listed for its province, and sits inside its host band. */
class LodeDataTest {
    private static final Path DATA = Path.of("src/main/resources/data/saxum");

    private static JsonObject json(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    private static boolean gated(JsonObject o) {
        if (!o.has("neoforge:conditions")) return false;
        for (var c : o.getAsJsonArray("neoforge:conditions")) {
            JsonObject co = c.getAsJsonObject();
            if (co.get("type").getAsString().equals("saxum:enabled") && co.get("group").getAsString().equals("lodes")) return true;
        }
        return false;
    }

    @Test
    void everyLodeIsGatedListedAndInsideItsBand() throws IOException {
        List<Path> lists;
        try (Stream<Path> s = Files.list(DATA.resolve("saxum/province_ores"))) {
            lists = s.filter(p -> p.getFileName().toString().startsWith("lodes_")).sorted().toList();
        }
        assertEquals(8, lists.size(), "one lode list per province");
        for (Path list : lists) {
            JsonObject l = json(list);
            assertTrue(gated(l), list.toString());
            String province = l.get("province").getAsString().replace("saxum:", "");
            JsonObject prov = json(DATA.resolve("saxum/provinces/" + province + ".json"));
            assertFalse(l.getAsJsonArray("features").isEmpty());
            for (var f : l.getAsJsonArray("features")) {
                String id = f.getAsString().replace("saxum:", "");
                JsonObject placed = json(DATA.resolve("worldgen/placed_feature/" + id + ".json"));
                JsonObject conf = json(DATA.resolve("worldgen/configured_feature/" + id + ".json"));
                assertTrue(gated(placed) && gated(conf), id);
                assertEquals("saxum:lode", conf.get("type").getAsString());
                JsonObject c = conf.getAsJsonObject("config");
                String host = c.getAsJsonObject("host").get("block").getAsString();
                JsonObject shape = c.getAsJsonObject("shape");
                int minY = shape.get("min_y").getAsInt(), maxY = shape.get("max_y").getAsInt();
                assertTrue(minY < maxY, id);
                boolean inBand = false;
                for (var b : prov.getAsJsonArray("bands")) {
                    JsonObject band = b.getAsJsonObject();
                    if (!band.get("block").getAsString().equals(host)) continue;
                    // The lode's y range should overlap the band, or it would find no host rock.
                    inBand |= minY < band.get("max_y").getAsInt() && maxY > band.get("min_y").getAsInt();
                }
                assertTrue(inBand, id + " host " + host + " is not a band of " + province + " in its y range");
            }
        }
    }
}
