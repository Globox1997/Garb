package net.garb.network.packet;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.garb.GarbMain;
import net.garb.character.CharacterClass;
import net.garb.character.CharacterClassRegistry;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record S2CClassDataPacket(List<CharacterClass> classes) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<S2CClassDataPacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("class_data"));

    public static final StreamCodec<FriendlyByteBuf, S2CClassDataPacket> CODEC = StreamCodec.ofMember(S2CClassDataPacket::write, S2CClassDataPacket::read);

    private static void write(S2CClassDataPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.classes.size());
        for (CharacterClass characterClass : packet.classes) {
            buf.writeUtf(characterClass.getId().toString());
            buf.writeUtf(characterClass.getDisplayName());
            buf.writeUtf(characterClass.getIcon().toString());
            buf.writeUtf(characterClass.getDescription());
            buf.writeInt(characterClass.getOrder());

            buf.writeInt(characterClass.getAttributes().size());
            for (Map.Entry<String, Double> attr : characterClass.getAttributes().entrySet()) {
                buf.writeUtf(attr.getKey());
                buf.writeDouble(attr.getValue());
            }
            buf.writeInt(characterClass.getStartingItems().size());
            for (CharacterClass.StartItem item : characterClass.getStartingItems()) {
                buf.writeUtf(item.item());
                buf.writeInt(item.count());
                buf.writeUtf(encodeName(item.name()));
            }
            buf.writeInt(characterClass.getSkillPresets().size());
            for (Map.Entry<String, Integer> skill : characterClass.getSkillPresets().entrySet()) {
                buf.writeUtf(skill.getKey());
                buf.writeInt(skill.getValue());
            }
        }
    }

    private static S2CClassDataPacket read(FriendlyByteBuf buf) {
        int count = buf.readInt();
        List<CharacterClass> classes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Identifier id = Identifier.parse(buf.readUtf());
            String displayName = buf.readUtf();
            Identifier icon = Identifier.parse(buf.readUtf());
            String description = buf.readUtf();
            int order = buf.readInt();

            int attrCount = buf.readInt();
            Map<String, Double> attributes = new HashMap<>();
            for (int j = 0; j < attrCount; j++) {
                attributes.put(buf.readUtf(), buf.readDouble());
            }
            int itemCount = buf.readInt();
            List<CharacterClass.StartItem> items = new ArrayList<>();
            for (int j = 0; j < itemCount; j++) {
                items.add(new CharacterClass.StartItem(buf.readUtf(), buf.readInt(), decodeName(buf.readUtf())));
            }
            int skillCount = buf.readInt();
            Map<String, Integer> skillPresets = new HashMap<>();
            for (int k = 0; k < skillCount; k++) {
                skillPresets.put(buf.readUtf(), buf.readInt());
            }

            classes.add(new CharacterClass(id, displayName, icon, description, attributes, items, skillPresets, order));
        }
        return new S2CClassDataPacket(classes);
    }

    private static String encodeName(Component name) {
        if (name == null) {
            return "";
        }
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, name).result().map(JsonElement::toString).orElse("");
    }

    private static Component decodeName(String json) {
        if (json.isEmpty()) {
            return null;
        }
        try {
            return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).result().orElse(null);
        } catch (JsonParseException e) {
            return null;
        }
    }

    public static S2CClassDataPacket fromRegistry(HolderLookup.Provider registries) {
        ItemParser itemParser = new ItemParser(registries);
        List<CharacterClass> classes = new ArrayList<>();
        for (CharacterClass characterClass : CharacterClassRegistry.getAll()) {
            List<CharacterClass.StartItem> items = new ArrayList<>();
            for (CharacterClass.StartItem item : characterClass.getStartingItems()) {
                items.add(new CharacterClass.StartItem(item.item(), item.count(), resolveItemName(itemParser, item.item())));
            }
            classes.add(new CharacterClass(characterClass.getId(), characterClass.getDisplayName(), characterClass.getIcon(), characterClass.getDescription(), characterClass.getAttributes(), items, characterClass.getSkillPresets(), characterClass.getOrder()));
        }
        return new S2CClassDataPacket(classes);
    }

    private static Component resolveItemName(ItemParser itemParser, String item) {
        try {
            ItemInput input = itemParser.parse(new StringReader(item));
            return new ItemStack(input.item(), 1, input.components()).getHoverName();
        } catch (CommandSyntaxException e) {
            return null;
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}