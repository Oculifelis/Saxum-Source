package com.oculifelis.saxum.world;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.oculifelis.saxum.SaxumConfig.Group;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every configured feature of a feature type that can stay unregistered drops out with one of that type's groups. */
class FeatureGroupsTest {
    static final Path FEATURES = Path.of("src/main/resources/data/saxum/worldgen/configured_feature");
    static final Pattern TYPE = Pattern.compile("\"type\"\\s*:\\s*\"saxum:([a-z0-9_]+)\"");
    static final Pattern GROUP = Pattern.compile("\"group\"\\s*:\\s*\"([a-z0-9_]+)\"");

    @Test
    void gatedTypesCarryTheirGroup() throws IOException {
        try (Stream<Path> files = Files.walk(FEATURES)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String text = Files.readString(p);
                Set<String> groups = new HashSet<>();
                Matcher g = GROUP.matcher(text);
                while (g.find()) groups.add(g.group(1));
                Matcher t = TYPE.matcher(text);
                while (t.find()) {
                    Set<Group> need = FeatureGroups.BY_TYPE.get(t.group(1));
                    if (need == null) continue;
                    assertTrue(need.stream().anyMatch(n -> groups.contains(n.getSerializedName())),
                            p + " uses saxum:" + t.group(1) + " without one of " + need);
                }
            }
        }
    }
}
