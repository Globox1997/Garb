package net.garb.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.garb.GarbMain;
import net.garb.character.CharacterClass;
import net.garb.character.CharacterClassRegistry;
import net.garb.character.CharacterSaveManager;
import net.garb.network.packet.C2SCheckNamePacket;
import net.garb.util.ClassApplier;
import net.garb.util.PlayerModelRenderer;
import net.garb.util.SkinLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Environment(EnvType.CLIENT)
public class CreateCharacterScreen extends Screen {

    public record CreationResult(String characterName, String skinUsername, String classId) {
    }

    private record AttributeIconInfo(Identifier icon, Component label, double bonus) {
    }

    private final Screen parent;
    private final Consumer<CreationResult> onCreate;

    private EditBox characterNameField;
    private EditBox skinUsernameField;

    private enum SkinLoadState {IDLE, LOADING, SUCCESS, ERROR}

    private enum NameCheckState {IDLE, CHECKING, AVAILABLE, TAKEN}

    private SkinLoadState skinLoadState = SkinLoadState.IDLE;
    private String skinErrorMessage = null;
    private Identifier loadedSkinTexture = null;
    private boolean loadedSkinSlim = false;
    private String lastSearchedSkin = "";
    private long lastSkinTypedTime = 0;
    private static final long DEBOUNCE_MS = 800;

    private NameCheckState nameCheckState = NameCheckState.IDLE;
    private String lastCheckedName = "";
    private long lastNameTypedTime = 0;

    private List<CharacterClass> classes = new ArrayList<>();
    private int selectedClassIndex = 0;

    private static final int PANEL_PADDING = 16;

    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_LABEL = 0xFFFFFFFF;
    private static final int COLOR_VALUE = 0xFFFFFFFF;
    private static final int COLOR_ERROR = 0xFFFF5555;
    private static final int COLOR_MUTED = 0xFF666666;
    private static final int COLOR_BORDER = 0xFF555555;

    private static final int ICON_SIZE = 9;
    private static final String LEGACY_ICON_PREFIX = "generic.";
    private static final int ICON_RENDER_SIZE = 9;
    private static final int ICON_GAP = 4;

    private static final Identifier CLASS_BACKGROUND_TEXTURE = GarbMain.identifierOf("textures/gui/class_background.png");
    private static final int CLASS_BG_WIDTH = 148;
    private static final int CLASS_BG_HEIGHT = 195;
    private static final int CLASS_ICON_SIZE = 32;
    private static final int CLASS_ICON_FRAME_SIZE = 42;
    private static final int PANEL_EDGE = 4;
    private static final int SKIN_FRAME_U = 148;
    private static final int SKIN_FRAME_V = 55;
    private static final int SKIN_FRAME_WIDTH = 50;
    private static final int SKIN_FRAME_HEIGHT = 62;
    private static final int SKIN_FRAME_Y = 111;
    private static final int SKIN_PREVIEW_HEIGHT = 52;
    private static final int NAME_FIELD_Y = 34;
    private static final int SKIN_FIELD_Y = 70;
    private static final int FIELD_HEIGHT = 20;
    private static final int SKIN_FRAME_MIN_Y = SKIN_FIELD_Y + FIELD_HEIGHT + 8;
    private static final int NAME_STATUS_Y = 24;
    private static final int ATTRIBUTE_FRAME_U = 148;
    private static final int ATTRIBUTE_FRAME_V = 42;
    private static final int ATTRIBUTE_FRAME_SIZE = 13;
    private static final int ATTRIBUTE_FRAME_OFFSET = 1;
    private static final int ATTRIBUTE_FRAME_INSET = (ATTRIBUTE_FRAME_SIZE - ICON_RENDER_SIZE) / 2;
    private static final int SCROLLBAR_U = 248;
    private static final int SCROLLBAR_V = 0;
    private static final int SCROLLBAR_WIDTH = 8;
    private static final int SCROLLBAR_TEXTURE_HEIGHT = 27;
    private static final int SCROLLBAR_EDGE = 1;
    private static final int SCROLLBAR_THUMB_U = 242;
    private static final int SCROLLBAR_THUMB_V = 0;
    private static final int SCROLLBAR_THUMB_WIDTH = 6;
    private static final int SCROLLBAR_THUMB_HEIGHT = 25;
    private static final int SCROLLBAR_GAP = 3;
    private static final int SCROLL_STEP = 10;
    private static final int TEXTURE_SIZE = 256;
    private static final int LIST_HEADER_HEIGHT = 12;
    private static final int LIST_LINE_HEIGHT = 10;
    private static final int LIST_SECTION_GAP = 4;
    private static final String ELLIPSIS = "...";
    private static final int CLASS_ARROW_SIZE = 20;
    private static final int CLASS_ARROW_GAP = 2;
    private static final int PANEL_GAP = 6;
    private static final int PANEL_INNER_PADDING = 8;
    private static final int TITLE_AREA = 32;
    private static final int BOTTOM_AREA = PANEL_PADDING + 20 + 8;

