package net.garb.neoforge.init;

import net.garb.network.CharacterSelectionTask;
import net.garb.network.GarbServerPacket;
import net.garb.network.packet.*;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class NetworkInit {

    private static final String PROTOCOL_VERSION = "1";

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, NetworkInit::registerPayloads);
        modBus.addListener(RegisterConfigurationTasksEvent.class, NetworkInit::registerConfigurationTasks);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.configurationToClient(S2CClassDataPacket.ID, S2CClassDataPacket.CODEC);
        registrar.configurationToClient(S2CCharacterDataPacket.ID, S2CCharacterDataPacket.CODEC);
        registrar.configurationToClient(S2CNameCheckResultPacket.ID, S2CNameCheckResultPacket.CODEC);
        registrar.playToClient(S2CPlayerCosmeticsPacket.ID, S2CPlayerCosmeticsPacket.CODEC);
        registrar.configurationToServer(C2SCheckNamePacket.ID, C2SCheckNamePacket.CODEC,
                (packet, context) -> GarbServerPacket.handleCheckName(ServerLifecycleHooks.getCurrentServer(), listenerOf(context), packet));
        registrar.configurationToServer(C2SDeleteCharacterPacket.ID, C2SDeleteCharacterPacket.CODEC,
                (packet, context) -> GarbServerPacket.handleDelete(ServerLifecycleHooks.getCurrentServer(), listenerOf(context), packet));
        registrar.configurationToServer(C2SSelectCharacterPacket.ID, C2SSelectCharacterPacket.CODEC,
                (packet, context) -> GarbServerPacket.handleSelect(ServerLifecycleHooks.getCurrentServer(), listenerOf(context), packet));
    }

    private static void registerConfigurationTasks(RegisterConfigurationTasksEvent event) {
        if (event.getListener() instanceof ServerConfigurationPacketListenerImpl listener) {
            event.register(new CharacterSelectionTask(ServerLifecycleHooks.getCurrentServer(), listener.getOwner()));
        }
    }

    private static ServerConfigurationPacketListenerImpl listenerOf(IPayloadContext context) {
        return (ServerConfigurationPacketListenerImpl) context.listener();
    }
}
