package net.garb.fabric;

import net.fabricmc.api.ModInitializer;
import net.garb.GarbMain;
import net.garb.fabric.init.EventInit;
import net.garb.fabric.init.LoaderInit;
import net.garb.fabric.init.NetworkInit;

public class GarbFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        GarbMain.init();
        NetworkInit.init();
        EventInit.init();
        LoaderInit.init();
    }
}
