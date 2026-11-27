package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A rock: {@code blocks} that count as it (the first is the raw rock), the translation key of its kind for the
 * hammer readout, its trait ids, and the sample item the hammer knocks loose.
 */
public record RockDef(List<Identifier> blocks, String kind, List<Identifier> traits, Optional<Identifier> sample) {
    public static final Codec<RockDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.listOf().fieldOf("blocks").forGetter(RockDef::blocks),
            Codec.STRING.optionalFieldOf("kind", "saxum.kind.rock").forGetter(RockDef::kind),
            Identifier.CODEC.listOf().optionalFieldOf("traits", List.of()).forGetter(RockDef::traits),
            Identifier.CODEC.optionalFieldOf("sample").forGetter(RockDef::sample)).apply(i, RockDef::new));
}
