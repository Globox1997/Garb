package net.garb.fabric.init;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.garb.GarbMain;
import net.garb.event.GarbServerEvents;
import net.garb.network.CharacterSelectionTask;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public class EventInit {

    private static final Identifier LATE_PHASE = GarbMain.identifierOf("late");

    public static void init() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> GarbServerEvents.onPlayerDisconnect(handler.getPlayer()));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer serverPlayerEntity) {
                GarbServerEvents.onPlayerDeath(serverPlayerEntity);
            }
        });

        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> handler.addTask(new CharacterSelectionTask(server, handler.getOwner())));

        ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_PHASE);
        ServerPlayerEvents.AFTER_RESPAWN.register(LATE_PHASE, (oldPlayer, newPlayer, alive) -> GarbServerEvents.onPlayerRespawn(newPlayer, alive, oldPlayer.getHealth()));

        ServerPlayerEvents.JOIN.register(GarbServerEvents::onPlayerJoin);
    }
}
