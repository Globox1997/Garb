package net.garb.network.packet;

import net.garb.GarbMain;
import net.fabricmc.loader.api.FabricLoader;
import net.garb.character.CharacterData;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.ArrayList;
import java.util.List;

public record S2CCharacterDataPacket(List<SlotInfo> slots, String errorKey) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<S2CCharacterDataPacket> ID = new CustomPacketPayload.Type<>(GarbMain.identifierOf("character_data"));

    public static final StreamCodec<FriendlyByteBuf, S2CCharacterDataPacket> CODEC = StreamCodec.ofMember(S2CCharacterDataPacket::write, S2CCharacterDataPacket::read);

    public record SlotInfo(boolean exists, String name, String skinUsername, long lastPlayed, float health, float maxHealth, int foodLevel, int xpLevel, int armorPoints, int levelZLevel, int thirstLevel, List<CharacterData.WornArmor> armor, CharacterData.CarriedItem backItem, CharacterData.CarriedItem beltItem) {
    }


    private static void write(S2CCharacterDataPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.errorKey() != null ? packet.errorKey() : "");
        buf.writeInt(packet.slots.size());
        for (SlotInfo slot : packet.slots) {
            buf.writeBoolean(slot.exists());
            buf.writeUtf(slot.name() != null ? slot.name() : "");
            buf.writeUtf(slot.skinUsername() != null ? slot.skinUsername() : "");
            buf.writeLong(slot.lastPlayed());
            buf.writeFloat(slot.health());
            buf.writeFloat(slot.maxHealth());
            buf.writeInt(slot.foodLevel());
            buf.writeInt(slot.xpLevel());
            buf.writeInt(slot.armorPoints());
            buf.writeInt(slot.levelZLevel());
            buf.writeInt(slot.thirstLevel());
            buf.writeInt(slot.armor().size());
            for (CharacterData.WornArmor armor : slot.armor()) {
                buf.writeUtf(armor.itemId());
                buf.writeInt(armor.color());
                buf.writeBoolean(armor.glint());
            }
            writeCarriedItem(buf, slot.backItem());
            writeCarriedItem(buf, slot.beltItem());
        }
    }

    private static S2CCharacterDataPacket read(FriendlyByteBuf buf) {
        String errorKey = buf.readUtf();
        int count = buf.readInt();
        List<SlotInfo> slots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            boolean exists = buf.readBoolean();
            String name = buf.readUtf();
            String skinUsername = buf.readUtf();
            long lastPlayed = buf.readLong();
            float health = buf.readFloat();
            float maxHealth = buf.readFloat();
            int foodLevel = buf.readInt();
            int xpLevel = buf.readInt();
            int armorPoints = buf.readInt();
            int levelZLevel = buf.readInt();
            int thirstLevel = buf.readInt();
            int armorCount = buf.readInt();
            List<CharacterData.WornArmor> armor = new ArrayList<>(armorCount);
            for (int j = 0; j < armorCount; j++) {
                armor.add(new CharacterData.WornArmor(buf.readUtf(), buf.readInt(), buf.readBoolean()));
            }
            CharacterData.CarriedItem backItem = readCarriedItem(buf);
            CharacterData.CarriedItem beltItem = readCarriedItem(buf);
            slots.add(new SlotInfo(exists, name, skinUsername, lastPlayed, health, maxHealth, foodLevel, xpLevel, armorPoints, levelZLevel, thirstLevel, armor, backItem, beltItem));
        }
        return new S2CCharacterDataPacket(slots, errorKey);
    }

    private static void writeCarriedItem(FriendlyByteBuf buf, CharacterData.CarriedItem item) {
        buf.writeBoolean(item != null);
        if (item != null) {
            buf.writeUtf(item.itemId());
            buf.writeBoolean(item.glint());
        }
    }

    private static CharacterData.CarriedItem readCarriedItem(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return null;
        }
        return new CharacterData.CarriedItem(buf.readUtf(), buf.readBoolean());
    }

    public static S2CCharacterDataPacket from(CharacterData[] dataSlots, HolderLookup.Provider registries) {
        return from(dataSlots, "", registries);
    }

    public static S2CCharacterDataPacket from(CharacterData[] dataSlots, String errorKey, HolderLookup.Provider registries) {
        boolean levelZLoaded = FabricLoader.getInstance().isModLoaded("levelz");
        boolean dehydrationLoaded = FabricLoader.getInstance().isModLoaded("dehydration");
        List<SlotInfo> slots = new ArrayList<>();
        for (CharacterData data : dataSlots) {
            slots.add(new SlotInfo(data.exists(), data.getName(), data.getSkinUsername(), data.getLastPlayed(), data.getHealth(), data.getMaxHealth(), data.getFoodLevel(), data.getExperienceLevel(), data.getArmorPoints(registries), levelZLoaded ? data.getLevelZLevel() : -1, dehydrationLoaded ? data.getThirstLevel() : -1, data.getWornArmor(registries), data.getBackSlotItem(registries), data.getBeltSlotItem(registries)));
        }
        return new S2CCharacterDataPacket(slots, errorKey);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}