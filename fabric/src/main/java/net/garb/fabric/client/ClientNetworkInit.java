package net.garb.fabric.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.garb.network.GarbClientConnection;
import net.garb.network.GarbClientPacket;
import net.garb.network.packet.S2CCharacterDataPacket;
import net.garb.network.packet.S2CClassDataPacket;
import net.garb.network.packet.S2CNameCheckResultPacket;
import net.garb.network.packet.S2CPlayerCosmeticsPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

@Environment(EnvType.CLIENT)
public class ClientNetworkInit {

    public static void init() {
        ClientConfigurationNetworking.registerGlobalReceiver(S2CCharacterDataPacket.ID, (packet, context) -> GarbClientPacket.handleCharacterData(packet, connectionOf(context.responseSender())));
        ClientConfigurationNetworking.registerGlobalReceiver(S2CClassDataPacket.ID, (packet, context) -> GarbClientPacket.handleClassData(packet));
        ClientConfigurationNetworking.registerGlobalReceiver(S2CNameCheckResultPacket.ID, (packet, context) -> GarbClientPacket.handleNameCheckResult(packet));
        ClientPlayNetworking.registerGlobalReceiver(S2CPlayerCosmeticsPacket.ID, (packet, context) -> GarbClientPacket.handlePlayerCosmetics(packet));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GarbClientPacket.onDisconnect());
    }

    private static GarbClientConnection connectionOf(PacketSender sender) {
        return new GarbClientConnection() {
            @Override
            public void send(CustomPacketPayload payload) {
                sender.sendPacket(payload);
            }

            @Override
            public void disconnect(Component reason) {
                sender.disconnect(reason);
            }
        };
    }
}
