package net.garb.mixin;

import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.character.GarbPlayerManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

@Mixin(PlayerList.class)
public class PlayerManagerMixin {

    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(method = "loadPlayerData", at = @At("HEAD"), cancellable = true)
    private void loadPlayerDataMixin(NameAndId nameAndId, CallbackInfoReturnable<Optional<CompoundTag>> info) {
        UUID uuid = nameAndId.id();

        if (GarbPlayerManager.hasSelection(uuid)) {
            CharacterData characterData = CharacterSaveManager.load(server, uuid, GarbPlayerManager.getSelection(uuid));
            if (characterData.exists()) {
                info.setReturnValue(Optional.of(characterData.getPlayerNbt()));
            } else {
                info.setReturnValue(Optional.empty());
            }
        }
    }
}
