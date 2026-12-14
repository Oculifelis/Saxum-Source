package com.oculifelis.saxum.registry;

import com.mojang.serialization.MapCodec;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.loot.TraitChanceCondition;
import com.oculifelis.saxum.world.BandFeature;
import com.oculifelis.saxum.world.CaveDressingFeature;
import com.oculifelis.saxum.world.RockDripstoneFeature;
import com.oculifelis.saxum.world.HotSpringFeature;
import com.oculifelis.saxum.world.FindsFeature;
import com.oculifelis.saxum.world.UraniumGlassFeature;
import com.oculifelis.saxum.world.PipeFeature;
import com.oculifelis.saxum.world.SpireFeature;
import com.oculifelis.saxum.world.ColumnFieldFeature;
import com.oculifelis.saxum.world.LandformFeature;
import com.oculifelis.saxum.world.GeyserFeature;
import com.oculifelis.saxum.world.CurtainFeature;
import com.oculifelis.saxum.world.RaftFeature;
import com.oculifelis.saxum.world.PoolFeature;
import com.oculifelis.saxum.world.SeamFeature;
import com.oculifelis.saxum.world.CoatFeature;
import com.oculifelis.saxum.world.SteamVentFeature;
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
    public static final DeferredHolder<Feature<?>, SpireFeature> SPIRE =
            FEATURES.register("spire", () -> new SpireFeature(SpireFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, HotSpringFeature> HOT_SPRING =
            FEATURES.register("hot_spring", () -> new HotSpringFeature(HotSpringFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, CaveDressingFeature> CAVE_DRESSING =
            FEATURES.register("cave_dressing", () -> new CaveDressingFeature(CaveDressingFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, RockDripstoneFeature> ROCK_DRIPSTONE =
            FEATURES.register("rock_dripstone", () -> new RockDripstoneFeature(RockDripstoneFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, SteamVentFeature> STEAM_VENTS =
            FEATURES.register("steam_vents", () -> new SteamVentFeature(SteamVentFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, PipeFeature> PIPE =
            FEATURES.register("pipe", () -> new PipeFeature(PipeFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, FindsFeature> FINDS =
            FEATURES.register("finds", () -> new FindsFeature(FindsFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, UraniumGlassFeature> URANIUM_GLASS =
            FEATURES.register("uranium_glass", () -> new UraniumGlassFeature(UraniumGlassFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, CoatFeature> COAT =
            FEATURES.register("coat", () -> new CoatFeature(CoatFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, SeamFeature> SEAM =
            FEATURES.register("seam", () -> new SeamFeature(SeamFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, PoolFeature> POOL =
            FEATURES.register("pool", () -> new PoolFeature(PoolFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, RaftFeature> RAFT =
            FEATURES.register("raft", () -> new RaftFeature(RaftFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, CurtainFeature> CURTAIN =
            FEATURES.register("curtain", () -> new CurtainFeature(CurtainFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, ColumnFieldFeature> COLUMN_FIELD =
            FEATURES.register("column_field", () -> new ColumnFieldFeature(ColumnFieldFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, LandformFeature> LANDFORM =
            FEATURES.register("landform", () -> new LandformFeature(LandformFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, GeyserFeature> GEYSER =
            FEATURES.register("geyser", () -> new GeyserFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.LavaTubeFeature> LAVA_TUBE =
            FEATURES.register("lava_tube", () -> new com.oculifelis.saxum.world.LavaTubeFeature(com.oculifelis.saxum.world.LavaTubeFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.CrystalSpearFeature> CRYSTAL_SPEAR =
            FEATURES.register("crystal_spear", () -> new com.oculifelis.saxum.world.CrystalSpearFeature(com.oculifelis.saxum.world.CrystalSpearFeature.Config.CODEC));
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
