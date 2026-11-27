package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A fossil display set: placing the last of its {@code pieces} within {@code radius} blocks of the others completes
 * it once per player, which grants the set's unlock and drops the {@code reward} loot table.
 */
public record FossilSetDef(String name, List<Identifier> pieces, int radius, Optional<Identifier> reward) {
    public static final Codec<FossilSetDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(FossilSetDef::name),
            Identifier.CODEC.listOf().fieldOf("pieces").forGetter(FossilSetDef::pieces),
            Codec.INT.optionalFieldOf("radius", 4).forGetter(FossilSetDef::radius),
            Identifier.CODEC.optionalFieldOf("reward").forGetter(FossilSetDef::reward)).apply(i, FossilSetDef::new));
}
