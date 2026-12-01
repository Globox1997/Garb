package net.garb.fabric.init;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.garb.network.GarbServerPacket;
import net.garb.network.packet.*;

public class NetworkInit {

    public static void init() {
        PayloadTypeRegistry.clientboundConfiguration().register(S2CClassDataPacket.ID, S2CClassDataPacket.CODEC);
        PayloadTypeRegistry.clientboundConfiguration().register(S2CCharacterDataPacket.ID, S2CCharacterDataPacket.CODEC);
        PayloadTypeRegistry.clientboundConfiguration().register(S2CNameCheckResultPacket.ID, S2CNameCheckResultPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(S2CPlayerCosmeticsPacket.ID, S2CPlayerCosmeticsPacket.CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(C2SSelectCharacterPacket.ID, C2SSelectCharacterPacket.CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(C2SCheckNamePacket.ID, C2SCheckNamePacket.CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(C2SDeleteCharacterPacket.ID, C2SDeleteCharacterPacket.CODEC);

        ServerConfigurationNetworking.registerGlobalReceiver(C2SCheckNamePacket.ID, (packet, context) -> GarbServerPacket.handleCheckName(context.server(), context.packetListener(), packet));
        ServerConfigurationNetworking.registerGlobalReceiver(C2SDeleteCharacterPacket.ID, (packet, context) -> GarbServerPacket.handleDelete(context.server(), context.packetListener(), packet));
        ServerConfigurationNetworking.registerGlobalReceiver(C2SSelectCharacterPacket.ID, (packet, context) -> GarbServerPacket.handleSelect(context.server(), context.packetListener(), packet));
    }
}
