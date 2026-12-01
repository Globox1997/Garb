package net.garb.network.packet;

import net.garb.GarbMain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.UUID;

public record S2CPlayerCosmeticsPacket(UUID playerId, String name, String skinUsername) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<S2CPlayerCosmeticsPacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("player_cosmetics"));

    public static final StreamCodec<FriendlyByteBuf, S2CPlayerCosmeticsPacket> CODEC = StreamCodec.ofMember(S2CPlayerCosmeticsPacket::write, S2CPlayerCosmeticsPacket::read);

    private static void write(S2CPlayerCosmeticsPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.playerId());
        buf.writeUtf(packet.name() != null ? packet.name() : "");
        buf.writeUtf(packet.skinUsername() != null ? packet.skinUsername() : "");
    }

    private static S2CPlayerCosmeticsPacket read(FriendlyByteBuf buf) {
        return new S2CPlayerCosmeticsPacket(buf.readUUID(), buf.readUtf(), buf.readUtf());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}