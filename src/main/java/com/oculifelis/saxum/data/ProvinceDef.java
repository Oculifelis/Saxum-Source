package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A rock province. {@code name} and {@code ore_note} are translation keys. {@code extra_features} are placed features
 * run once more in each chunk of the province. {@code compat_features} work the same but may name features of other
 * mods or game versions; missing ones are skipped. Fossil and boulder chances are per chunk.
 */
public record ProvinceDef(String name, String oreNote, Identifier mainRock, int weight, List<BandDef> bands,
                          List<Identifier> extraFeatures, double fossilChance, Optional<Identifier> fossilBlock,
                          Optional<Identifier> fossilHost, double boulderChance, Optional<Identifier> boulderBlock,
                          List<Identifier> compatFeatures) {
    public static final Codec<ProvinceDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(ProvinceDef::name),
            Codec.STRING.optionalFieldOf("ore_note", "").forGetter(ProvinceDef::oreNote),
            Identifier.CODEC.fieldOf("main_rock").forGetter(ProvinceDef::mainRock),
            Codec.INT.optionalFieldOf("weight", 1).forGetter(ProvinceDef::weight),
            BandDef.CODEC.listOf().optionalFieldOf("bands", List.of()).forGetter(ProvinceDef::bands),
            Identifier.CODEC.listOf().optionalFieldOf("extra_features", List.of()).forGetter(ProvinceDef::extraFeatures),
            Codec.DOUBLE.optionalFieldOf("fossil_chance", 0.0).forGetter(ProvinceDef::fossilChance),
            Identifier.CODEC.optionalFieldOf("fossil_block").forGetter(ProvinceDef::fossilBlock),
            Identifier.CODEC.optionalFieldOf("fossil_host").forGetter(ProvinceDef::fossilHost),
            Codec.DOUBLE.optionalFieldOf("boulder_chance", 0.0).forGetter(ProvinceDef::boulderChance),
            Identifier.CODEC.optionalFieldOf("boulder_block").forGetter(ProvinceDef::boulderBlock),
            Identifier.CODEC.listOf().optionalFieldOf("compat_features", List.of()).forGetter(ProvinceDef::compatFeatures)).apply(i, ProvinceDef::new));
}
