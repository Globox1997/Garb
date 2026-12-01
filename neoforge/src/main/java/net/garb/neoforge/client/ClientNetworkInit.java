package net.garb.neoforge.client;

import net.garb.network.GarbClientConnection;
import net.garb.network.GarbClientPacket;
import net.garb.network.packet.S2CCharacterDataPacket;
import net.garb.network.packet.S2CClassDataPacket;
import net.garb.network.packet.S2CNameCheckResultPacket;
import net.garb.network.packet.S2CPlayerCosmeticsPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ClientNetworkInit {

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, ClientNetworkInit::registerPayloadHandlers);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> GarbClientPacket.onDisconnect());
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(S2CCharacterDataPacket.ID, (packet, context) -> GarbClientPacket.handleCharacterData(packet, connectionOf(context)));
        event.register(S2CClassDataPacket.ID, (packet, context) -> GarbClientPacket.handleClassData(packet));
        event.register(S2CNameCheckResultPacket.ID, (packet, context) -> GarbClientPacket.handleNameCheckResult(packet));
        event.register(S2CPlayerCosmeticsPacket.ID, (packet, context) -> GarbClientPacket.handlePlayerCosmetics(packet));
    }

    private static GarbClientConnection connectionOf(IPayloadContext context) {
        return new GarbClientConnection() {
            @Override
            public void send(CustomPacketPayload payload) {
                context.reply(payload);
            }

            @Override
            public void disconnect(Component reason) {
                context.disconnect(reason);
            }
        };
    }
}
