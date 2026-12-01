package net.garb.neoforge.init;

import net.garb.data.GarbLoader;
import net.garb.event.GarbServerEvents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

public class LoaderInit {

    public static void init() {
        NeoForge.EVENT_BUS.addListener(AddServerReloadListenersEvent.class,
                event -> event.addListener(GarbLoader.ID, new GarbLoader(event.getServerResources().fullRegistries().lookup())));

        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, event -> {
            if (event.getPlayer() == null) {
                GarbServerEvents.onDataPackReload(event.getPlayerList().getServer());
            }
        });
    }
}
