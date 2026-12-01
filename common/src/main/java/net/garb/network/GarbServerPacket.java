package net.garb.network;

import net.garb.character.CharacterClassRegistry;
import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.character.GarbActiveCharacterCache;
import net.garb.character.GarbPlayerManager;
import net.garb.network.packet.*;
import net.garb.platform.Services;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public class GarbServerPacket {

    private static final Set<ServerConfigurationPacketListenerImpl> COMPLETED_SELECTIONS = Collections.newSetFromMap(new WeakHashMap<>());

    public static void handleCheckName(MinecraftServer server, ServerConfigurationPacketListenerImpl handler, C2SCheckNamePacket packet) {
        server.execute(() -> {
            boolean taken = CharacterSaveManager.isNameTaken(server, packet.name());
            send(handler, new S2CNameCheckResultPacket(packet.name(), taken));
        });
    }

    public static void handleDelete(MinecraftServer server, ServerConfigurationPacketListenerImpl handler, C2SDeleteCharacterPacket packet) {
        server.execute(() -> {
            if (COMPLETED_SELECTIONS.contains(handler)) {
                return;
            }
            int slot = packet.slot();
            if (slot < 0 || slot >= CharacterSaveManager.SLOT_COUNT) {
                return;
            }
            UUID uuid = handler.getOwner().id();
            CharacterSaveManager.delete(server, uuid, slot);
            send(handler, S2CCharacterDataPacket.from(CharacterSaveManager.loadAll(server, uuid), server.registryAccess()));
        });
    }

    public static void handleSelect(MinecraftServer server, ServerConfigurationPacketListenerImpl handler, C2SSelectCharacterPacket packet) {
        server.execute(() -> {
            if (COMPLETED_SELECTIONS.contains(handler)) {
                return;
            }

            int slot = packet.slot();
            if (slot < 0 || slot >= CharacterSaveManager.SLOT_COUNT) {
                return;
            }

            UUID uuid = handler.getOwner().id();
            CharacterData data = CharacterSaveManager.load(server, uuid, slot);

            if (!data.exists()) {
                String errorKey = validateNewCharacter(server, packet);
                if (errorKey != null) {
                    send(handler, S2CCharacterDataPacket.from(CharacterSaveManager.loadAll(server, uuid), errorKey, server.registryAccess()));
                    return;
                }

                data.setName(packet.characterName().trim());
                if (packet.skinUsername() != null && !packet.skinUsername().isEmpty()) {
                    data.setSkinUsername(packet.skinUsername());
                }
                if (packet.classId() != null && !packet.classId().isEmpty()) {
                    data.setClassId(packet.classId());
                }

                CharacterSaveManager.save(server, uuid, slot, data);
            }

            COMPLETED_SELECTIONS.add(handler);
            GarbPlayerManager.saveSelection(uuid, slot);
            Services.network().finishConfigurationTask(handler, CharacterSelectionTask.TYPE);
        });
    }

    private static void send(ServerConfigurationPacketListenerImpl handler, CustomPacketPayload payload) {
        handler.send(new ClientboundCustomPayloadPacket(payload));
    }

    private static String validateNewCharacter(MinecraftServer server, C2SSelectCharacterPacket packet) {
        String name = packet.characterName() != null ? packet.characterName().trim() : "";
        if (name.isEmpty()) {
            return "screen.garb.error.name_required";
        }
        if (name.length() > CharacterSaveManager.NAME_MAX_LENGTH) {
            return "screen.garb.error.name_too_long";
        }
        if (CharacterSaveManager.isNameTaken(server, name)) {
            return "screen.garb.error.name_taken";
        }
        if (packet.skinUsername() != null && packet.skinUsername().length() > CharacterSaveManager.NAME_MAX_LENGTH) {
            return "screen.garb.error.invalid_skin";
        }
        if (packet.classId() != null && !packet.classId().isEmpty()) {
            Identifier classId = Identifier.tryParse(packet.classId());
            if (classId == null || CharacterClassRegistry.get(classId).isEmpty()) {
                return "screen.garb.error.invalid_class";
            }
        }
        return null;
    }

    public static void syncOnJoin(ServerPlayer player, String name, String skinUsername) {
        S2CPlayerCosmeticsPacket selfPacket = new S2CPlayerCosmeticsPacket(player.getUUID(), name, skinUsername);

        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
            Services.network().sendToPlayer(other, selfPacket);

            if (other == player) {
                continue;
            }
            GarbActiveCharacterCache.get(other.getUUID()).ifPresent(otherActive ->
                    Services.network().sendToPlayer(player, new S2CPlayerCosmeticsPacket(other.getUUID(), otherActive.name(), otherActive.skinUsername()))
            );
        }
    }
}
