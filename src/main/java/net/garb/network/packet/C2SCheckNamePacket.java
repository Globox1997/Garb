package net.garb.network.packet;

import net.garb.GarbMain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SCheckNamePacket(String name) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<C2SCheckNamePacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("check_name"));

    public static final StreamCodec<FriendlyByteBuf, C2SCheckNamePacket> CODEC = StreamCodec.ofMember(C2SCheckNamePacket::write, C2SCheckNamePacket::read);

    private static void write(C2SCheckNamePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.name() != null ? packet.name() : "");
    }

    private static C2SCheckNamePacket read(FriendlyByteBuf buf) {
        return new C2SCheckNamePacket(buf.readUtf());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}