    private int panelY;
    private int panelY2;
    private int classBgX;
    private int leftPanelX1;
    private int leftPanelX2;
    private int rightPanelX1;
    private int rightPanelX2;
    private int skinFrameY;
    private int listTop;
    private int listBottom;
    private int scrollbarX;
    private int scrollOffset;
    private int maxScroll;
    private boolean draggingScrollbar;
    private static final int COLOR_CLASS_TEXT = 0xFF404040;
    private static final int COLOR_CLASS_MUTED = 0xFF606060;

    public CreateCharacterScreen(Screen parent, Consumer<CreationResult> onCreate) {
        super(Component.translatable("screen.garb.create_character"));
        this.parent = parent;
        this.onCreate = onCreate;
    }

    @Override
    protected void init() {
        super.init();
        this.classes = new ArrayList<>(CharacterClassRegistry.getAll());

        int cx = this.width / 2;
        updateLayout();

        int fieldX = leftPanelX1 + PANEL_INNER_PADDING;
        int fieldW = leftPanelX2 - leftPanelX1 - PANEL_INNER_PADDING * 2;

        String previousName = characterNameField != null ? characterNameField.getValue() : null;
        String previousSkinUsername = skinUsernameField != null ? skinUsernameField.getValue() : null;

        characterNameField = new EditBox(this.font, fieldX, panelY + NAME_FIELD_Y, fieldW, FIELD_HEIGHT, Component.translatable("screen.garb.name"));
        characterNameField.setMaxLength(CharacterSaveManager.NAME_MAX_LENGTH);
        characterNameField.setHint(Component.translatable("screen.garb.character_name_placeholder"));
        if (previousName != null) {
            characterNameField.setValue(previousName);
        }
        characterNameField.setResponder(this::onCharacterNameChanged);
        characterNameField.setFocused(true);
        this.addWidget(characterNameField);

        skinUsernameField = new EditBox(this.font, fieldX, panelY + SKIN_FIELD_Y, fieldW, FIELD_HEIGHT, Component.translatable("screen.garb.skin_username"));
        skinUsernameField.setMaxLength(CharacterSaveManager.NAME_MAX_LENGTH);
        skinUsernameField.setHint(Component.translatable("screen.garb.skin_username_placeholder"));
        if (previousSkinUsername != null) {
            skinUsernameField.setValue(previousSkinUsername);
        }
        skinUsernameField.setResponder(this::onSkinUsernameChanged);
        this.addWidget(skinUsernameField);

        if (previousSkinUsername == null && this.minecraft != null && this.minecraft.getUser() != null) {
            skinUsernameField.setValue(this.minecraft.getUser().getName());
        }

        int arrowY = panelY + (panelY2 - panelY - CLASS_ARROW_SIZE) / 2;

        this.addRenderableWidget(Button.builder(Component.literal("◀"), btn -> cycleClass(-1)).pos(classBgX - CLASS_ARROW_GAP - CLASS_ARROW_SIZE, arrowY).size(CLASS_ARROW_SIZE, CLASS_ARROW_SIZE).build());

        this.addRenderableWidget(Button.builder(Component.literal("▶"), btn -> cycleClass(+1)).pos(classBgX + CLASS_BG_WIDTH + CLASS_ARROW_GAP, arrowY).size(CLASS_ARROW_SIZE, CLASS_ARROW_SIZE).build());

        int btnY = this.height - PANEL_PADDING - 20;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.garb.confirm"), btn -> confirm()).pos(cx - 102, btnY).size(100, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), btn -> this.minecraft.gui.setScreen(parent)).pos(cx + 2, btnY).size(100, 20).build());
    }

