package net.garb.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.garb.character.CharacterData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.FoodOnAStickItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TridentItem;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;

@Environment(EnvType.CLIENT)
public class PlayerModelRenderer {

    private static final float MODEL_HEIGHT = 2.0f;
    private static final float PLAYER_SCALE = 0.9375f;
    private static final float MODEL_Y_OFFSET = 1.501f;
    private static final float BODY_YAW = 25.0f;
    private static final float ARM_ROLL = 0.06f;
    private static final float Z_OFFSET = 50.0f;
    private static final int FULL_BRIGHT = 15728880;

    private static final float BACKSLOT_TRIDENT_YAW = 52.0f;
    private static final float BACKSLOT_TRIDENT_PITCH = 40.0f;
    private static final float BACKSLOT_TRIDENT_ROLL = -25.0f;
    private static final float BACKSLOT_TRIDENT_X = -0.26f;
    private static final float BACKSLOT_TRIDENT_NO_CHEST_X = 0.05f;
    private static final float BACKSLOT_BACK_Z = 0.16f;
    private static final float BACKSLOT_ROD_Y = -0.3f;
    private static final float BACKSLOT_CHEST_Z = 0.06f;
    private static final float BACKSLOT_BELT_X = 0.29f;
    private static final float BACKSLOT_BELT_Y = 0.5f;
    private static final float BACKSLOT_BELT_Z = 0.05f;
    private static final float BACKSLOT_FLINT_X = 0.01f;
    private static final float BACKSLOT_FLINT_Z = -0.1f;
    private static final float BACKSLOT_SMALL_ITEM_SCALE = 0.65f;
    private static final float BACKSLOT_SMALL_ITEM_NO_CHEST_Z = 0.015f;

    private static Models wideModels;
    private static Models slimModels;

    private record Models(PlayerModel<LivingEntity> player, HumanoidModel<LivingEntity> innerArmor, HumanoidModel<LivingEntity> outerArmor) {
    }

    public static void draw(GuiGraphics context, ResourceLocation skin, boolean slim, List<CharacterData.WornArmor> armor, int centerX, int topY, int height) {
        draw(context, skin, slim, armor, null, null, centerX, topY, height);
    }

