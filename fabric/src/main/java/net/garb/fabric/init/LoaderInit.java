package net.garb.fabric.init;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.garb.data.GarbLoader;
import net.garb.event.GarbServerEvents;
import net.minecraft.server.packs.PackType;

public class LoaderInit {

    public static void init() {
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(GarbLoader.ID,
                (currentReload, taskExecutor, preparationBarrier, reloadExecutor) -> new GarbLoader(currentReload.get(ResourceLoader.REGISTRY_LOOKUP_KEY)).reload(currentReload, taskExecutor, preparationBarrier, reloadExecutor));

        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                GarbServerEvents.onDataPackReload(server);
            }
        });
    }
}
