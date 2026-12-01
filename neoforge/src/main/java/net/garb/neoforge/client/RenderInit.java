package net.garb.neoforge.client;

import net.garb.util.GarbCarriedItemLayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class RenderInit {

    public static void init(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.AddLayers.class, RenderInit::addLayers);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
            if (renderer != null) {
                renderer.addLayer(new GarbCarriedItemLayer(renderer));
            }
        }
    }
}
