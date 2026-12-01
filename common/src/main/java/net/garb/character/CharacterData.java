package net.garb.character;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.storage.TagValueOutput;
import org.slf4j.Logger;

public class CharacterData {

    public record WornArmor(String itemId, int color, boolean glint) {
    }

    public record CarriedItem(String itemId, boolean glint) {
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> ARMOR_KEYS = List.of("head", "chest", "legs", "feet");
    private static final Set<Integer> BACK_SLOTS = Set.of(43, 110);
    private static final Set<Integer> BELT_SLOTS = Set.of(44, 111);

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

        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(player.problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, player.registryAccess());
            player.saveWithoutId(output);
            this.playerNbt = output.buildResult();
        }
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
        data.exists = nbt.getBooleanOr("exists", false);
        data.name = nbt.getStringOr("name", "");
        data.skinUsername = nbt.getStringOr("skinUsername", "");
        data.classId = nbt.getStringOr("classId", "");
        data.lastPlayed = nbt.getLongOr("lastPlayed", 0L);
        data.maxHealth = nbt.getFloatOr("maxHealth", 0f);
        data.armorPoints = nbt.getIntOr("armorPoints", -1);
        data.playerNbt = nbt.getCompoundOrEmpty("playerNbt");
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
        return playerNbt.getFloatOr("Health", 20f);
    }

    public float getMaxHealth() {
        if (maxHealth > 0) return maxHealth;
        if (playerNbt == null) return 20f;
        ListTag attributes = playerNbt.getListOrEmpty("attributes");
        for (int i = 0; i < attributes.size(); i++) {
            CompoundTag attribute = attributes.getCompoundOrEmpty(i);
            if ("minecraft:max_health".equals(attribute.getStringOr("id", ""))) {
                return (float) attribute.getDoubleOr("base", 20.0);
            }
        }
        return 20f;
    }

    public int getArmorPoints(HolderLookup.Provider registries) {
        if (armorPoints >= 0) return armorPoints;
        double points = 0;
        for (ItemStack stack : getArmorStacks(registries)) {
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            if (equippable == null) {
                continue;
            }
            points += stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).compute(Attributes.ARMOR, 0.0, equippable.slot());
        }
        return (int) points;
    }

    public List<WornArmor> getWornArmor(HolderLookup.Provider registries) {
        List<WornArmor> armor = new ArrayList<>();
        for (ItemStack stack : getArmorStacks(registries)) {
            int color = stack.has(DataComponents.DYED_COLOR) ? DyedItemColor.getOrDefault(stack, -1) : -1;
            armor.add(new WornArmor(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), color, stack.hasFoil()));
        }
        return armor;
    }

    private List<ItemStack> getArmorStacks(HolderLookup.Provider registries) {
        List<ItemStack> stacks = new ArrayList<>();
        if (playerNbt == null) return stacks;
        CompoundTag equipment = playerNbt.getCompoundOrEmpty("equipment");
        for (String key : ARMOR_KEYS) {
            ItemStack stack = parseStack(registries, equipment.get(key));
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    private static ItemStack parseStack(HolderLookup.Provider registries, Tag tag) {
        if (tag == null) {
            return ItemStack.EMPTY;
        }
        return ItemStack.OPTIONAL_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(ItemStack.EMPTY);
    }

    public int getLevelZLevel() {
        if (playerNbt == null) return -1;
        return playerNbt.getInt("Level").orElse(-1);
    }

    public int getThirstLevel() {
        if (playerNbt == null) return -1;
        return playerNbt.getInt("ThirstLevel").orElse(-1);
    }

    public CarriedItem getBackSlotItem(HolderLookup.Provider registries) {
        return getCarriedItem(registries, BACK_SLOTS);
    }

    public CarriedItem getBeltSlotItem(HolderLookup.Provider registries) {
        return getCarriedItem(registries, BELT_SLOTS);
    }

    private CarriedItem getCarriedItem(HolderLookup.Provider registries, Set<Integer> inventorySlots) {
        if (playerNbt == null) return null;
        ListTag inventory = playerNbt.getListOrEmpty("Inventory");
        for (int i = 0; i < inventory.size(); i++) {
            CompoundTag entry = inventory.getCompoundOrEmpty(i);
            if (!inventorySlots.contains(entry.getByteOr("Slot", (byte) 0) & 255)) {
                continue;
            }
            ItemStack stack = parseStack(registries, entry);
            if (stack.isEmpty()) {
                return null;
            }
            return new CarriedItem(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.hasFoil());
        }
        return null;
    }

    public int getFoodLevel() {
        if (playerNbt == null) return 20;
        return playerNbt.getIntOr("foodLevel", 20);
    }

    public int getExperienceLevel() {
        if (playerNbt == null) return 0;
        return playerNbt.getIntOr("XpLevel", 0);
    }

    public void setHealth(float health) {
        if (playerNbt != null) playerNbt.putFloat("Health", health);
    }
}