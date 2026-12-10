package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * Finds sifted from one rock: {@code loot_table} is the archaeology loot table rolled when suspicious gravel set into
 * that rock is brushed. Other sifters can read the same table through {@link SaxumData#findsFor}.
 */
public record FindsDef(Identifier rock, Identifier lootTable) {
    public static final Codec<FindsDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("rock").forGetter(FindsDef::rock),
            Identifier.CODEC.fieldOf("loot_table").forGetter(FindsDef::lootTable)).apply(i, FindsDef::new));
}
