package net.garb.character;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

public class CharacterData {

    public record WornArmor(String itemId, int color, boolean glint) {
    }

    public record CarriedItem(String itemId, boolean glint) {
    }

    private static final int ARMOR_SLOT_START = 100;
    private static final int ARMOR_SLOT_END = 103;
    private static final int BACK_SLOT = 110;
    private static final int BELT_SLOT = 111;
    private static final int DEFAULT_DYE_COLOR = -6265536;

    private String name;
    private String skinUsername;
    private String classId;
    private boolean exists;
    private long lastPlayed;
    private float maxHealth;
    private int armorPoints = -1;

    private CompoundTag playerNbt;

    public CharacterData() {
        this.exists = false;
        this.name = "";
        this.skinUsername = "";
        this.classId = "";
    }

    public void captureFromPlayer(ServerPlayer player) {
        this.exists = true;
        this.lastPlayed = System.currentTimeMillis();
        this.maxHealth = player.getMaxHealth();
        this.armorPoints = player.getArmorValue();

        this.playerNbt = new CompoundTag();
        player.saveWithoutId(this.playerNbt);
    }

    public CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();

        nbt.putBoolean("exists", exists);
        nbt.putString("name", name != null ? name : "");
        nbt.putString("skinUsername", skinUsername != null ? skinUsername : "");
        nbt.putString("classId", classId != null ? classId : "");
        nbt.putLong("lastPlayed", lastPlayed);
        nbt.putFloat("maxHealth", maxHealth);
        nbt.putInt("armorPoints", armorPoints);
        nbt.put("playerNbt", playerNbt != null ? playerNbt : new CompoundTag());

        return nbt;
    }


    public CompoundTag getPlayerNbt() {
        CompoundTag nbt = (this.playerNbt != null ? this.playerNbt.copy() : new CompoundTag());
        nbt.putBoolean("exists", exists);
        nbt.putString("name", name != null ? name : "");
        nbt.putString("skinUsername", skinUsername != null ? skinUsername : "");
        nbt.putString("classId", classId != null ? classId : "");
        nbt.putLong("lastPlayed", lastPlayed);
        return nbt;
    }

    public static CharacterData fromVanillaPlayer(CompoundTag playerNbt, String name, long lastPlayed) {
        CharacterData data = new CharacterData();
        data.exists = true;
        data.name = name;
        data.skinUsername = name;
        data.lastPlayed = lastPlayed;
        data.playerNbt = playerNbt;
        return data;
    }

    public static CharacterData fromNbt(CompoundTag nbt) {
        CharacterData data = new CharacterData();
        data.exists = nbt.getBoolean("exists");
        data.name = nbt.contains("name") ? nbt.getString("name") : "";
        data.skinUsername = nbt.contains("skinUsername") ? nbt.getString("skinUsername") : "";
        data.classId = nbt.contains("classId") ? nbt.getString("classId") : "";
        data.lastPlayed = nbt.getLong("lastPlayed");
        data.maxHealth = nbt.getFloat("maxHealth");
        data.armorPoints = nbt.contains("armorPoints", Tag.TAG_ANY_NUMERIC) ? nbt.getInt("armorPoints") : -1;
        data.playerNbt = nbt.getCompound("playerNbt");
        return data;
    }

    public boolean exists() {
        return exists;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSkinUsername() {
        return skinUsername;
    }

    public void setSkinUsername(String skinUsername) {
        this.skinUsername = skinUsername;
    }

    public String getClassId() {
        return classId;
    }

    public void setClassId(String classId) {
        this.classId = classId;
    }

    public long getLastPlayed() {
        return lastPlayed;
    }

    public float getHealth() {
        if (playerNbt == null) return 20f;
        if (playerNbt.contains("Health")) return playerNbt.getFloat("Health");
        return 20f;
    }

    public float getMaxHealth() {
        if (maxHealth > 0) return maxHealth;
        if (playerNbt == null) return 20f;
        ListTag attributes = playerNbt.getList("attributes", Tag.TAG_COMPOUND);
        for (int i = 0; i < attributes.size(); i++) {
            CompoundTag attribute = attributes.getCompound(i);
            if ("minecraft:generic.max_health".equals(attribute.getString("id"))) {
                return (float) attribute.getDouble("base");
            }
        }
        return 20f;
    }

    public int getArmorPoints(HolderLookup.Provider registries) {
        if (armorPoints >= 0) return armorPoints;
        int points = 0;
        for (WornArmor armor : getWornArmor(registries)) {
            if (BuiltInRegistries.ITEM.get(ResourceLocation.parse(armor.itemId())) instanceof ArmorItem armorItem) {
                points += armorItem.getDefense();
            }
        }
        return points;
    }

    public List<WornArmor> getWornArmor(HolderLookup.Provider registries) {
        List<WornArmor> armor = new ArrayList<>();
        if (playerNbt == null) return armor;
        ListTag inventory = playerNbt.getList("Inventory", Tag.TAG_COMPOUND);
        for (int i = 0; i < inventory.size(); i++) {
            CompoundTag entry = inventory.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < ARMOR_SLOT_START || slot > ARMOR_SLOT_END) {
                continue;
            }
            ItemStack stack = ItemStack.parseOptional(registries, entry);
            if (stack.isEmpty()) {
                continue;
            }
            int color = stack.is(ItemTags.DYEABLE) ? DyedItemColor.getOrDefault(stack, DEFAULT_DYE_COLOR) : -1;
            armor.add(new WornArmor(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), color, stack.hasFoil()));
        }
        return armor;
    }

    public int getLevelZLevel() {
        if (playerNbt == null || !playerNbt.contains("Level", Tag.TAG_ANY_NUMERIC)) return -1;
        return playerNbt.getInt("Level");
    }

    public int getThirstLevel() {
        if (playerNbt == null || !playerNbt.contains("ThirstLevel", Tag.TAG_ANY_NUMERIC)) return -1;
        return playerNbt.getInt("ThirstLevel");
    }

    public CarriedItem getBackSlotItem(HolderLookup.Provider registries) {
        return getCarriedItem(registries, BACK_SLOT);
    }

    public CarriedItem getBeltSlotItem(HolderLookup.Provider registries) {
        return getCarriedItem(registries, BELT_SLOT);
    }

    private CarriedItem getCarriedItem(HolderLookup.Provider registries, int inventorySlot) {
        if (playerNbt == null) return null;
        ListTag inventory = playerNbt.getList("Inventory", Tag.TAG_COMPOUND);
        for (int i = 0; i < inventory.size(); i++) {
            CompoundTag entry = inventory.getCompound(i);
            if ((entry.getByte("Slot") & 255) != inventorySlot) {
                continue;
            }
            ItemStack stack = ItemStack.parseOptional(registries, entry);
            if (stack.isEmpty()) {
                return null;
            }
            return new CarriedItem(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.hasFoil());
        }
        return null;
    }

    public int getFoodLevel() {
        if (playerNbt == null) return 20;
        if (playerNbt.contains("foodLevel")) return playerNbt.getInt("foodLevel");
        return 20;
    }

    public int getExperienceLevel() {
        if (playerNbt == null) return 0;
        if (playerNbt.contains("XpLevel")) return playerNbt.getInt("XpLevel");
        return 0;
    }

    public void setHealth(float health) {
        if (playerNbt != null) playerNbt.putFloat("Health", health);
    }
}