package net.garb.util;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.loader.api.FabricLoader;
import net.garb.GarbMain;
import net.garb.character.CharacterClass;
import net.garb.compat.GarbLevelZCompat;
import net.garb.data.GarbLoader;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import java.util.Optional;

public class ClassApplier {

    public static final Identifier CLASS_MODIFIER_ID = GarbMain.identifierOf("class");
    private static final double EPSILON = 0.0001;

    public static void applyToNewCharacter(ServerPlayer player, CharacterClass characterClass) {
        applyAttributes(player, characterClass);
        giveStartingItems(player, characterClass);
        applySkillPresets(player, characterClass);
        player.setHealth(player.getMaxHealth());
    }

    public static void applyOnLogin(ServerPlayer player, CharacterClass characterClass) {
        applyAttributes(player, characterClass);
    }

    public static double getBonus(Attribute attribute, double classValue) {
        return classValue - attribute.getDefaultValue();
    }

    private static void applyAttributes(ServerPlayer player, CharacterClass characterClass) {
        for (var entry : characterClass.getAttributes().entrySet()) {
            Optional<Holder.Reference<Attribute>> attributeEntry = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(entry.getKey()));
            if (attributeEntry.isEmpty()) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(attributeEntry.get());
            if (instance == null) {
                continue;
            }
            Attribute attribute = attributeEntry.get().value();
            double classValue = entry.getValue();
            double defaultValue = attribute.getDefaultValue();

            if (Math.abs(classValue - defaultValue) > EPSILON && Math.abs(instance.getBaseValue() - classValue) < EPSILON) {
                instance.setBaseValue(defaultValue);
            }

            instance.removeModifier(CLASS_MODIFIER_ID);
            double bonus = getBonus(attribute, classValue);
            if (Math.abs(bonus) > EPSILON) {
                instance.addPermanentModifier(new AttributeModifier(CLASS_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    private static void giveStartingItems(ServerPlayer player, CharacterClass characterClass) {
        ItemParser itemStringReader = new ItemParser(player.registryAccess());
        for (CharacterClass.StartItem startItem : characterClass.getStartingItems()) {
            try {
                ItemInput result = itemStringReader.parse(new StringReader(startItem.item()));
                player.getInventory().add(new ItemStack(result.item(), startItem.count(), result.components()));
            } catch (CommandSyntaxException e) {
                GarbLoader.LOGGER.warn("Could not give starting item {} of class {}: {}", startItem.item(), characterClass.getId(), e.getMessage());
            }
        }
    }

    private static void applySkillPresets(ServerPlayer player, CharacterClass characterClass) {
        if (characterClass.getSkillPresets().isEmpty()) {
            return;
        }
        if (!FabricLoader.getInstance().isModLoaded("levelz")) {
            return;
        }
        GarbLevelZCompat.applySkillPresets(player, characterClass.getSkillPresets());
    }

}
