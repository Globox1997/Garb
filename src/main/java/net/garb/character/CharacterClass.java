package net.garb.character;

import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class CharacterClass {

    private final ResourceLocation id;
    private final String displayName;
    private final ResourceLocation icon;
    private final String description;
    private final Map<String, Double> attributes;
    private final List<StartItem> startingItems;
    private final Map<String, Integer> skillPresets;
    private final int order;

    public CharacterClass(ResourceLocation id, String displayName, ResourceLocation icon, String description, Map<String, Double> attributes, List<StartItem> startingItems, Map<String, Integer> skillPresets, int order) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
        this.attributes = attributes;
        this.startingItems = startingItems;
        this.skillPresets = skillPresets;
        this.order = order;
    }

    public record StartItem(String item, int count, Component name) {
    }

    public int getOrder() {
        return order;
    }

    public ResourceLocation getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ResourceLocation getIcon() {
        return icon;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Double> getAttributes() {
        return attributes;
    }

    public List<StartItem> getStartingItems() {
        return startingItems;
    }

    public Map<String, Integer> getSkillPresets() {
        return skillPresets;
    }
}
