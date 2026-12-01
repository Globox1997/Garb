package net.garb.network.packet;

import net.garb.GarbMain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record C2SSelectCharacterPacket(int slot, String characterName, String skinUsername, String classId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<C2SSelectCharacterPacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("select_character"));

    public static final StreamCodec<FriendlyByteBuf, C2SSelectCharacterPacket> CODEC = StreamCodec.ofMember(C2SSelectCharacterPacket::write, C2SSelectCharacterPacket::read);

    private static void write(C2SSelectCharacterPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.slot());
        buf.writeUtf(packet.characterName() != null ? packet.characterName() : "");
        buf.writeUtf(packet.skinUsername() != null ? packet.skinUsername() : "");
        buf.writeUtf(packet.classId() != null ? packet.classId() : "");
    }

    private static C2SSelectCharacterPacket read(FriendlyByteBuf buf) {
        return new C2SSelectCharacterPacket(buf.readInt(), buf.readUtf(), buf.readUtf(), buf.readUtf());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}