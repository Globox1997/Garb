package net.garb.mixin;

import net.garb.character.GarbActiveCharacterCache;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerEntityMixin {

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void garb$getNameMixin(CallbackInfoReturnable<Component> info) {
        if ((Object) this instanceof ServerPlayer serverPlayer) {
            GarbActiveCharacterCache.get(serverPlayer.getUUID()).ifPresent(active -> {
                if (!active.name().isEmpty()) {
                    info.setReturnValue(Component.literal(active.name()));
                }
            });
        }
    }
}
