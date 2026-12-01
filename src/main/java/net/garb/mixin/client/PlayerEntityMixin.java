package net.garb.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.garb.util.ClientCharacterCache;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(Player.class)
public class PlayerEntityMixin {

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void garb$getClientNameMixin(CallbackInfoReturnable<Component> info) {
        if ((Object) this instanceof AbstractClientPlayer clientPlayer) {
            ClientCharacterCache.getName(clientPlayer.getUUID()).ifPresent(name -> info.setReturnValue(Component.literal(name)));
        }
    }
}
