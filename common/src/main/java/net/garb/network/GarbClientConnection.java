package net.garb.network;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface GarbClientConnection {

    void send(CustomPacketPayload payload);

    void disconnect(Component reason);

}
