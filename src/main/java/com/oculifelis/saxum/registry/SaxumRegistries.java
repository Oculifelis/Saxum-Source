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
import com.oculifelis.saxum.world.FeatureGroups;
import java.util.function.Supplier;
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
            feature("rock_bands", () -> new BandFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ProvinceExtrasFeature> PROVINCE_EXTRAS =
            feature("province_extras", () -> new ProvinceExtrasFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, BoulderFeature> BOULDERS =
            feature("boulders", () -> new BoulderFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, SpireFeature> SPIRE =
            feature("spire", () -> new SpireFeature(SpireFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, HotSpringFeature> HOT_SPRING =
            feature("hot_spring", () -> new HotSpringFeature(HotSpringFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, CaveDressingFeature> CAVE_DRESSING =
            feature("cave_dressing", () -> new CaveDressingFeature(CaveDressingFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, RockDripstoneFeature> ROCK_DRIPSTONE =
            feature("rock_dripstone", () -> new RockDripstoneFeature(RockDripstoneFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, SteamVentFeature> STEAM_VENTS =
            feature("steam_vents", () -> new SteamVentFeature(SteamVentFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, PipeFeature> PIPE =
            feature("pipe", () -> new PipeFeature(PipeFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, FindsFeature> FINDS =
            feature("finds", () -> new FindsFeature(FindsFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, UraniumGlassFeature> URANIUM_GLASS =
            feature("uranium_glass", () -> new UraniumGlassFeature(UraniumGlassFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, CoatFeature> COAT =
            feature("coat", () -> new CoatFeature(CoatFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, SeamFeature> SEAM =
            feature("seam", () -> new SeamFeature(SeamFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, PoolFeature> POOL =
            feature("pool", () -> new PoolFeature(PoolFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, RaftFeature> RAFT =
            feature("raft", () -> new RaftFeature(RaftFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, CurtainFeature> CURTAIN =
            feature("curtain", () -> new CurtainFeature(CurtainFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, ColumnFieldFeature> COLUMN_FIELD =
            feature("column_field", () -> new ColumnFieldFeature(ColumnFieldFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, LandformFeature> LANDFORM =
            feature("landform", () -> new LandformFeature(LandformFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, GeyserFeature> GEYSER =
            feature("geyser", () -> new GeyserFeature(GeyserFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.HoodooHouseFeature> HOODOO_HOUSE =
            feature("hoodoo_house", () -> new com.oculifelis.saxum.world.HoodooHouseFeature(com.oculifelis.saxum.world.HoodooHouseFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.SeaStackFeature> SEA_STACK =
            feature("sea_stack", () -> new com.oculifelis.saxum.world.SeaStackFeature(com.oculifelis.saxum.world.SeaStackFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.SablitePinnacleFeature> SABLITE_PINNACLE =
            feature("sablite_pinnacle", () -> new com.oculifelis.saxum.world.SablitePinnacleFeature(com.oculifelis.saxum.world.SablitePinnacleFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.LavaTubeFeature> LAVA_TUBE =
            feature("lava_tube", () -> new com.oculifelis.saxum.world.LavaTubeFeature(com.oculifelis.saxum.world.LavaTubeFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, com.oculifelis.saxum.world.CrystalSpearFeature> CRYSTAL_SPEAR =
            feature("crystal_spear", () -> new com.oculifelis.saxum.world.CrystalSpearFeature(com.oculifelis.saxum.world.CrystalSpearFeature.Config.CODEC));
    /** Registers a feature type only while one of its config groups is on (see {@link FeatureGroups}). */
    private static <F extends Feature<?>> DeferredHolder<Feature<?>, F> feature(String name, Supplier<? extends F> f) {
        if (FeatureGroups.wanted(name)) return FEATURES.register(name, f);
        return DeferredHolder.create(Registries.FEATURE, Saxum.id(name));
    }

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
