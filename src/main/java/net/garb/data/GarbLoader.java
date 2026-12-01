package net.garb.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.garb.GarbMain;
import net.garb.character.CharacterClass;
import net.garb.character.CharacterClassRegistry;
import net.garb.init.ConfigInit;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.world.item.Items;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

public class GarbLoader implements SimpleSynchronousResourceReloadListener {

    public static final Logger LOGGER = LogManager.getLogger("Garb");
    private static final List<String> LEGACY_ATTRIBUTE_PREFIXES = List.of("generic.", "player.");
    public static final Identifier ID = GarbMain.identifierOf("garb_loader");

    private static final List<String> DEFAULT = List.of("garb:archer", "garb:farmer", "garb:miner", "garb:nomad", "garb:warrior");

    private final HolderLookup.Provider registries;

    public GarbLoader(HolderLookup.Provider registries) {
        this.registries = registries;
    }

    @Override
    public Identifier getFabricId() {
        return ID;
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        CharacterClassRegistry.clear();
        ItemParser itemStringReader = new ItemParser(this.registries);

        resourceManager.listResources("classes", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (InputStream stream = resource.open()) {
                JsonObject json = JsonParser.parseReader(new InputStreamReader(stream)).getAsJsonObject();

                if (!ConfigInit.CONFIG.defaultClasses && DEFAULT.contains(json.get("id").getAsString())) {
                    return;
                }

                CharacterClass garbClass = parse(json, itemStringReader);
                CharacterClassRegistry.register(garbClass);
            } catch (Exception e) {
                LOGGER.error("Failed to load class file {}: {}", id, e.toString());
            }
        });
        LOGGER.info("Loaded {} classes total", CharacterClassRegistry.getAll().size());
    }

    private static String normalizeAttributeId(String attributeId) {
        Identifier id = Identifier.tryParse(attributeId);
        if (id == null || !id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
            return attributeId;
        }
        for (String prefix : LEGACY_ATTRIBUTE_PREFIXES) {
            if (id.getPath().startsWith(prefix)) {
                return Identifier.withDefaultNamespace(id.getPath().substring(prefix.length())).toString();
            }
        }
        return id.toString();
    }

    private CharacterClass parse(JsonObject json, ItemParser itemStringReader) {
        String classId = json.get("id").getAsString();
        Identifier id = Identifier.parse(classId);
        String displayName = json.get("display_name").getAsString();
        Identifier icon = Identifier.parse(json.get("icon").getAsString());

        String description = json.has("description") ? json.get("description").getAsString() : "";

        Map<String, Double> attributes = new HashMap<>();
        if (json.has("attributes")) {
            for (Map.Entry<String, JsonElement> attr : json.getAsJsonObject("attributes").entrySet()) {
                String attributeId = normalizeAttributeId(attr.getKey());
                Optional<Holder.Reference<Attribute>> entityAttribute = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(attributeId));
                if (entityAttribute.isEmpty()) {
                    LOGGER.warn("Attribute {} is not a usable attribute in class {}.", attr.getKey(), classId);
                    continue;
                }
                attributes.put(attributeId, attr.getValue().getAsDouble());
            }
        }

        List<CharacterClass.StartItem> startingItems = new ArrayList<>();
        if (json.has("starting_items")) {
            for (JsonElement el : json.getAsJsonArray("starting_items")) {
                JsonObject obj = el.getAsJsonObject();
                String item = obj.get("item").getAsString();
                try {
                    ItemInput result = itemStringReader.parse(new StringReader(item));
                    if (result.item().is(Items.AIR.builtInRegistryHolder())) {
                        LOGGER.warn("Item {} is an invalid item id in class {}.", item, classId);
                        continue;
                    }
                } catch (CommandSyntaxException e) {
                    LOGGER.warn("Item {} is an invalid item in class {}: {}", item, classId, e.getMessage());
                    continue;
                }
                int count = obj.has("count") ? obj.get("count").getAsInt() : 1;
                startingItems.add(new CharacterClass.StartItem(item, count, null));
            }
        }

        Map<String, Integer> skillPresets = new HashMap<>();
        if (json.has("skills")) {
            boolean levelZLoaded = FabricLoader.getInstance().isModLoaded("levelz");

            if (levelZLoaded) {
                for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("skills").entrySet()) {
                    skillPresets.put(entry.getKey(), entry.getValue().getAsInt());
                }
            }
        }

        int order = json.has("order") ? json.get("order").getAsInt() : 0;

        return new CharacterClass(id, displayName, icon, description, attributes, startingItems, skillPresets, order);
    }
}
