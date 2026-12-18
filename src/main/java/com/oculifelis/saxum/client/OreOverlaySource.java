package com.oculifelis.saxum.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import com.oculifelis.saxum.Saxum;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;

/**
 * Adds one overlay sprite per ore texture in the block atlas: the ore picture with every pixel that matches the plain
 * stone (or deepslate) under it made clear. The overlay is drawn over a Saxum rock so the ore looks like it sits in it.
 */
public final class OreOverlaySource implements SpriteSource {
    public static final Identifier TYPE = Saxum.id("ore_overlays");
    public static final OreOverlaySource INSTANCE = new OreOverlaySource();
    public static final MapCodec<OreOverlaySource> CODEC = MapCodec.unit(INSTANCE);
    /** How far a pixel's colour must be from the base rock (sum of channel differences) to count as ore. */
    public static final int THRESHOLD = 60;

    public static void register(RegisterSpriteSourcesEvent event) {
        event.register(TYPE, CODEC);
    }

    /** The overlay sprite id for an ore sprite id. */
    public static Identifier overlayId(Identifier oreSprite) {
        return Saxum.id("ore_overlay/" + oreSprite.getNamespace() + "/" + oreSprite.getPath());
    }

    /** Host words that mean an ore does not sit in plain stone or deepslate, so the stone cut-out would not fit it. */
    private static final java.util.List<String> OTHER_HOSTS = java.util.List.of("nether", "end_", "blackstone", "basalt",
            "tuff", "granite", "diorite", "andesite", "calcite", "sandstone", "gravel", "sand_", "dirt", "netherrack",
            "obsidian", "dripstone", "mud", "clay", "soul", "ice", "snow", "terracotta", "cobble");

    /** Whether an ore name sits in overworld stone or deepslate. Ores in any other host rock are left alone. */
    public static boolean isStoneOre(String name) {
        if (!name.endsWith("_ore")) return false;
        for (String host : OTHER_HOSTS) if (name.contains(host)) return false;
        return true;
    }

    @Override
    public void run(ResourceManager manager, Output output) {
        Map<Identifier, Resource> found = manager.listResources("textures/block", id -> isStoneOre(file(id.getPath())));
        for (Map.Entry<Identifier, Resource> e : found.entrySet()) {
            Identifier sprite = TEXTURE_ID_CONVERTER.fileToId(e.getKey());
            if (sprite.getNamespace().equals(Saxum.MODID)) continue;
            boolean deep = file(sprite.getPath()).startsWith("deepslate");
            Identifier base = Identifier.withDefaultNamespace(deep ? "textures/block/deepslate.png" : "textures/block/stone.png");
            Optional<Resource> baseRes = manager.getResource(base);
            if (baseRes.isEmpty()) continue;
            Identifier out = overlayId(sprite);
            Resource ore = e.getValue();
            Resource stone = baseRes.get();
            output.add(out, loader -> {
                try (NativeImage oreImg = read(ore); NativeImage baseImg = read(stone)) {
                    NativeImage cut = cutOut(oreImg, baseImg);
                    return cut == null ? null : new SpriteContents(out, new FrameSize(cut.getWidth(), cut.getHeight()), cut);
                } catch (IOException ex) {
                    Saxum.LOG.warn("Could not build ore overlay {}: {}", out, ex.toString());
                    return null;
                }
            });
        }
    }

    private static String file(String path) {
        int slash = path.lastIndexOf('/');
        String name = slash < 0 ? path : path.substring(slash + 1);
        return name.endsWith(".png") ? name.substring(0, name.length() - 4) : name;
    }

    private static NativeImage read(Resource r) throws IOException {
        try (InputStream in = r.open()) {
            return NativeImage.read(in);
        }
    }

    /** The ore image with base-coloured pixels cleared, or null when the sizes differ. Pixels are ARGB. */
    static NativeImage cutOut(NativeImage ore, NativeImage base) {
        int w = ore.getWidth();
        int h = ore.getHeight();
        if (w != base.getWidth() || h != base.getHeight()) return null;
        NativeImage out = new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int o = ore.getPixel(x, y);
                out.setPixel(x, y, keep(o, base.getPixel(x, y)) ? o : 0);
            }
        }
        return out;
    }

    /** Whether an ore pixel differs enough from the base pixel to be kept. Both are ARGB. */
    public static boolean keep(int ore, int base) {
        if ((ore >>> 24) < 128) return false;
        int d = Math.abs(((ore >> 16) & 255) - ((base >> 16) & 255))
                + Math.abs(((ore >> 8) & 255) - ((base >> 8) & 255))
                + Math.abs((ore & 255) - (base & 255));
        return d >= THRESHOLD;
    }

    @Override
    public MapCodec<OreOverlaySource> codec() {
        return CODEC;
    }
}