    public static void draw(GuiGraphics context, ResourceLocation skin, boolean slim, List<CharacterData.WornArmor> armor, CharacterData.CarriedItem backItem, CharacterData.CarriedItem beltItem, int centerX, int topY, int height) {
        Models models = getModels(slim);
        float size = height / (MODEL_HEIGHT * PLAYER_SCALE);

        PoseStack matrices = context.pose();
        matrices.pushPose();
        matrices.translate(centerX, topY + height, Z_OFFSET);
        matrices.scale(size, size, -size);
        matrices.mulPose(Axis.ZP.rotation((float) Math.PI));
        matrices.mulPose(Axis.YP.rotationDegrees(BODY_YAW));
        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.scale(PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
        matrices.translate(0.0f, -MODEL_Y_OFFSET, 0.0f);

        Lighting.setupForEntityInInventory();
        MultiBufferSource vertexConsumers = context.bufferSource();

        PlayerModel<LivingEntity> player = models.player();
        player.setAllVisible(true);
        player.rightArm.zRot = ARM_ROLL;
        player.leftArm.zRot = -ARM_ROLL;
        player.rightSleeve.copyFrom(player.rightArm);
        player.leftSleeve.copyFrom(player.leftArm);
        player.renderToBuffer(matrices, vertexConsumers.getBuffer(RenderType.entityTranslucent(skin)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        for (CharacterData.WornArmor piece : armor) {
            renderArmorPiece(matrices, vertexConsumers, models, piece);
        }

        boolean chestEquipped = armor.stream().anyMatch(piece -> toItem(piece.itemId()) instanceof ArmorItem armorItem && armorItem.getEquipmentSlot() == EquipmentSlot.CHEST);
        ItemStack backStack = toStack(backItem);
        if (!backStack.isEmpty()) {
            renderBackItem(matrices, vertexConsumers, player, backStack, chestEquipped);
        }
        ItemStack beltStack = toStack(beltItem);
        if (!beltStack.isEmpty()) {
            renderBeltItem(matrices, vertexConsumers, player, beltStack, chestEquipped);
        }

        context.flush();
        matrices.popPose();
        Lighting.setupFor3DItems();
    }

    private static void renderBackItem(PoseStack matrices, MultiBufferSource vertexConsumers, PlayerModel<LivingEntity> player, ItemStack stack, boolean chestEquipped) {
        matrices.pushPose();
        player.body.translateAndRotate(matrices);
        Item item = stack.getItem();
        if (item instanceof TridentItem) {
            matrices.mulPose(Axis.YP.rotationDegrees(BACKSLOT_TRIDENT_YAW));
            matrices.mulPose(Axis.XP.rotationDegrees(BACKSLOT_TRIDENT_PITCH));
            matrices.mulPose(Axis.ZP.rotationDegrees(BACKSLOT_TRIDENT_ROLL));
            matrices.translate(BACKSLOT_TRIDENT_X, 0.0f, 0.0f);
            if (!chestEquipped) {
                matrices.translate(BACKSLOT_TRIDENT_NO_CHEST_X, 0.0f, 0.0f);
            }
            matrices.scale(1.0f, -1.0f, -1.0f);
            renderItem(matrices, vertexConsumers, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        } else {
            matrices.translate(0.0f, 0.0f, BACKSLOT_BACK_Z);
            if (item instanceof FishingRodItem || item instanceof FoodOnAStickItem) {
                matrices.mulPose(Axis.ZP.rotationDegrees(180.0f));
                matrices.translate(0.0f, BACKSLOT_ROD_Y, 0.0f);
            }
            if (chestEquipped) {
                matrices.translate(0.0f, 0.0f, BACKSLOT_CHEST_Z);
            }
            renderItem(matrices, vertexConsumers, stack, ItemDisplayContext.HEAD);
        }
        matrices.popPose();
    }

    private static void renderBeltItem(PoseStack matrices, MultiBufferSource vertexConsumers, PlayerModel<LivingEntity> player, ItemStack stack, boolean chestEquipped) {
        matrices.pushPose();
        player.body.translateAndRotate(matrices);
        Item item = stack.getItem();
        matrices.translate(BACKSLOT_BELT_X, BACKSLOT_BELT_Y, BACKSLOT_BELT_Z);
        if (item instanceof FlintAndSteelItem) {
            matrices.translate(BACKSLOT_FLINT_X, 0.0f, BACKSLOT_FLINT_Z);
        }
        matrices.mulPose(Axis.YP.rotationDegrees(-90.0f));
        if (item instanceof ShearsItem || item instanceof FlintAndSteelItem) {
            matrices.scale(BACKSLOT_SMALL_ITEM_SCALE, BACKSLOT_SMALL_ITEM_SCALE, BACKSLOT_SMALL_ITEM_SCALE);
            if (!chestEquipped) {
                matrices.translate(0.0f, 0.0f, BACKSLOT_SMALL_ITEM_NO_CHEST_Z);
            }
        }
        renderItem(matrices, vertexConsumers, stack, ItemDisplayContext.HEAD);
        matrices.popPose();
    }

    private static void renderItem(PoseStack matrices, MultiBufferSource vertexConsumers, ItemStack stack, ItemDisplayContext mode) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, mode, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, matrices, vertexConsumers, null, 0);
    }

    private static Item toItem(String itemId) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        return id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : null;
    }

    private static ItemStack toStack(CharacterData.CarriedItem carriedItem) {
        if (carriedItem == null) {
            return ItemStack.EMPTY;
        }
        Item item = toItem(carriedItem.itemId());
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        if (carriedItem.glint()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return stack;
    }

    private static void renderArmorPiece(PoseStack matrices, MultiBufferSource vertexConsumers, Models models, CharacterData.WornArmor piece) {
        ResourceLocation itemId = ResourceLocation.tryParse(piece.itemId());
        if (itemId == null) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.get(itemId);
        if (!(item instanceof ArmorItem armorItem)) {
            return;
        }

        EquipmentSlot slot = armorItem.getEquipmentSlot();
        boolean inner = slot == EquipmentSlot.LEGS;
        HumanoidModel<LivingEntity> model = inner ? models.innerArmor() : models.outerArmor();
        models.player().copyPropertiesTo(model);
        setArmorVisible(model, slot);

        int color = piece.color() != -1 ? FastColor.ARGB32.opaque(piece.color()) : -1;
        ArmorMaterial material = armorItem.getMaterial().value();
        for (ArmorMaterial.Layer layer : material.layers()) {
            int layerColor = layer.dyeable() ? color : -1;
            model.renderToBuffer(matrices, vertexConsumers.getBuffer(RenderType.armorCutoutNoCull(layer.texture(inner))), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, layerColor);
        }

        if (piece.glint()) {
            model.renderToBuffer(matrices, vertexConsumers.getBuffer(RenderType.armorEntityGlint()), FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static void setArmorVisible(HumanoidModel<LivingEntity> model, EquipmentSlot slot) {
        model.setAllVisible(false);
        switch (slot) {
            case HEAD -> {
                model.head.visible = true;
                model.hat.visible = true;
            }
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
            }
        }
    }

    private static Models getModels(boolean slim) {
        if (slim) {
            if (slimModels == null) {
                slimModels = createModels(true);
            }
            return slimModels;
        }
        if (wideModels == null) {
            wideModels = createModels(false);
        }
        return wideModels;
    }

    private static Models createModels(boolean slim) {
        EntityModelSet loader = Minecraft.getInstance().getEntityModels();
        Models models = new Models(
                new PlayerModel<>(loader.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim),
                new HumanoidArmorModel<>(loader.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(loader.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR))
        );
        models.player().young = false;
        models.innerArmor().young = false;
        models.outerArmor().young = false;
        return models;
    }
}
