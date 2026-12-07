package com.warzone.drop.client;

import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.TestActionC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Меню второго 3D-планшета: Тестирование всех кат-сцен и механик мода Warzone в 1 клик!
 */
public class CutsceneTestScreen extends Screen {
    private int panelLeft, panelTop, panelW = 396, panelH = 266;

    public CutsceneTestScreen() {
        super(Component.literal("Тест кат-сцен и механик Warzone"));
    }

    @Override
    protected void init() {
        super.init();
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        int colW = 180;
        int leftX = panelLeft + 14;
        int rightX = panelLeft + 202;

        // Раздел 1: КАТ-СЦЕНЫ (Левая колонка)
        addTestBtn(leftX, panelTop + 42, colW, "§a✈ Полная высадка (Всё)", TestActionC2SPacket.TEST_FULL_DROP_CUTSCENE);
        addTestBtn(leftX, panelTop + 66, colW, "§e✈ Быстрый тест C-130", TestActionC2SPacket.TEST_FAST_C130);
        addTestBtn(leftX, panelTop + 90, colW, "§c🚀 Тест ракеты из бункера", TestActionC2SPacket.TEST_MISSILE_CUTSCENE);
        addTestBtn(leftX, panelTop + 114, colW, "§6🚁 Финал — Вертолёт", TestActionC2SPacket.TEST_HELI_VICTORY);

        // Раздел 2: ГУЛАГ И МЕХАНИКИ (Правая колонка)
        addTestBtn(rightX, panelTop + 42, colW, "§d⛓ Тест ГУЛАГа (vs Босс)", TestActionC2SPacket.TEST_GULAG_BOSS);
        addTestBtn(rightX, panelTop + 66, colW, "§b⛓ Тест ГУЛАГа (1 на 1)", TestActionC2SPacket.TEST_GULAG_PVP);
        addTestBtn(rightX, panelTop + 90, colW, "§a🪂 Авто-парашют с неба", TestActionC2SPacket.TEST_PARACHUTE_DEPLOY);
        addTestBtn(rightX, panelTop + 114, colW, "§c💉 Нокаут + 3D Шприц", TestActionC2SPacket.TEST_DOWNED_SYRINGE);

        // Дополнительные тесты и настройка арены ГУЛАГа
        addTestBtn(leftX, panelTop + 148, colW, "§b📡 Подсветка команд (5с)", TestActionC2SPacket.TEST_TEAM_REVEAL);
        addTestBtn(rightX, panelTop + 148, colW, "§e📦 Сброс ящика Loadout", TestActionC2SPacket.TEST_LOADOUT_CRATE);

        addTestBtn(leftX, panelTop + 178, colW, "§7📍 Своя арена ГУЛАГа здесь", TestActionC2SPacket.TEST_SET_CUSTOM_GULAG);
        addTestBtn(rightX, panelTop + 178, colW, "§7↺ Авто-арена ГУЛАГа", TestActionC2SPacket.TEST_RESET_AUTO_GULAG);

        // Кнопка экстренной остановки всех тестов с возвратом лута
        this.addRenderableWidget(Button.builder(Component.literal("§c■ ОСТАНОВИТЬ ВСЕ ТЕСТЫ / ВЕРНУТЬ ЛУТ"), b -> {
            ModMessages.sendToServer(new TestActionC2SPacket(TestActionC2SPacket.TEST_STOP_ALL));
            this.onClose();
        }).bounds(leftX, panelTop + 208, panelW - 28, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(panelLeft + panelW / 2 - 50, panelTop + 236, 100, 18).build());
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
        g.drawCenteredString(this.font, "§b[WARZONE LAB] §fТЕСТ КАТ-СЦЕН И МЕХАНИК", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        g.drawString(this.font, "§eКАТ-СЦЕНЫ:", panelLeft + 16, panelTop + 29, 0xFFFFFF);
        g.drawString(this.font, "§dГУЛАГ И МЕХАНИКИ:", panelLeft + 204, panelTop + 29, 0xFFFFFF);
        g.drawString(this.font, "§7ДОПОЛНИТЕЛЬНО И АРЕНА ГУЛАГА:", panelLeft + 16, panelTop + 137, 0xAAAAAA);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
