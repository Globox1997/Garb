package net.garb.event;

import net.garb.character.CharacterClass;
import net.garb.character.CharacterClassRegistry;
import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.character.GarbActiveCharacterCache;
import net.garb.character.GarbPlayerManager;
import net.garb.data.GarbLoader;
import net.garb.network.GarbServerPacket;
import net.garb.util.ClassApplier;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public class GarbServerEvents {

    public static void onPlayerJoin(ServerPlayer player) {
        if (!GarbPlayerManager.hasSelection(player.getUUID())) {
            return;
        }
        int slot = GarbPlayerManager.getSelection(player.getUUID());
        CharacterData characterData = CharacterSaveManager.load(player.level().getServer(), player.getUUID(), slot);
        Optional<CharacterClass> optional = CharacterClassRegistry.get(Identifier.parse(characterData.getClassId()));

        GarbActiveCharacterCache.set(player.getUUID(), characterData.getName(), characterData.getSkinUsername());
        GarbServerPacket.syncOnJoin(player, characterData.getName(), characterData.getSkinUsername());

        boolean newCharacter = !characterData.exists();
        optional.ifPresent(characterClass -> {
            if (newCharacter) {
                ClassApplier.applyToNewCharacter(player, characterClass);
            } else {
                ClassApplier.applyOnLogin(player, characterClass);
            }
        });

        if (newCharacter) {
            characterData.captureFromPlayer(player);
            CharacterSaveManager.save(player.level().getServer(), player.getUUID(), slot, characterData);
        }
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server.isSameThread()) {
            saveCurrentCharacter(player, server);
        } else {
            server.execute(() -> saveCurrentCharacter(player, server));
        }
    }

    public static void onPlayerDeath(ServerPlayer player) {
        int slot = GarbPlayerManager.getSelection(player.getUUID());
        if (slot == -1) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        CharacterData data = CharacterSaveManager.load(server, player.getUUID(), slot);
        data.setHealth(player.getMaxHealth());
        CharacterSaveManager.save(server, player.getUUID(), slot, data);
    }

    public static void onPlayerRespawn(ServerPlayer newPlayer, boolean alive, float previousHealth) {
        int slot = GarbPlayerManager.getSelection(newPlayer.getUUID());
        if (slot == -1) {
            return;
        }
        MinecraftServer server = newPlayer.level().getServer();
        if (server == null) {
            return;
        }
        CharacterData data = CharacterSaveManager.load(server, newPlayer.getUUID(), slot);
        Identifier classId = Identifier.tryParse(data.getClassId());
        if (classId == null) {
            return;
        }
        CharacterClassRegistry.get(classId).ifPresent(characterClass -> {
            ClassApplier.applyOnLogin(newPlayer, characterClass);
            newPlayer.setHealth(alive ? previousHealth : newPlayer.getMaxHealth());
        });
    }

    public static void onDataPackReload(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            int slot = GarbPlayerManager.getSelection(player.getUUID());
            if (slot == -1) {
                continue;
            }
            CharacterData data = CharacterSaveManager.load(server, player.getUUID(), slot);
            if (data.getClassId().isEmpty()) {
                continue;
            }
            CharacterClassRegistry.get(Identifier.parse(data.getClassId())).ifPresent(garbClass -> ClassApplier.applyOnLogin(player, garbClass));
        }
        GarbLoader.LOGGER.info("Reloaded and reapplied classes");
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
