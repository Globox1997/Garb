package net.garb.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.garb.character.CharacterData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.Equippable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

@Environment(EnvType.CLIENT)
public class PlayerModelRenderer {

    private static final float MODEL_HEIGHT = 1.875f;
    private static final float BOUNDING_BOX_WIDTH = 0.6f;
    private static final float BOUNDING_BOX_HEIGHT = 1.8f;
    private static final float FRONT_FACING_BODY_ROT = 180.0f;
    private static final float BODY_YAW = 25.0f;

    public static void draw(GuiGraphicsExtractor context, Identifier skin, boolean slim, List<CharacterData.WornArmor> armor, int centerX, int topY, int height) {
        draw(context, skin, slim, armor, null, null, centerX, topY, height);
    }

    public static void draw(GuiGraphicsExtractor context, Identifier skin, boolean slim, List<CharacterData.WornArmor> armor, CharacterData.CarriedItem backItem, CharacterData.CarriedItem beltItem, int centerX, int topY, int height) {
        GarbAvatarRenderState state = new GarbAvatarRenderState();
        state.entityType = EntityTypes.PLAYER;
        state.skin = PlayerSkin.insecure(new ClientAsset.ResourceTexture(skin, skin), null, null, slim ? PlayerModelType.SLIM : PlayerModelType.WIDE);
        state.bodyRot = FRONT_FACING_BODY_ROT - BODY_YAW;
        state.boundingBoxWidth = BOUNDING_BOX_WIDTH;
        state.boundingBoxHeight = BOUNDING_BOX_HEIGHT;

        for (CharacterData.WornArmor piece : armor) {
            equip(state, toArmorStack(piece));
        }

        state.backStack = toStack(backItem);
        resolveItem(state.backItem, state.backStack, state.backStack.getItem() instanceof TridentItem ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.HEAD);
        state.beltStack = toStack(beltItem);
        resolveItem(state.beltItem, state.beltStack, ItemDisplayContext.HEAD);

        int halfWidth = height / 2;
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        Vector3f translation = new Vector3f(0.0f, MODEL_HEIGHT / 2.0f, 0.0f);
        context.entity(state, height / MODEL_HEIGHT, translation, rotation, new Quaternionf(), centerX - halfWidth, topY, centerX + halfWidth, topY + height);
    }

    private static void equip(GarbAvatarRenderState state, ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) {
            return;
        }
        switch (equippable.slot()) {
            case HEAD -> state.headEquipment = stack;
            case CHEST -> state.chestEquipment = stack;
            case LEGS -> state.legsEquipment = stack;
            case FEET -> state.feetEquipment = stack;
            default -> {
            }
        }
    }

    private static void resolveItem(ItemStackRenderState output, ItemStack stack, ItemDisplayContext displayContext) {
        Minecraft client = Minecraft.getInstance();
        client.getItemModelResolver().updateForTopItem(output, stack, displayContext, client.level, null, 0);
    }

    private static ItemStack toArmorStack(CharacterData.WornArmor piece) {
        ItemStack stack = toStack(piece.itemId(), piece.glint());
        if (!stack.isEmpty() && piece.color() != -1) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(piece.color()));
        }
        return stack;
    }

    private static ItemStack toStack(CharacterData.CarriedItem carriedItem) {
        if (carriedItem == null) {
            return ItemStack.EMPTY;
        }
        return toStack(carriedItem.itemId(), carriedItem.glint());
    }

    private static ItemStack toStack(String itemId, boolean glint) {
        Identifier id = Identifier.tryParse(itemId);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return stack;
    }
}
