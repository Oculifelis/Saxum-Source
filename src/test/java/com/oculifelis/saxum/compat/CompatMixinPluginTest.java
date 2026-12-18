package com.oculifelis.saxum.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CompatMixinPluginTest {
    @Test
    void readsTheCompatSwitch() {
        assertTrue(CompatMixinPlugin.metallurgyOn(List.of()));
        assertTrue(CompatMixinPlugin.metallurgyOn(List.of("[compat]", "\tmetallurgy = true")));
        assertFalse(CompatMixinPlugin.metallurgyOn(List.of("[blocks]", "  lichen = true", "[compat]", "\t#Metallurgy veins", "\tmetallurgy = false")));
        // a switch of the same name in another section does not count
        assertTrue(CompatMixinPlugin.metallurgyOn(List.of("[worldgen]", "metallurgy = false", "[compat]", "metallurgy = true")));
    }
}
