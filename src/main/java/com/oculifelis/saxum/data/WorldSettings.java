package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Province grid size, the dithered border width and how far borders wander, from {@code saxum/world/settings.json}. */
public record WorldSettings(int cellSize, int border, double warp) {
    public static final WorldSettings DEFAULT = new WorldSettings(600, 32, 48.0);
    public static final Codec<WorldSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("cell_size", 600).forGetter(WorldSettings::cellSize),
            Codec.INT.optionalFieldOf("border", 32).forGetter(WorldSettings::border),
            Codec.DOUBLE.optionalFieldOf("warp", 48.0).forGetter(WorldSettings::warp)).apply(i, WorldSettings::new));
}