    @Override
    public void tick() {
        super.tick();

        String current = skinUsernameField.getValue().trim();
        if (!current.isEmpty() && !current.equals(lastSearchedSkin) && skinLoadState != SkinLoadState.LOADING && System.currentTimeMillis() - lastSkinTypedTime > DEBOUNCE_MS) {
            triggerSkinLoad(current);
        }

        String currentName = characterNameField.getValue().trim();
        if (!currentName.isEmpty() && !currentName.equals(lastCheckedName) && nameCheckState != NameCheckState.CHECKING && System.currentTimeMillis() - lastNameTypedTime > DEBOUNCE_MS) {
            triggerNameCheck(currentName);
        }
    }

    private void onSkinUsernameChanged(String value) {
        lastSkinTypedTime = System.currentTimeMillis();
        if (!value.equals(lastSearchedSkin)) {
            skinLoadState = SkinLoadState.IDLE;
            loadedSkinTexture = null;
        }
    }

    private void triggerSkinLoad(String username) {
        lastSearchedSkin = username;
        skinLoadState = SkinLoadState.LOADING;
        loadedSkinTexture = null;
        skinErrorMessage = null;

        SkinLoader.loadForUsername(username, result -> {
            if (this.minecraft == null) {
                return;
            }
            this.minecraft.execute(() -> {
                if (!username.equals(lastSearchedSkin)) {
                    return;
                }
                if (result.success()) {
                    loadedSkinTexture = result.textureId();
                    loadedSkinSlim = result.slim();
                    skinLoadState = SkinLoadState.SUCCESS;
                } else {
                    skinErrorMessage = result.errorMessage();
                    skinLoadState = SkinLoadState.ERROR;
                }
            });
        });
    }

    private void cycleClass(int direction) {
        if (classes.isEmpty()) {
            return;
        }
        selectedClassIndex = Math.floorMod(selectedClassIndex + direction, classes.size());
        scrollOffset = 0;
    }

    private void confirm() {
        String charName = characterNameField.getValue().trim();
        if (charName.isEmpty()) {
            characterNameField.setHint(Component.translatable("screen.garb.name_required"));
            return;
        }
        if (nameCheckState == NameCheckState.TAKEN && charName.equals(lastCheckedName)) {
            return;
        }

        String skinName = skinUsernameField.getValue().trim();
        String classId = (!classes.isEmpty()) ? classes.get(selectedClassIndex).getId().toString() : "";

        onCreate.accept(new CreationResult(charName, skinName, classId));
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RETURN) {
            confirm();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        renderLeftPanel(context);

        renderMiddlePanel(context);

        renderRightPanel(context, mouseX, mouseY);

        context.centeredText(this.font, Component.translatable("screen.garb.create_character"), this.width / 2, PANEL_PADDING, COLOR_TITLE);
    }

