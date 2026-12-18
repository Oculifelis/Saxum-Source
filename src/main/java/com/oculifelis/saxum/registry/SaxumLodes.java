package com.oculifelis.saxum.registry;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.SaxumConfig;
import com.oculifelis.saxum.world.LodeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The ore lode feature. Registered only while the {@code lodes} group is on; its worldgen data carries the same
 * {@code saxum:enabled} condition, so with the group off nothing of it loads.
 */
public final class SaxumLodes {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Saxum.MODID);

    public static void register(IEventBus bus) {
        if (!SaxumConfig.on(SaxumConfig.Group.LODES)) return;
        FEATURES.register("lode", () -> new LodeFeature(LodeFeature.Config.CODEC));
        FEATURES.register(bus);
    }

    private SaxumLodes() {}
}
