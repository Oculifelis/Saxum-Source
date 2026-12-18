package com.oculifelis.saxum;

import com.oculifelis.saxum.data.SaxumData;
import com.oculifelis.saxum.event.SaxumEvents;
import com.oculifelis.saxum.registry.SaxumRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(Saxum.MODID)
public final class Saxum {
    public static final String MODID = "saxum";
    public static final Logger LOG = LoggerFactory.getLogger("Saxum");

    public Saxum(IEventBus bus, ModContainer container) {
        SaxumConfig.register(bus, container);
        SaxumRegistries.register(bus);
        com.oculifelis.saxum.registry.SaxumLodes.register(bus);
        // the Crystal Vaults biome is placed only while its geodes and crystals are on
        com.fundamentum.biome.BiomeSlices.registerToggle(id("crystal_vaults"),
                () -> SaxumConfig.on(SaxumConfig.Group.GEODES) && SaxumConfig.on(SaxumConfig.Group.CRYSTALS));
        bus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent e) ->
                e.modify(net.minecraft.world.level.block.entity.BlockEntityType.BRUSHABLE_BLOCK,
                        com.oculifelis.saxum.registry.SaxumBlocks.GUTTALITE_FOSSIL.get()));
        NeoForge.EVENT_BUS.addListener(SaxumData::onReload);
        NeoForge.EVENT_BUS.addListener(SaxumEvents::onPickup);
        NeoForge.EVENT_BUS.addListener(SaxumEvents::onSpawnCheck);
        NeoForge.EVENT_BUS.addListener(com.oculifelis.saxum.block.GeyserVentBlock::onFall);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
