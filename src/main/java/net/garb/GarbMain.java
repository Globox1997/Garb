package net.garb;

import net.fabricmc.api.ModInitializer;
import net.garb.init.ConfigInit;
import net.garb.init.EventInit;
import net.garb.init.LoaderInit;
import net.garb.network.GarbServerPacket;
import net.minecraft.resources.ResourceLocation;

public class GarbMain implements ModInitializer {

    @Override
    public void onInitialize() {
        ConfigInit.init();
        GarbServerPacket.init();
        EventInit.init();
        LoaderInit.init();
    }

    public static ResourceLocation identifierOf(String name) {
        return ResourceLocation.fromNamespaceAndPath("garb", name);
    }
}
