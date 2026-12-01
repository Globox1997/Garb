package net.garb.mixin;

import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.character.GarbPlayerManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

@Mixin(PlayerList.class)
public class PlayerManagerMixin {

    @Shadow
    @Mutable
    @Final
    private MinecraftServer server;

    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void loadPlayerDataMixin(ServerPlayer player, CallbackInfoReturnable<Optional<CompoundTag>> info) {
        UUID uuid = player.getUUID();

        if (GarbPlayerManager.hasSelection(uuid)) {
            CharacterData characterData = CharacterSaveManager.load(server, uuid, GarbPlayerManager.getSelection(uuid));
            if (characterData.exists()) {
                player.load(characterData.getPlayerNbt());
                info.setReturnValue(Optional.of(characterData.getPlayerNbt()));
            } else {
                info.setReturnValue(Optional.empty());
            }
        }
    }
}