    private void updateLayout() {
        int available = this.height - TITLE_AREA - BOTTOM_AREA;
        int panelHeight = Math.min(CLASS_BG_HEIGHT, available);
        panelY = TITLE_AREA + Math.max(0, (available - panelHeight) / 2);
        panelY2 = panelY + panelHeight;
        skinFrameY = Math.max(SKIN_FRAME_MIN_Y, Math.min(SKIN_FRAME_Y, panelHeight - SKIN_FRAME_HEIGHT - PANEL_EDGE));

        classBgX = this.width / 2 - CLASS_BG_WIDTH / 2;

        leftPanelX2 = classBgX - CLASS_ARROW_GAP - CLASS_ARROW_SIZE - PANEL_GAP;
        leftPanelX1 = Math.max(PANEL_INNER_PADDING, leftPanelX2 - CLASS_BG_WIDTH);

        rightPanelX1 = classBgX + CLASS_BG_WIDTH + CLASS_ARROW_GAP + CLASS_ARROW_SIZE + PANEL_GAP;
        rightPanelX2 = Math.min(this.width - PANEL_INNER_PADDING, rightPanelX1 + CLASS_BG_WIDTH);
    }

    private void drawPanel(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        int w = Math.min(width, CLASS_BG_WIDTH);
        int h = Math.min(height, CLASS_BG_HEIGHT);
        int edge = PANEL_EDGE;
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, x, y, 0, 0, w - edge, h - edge, 256, 256);
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, x + w - edge, y, CLASS_BG_WIDTH - edge, 0, edge, h - edge, 256, 256);
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, x, y + h - edge, 0, CLASS_BG_HEIGHT - edge, w - edge, edge, 256, 256);
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, x + w - edge, y + h - edge, CLASS_BG_WIDTH - edge, CLASS_BG_HEIGHT - edge, edge, edge, 256, 256);
    }

    private void renderLeftPanel(GuiGraphicsExtractor context) {
        int panelW = leftPanelX2 - leftPanelX1;
        int panelCx = leftPanelX1 + panelW / 2;
        int x = leftPanelX1 + PANEL_INNER_PADDING;

        drawPanel(context, leftPanelX1, panelY, panelW, panelY2 - panelY);

        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, panelCx - SKIN_FRAME_WIDTH / 2, panelY + skinFrameY, SKIN_FRAME_U, SKIN_FRAME_V, SKIN_FRAME_WIDTH, SKIN_FRAME_HEIGHT, 256, 256);

        context.centeredText(this.font, Component.translatable("screen.garb.character"), panelCx, panelY + 8, COLOR_TITLE);

        context.text(this.font, Component.translatable("screen.garb.name"), x, panelY + 24, COLOR_LABEL);
        characterNameField.extractRenderState(context, 0, 0, 0);

        context.text(this.font, Component.translatable("screen.garb.skin_username"), x, panelY + 60, COLOR_LABEL);
        skinUsernameField.extractRenderState(context, 0, 0, 0);

        renderNameCheckStatus(context, leftPanelX2 - PANEL_INNER_PADDING, panelY + NAME_STATUS_Y);

        int previewY = panelY + skinFrameY + (SKIN_FRAME_HEIGHT - SKIN_PREVIEW_HEIGHT) / 2;
        int statusY = panelY + (SKIN_FIELD_Y + FIELD_HEIGHT + skinFrameY) / 2 - this.font.lineHeight / 2;
        renderSkinPreview(context, panelCx, previewY, statusY);
    }

    private void renderSkinPreview(GuiGraphicsExtractor context, int cx, int y, int statusY) {
        switch (skinLoadState) {
            case IDLE -> context.centeredText(this.font, Component.translatable("screen.garb.skin_preview_hint"), cx, statusY, COLOR_MUTED);

            case LOADING -> context.centeredText(this.font, Component.translatable("screen.garb.skin_loading"), cx, statusY, COLOR_LABEL);

            case ERROR -> context.centeredText(this.font, Component.literal(skinErrorMessage), cx, statusY, COLOR_ERROR);

            case SUCCESS -> {
                if (loadedSkinTexture != null) {
                    PlayerModelRenderer.draw(context, loadedSkinTexture, loadedSkinSlim, List.of(), cx, y, SKIN_PREVIEW_HEIGHT);
                }
            }
        }
    }

    private void drawCenteredText(GuiGraphicsExtractor context, Component text, int centerX, int y, int color) {
        context.text(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
    }

    private void renderMiddlePanel(GuiGraphicsExtractor context) {
        int panelCx = classBgX + CLASS_BG_WIDTH / 2;
        int bgY = panelY;

        drawPanel(context, classBgX, bgY, CLASS_BG_WIDTH, panelY2 - panelY);

        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, panelCx - CLASS_ICON_FRAME_SIZE / 2, bgY + 19, CLASS_BG_WIDTH, 0, CLASS_ICON_FRAME_SIZE, CLASS_ICON_FRAME_SIZE, 256, 256);

        context.centeredText(this.font, Component.translatable("screen.garb.choose_class"), panelCx, bgY + 8, COLOR_TITLE);

        if (classes.isEmpty()) {
            drawCenteredText(context, Component.translatable("screen.garb.no_classes_loaded"), panelCx, (bgY + panelY2) / 2, COLOR_CLASS_MUTED);
            return;
        }

        CharacterClass selected = classes.get(selectedClassIndex);

        int iconY = bgY + 19 + (CLASS_ICON_FRAME_SIZE - CLASS_ICON_SIZE) / 2;
        if (selected.getIcon() != null) {
            context.blit(RenderPipelines.GUI_TEXTURED, selected.getIcon(), panelCx - CLASS_ICON_SIZE / 2, iconY, 0, 0, CLASS_ICON_SIZE, CLASS_ICON_SIZE, 16, 16, 16, 16);
        } else {
            drawCenteredText(context, Component.literal("?"), panelCx, iconY + 12, COLOR_CLASS_MUTED);
        }

        int textY = bgY + 19 + CLASS_ICON_FRAME_SIZE + 6;
        drawCenteredText(context, Component.literal(selected.getDisplayName()), panelCx, textY, COLOR_CLASS_TEXT);
        textY += 12;

        drawCenteredText(context, Component.literal((selectedClassIndex + 1) + " / " + classes.size()), panelCx, textY, COLOR_CLASS_MUTED);
        textY += 12;

        context.fill(classBgX + 8, textY, classBgX + CLASS_BG_WIDTH - 8, textY + 1, COLOR_BORDER);
        textY += 6;

        if (selected.getDescription() != null && !selected.getDescription().isEmpty()) {
            int maxY = panelY2 - 8 - this.font.lineHeight;
            for (String line : wrapText(selected.getDescription(), CLASS_BG_WIDTH - 16)) {
                if (textY > maxY) {
                    break;
                }
                drawCenteredText(context, Component.literal(line), panelCx, textY, COLOR_CLASS_MUTED);
                textY += 10;
            }
        }
    }

    private void renderRightPanel(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        int panelW = rightPanelX2 - rightPanelX1;
        int panelCx = rightPanelX1 + panelW / 2;
        int textX = rightPanelX1 + PANEL_INNER_PADDING;

        drawPanel(context, rightPanelX1, panelY, panelW, panelY2 - panelY);

        context.centeredText(this.font, Component.translatable("screen.garb.class_stats"), panelCx, panelY + 8, COLOR_TITLE);

        maxScroll = 0;
        if (classes.isEmpty()) {
            return;
        }
        CharacterClass selected = classes.get(selectedClassIndex);
        int textY = panelY + 24;

        List<AttributeIconInfo> attributeIcons = resolveChangedAttributeIcons(selected);
        textY = renderAttributeIcons(context, textX, textY, panelW - PANEL_INNER_PADDING * 2, attributeIcons, mouseX, mouseY);
        textY += 6;

        context.fill(rightPanelX1 + PANEL_INNER_PADDING, textY, rightPanelX2 - PANEL_INNER_PADDING, textY + 1, COLOR_BORDER);
        textY += 6;

        listTop = textY;
        listBottom = panelY2 - PANEL_INNER_PADDING;
        int contentHeight = getListContentHeight(selected);
        maxScroll = Math.max(0, contentHeight - (listBottom - listTop));
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);
        scrollbarX = rightPanelX2 - PANEL_INNER_PADDING - SCROLLBAR_WIDTH;
        int listRight = maxScroll > 0 ? scrollbarX - SCROLLBAR_GAP : rightPanelX2 - PANEL_INNER_PADDING;
        int lineWidth = listRight - textX;
        boolean mouseInList = mouseX >= textX && mouseX < listRight && mouseY >= listTop && mouseY < listBottom;
        Component tooltip = null;

        context.enableScissor(rightPanelX1, listTop, rightPanelX2, listBottom);
        int y = listTop - scrollOffset;

        context.text(this.font, Component.translatable("screen.garb.starter_items"), textX, y, COLOR_LABEL);
        y += LIST_HEADER_HEIGHT;

        if (selected.getStartingItems().isEmpty()) {
            context.text(this.font, Component.literal("—"), textX, y, COLOR_MUTED);
            y += LIST_LINE_HEIGHT;
        } else {
            for (CharacterClass.StartItem item : selected.getStartingItems()) {
                Component itemName = item.name() != null ? item.name() : Component.literal(item.item());
                Component fullLine = Component.literal("• ").append(itemName).append(" x" + item.count());
                Component shownLine = fitLine("• ", itemName, " x" + item.count(), lineWidth);
                context.text(this.font, shownLine, textX, y, COLOR_VALUE);
                if (this.font.width(fullLine) > lineWidth && mouseInList && mouseY >= y && mouseY < y + LIST_LINE_HEIGHT) {
                    tooltip = fullLine;
                }
                y += LIST_LINE_HEIGHT;
            }
        }

        if (!selected.getSkillPresets().isEmpty()) {
            y += LIST_SECTION_GAP;
            context.text(this.font, Component.translatable("screen.garb.skill_presets"), textX, y, COLOR_LABEL);
            y += LIST_HEADER_HEIGHT;

            for (Map.Entry<String, Integer> entry : selected.getSkillPresets().entrySet()) {
                Component skillName = Component.translatable("skill.levelz." + entry.getKey());
                String prefix = "+" + entry.getValue() + " ";
                Component fullLine = Component.literal(prefix).append(skillName);
                Component shownLine = fitLine(prefix, skillName, "", lineWidth);
                context.text(this.font, shownLine, textX, y, COLOR_VALUE);
                if (this.font.width(fullLine) > lineWidth && mouseInList && mouseY >= y && mouseY < y + LIST_LINE_HEIGHT) {
                    tooltip = fullLine;
                }
                y += LIST_LINE_HEIGHT;
            }
        }
        context.disableScissor();

        if (maxScroll > 0) {
            renderScrollbar(context);
        }
        if (tooltip != null) {
            context.setTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
        }
    }

    private int getListContentHeight(CharacterClass selected) {
        int height = LIST_HEADER_HEIGHT + Math.max(1, selected.getStartingItems().size()) * LIST_LINE_HEIGHT;
        if (!selected.getSkillPresets().isEmpty()) {
            height += LIST_SECTION_GAP + LIST_HEADER_HEIGHT + selected.getSkillPresets().size() * LIST_LINE_HEIGHT;
        }
        return height;
    }

    private Component fitLine(String prefix, Component name, String suffix, int maxWidth) {
        Component fullLine = Component.literal(prefix).append(name).append(suffix);
        if (this.font.width(fullLine) <= maxWidth) {
            return fullLine;
        }
        int nameWidth = Math.max(0, maxWidth - this.font.width(prefix + ELLIPSIS + suffix));
        return Component.literal(prefix + this.font.plainSubstrByWidth(name.getString(), nameWidth) + ELLIPSIS + suffix);
    }

    private void renderScrollbar(GuiGraphicsExtractor context) {
        int trackHeight = listBottom - listTop;
        int innerHeight = trackHeight - SCROLLBAR_EDGE * 2;
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, scrollbarX, listTop, SCROLLBAR_U, SCROLLBAR_V, SCROLLBAR_WIDTH, SCROLLBAR_EDGE, 256, 256);
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, scrollbarX, listTop + SCROLLBAR_EDGE, SCROLLBAR_U, SCROLLBAR_V + SCROLLBAR_EDGE, SCROLLBAR_WIDTH, innerHeight, SCROLLBAR_WIDTH, SCROLLBAR_TEXTURE_HEIGHT - SCROLLBAR_EDGE * 2, TEXTURE_SIZE, TEXTURE_SIZE);
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, scrollbarX, listBottom - SCROLLBAR_EDGE, SCROLLBAR_U, SCROLLBAR_V + SCROLLBAR_TEXTURE_HEIGHT - SCROLLBAR_EDGE, SCROLLBAR_WIDTH, SCROLLBAR_EDGE, 256, 256);

        int thumbTravel = Math.max(0, innerHeight - SCROLLBAR_THUMB_HEIGHT);
        int thumbY = listTop + SCROLLBAR_EDGE + (maxScroll > 0 ? thumbTravel * scrollOffset / maxScroll : 0);
        context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, scrollbarX + SCROLLBAR_EDGE, thumbY, SCROLLBAR_THUMB_U, SCROLLBAR_THUMB_V, SCROLLBAR_THUMB_WIDTH, SCROLLBAR_THUMB_HEIGHT, 256, 256);
    }

    private boolean isOverScrollbar(double mouseX, double mouseY) {
        return maxScroll > 0 && mouseX >= scrollbarX && mouseX < scrollbarX + SCROLLBAR_WIDTH && mouseY >= listTop && mouseY < listBottom;
    }

    private void scrollToMouse(double mouseY) {
        int thumbTravel = Math.max(1, listBottom - listTop - SCROLLBAR_EDGE * 2 - SCROLLBAR_THUMB_HEIGHT);
        double progress = (mouseY - listTop - SCROLLBAR_EDGE - SCROLLBAR_THUMB_HEIGHT / 2.0) / thumbTravel;
        scrollOffset = Mth.clamp((int) Math.round(progress * maxScroll), 0, maxScroll);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (maxScroll > 0 && mouseX >= rightPanelX1 && mouseX < rightPanelX2 && mouseY >= listTop && mouseY < listBottom) {
            scrollOffset = Mth.clamp(scrollOffset - (int) Math.round(verticalAmount * SCROLL_STEP), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && isOverScrollbar(event.x(), event.y())) {
            draggingScrollbar = true;
            scrollToMouse(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (draggingScrollbar) {
            scrollToMouse(event.y());
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingScrollbar = false;
        return super.mouseReleased(event);
    }

    private void onCharacterNameChanged(String value) {
        lastNameTypedTime = System.currentTimeMillis();
        if (!value.trim().equals(lastCheckedName)) {
            nameCheckState = NameCheckState.IDLE;
        }
    }

    private void triggerNameCheck(String name) {
        lastCheckedName = name;
        nameCheckState = NameCheckState.CHECKING;
        ClientConfigurationNetworking.send(new C2SCheckNamePacket(name));
    }

    public void onNameCheckResult(String name, boolean taken) {
        if (!name.equals(lastCheckedName)) {
            return;
        }
        nameCheckState = taken ? NameCheckState.TAKEN : NameCheckState.AVAILABLE;
    }

    private void renderNameCheckStatus(GuiGraphicsExtractor context, int rightX, int y) {
        switch (nameCheckState) {
            case CHECKING -> drawRightAlignedText(context, Component.translatable("screen.garb.checking_name"), rightX, y, COLOR_MUTED);
            case TAKEN -> drawRightAlignedText(context, Component.translatable("screen.garb.name_taken"), rightX, y, COLOR_ERROR);
            default -> {
            }
        }
    }

    private void drawRightAlignedText(GuiGraphicsExtractor context, Component text, int rightX, int y, int color) {
        context.text(this.font, text, rightX - this.font.width(text), y, color);
    }

    private List<AttributeIconInfo> resolveChangedAttributeIcons(CharacterClass characterClass) {
        List<AttributeIconInfo> icons = new ArrayList<>();

        for (Map.Entry<String, Double> entry : characterClass.getAttributes().entrySet()) {
            Identifier attrId = Identifier.parse(entry.getKey());
            Optional<Holder.Reference<Attribute>> registryEntry = BuiltInRegistries.ATTRIBUTE.get(attrId);
            if (registryEntry.isEmpty()) {
                continue;
            }

            Attribute attribute = registryEntry.get().value();
            double defaultValue = attribute.getDefaultValue();
            double value = entry.getValue();
            if (Math.abs(value - defaultValue) < 0.0001) {
                continue;
            }

            String iconName = attrId.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? LEGACY_ICON_PREFIX + attrId.getPath() : attrId.getPath();
            Identifier icon = GarbMain.identifierOf("textures/attribute/" + iconName + ".png");
            Component label = Component.translatable(attribute.getDescriptionId());
            icons.add(new AttributeIconInfo(icon, label, ClassApplier.getBonus(attribute, value)));
        }

        return icons;
    }

    private int renderAttributeIcons(GuiGraphicsExtractor context, int startX, int startY, int maxWidth, List<AttributeIconInfo> icons, int mouseX, int mouseY) {
        if (icons.isEmpty()) {
            context.text(this.font, Component.literal("—"), startX, startY, COLOR_MUTED);
            return startY + 12;
        }

        int rowHeight = ICON_RENDER_SIZE;
        int x = startX;
        int y = startY;

        for (AttributeIconInfo info : icons) {
            String valueStr = String.format("%+.1f", info.bonus());
            int textWidth = this.font.width(valueStr);
            int itemWidth = ICON_RENDER_SIZE + 4 + textWidth;

            if (x != startX && x + itemWidth > startX + maxWidth) {
                x = startX;
                y += rowHeight + ICON_GAP;
            }

            int frameX = x - ATTRIBUTE_FRAME_OFFSET;
            int frameY = y - ATTRIBUTE_FRAME_OFFSET;
            context.blit(RenderPipelines.GUI_TEXTURED, CLASS_BACKGROUND_TEXTURE, frameX, frameY, ATTRIBUTE_FRAME_U, ATTRIBUTE_FRAME_V, ATTRIBUTE_FRAME_SIZE, ATTRIBUTE_FRAME_SIZE, 256, 256);

            context.blit(RenderPipelines.GUI_TEXTURED, info.icon(), frameX + ATTRIBUTE_FRAME_INSET, frameY + ATTRIBUTE_FRAME_INSET, 0, 0, ICON_RENDER_SIZE, ICON_RENDER_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);

            int textY = frameY + ATTRIBUTE_FRAME_INSET + (ICON_RENDER_SIZE - this.font.lineHeight) / 2;
            context.text(this.font, Component.literal(valueStr), x + ICON_RENDER_SIZE + 4, textY, COLOR_VALUE);

            if (mouseX >= frameX && mouseX < x + itemWidth && mouseY >= frameY && mouseY < frameY + ATTRIBUTE_FRAME_SIZE) {
                context.setTooltipForNextFrame(this.font, info.label(), mouseX, mouseY);
            }

            x += itemWidth + ICON_GAP;
        }

        return y + rowHeight;
    }

    private List<String> wrapText(String text, int maxPixelWidth) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String test = current.isEmpty() ? word : current + " " + word;
            if (this.font.width(test) > maxPixelWidth) {
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                }
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(test);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }
}
