package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * Extra ores for one province, usually from another mod and loaded only with it. {@code features} are placed features
 * run in each chunk of the province (missing ones are skipped). {@code metals} are translation keys the prospecting
 * hammer lists.
 */
public record ProvinceOresDef(Identifier province, List<Identifier> features, List<String> metals) {
    public static final Codec<ProvinceOresDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("province").forGetter(ProvinceOresDef::province),
            Identifier.CODEC.listOf().optionalFieldOf("features", List.of()).forGetter(ProvinceOresDef::features),
            Codec.STRING.listOf().optionalFieldOf("metals", List.of()).forGetter(ProvinceOresDef::metals)).apply(i, ProvinceOresDef::new));
}
