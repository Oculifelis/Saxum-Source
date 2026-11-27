package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A rock trait. {@code value} is the trait's strength: the dripstone growth multiplier for porous, the tile chance for
 * cleaving, the extra cook speed for heat holding.
 */
public record TraitDef(double value, String description) {
    public static final Codec<TraitDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("value").forGetter(TraitDef::value),
            Codec.STRING.optionalFieldOf("description", "").forGetter(TraitDef::description)).apply(i, TraitDef::new));
}
