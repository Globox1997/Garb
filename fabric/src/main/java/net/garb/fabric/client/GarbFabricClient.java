package net.garb.fabric.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GarbFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientNetworkInit.init();
        RenderInit.init();
    }
}
