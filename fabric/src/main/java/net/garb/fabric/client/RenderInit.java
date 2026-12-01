package net.garb.fabric.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.garb.util.GarbCarriedItemLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

@Environment(EnvType.CLIENT)
public class RenderInit {

    public static void init() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof AvatarRenderer<?> avatarRenderer) {
                registrationHelper.register(new GarbCarriedItemLayer(avatarRenderer));
            }
        });
    }
}
