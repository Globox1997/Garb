package net.garb.init;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.garb.GarbMain;
import net.garb.character.*;
import net.garb.event.GarbServerEvents;
import net.garb.network.GarbServerPacket;
import net.garb.network.packet.S2CCharacterDataPacket;
import net.garb.network.packet.S2CClassDataPacket;
import net.garb.util.ClassApplier;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ConfigurationTask;
import java.util.Optional;
import java.util.function.Consumer;

public class EventInit {

    private static final Identifier LATE_PHASE = GarbMain.identifierOf("late");

    public static void init() {
        ServerPlayConnectionEvents.DISCONNECT.register(GarbServerEvents::onPlayerDisconnect);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer serverPlayerEntity) {
                GarbServerEvents.onPlayerDeath(serverPlayerEntity);
            }
        });

        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            handler.addTask(new CharacterSelectionTask());

            CharacterSaveManager.importVanillaPlayer(server, handler.getOwner());
            CharacterData[] slots = CharacterSaveManager.loadAll(server, handler.getOwner().id());
            S2CCharacterDataPacket packet = S2CCharacterDataPacket.from(slots, server.registryAccess());

            ServerConfigurationNetworking.send(handler, S2CClassDataPacket.fromRegistry(server.registryAccess()));
            ServerConfigurationNetworking.send(handler, packet);
        });

        ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_PHASE);
        ServerPlayerEvents.AFTER_RESPAWN.register(LATE_PHASE, GarbServerEvents::onPlayerRespawn);

        ServerPlayerEvents.JOIN.register((player) -> {
            if (GarbPlayerManager.hasSelection(player.getUUID())) {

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

        });
    }

    public static class CharacterSelectionTask implements ConfigurationTask {

        public static final ConfigurationTask.Type KEY = new ConfigurationTask.Type("character_selection");

        @Override
        public void start(Consumer<Packet<?>> sender) {
        }

        @Override
        public ConfigurationTask.Type type() {
            return KEY;
        }
    }

}
