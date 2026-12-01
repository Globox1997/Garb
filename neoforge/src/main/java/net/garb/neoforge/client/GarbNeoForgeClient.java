package net.garb.neoforge.client;

import me.shedaniel.autoconfig.AutoConfigClient;
import net.garb.GarbMain;
import net.garb.config.GarbConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = GarbMain.MOD_ID, dist = Dist.CLIENT)
public class GarbNeoForgeClient {

    public GarbNeoForgeClient(IEventBus modBus, ModContainer container) {
        ClientNetworkInit.init(modBus);
        RenderInit.init(modBus);

        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> AutoConfigClient.getConfigScreen(GarbConfig.class, parent).get());
    }
}
