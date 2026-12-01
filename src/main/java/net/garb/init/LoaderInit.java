package net.garb.init;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.garb.character.CharacterClassRegistry;
import net.garb.character.CharacterData;
import net.garb.character.CharacterSaveManager;
import net.garb.character.GarbPlayerManager;
import net.garb.data.GarbLoader;
import net.garb.util.ClassApplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;

public class LoaderInit {

    public static void init() {
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(GarbLoader.ID, GarbLoader::new);

        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    int slot = GarbPlayerManager.getSelection(player.getUUID());
                    if (slot == -1) {
                        continue;
                    }
                    CharacterData data = CharacterSaveManager.load(server, player.getUUID(), slot);
                    if (data.getClassId().isEmpty()) {
                        continue;
                    }
                    CharacterClassRegistry.get(ResourceLocation.parse(data.getClassId())).ifPresent(garbClass -> ClassApplier.applyOnLogin(player, garbClass));
                }
                GarbLoader.LOGGER.info("Reloaded and reapplied classes");
            }
        });
    }

}
