package net.garb.neoforge.init;

import net.garb.event.GarbServerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EventInit {

    private static final Map<UUID, Float> HEALTH_BEFORE_RESPAWN = new ConcurrentHashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                GarbServerEvents.onPlayerDisconnect(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDeathEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                GarbServerEvents.onPlayerDeath(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, event -> {
            if (!event.isWasDeath()) {
                HEALTH_BEFORE_RESPAWN.put(event.getEntity().getUUID(), event.getOriginal().getHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PlayerEvent.PlayerRespawnEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Float previousHealth = HEALTH_BEFORE_RESPAWN.remove(player.getUUID());
                boolean alive = event.isEndConquered();
                GarbServerEvents.onPlayerRespawn(player, alive, previousHealth != null ? previousHealth : player.getHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                GarbServerEvents.onPlayerJoin(player);
            }
        });
    }
}
