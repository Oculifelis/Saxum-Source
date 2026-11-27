package com.oculifelis.saxum.registry;

import com.mojang.serialization.MapCodec;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.loot.TraitChanceCondition;
import com.oculifelis.saxum.world.BandFeature;
import com.oculifelis.saxum.world.BoulderFeature;
import com.oculifelis.saxum.world.ProvinceExtrasFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Features and the loot condition. */
public final class SaxumRegistries {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Saxum.MODID);
    public static final DeferredRegister<MapCodec<? extends LootItemCondition>> LOOT_CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, Saxum.MODID);

    public static final DeferredHolder<Feature<?>, BandFeature> BANDS =
            FEATURES.register("rock_bands", () -> new BandFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ProvinceExtrasFeature> PROVINCE_EXTRAS =
            FEATURES.register("province_extras", () -> new ProvinceExtrasFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, BoulderFeature> BOULDERS =
            FEATURES.register("boulders", () -> new BoulderFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<MapCodec<? extends LootItemCondition>, MapCodec<TraitChanceCondition>> TRAIT_CHANCE =
            LOOT_CONDITIONS.register("trait_chance", () -> TraitChanceCondition.MAP_CODEC);

    public static void register(IEventBus bus) {
        SaxumBlocks.BLOCKS.register(bus);
        SaxumItems.ITEMS.register(bus);
        SaxumItems.TABS.register(bus);
        FEATURES.register(bus);
        LOOT_CONDITIONS.register(bus);
    }

    private SaxumRegistries() {}
}
