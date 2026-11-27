package com.oculifelis.saxum.client;

import com.oculifelis.saxum.Saxum;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Client setup: the ore overlay sprites and the host rock ore models. */
@Mod(value = Saxum.MODID, dist = Dist.CLIENT)
public final class SaxumClient {
    public SaxumClient(IEventBus bus) {
        bus.addListener(OreOverlaySource::register);
        bus.addListener(HostRockModel::onModifyBakingResult);
    }
}
