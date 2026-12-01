package net.garb.mixin.client;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.garb.util.ClientCharacterCache;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(PlayerInfo.class)
public class PlayerListEntryMixin {

    @Shadow
    @Final
    private GameProfile profile;

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void getSkinTexturesMixin(CallbackInfoReturnable<PlayerSkin> info) {
        ClientCharacterCache.getSkin(this.profile.getId()).ifPresent(info::setReturnValue);
    }

    @Inject(method = "getTabListDisplayName", at = @At("HEAD"), cancellable = true)
    private void getNameMixin(CallbackInfoReturnable<Component> info) {
        ClientCharacterCache.getName(profile.getId()).ifPresent(name -> info.setReturnValue(Component.literal(name)));
    }
}