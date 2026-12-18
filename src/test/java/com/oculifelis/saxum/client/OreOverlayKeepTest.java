package com.oculifelis.saxum.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class OreOverlayKeepTest {
    @Test
    void stonePixelsAreCleared() {
        assertFalse(OreOverlaySource.keep(0xFF7F7F7F, 0xFF7F7F7F));
        assertFalse(OreOverlaySource.keep(0xFF8A8A8A, 0xFF7F7F7F));
    }

    @Test
    void orePixelsAreKept() {
        assertTrue(OreOverlaySource.keep(0xFFE0A040, 0xFF7F7F7F));
        assertTrue(OreOverlaySource.keep(0xFF101010, 0xFF7F7F7F));
    }

    @Test
    void clearPixelsAreNeverKept() {
        assertFalse(OreOverlaySource.keep(0x40E0A040, 0xFF7F7F7F));
    }

    @Test
    void onlyOverworldOres() {
        assertTrue(OreOverlaySource.isStoneOre("iron_ore"));
        assertTrue(OreOverlaySource.isStoneOre("deepslate_diamond_ore"));
        assertFalse(OreOverlaySource.isStoneOre("nether_gold_ore"));
        assertFalse(OreOverlaySource.isStoneOre("raw_iron_block"));
        assertFalse(OreOverlaySource.isStoneOre("blackstone_gold_ore"));
        assertFalse(OreOverlaySource.isStoneOre("tuff_copper_ore"));
        assertFalse(OreOverlaySource.isStoneOre("basalt_iron_ore"));
        assertTrue(OreOverlaySource.isStoneOre("tin_ore"));
    }

    @Test
    void overlayIdsKeepTheSource() {
        assertEquals("saxum:ore_overlay/minecraft/block/iron_ore",
                OreOverlaySource.overlayId(Identifier.withDefaultNamespace("block/iron_ore")).toString());
    }
}
