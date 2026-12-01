package net.garb.fabric.platform;

import net.fabricmc.loader.api.FabricLoader;
import net.garb.platform.services.IPlatformHelper;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

}
