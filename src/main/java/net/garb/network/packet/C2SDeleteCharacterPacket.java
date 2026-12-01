package net.garb.network.packet;

import net.garb.GarbMain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SDeleteCharacterPacket(int slot) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<C2SDeleteCharacterPacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("delete_character"));

    public static final StreamCodec<FriendlyByteBuf, C2SDeleteCharacterPacket> CODEC = StreamCodec.ofMember(C2SDeleteCharacterPacket::write, C2SDeleteCharacterPacket::read);

    private static void write(C2SDeleteCharacterPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.slot());
    }

    private static C2SDeleteCharacterPacket read(FriendlyByteBuf buf) {
        return new C2SDeleteCharacterPacket(buf.readInt());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
