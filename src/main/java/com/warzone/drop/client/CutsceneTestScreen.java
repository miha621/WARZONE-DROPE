package com.warzone.drop.client;

import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.TestActionC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Меню второго 3D-планшета (v3.1.0): Тестирование всех кат-сцен, локации ГУЛАГ, конвоя и механик в одиночном мире!
 */
public class CutsceneTestScreen extends Screen {
    private int panelLeft, panelTop, panelW = 412, panelH = 278;

    public CutsceneTestScreen() {
        super(Component.literal("Тест кат-сцен и механик Warzone"));
    }

    @Override
    protected void init() {
        super.init();
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        int colW = 188;
        int leftX = panelLeft + 14;
        int rightX = panelLeft + 210;

        // Левая колонка: КАТ-СЦЕНЫ
        addTestBtn(leftX, panelTop + 40, colW, "§a✈ Полная высадка (Всё+ГУЛАГ)", TestActionC2SPacket.TEST_FULL_DROP_CUTSCENE);
        addTestBtn(leftX, panelTop + 63, colW, "§e✈ Быстрый тест C-130", TestActionC2SPacket.TEST_FAST_C130);
        addTestBtn(leftX, panelTop + 86, colW, "§c🚀 Ракета (Кат-сцена + звук)", TestActionC2SPacket.TEST_MISSILE_CUTSCENE);
        addTestBtn(leftX, panelTop + 109, colW, "§6🚁 Финал — Вертолёт", TestActionC2SPacket.TEST_HELI_VICTORY);

        // Правая колонка: ГУЛАГ (КОНВОЙ + БОЙ В ОДИНОЧКЕ!) И МЕХАНИКИ
        addTestBtn(rightX, panelTop + 40, colW, "§d⛓ Конвой + ГУЛАГ (Соло)", TestActionC2SPacket.TEST_GULAG_BOSS);
        addTestBtn(rightX, panelTop + 63, colW, "§b🏛 Построить локацию ГУЛАГ", TestActionC2SPacket.TEST_BUILD_GULAG_LOCATION);
        addTestBtn(rightX, panelTop + 86, colW, "§a🪂 Авто-парашют с неба", TestActionC2SPacket.TEST_PARACHUTE_DEPLOY);
        addTestBtn(rightX, panelTop + 109, colW, "§c💉 Нокаут + 3D Шприц", TestActionC2SPacket.TEST_DOWNED_SYRINGE);

        // Нижние 2 ряда: доп. тесты и ручная арена ГУЛАГа
        addTestBtn(leftX, panelTop + 143, colW, "§b📡 Подсветка команд (5с)", TestActionC2SPacket.TEST_TEAM_REVEAL);
        addTestBtn(rightX, panelTop + 143, colW, "§e📦 Сброс ящика Loadout", TestActionC2SPacket.TEST_LOADOUT_CRATE);

        addTestBtn(leftX, panelTop + 167, colW, "§7⛓ Тест ГУЛАГа (1 на 1)", TestActionC2SPacket.TEST_GULAG_PVP);
        addTestBtn(rightX, panelTop + 167, colW, "§7📍 Своя арена ГУЛАГа здесь", TestActionC2SPacket.TEST_SET_CUSTOM_GULAG);

        addTestBtn(leftX, panelTop + 191, colW, "§7↺ Авто-арена ГУЛАГа", TestActionC2SPacket.TEST_RESET_AUTO_GULAG);
        this.addRenderableWidget(Button.builder(Component.literal("§c■ СТОП ВСЁ / ВЕРНУТЬ ЛУТ"), b -> {
            ModMessages.sendToServer(new TestActionC2SPacket(TestActionC2SPacket.TEST_STOP_ALL));
            this.onClose();
        }).bounds(rightX, panelTop + 191, colW, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(panelLeft + panelW / 2 - 50, panelTop + 248, 100, 18).build());
    }

    private void addTestBtn(int x, int y, int w, String label, int actionId) {
        this.addRenderableWidget(Button.builder(Component.literal(label), b -> {
            ModMessages.sendToServer(new TestActionC2SPacket(actionId));
            this.onClose();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE08101A);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38C8FF);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF102438);
        g.drawCenteredString(this.font, "§b[WARZONE LAB] §fТЕСТ КАТ-СЦЕН, ГУЛАГА И МЕХАНИК", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        g.drawString(this.font, "§eКАТ-СЦЕНЫ:", panelLeft + 16, panelTop + 28, 0xFFFFFF);
        g.drawString(this.font, "§dГУЛАГ (ОДИНОЧНЫЙ ТЕСТ):", panelLeft + 212, panelTop + 28, 0xFFFFFF);
        g.drawString(this.font, "§7ДОПОЛНИТЕЛЬНО И НАСТРОЙКА АРЕНЫ:", panelLeft + 16, panelTop + 132, 0xAAAAAA);

        String locStr = ClientDropState.gulagMapBuilt
                ? String.format("§aЛокация ГУЛАГ на карте: §fX: %d  Z: %d", ClientDropState.gulagMapX, ClientDropState.gulagMapZ)
                : "§7Локация ГУЛАГ ещё не построена (появится при старте игры или кнопкой выше)";
        g.drawCenteredString(this.font, locStr, panelLeft + panelW / 2, panelTop + 224, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
