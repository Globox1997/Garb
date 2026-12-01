package net.garb.network.packet;

import net.garb.GarbMain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record S2CNameCheckResultPacket(String name, boolean taken) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<S2CNameCheckResultPacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("name_check_result"));

    public static final StreamCodec<FriendlyByteBuf, S2CNameCheckResultPacket> CODEC = StreamCodec.ofMember(S2CNameCheckResultPacket::write, S2CNameCheckResultPacket::read);

    private static void write(S2CNameCheckResultPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.name() != null ? packet.name() : "");
        buf.writeBoolean(packet.taken());
    }

    private static S2CNameCheckResultPacket read(FriendlyByteBuf buf) {
        return new S2CNameCheckResultPacket(buf.readUtf(), buf.readBoolean());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}