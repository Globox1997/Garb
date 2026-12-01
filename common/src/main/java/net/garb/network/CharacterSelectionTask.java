package net.garb.network;

import com.mojang.authlib.GameProfile;
import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.network.packet.S2CCharacterDataPacket;
import net.garb.network.packet.S2CClassDataPacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConfigurationTask;

import java.util.function.Consumer;

public class CharacterSelectionTask implements ConfigurationTask {

    public static final ConfigurationTask.Type TYPE = new ConfigurationTask.Type("character_selection");

    private final MinecraftServer server;
    private final GameProfile owner;

    public CharacterSelectionTask(MinecraftServer server, GameProfile owner) {
        this.server = server;
        this.owner = owner;
    }

    @Override
    public void start(Consumer<Packet<?>> sender) {
        CharacterSaveManager.importVanillaPlayer(server, owner);
        CharacterData[] slots = CharacterSaveManager.loadAll(server, owner.id());
        sender.accept(new ClientboundCustomPayloadPacket(S2CClassDataPacket.fromRegistry(server.registryAccess())));
        sender.accept(new ClientboundCustomPayloadPacket(S2CCharacterDataPacket.from(slots, server.registryAccess())));
    }

    @Override
    public ConfigurationTask.Type type() {
        return TYPE;
    }
}
