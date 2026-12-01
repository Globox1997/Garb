package net.garb.screen;

import net.garb.GarbMain;
import net.garb.network.packet.C2SCheckNamePacket;
import net.garb.network.packet.C2SSelectCharacterPacket;
import net.garb.network.packet.S2CCharacterDataPacket;
import net.garb.util.PlayerModelRenderer;
import net.garb.util.SkinLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class GarbScreen extends Screen {

    private record SlotSkin(Identifier textureId, boolean slim) {
    }

    private final List<S2CCharacterDataPacket.SlotInfo> slots;
    private final List<SlotSkin> slotSkins;

    private static final int CARD_WIDTH = 120;
    private static final int CARD_HEIGHT = 160;
    private static final int CARD_GAP = 16;
    private static final int BUTTON_HEIGHT = 20;
    private static final int CARD_PADDING = 10;
    private static final int EXIT_BUTTON_SIZE = 20;
    private static final int EXIT_BUTTON_MARGIN = 6;
    private static final int CARD_MODEL_HEIGHT = 40;
    private static final int DELETE_BUTTON_SIZE = 9;
    private static final int DELETE_BUTTON_U = 120;
    private static final int DELETE_BUTTON_V = 0;
    private static final int COLOR_DELETE_HOVER = 0x40FFFFFF;
    private static final int CARD_MODEL_GAP = 6;

    private static final Identifier CHARACTER_SLOT_TEXTURE = GarbMain.identifierOf("textures/gui/character_slot.png");

    private static final int COLOR_CARD_BORDER = 0xFF555555;
    private static final int COLOR_CARD_HOVER = 0x30FFFFFF;
    private static final int COLOR_EMPTY_TEXT = 0xFF707070;
    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_ERROR = 0xFFFF5555;
    private static final int COLOR_CARD_TEXT = 0xFF404040;
    private static final int COLOR_LABEL = 0xFF606060;
    private static final int COLOR_HP = 0xFFAA0000;
    private static final int COLOR_HUNGER = 0xFFAA5500;
    private static final int COLOR_XP = 0xFF00AA00;
    private static final int COLOR_THIRST = 0xFF0055AA;
    private static final int COLOR_ARMOR = 0xFF3F3F9F;

    private static final Identifier ICON_HEALTH = GarbMain.identifierOf("textures/attribute/generic.max_health.png");
    private static final Identifier ICON_HUNGER = GarbMain.identifierOf("textures/attribute/generic.hunger.png");
    private static final Identifier ICON_XP = Identifier.withDefaultNamespace("textures/entity/experience_orb.png");
    private static final Identifier ICON_LEVELZ = GarbMain.identifierOf("textures/attribute/levelz_level.png");
    private static final Identifier ICON_ARMOR = GarbMain.identifierOf("textures/attribute/generic.armor.png");
    private static final Identifier ICON_THIRST = GarbMain.identifierOf("textures/attribute/generic.thirst.png");
    private static final int ICON_SIZE = 9;
    private static final int XP_ICON_SIZE = 8;
    private static final int XP_ICON_U = 4;
    private static final int XP_ICON_V = 4;
    private static final int XP_TEXTURE_SIZE = 64;
    private static final int XP_ICON_TINT = 0xFF80FF33;
    private static final int MAX_FOOD_LEVEL = 20;
    private static final int MAX_THIRST_LEVEL = 20;
    private static final int STAT_COLUMN_WIDTH = (CARD_WIDTH - CARD_PADDING * 2) / 2;

    private final String errorKey;
    private final Consumer<C2SSelectCharacterPacket> selectCallback;
    private final Runnable exitCallback;
    private final IntConsumer deleteCallback;
    private final Consumer<C2SCheckNamePacket> nameCheckCallback;
    private final List<DeleteButton> deleteButtons = new ArrayList<>();

    public GarbScreen(List<S2CCharacterDataPacket.SlotInfo> slots, String errorKey, Consumer<C2SSelectCharacterPacket> selectCallback, Runnable exitCallback, IntConsumer deleteCallback, Consumer<C2SCheckNamePacket> nameCheckCallback) {
        super(Component.translatable("screen.garb.title"));
        this.slots = slots;
        this.slotSkins = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            this.slotSkins.add(null);
        }
        this.errorKey = errorKey;
        this.selectCallback = selectCallback;
        this.exitCallback = exitCallback;
        this.deleteCallback = deleteCallback;
        this.nameCheckCallback = nameCheckCallback;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        this.deleteButtons.clear();
        int totalWidth = slots.size() * CARD_WIDTH + (slots.size() - 1) * CARD_GAP;
        int startX = (this.width - totalWidth) / 2;
        int cardsY = (this.height - CARD_HEIGHT) / 2;
        int buttonY = cardsY + CARD_HEIGHT + 10;

        for (int i = 0; i < slots.size(); i++) {
            final int index = i;
            S2CCharacterDataPacket.SlotInfo slot = slots.get(i);

            if (this.slotSkins.get(index) == null && slot.exists() && slot.skinUsername() != null && !slot.skinUsername().isEmpty()) {
                SkinLoader.loadForUsername(slot.skinUsername(), result -> {
                    if (result.success()) {
                        this.slotSkins.set(index, new SlotSkin(result.textureId(), result.slim()));
                    }
                });
            }
        }

        for (int i = 0; i < slots.size(); i++) {
            final int slot = i;
            int cardX = startX + i * (CARD_WIDTH + CARD_GAP);

            String label = slots.get(i).exists() ? Component.translatable("screen.garb.select").getString() : Component.translatable("screen.garb.create").getString();

            this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                if (slots.get(slot).exists()) {
                    selectCallback.accept(new C2SSelectCharacterPacket(slot, null, null, null));
                    this.minecraft.gui.setScreen(null);
                } else {
                    this.minecraft.gui.setScreen(new CreateCharacterScreen(this, result -> {
                        selectCallback.accept(new C2SSelectCharacterPacket(slot, result.characterName(), result.skinUsername(), result.classId()));
                    }, nameCheckCallback));
                }
            }).pos(cardX, buttonY).size(CARD_WIDTH, BUTTON_HEIGHT).build());

            if (slots.get(i).exists()) {
                DeleteButton deleteButton = new DeleteButton(cardX + CARD_WIDTH - CARD_PADDING - DELETE_BUTTON_SIZE, cardsY + CARD_PADDING, () -> confirmDelete(slot));
                deleteButton.setTooltip(Tooltip.create(Component.translatable("screen.garb.delete")));
                this.deleteButtons.add(this.addWidget(deleteButton));
            }
        }

        this.addRenderableWidget(Button.builder(Component.translatable("screen.garb.exit"), btn -> exitCallback.run())
                .tooltip(Tooltip.create(Component.translatable("menu.disconnect")))
                .pos(this.width - EXIT_BUTTON_SIZE - EXIT_BUTTON_MARGIN, EXIT_BUTTON_MARGIN)
                .size(EXIT_BUTTON_SIZE, EXIT_BUTTON_SIZE).build());
    }

    private void confirmDelete(int slot) {
        this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            this.minecraft.gui.setScreen(this);
            if (confirmed) {
                deleteCallback.accept(slot);
            }
        }, Component.translatable("screen.garb.delete_title"), Component.translatable("screen.garb.delete_confirm"), CommonComponents.GUI_YES, CommonComponents.GUI_NO));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        int totalWidth = slots.size() * CARD_WIDTH + (slots.size() - 1) * CARD_GAP;
        int startX = (this.width - totalWidth) / 2;
        int cardsY = (this.height - CARD_HEIGHT) / 2;

        context.centeredText(this.font, Component.translatable("screen.garb.title"), this.width / 2, cardsY - 24, COLOR_TITLE);
        if (errorKey != null && !errorKey.isEmpty()) {
            context.centeredText(this.font, Component.translatable(errorKey), this.width / 2, cardsY - 12, COLOR_ERROR);
        }

        for (int i = 0; i < slots.size(); i++) {
            int cardX = startX + i * (CARD_WIDTH + CARD_GAP);
            boolean hovered = isMouseOverCard(mouseX, mouseY, cardX, cardsY);
            drawCard(context, slots.get(i), i, cardX, cardsY, hovered);
        }

        for (DeleteButton deleteButton : deleteButtons) {
            deleteButton.extractRenderState(context, mouseX, mouseY, delta);
        }
    }

    private void drawCard(GuiGraphicsExtractor context, S2CCharacterDataPacket.SlotInfo slot, int index, int x, int y, boolean hovered) {

        context.blit(RenderPipelines.GUI_TEXTURED, CHARACTER_SLOT_TEXTURE, x, y, 0, 0, CARD_WIDTH, CARD_HEIGHT, 256, 256);
        if (hovered) {
            context.fill(x + 1, y + 1, x + CARD_WIDTH - 2, y + CARD_HEIGHT - 2, COLOR_CARD_HOVER);
        }

        int textX = x + CARD_PADDING;
        int textY = y + CARD_PADDING;
        int lineHeight = 12;

        context.text(this.font, Component.translatable("screen.garb.slot", index + 1), textX, textY, COLOR_CARD_TEXT, false);
        textY += lineHeight + 4;

        context.fill(x + CARD_PADDING, textY, x + CARD_WIDTH - CARD_PADDING, textY + 1, COLOR_CARD_BORDER);
        textY += 6;

        if (!slot.exists()) {
            int emptyY = y + CARD_HEIGHT / 2 - 10;
            drawCenteredText(context, Component.translatable("screen.garb.empty"), x + CARD_WIDTH / 2, emptyY, COLOR_EMPTY_TEXT);
            return;
        }

        if (slot.name() != null && !slot.name().isEmpty()) {
            drawCenteredText(context, Component.literal(slot.name()), x + CARD_WIDTH / 2, textY, COLOR_CARD_TEXT);
            textY += lineHeight;
        }

        SlotSkin skin = index < this.slotSkins.size() ? this.slotSkins.get(index) : null;
        if (skin != null) {
            PlayerModelRenderer.draw(context, skin.textureId(), skin.slim(), slot.armor(), slot.backItem(), slot.beltItem(), x + CARD_WIDTH / 2, textY, CARD_MODEL_HEIGHT);
        } else {
            drawCenteredText(context, Component.literal("..."), x + CARD_WIDTH / 2, textY + (CARD_MODEL_HEIGHT - this.font.lineHeight) / 2, COLOR_EMPTY_TEXT);
        }
        textY += CARD_MODEL_HEIGHT + CARD_MODEL_GAP;

        int secondColumnX = textX + STAT_COLUMN_WIDTH;
        Component healthText = Component.literal((int) Math.ceil(slot.health()) + "/" + Math.round(slot.maxHealth()));
        drawIconStat(context, ICON_HEALTH, healthText, textX, textY, COLOR_HP);
        drawIconStat(context, ICON_HUNGER, Component.literal(slot.foodLevel() + "/" + MAX_FOOD_LEVEL), secondColumnX, textY, COLOR_HUNGER);
        textY += lineHeight + 2;

        drawIconStat(context, ICON_ARMOR, Component.literal(String.valueOf(slot.armorPoints())), textX, textY, COLOR_ARMOR);
        if (slot.thirstLevel() >= 0) {
            drawIconStat(context, ICON_THIRST, Component.literal(slot.thirstLevel() + "/" + MAX_THIRST_LEVEL), secondColumnX, textY, COLOR_THIRST);
        }
        textY += lineHeight + 2;

        drawIconStat(context, ICON_XP, Component.translatable("screen.garb.level", slot.xpLevel()), textX, textY, COLOR_XP);
        if (slot.levelZLevel() >= 0) {
            drawIconStat(context, ICON_LEVELZ, Component.translatable("screen.garb.level", slot.levelZLevel()), secondColumnX, textY, COLOR_XP);
        }
        textY += lineHeight + 2;

        context.text(this.font, Component.translatable("screen.garb.last_played"), textX, textY, COLOR_LABEL, false);
        context.text(this.font, formatLastPlayed(slot.lastPlayed()), textX, textY + lineHeight, COLOR_CARD_TEXT, false);
    }

    private void drawCenteredText(GuiGraphicsExtractor context, Component text, int centerX, int y, int color) {
        context.text(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
    }

    private boolean isMouseOverCard(int mouseX, int mouseY, int cardX, int cardY) {
        return mouseX >= cardX && mouseX <= cardX + CARD_WIDTH && mouseY >= cardY && mouseY <= cardY + CARD_HEIGHT;
    }

    private Component formatLastPlayed(long timestamp) {
        if (timestamp <= 0) {
            return Component.nullToEmpty("-");
        }
        long diff = System.currentTimeMillis() - timestamp;
        long minutes = diff / 60000;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return Component.translatable("screen.garb.last_played.d_ago", days);
        }
        if (hours > 0) {
            return Component.translatable("screen.garb.last_played.h_ago", hours);
        }
        if (minutes > 0) {
            return Component.translatable("screen.garb.last_played.m_ago", minutes);
        }
        return Component.translatable("screen.garb.last_played.just_now");
    }

    private void drawIconStat(GuiGraphicsExtractor context, Identifier icon, Component valueText, int x, int y, int color) {
        if (icon.equals(ICON_XP)) {
            context.blit(RenderPipelines.GUI_TEXTURED, icon, x, y + (ICON_SIZE - XP_ICON_SIZE) / 2, XP_ICON_U, XP_ICON_V, XP_ICON_SIZE, XP_ICON_SIZE, XP_ICON_SIZE, XP_ICON_SIZE, XP_TEXTURE_SIZE, XP_TEXTURE_SIZE, XP_ICON_TINT);
        } else {
            context.blit(RenderPipelines.GUI_TEXTURED, icon, x, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        }
        int textY = y + (ICON_SIZE - this.font.lineHeight) / 2;
        context.text(this.font, valueText, x + ICON_SIZE + 4, textY, color, false);
    }

    private static class DeleteButton extends AbstractButton {

        private final Runnable onPress;

        DeleteButton(int x, int y, Runnable onPress) {
            super(x, y, DELETE_BUTTON_SIZE, DELETE_BUTTON_SIZE, Component.translatable("screen.garb.delete"));
            this.onPress = onPress;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            onPress.run();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
            context.blit(RenderPipelines.GUI_TEXTURED, CHARACTER_SLOT_TEXTURE, getX(), getY(), DELETE_BUTTON_U, DELETE_BUTTON_V, DELETE_BUTTON_SIZE, DELETE_BUTTON_SIZE, 256, 256);
            if (isHoveredOrFocused()) {
                context.fill(getX(), getY(), getX() + DELETE_BUTTON_SIZE, getY() + DELETE_BUTTON_SIZE, COLOR_DELETE_HOVER);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }
    }
}
