package net.garb.neoforge;

import net.garb.GarbMain;
import net.garb.neoforge.init.EventInit;
import net.garb.neoforge.init.LoaderInit;
import net.garb.neoforge.init.NetworkInit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(GarbMain.MOD_ID)
public class GarbNeoForge {

    public GarbNeoForge(IEventBus modBus) {
        GarbMain.init();
        NetworkInit.init(modBus);
        EventInit.init();
        LoaderInit.init();
    }
}
