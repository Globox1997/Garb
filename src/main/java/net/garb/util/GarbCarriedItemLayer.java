package net.garb.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.FoodOnAStickItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TridentItem;

@Environment(EnvType.CLIENT)
public class GarbCarriedItemLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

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

    public GarbCarriedItemLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
        if (!(state instanceof GarbAvatarRenderState garbState)) {
            return;
        }
        boolean chestEquipped = !state.chestEquipment.isEmpty();
        if (!garbState.backStack.isEmpty() && !garbState.backItem.isEmpty()) {
            submitBackItem(poseStack, collector, lightCoords, garbState, chestEquipped);
        }
        if (!garbState.beltStack.isEmpty() && !garbState.beltItem.isEmpty()) {
            submitBeltItem(poseStack, collector, lightCoords, garbState, chestEquipped);
        }
    }

    private void submitBackItem(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, GarbAvatarRenderState state, boolean chestEquipped) {
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        Item item = state.backStack.getItem();
        if (item instanceof TridentItem) {
            poseStack.rotateDegrees(Axis.YP, BACKSLOT_TRIDENT_YAW);
            poseStack.rotateDegrees(Axis.XP, BACKSLOT_TRIDENT_PITCH);
            poseStack.rotateDegrees(Axis.ZP, BACKSLOT_TRIDENT_ROLL);
            poseStack.translate(BACKSLOT_TRIDENT_X, 0.0f, 0.0f);
            if (!chestEquipped) {
                poseStack.translate(BACKSLOT_TRIDENT_NO_CHEST_X, 0.0f, 0.0f);
            }
            poseStack.scale(1.0f, -1.0f, -1.0f);
        } else {
            poseStack.translate(0.0f, 0.0f, BACKSLOT_BACK_Z);
            if (item instanceof FishingRodItem || item instanceof FoodOnAStickItem) {
                poseStack.rotateDegrees(Axis.ZP, 180.0f);
                poseStack.translate(0.0f, BACKSLOT_ROD_Y, 0.0f);
            }
            if (chestEquipped) {
                poseStack.translate(0.0f, 0.0f, BACKSLOT_CHEST_Z);
            }
        }
        state.backItem.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    private void submitBeltItem(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, GarbAvatarRenderState state, boolean chestEquipped) {
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        Item item = state.beltStack.getItem();
        poseStack.translate(BACKSLOT_BELT_X, BACKSLOT_BELT_Y, BACKSLOT_BELT_Z);
        if (item instanceof FlintAndSteelItem) {
            poseStack.translate(BACKSLOT_FLINT_X, 0.0f, BACKSLOT_FLINT_Z);
        }
        poseStack.rotateDegrees(Axis.YP, -90.0f);
        if (item instanceof ShearsItem || item instanceof FlintAndSteelItem) {
            poseStack.scale(BACKSLOT_SMALL_ITEM_SCALE, BACKSLOT_SMALL_ITEM_SCALE, BACKSLOT_SMALL_ITEM_SCALE);
            if (!chestEquipped) {
                poseStack.translate(0.0f, 0.0f, BACKSLOT_SMALL_ITEM_NO_CHEST_Z);
            }
        }
        state.beltItem.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
