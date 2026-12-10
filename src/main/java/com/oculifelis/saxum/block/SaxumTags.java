package com.oculifelis.saxum.block;

import com.oculifelis.saxum.Saxum;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Tags the code reads. Their contents live in data. */
public final class SaxumTags {
    public static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, Saxum.id("heat_sources"));
    public static final TagKey<Block> REPELS_SLIMES = TagKey.create(Registries.BLOCK, Saxum.id("repels_slimes"));
    public static final TagKey<Item> MAGNETIC = TagKey.create(Registries.ITEM, Saxum.id("magnetic"));
    public static final TagKey<EntityType<?>> SLICK_ROCK_SHY = TagKey.create(Registries.ENTITY_TYPE, Saxum.id("slick_rock_shy"));

    private SaxumTags() {}
}
