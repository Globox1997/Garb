package net.garb.network;

import net.garb.character.CharacterClassRegistry;
import net.garb.network.packet.*;
import net.garb.screen.CreateCharacterScreen;
import net.garb.screen.GarbScreen;
import net.garb.util.ClientCharacterCache;
import net.garb.util.SkinLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public class GarbClientPacket {

    public static void handleCharacterData(S2CCharacterDataPacket packet, GarbClientConnection connection) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.gui.setScreen(new GarbScreen(packet.slots(), packet.errorKey(), connection::send,
                () -> connection.disconnect(Component.translatable("disconnect.quitting")),
                slot -> connection.send(new C2SDeleteCharacterPacket(slot)),
                connection::send)));
    }

    public static void handleClassData(S2CClassDataPacket packet) {
        Minecraft.getInstance().execute(() -> {
            CharacterClassRegistry.clear();
            packet.classes().forEach(CharacterClassRegistry::register);
        });
    }

    public static void handleNameCheckResult(S2CNameCheckResultPacket packet) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.gui.screen() instanceof CreateCharacterScreen screen) {
                screen.onNameCheckResult(packet.name(), packet.taken());
            }
        });
    }

    public static void handlePlayerCosmetics(S2CPlayerCosmeticsPacket packet) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            ClientCharacterCache.setName(packet.playerId(), packet.name());

            if (packet.skinUsername() != null && !packet.skinUsername().isEmpty()) {
                SkinLoader.loadForUsername(packet.skinUsername(), result -> client.execute(() -> {
                    if (result.success()) {
                        PlayerSkin textures = new PlayerSkin(
                                new ClientAsset.ResourceTexture(result.textureId(), result.textureId()), null, null,
                                result.slim() ? PlayerModelType.SLIM : PlayerModelType.WIDE,
                                true
                        );
                        ClientCharacterCache.setSkin(packet.playerId(), textures);
                    }
                }));
            }
        });
    }

    public static void onDisconnect() {
        ClientCharacterCache.clearAll();
    }
}
