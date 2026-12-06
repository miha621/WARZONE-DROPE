package com.corvo.abilities.client;

import com.corvo.abilities.network.ModMessages;
import com.corvo.abilities.network.MorphC2SPacket;
import com.corvo.abilities.util.MorphHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MorphSelectionScreen extends Screen {
    private static final int ROW_HEIGHT = 24;

    private final List<EntityType<?>> allAnimals = new ArrayList<>();
    private final List<EntityType<?>> filteredAnimals = new ArrayList<>();
    private final Map<EntityType<?>, LivingEntity> previewCache = new HashMap<>();

    private EditBox searchBox;
    private EntityType<?> selectedType = null;
    private int scrollOffset = 0;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int tableX;
    private int tableY;
    private int tableW;
    private int tableH;

    public MorphSelectionScreen() {
        super(Component.literal("Превращение в мирных животных"));
    }

    @Override
    protected void init() {
        super.init();

        Minecraft mc = Minecraft.getInstance();
        if (allAnimals.isEmpty() && mc.level != null) {
            allAnimals.addAll(MorphHelper.getAllPeacefulAnimals(mc.level));
        }

        panelWidth = Math.min(470, this.width - 24);
        panelHeight = Math.min(300, this.height - 24);
        panelLeft = (this.width - panelWidth) / 2;
        panelTop = (this.height - panelHeight) / 2;

        tableX = panelLeft + 12;
        tableY = panelTop + 56;
        tableW = (int) (panelWidth * 0.50);
        tableH = panelHeight - 98;

        this.searchBox = new EditBox(this.font, tableX, panelTop + 30, tableW, 18, Component.literal("Поиск..."));
        this.searchBox.setHint(Component.literal("Поиск животного..."));
        this.searchBox.setResponder(this::applyFilter);
        this.addRenderableWidget(this.searchBox);

        int rightX = tableX + tableW + 14;
        int rightW = panelLeft + panelWidth - 12 - rightX;

        this.addRenderableWidget(Button.builder(Component.literal("Превратиться"), btn -> {
            if (selectedType != null) {
                ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(selectedType);
                if (key != null) {
                    ModMessages.sendToServer(new MorphC2SPacket(key.toString()));
                    this.onClose();
                }
            }
        }).bounds(rightX, panelTop + panelHeight - 62, rightW, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Вернуть облик человека"), btn -> {
            ModMessages.sendToServer(new MorphC2SPacket(""));
            this.onClose();
        }).bounds(rightX, panelTop + panelHeight - 36, rightW, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), btn -> this.onClose())
                .bounds(tableX, panelTop + panelHeight - 32, tableW, 20).build());

        applyFilter(this.searchBox.getValue());
        if (selectedType == null && !filteredAnimals.isEmpty()) {
            selectedType = filteredAnimals.get(0);
        }
    }

    private void applyFilter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredAnimals.clear();
        for (EntityType<?> type : allAnimals) {
            String name = type.getDescription().getString().toLowerCase(Locale.ROOT);
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            String id = key != null ? key.getPath().toLowerCase(Locale.ROOT) : "";
            if (q.isEmpty() || name.contains(q) || id.contains(q)) {
                filteredAnimals.add(type);
            }
        }
        scrollOffset = 0;
        if (!filteredAnimals.isEmpty() && (selectedType == null || !filteredAnimals.contains(selectedType))) {
            selectedType = filteredAnimals.get(0);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);

        guiGraphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, 0xEA10141A);
        guiGraphics.renderOutline(panelLeft, panelTop, panelWidth, panelHeight, 0xFFC89B42);

        guiGraphics.drawCenteredString(this.font, "§6Таблица превращения — Мирные животные (" + filteredAnimals.size() + ")",
                panelLeft + panelWidth / 2, panelTop + 10, 0xFFFFFF);

        guiGraphics.fill(tableX, tableY, tableX + tableW, tableY + tableH, 0xCC0A0D12);
        guiGraphics.renderOutline(tableX, tableY, tableW, tableH, 0xFF5A4A28);

        guiGraphics.enableScissor(tableX + 1, tableY + 1, tableX + tableW - 1, tableY + tableH - 1);
        for (int i = 0; i < filteredAnimals.size(); i++) {
            int rowTop = tableY + i * ROW_HEIGHT - scrollOffset;
            int rowBottom = rowTop + ROW_HEIGHT;
            if (rowBottom < tableY || rowTop > tableY + tableH) continue;

            EntityType<?> type = filteredAnimals.get(i);
            boolean isSelected = (type == selectedType);
            boolean isHovered = mouseX >= tableX && mouseX <= tableX + tableW
                    && mouseY >= Math.max(rowTop, tableY) && mouseY < Math.min(rowBottom, tableY + tableH);

            int bgColor;
            if (isSelected) {
                bgColor = 0xAA3A6073;
            } else if (isHovered) {
                bgColor = 0x8824303C;
            } else {
                bgColor = (i % 2 == 0) ? 0x55141920 : 0x551B222C;
            }
            guiGraphics.fill(tableX + 1, rowTop, tableX + tableW - 1, rowBottom - 1, bgColor);

            String label = type.getDescription().getString();
            int textColor = isSelected ? 0xFFE6B84D : 0xFFE0E6ED;
            guiGraphics.drawString(this.font, label, tableX + 8, rowTop + 8, textColor);

            EntityDimensions dims = type.getDimensions();
            String sizeText = String.format(Locale.ROOT, "%.1fx%.1f", dims.width, dims.height);
            int sizeW = this.font.width(sizeText);
            guiGraphics.drawString(this.font, sizeText, tableX + tableW - sizeW - 8, rowTop + 8, 0xFF8E9AA8);
        }
        guiGraphics.disableScissor();

        int maxScroll = Math.max(0, filteredAnimals.size() * ROW_HEIGHT - tableH);
        if (maxScroll > 0) {
            int thumbH = Math.max(18, (int) ((float) tableH * tableH / (filteredAnimals.size() * ROW_HEIGHT)));
            int thumbY = tableY + (int) ((float) scrollOffset / maxScroll * (tableH - thumbH));
            guiGraphics.fill(tableX + tableW - 4, thumbY, tableX + tableW - 1, thumbY + thumbH, 0xFFC89B42);
        }

        // Правая панель с 3D-моделькой и описанием способности животного
        int rightX = tableX + tableW + 14;
        int rightW = panelLeft + panelWidth - 12 - rightX;
        int previewTop = panelTop + 30;
        int previewBottom = panelTop + panelHeight - 70;
        int previewH = previewBottom - previewTop;

        guiGraphics.fill(rightX, previewTop, rightX + rightW, previewBottom, 0xCC0A0D12);
        guiGraphics.renderOutline(rightX, previewTop, rightW, previewH, 0xFF5A4A28);

        if (selectedType != null) {
            LivingEntity preview = getOrCreatePreview(selectedType);
            if (preview != null) {
                int centerX = rightX + rightW / 2;
                int baseY = previewBottom - 46;
                float maxDim = Math.max(preview.getBbWidth(), preview.getBbHeight());
                int scale = (int) Mth.clamp(50.0F / Math.max(0.65F, maxDim), 18.0F, 60.0F);

                guiGraphics.enableScissor(rightX + 2, previewTop + 2, rightX + rightW - 2, previewBottom - 2);
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                        guiGraphics,
                        centerX,
                        baseY,
                        scale,
                        (float) centerX - mouseX,
                        (float) (baseY - 28) - mouseY,
                        preview
                );
                guiGraphics.disableScissor();

                String name = selectedType.getDescription().getString();
                guiGraphics.drawCenteredString(this.font, "§6" + name, centerX, previewTop + 7, 0xFFFFFF);

                String perk = MorphHelper.getAbilityDescription(selectedType);
                guiGraphics.drawCenteredString(this.font, "§b" + perk, centerX, previewBottom - 26, 0xFFFFFF);

                String stats = String.format(Locale.ROOT, "Размер: %.1fx%.1f | HP: %.0f",
                        preview.getBbWidth(), preview.getBbHeight(), preview.getMaxHealth());
                guiGraphics.drawCenteredString(this.font, stats, centerX, previewBottom - 13, 0xFFB8C4D0);
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private LivingEntity getOrCreatePreview(EntityType<?> type) {
        if (previewCache.containsKey(type)) {
            return previewCache.get(type);
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        try {
            Entity e = type.create(mc.level);
            if (e instanceof LivingEntity living) {
                previewCache.put(type, living);
                return living;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= tableX && mouseX <= tableX + tableW
                && mouseY >= tableY && mouseY <= tableY + tableH) {
            int index = (int) ((mouseY - tableY + scrollOffset) / ROW_HEIGHT);
            if (index >= 0 && index < filteredAnimals.size()) {
                EntityType<?> clicked = filteredAnimals.get(index);
                if (clicked == selectedType) {
                    ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(clicked);
                    if (key != null) {
                        ModMessages.sendToServer(new MorphC2SPacket(key.toString()));
                        this.onClose();
                        return true;
                    }
                }
                selectedType = clicked;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= tableX && mouseX <= tableX + tableW
                && mouseY >= tableY && mouseY <= tableY + tableH) {
            int maxScroll = Math.max(0, filteredAnimals.size() * ROW_HEIGHT - tableH);
            scrollOffset = Mth.clamp(scrollOffset - (int) (delta * ROW_HEIGHT), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
