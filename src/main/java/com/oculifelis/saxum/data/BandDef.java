package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/** One rock band of a province: the block it lays down and its depth range, wave and fold. */
public record BandDef(Identifier block, int minY, int maxY, double wave, double foldAmplitude, double foldWavelength) {
    public static final Codec<BandDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("block").forGetter(BandDef::block),
            Codec.INT.fieldOf("min_y").forGetter(BandDef::minY),
            Codec.INT.fieldOf("max_y").forGetter(BandDef::maxY),
            Codec.DOUBLE.optionalFieldOf("wave", 0.0).forGetter(BandDef::wave),
            Codec.DOUBLE.optionalFieldOf("fold_amplitude", 0.0).forGetter(BandDef::foldAmplitude),
            Codec.DOUBLE.optionalFieldOf("fold_wavelength", 0.0).forGetter(BandDef::foldWavelength)).apply(i, BandDef::new));
}
