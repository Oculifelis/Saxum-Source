package com.oculifelis.saxum.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Passes with the chance given by a trait's value in {@code saxum/traits}, so packs tune drops in one place. */
public record TraitChanceCondition(Identifier trait) implements LootItemCondition {
    public static final MapCodec<TraitChanceCondition> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Identifier.CODEC.fieldOf("trait").forGetter(TraitChanceCondition::trait)).apply(i, TraitChanceCondition::new));

    @Override
    public MapCodec<TraitChanceCondition> codec() {
        return MAP_CODEC;
    }

    @Override
    public boolean test(LootContext context) {
        return context.getRandom().nextFloat() < SaxumData.traitValue(trait);
    }
}
