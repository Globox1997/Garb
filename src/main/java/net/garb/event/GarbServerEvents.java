package net.garb.event;

import net.garb.character.CharacterClassRegistry;
import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.character.GarbActiveCharacterCache;
import net.garb.character.GarbPlayerManager;
import net.garb.util.ClassApplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

public class GarbServerEvents {

    public static void onPlayerDisconnect(ServerGamePacketListenerImpl context, MinecraftServer server) {
        if (server.isSameThread()) {
            saveCurrentCharacter(context.getPlayer(), server);
        } else {
            server.execute(() -> saveCurrentCharacter(context.getPlayer(), server));
        }
    }

    public static void onPlayerDeath(ServerPlayer player) {
        int slot = GarbPlayerManager.getSelection(player.getUUID());
        if (slot == -1) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CharacterData data = CharacterSaveManager.load(server, player.getUUID(), slot);
        data.setHealth(player.getMaxHealth());
        CharacterSaveManager.save(server, player.getUUID(), slot, data);
    }

    public static void onPlayerRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
        int slot = GarbPlayerManager.getSelection(newPlayer.getUUID());
        if (slot == -1) {
            return;
        }
        MinecraftServer server = newPlayer.getServer();
        if (server == null) {
            return;
        }
        CharacterData data = CharacterSaveManager.load(server, newPlayer.getUUID(), slot);
        ResourceLocation classId = ResourceLocation.tryParse(data.getClassId());
        if (classId == null) {
            return;
        }
        CharacterClassRegistry.get(classId).ifPresent(characterClass -> {
            ClassApplier.applyOnLogin(newPlayer, characterClass);
            newPlayer.setHealth(alive ? oldPlayer.getHealth() : newPlayer.getMaxHealth());
        });
    }

    public static void saveCurrentCharacter(ServerPlayer player, MinecraftServer server) {
        int slot = GarbPlayerManager.getAndRemoveSelection(player.getUUID());
        if (slot == -1) {
            return;
        }

        CharacterData data = CharacterSaveManager.load(server, player.getUUID(), slot);

        data.captureFromPlayer(player);
        CharacterSaveManager.save(server, player.getUUID(), slot, data);

        GarbActiveCharacterCache.clear(player.getUUID());
    }

}
