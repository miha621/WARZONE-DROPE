package com.warzone.drop.client;

import com.warzone.drop.data.TeamManager;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.TeamActionC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Вкладка «Команды» Командного компьютера (v2.9.0):
 * - Размер команды (1..4), до 10 команд, настройка жизней (по умолчанию 5).
 * - НОВЫЙ раздел «Подсветка команд на всю карту (5 сек)»: вкл/выкл, любой интервал в секундах
 *   (по умолчанию 300с = 5 мин) + кнопки -30с / +30с / ОК и кнопка быстрого теста!
 */
public class TeamControlScreen extends Screen {
    private final BlockPos origin;
    private int panelLeft, panelTop, panelW = 432, panelH = 274;
    private EditBox revealSecBox;

    public TeamControlScreen(BlockPos origin) {
        super(Component.literal("Настройка команд Warzone"));
        this.origin = origin;
    }

    @Override
    protected void init() {
        super.init();
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        // Верхняя строка: размер команды 1, 2, 3, 4
        String[] modes = {"1 (Соло)", "2 (Дуо)", "3 (Трио)", "4 (Отряд)"};
        int bw = 95;
        for (int i = 0; i < 4; i++) {
            final int sz = i + 1;
            this.addRenderableWidget(Button.builder(Component.literal(modes[i]), b ->
                    ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_MAX_SIZE, sz)))
                    .bounds(panelLeft + 14 + i * (bw + 8), panelTop + 28, bw, 16).build());
        }

        // Сетка 10 команд (2 колонки по 5 команд)
        int colW = 196;
        for (int t = 1; t <= TeamManager.MAX_TEAMS; t++) {
            final int teamId = t;
            int col = (t - 1) / 5;
            int row = (t - 1) % 5;
            int bx = panelLeft + 14 + col * (colW + 12);
            int by = panelTop + 58 + row * 20;
            String color = TeamManager.TEAM_FORMATS[teamId].toString();
            this.addRenderableWidget(Button.builder(Component.literal(color + "Вступить в Команду #" + teamId), b ->
                    ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_JOIN_TEAM, teamId)))
                    .bounds(bx, by, colW, 18).build());
        }

        // Ряд 1 настроек: Авто-разделение | Выйти (Соло) | Жизни (-1 / +1)
        int row1Y = panelTop + 162;
        this.addRenderableWidget(Button.builder(Component.literal("§aАвто-разделение"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_AUTO_ASSIGN, 0)))
                .bounds(panelLeft + 14, row1Y, 118, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("§7Выйти (Соло)"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_JOIN_TEAM, 0)))
                .bounds(panelLeft + 136, row1Y, 100, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("§c-1"), b -> {
            int next = Math.max(1, ClientDropState.maxLivesPerPlayer - 1);
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_LIVES, next));
        }).bounds(panelLeft + 244, row1Y, 26, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("§a+1"), b -> {
            int next = ClientDropState.maxLivesPerPlayer + 1;
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_LIVES, next));
        }).bounds(panelLeft + 392, row1Y, 26, 17).build());

        // Ряд 2 настроек: ПОДСВЕТКА КОМАНД НА ВСЮ КАРТУ (5 СЕК) — вкл/выкл + интервал (сек) + Тест!
        int row2Y = panelTop + 195;
        this.addRenderableWidget(Button.builder(Component.literal("Подсветка"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_TOGGLE_REVEAL, 0)))
                .bounds(panelLeft + 14, row2Y, 108, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("-30с"), b -> {
            int next = Math.max(10, ClientDropState.teamRevealIntervalSec - 30);
            revealSecBox.setValue(String.valueOf(next));
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_REVEAL_INTERVAL, next));
        }).bounds(panelLeft + 128, row2Y, 34, 17).build());

        this.revealSecBox = new EditBox(this.font, panelLeft + 165, row2Y, 54, 17, Component.literal(""));
        this.revealSecBox.setMaxLength(8);
        this.revealSecBox.setValue(String.valueOf(ClientDropState.teamRevealIntervalSec));
        this.addRenderableWidget(this.revealSecBox);

        this.addRenderableWidget(Button.builder(Component.literal("+30с"), b -> {
            int next = ClientDropState.teamRevealIntervalSec + 30;
            revealSecBox.setValue(String.valueOf(next));
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_REVEAL_INTERVAL, next));
        }).bounds(panelLeft + 222, row2Y, 34, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("§aОК"), b -> applyRevealInput())
                .bounds(panelLeft + 260, row2Y, 34, 17).build());

        this.addRenderableWidget(Button.builder(Component.literal("§e★ Тест (5с)"), b -> {
            applyRevealInput();
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_TEST_REVEAL, 0));
            this.onClose();
        }).bounds(panelLeft + 298, row2Y, 120, 17).build());

        // Вкладки + Тест вертолёта
        int row3Y = panelTop + 220;
        this.addRenderableWidget(Button.builder(Component.literal("§e✈ Высадка C-130"), b ->
                Minecraft.getInstance().setScreen(new FlightControlScreen(origin)))
                .bounds(panelLeft + 14, row3Y, 130, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Газовая зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(origin)))
                .bounds(panelLeft + 150, row3Y, 130, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§6★ Тест Вертолёта"), b -> {
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_TEST_EXTRACTION, 0));
            this.onClose();
        }).bounds(panelLeft + 286, row3Y, 132, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> {
            applyRevealInput();
            this.onClose();
        }).bounds(panelLeft + panelW / 2 - 50, panelTop + 246, 100, 17).build());
    }

    private void applyRevealInput() {
        try {
            int val = Math.max(10, Integer.parseInt(revealSecBox.getValue().trim()));
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_REVEAL_INTERVAL, val));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0B1218);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38C8FF);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 21, 0xFF102430);
        g.drawCenteredString(this.font, "§b★ КОМАНДЫ, ЖИЗНИ И ПОДСВЕТКА КАРТЫ (WARZONE)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        Minecraft mc = Minecraft.getInstance();
        int myTeam = mc.player != null ? ClientDropState.getPlayerTeam(mc.player.getUUID()) : 0;
        String myStr = myTeam > 0 ? (TeamManager.TEAM_FORMATS[myTeam] + "Команда #" + myTeam) : "§7Соло";

        g.drawCenteredString(this.font,
                String.format("§7Макс: §e%d чел.  §7|  Вы: %s  §7|  §aУрон по своим: ВЫКЛ",
                        ClientDropState.maxTeamSize, myStr),
                panelLeft + panelW / 2, panelTop + 47, 0xFFFFFF);

        // Отображение жизней между -1 и +1
        int row1Y = panelTop + 162;
        g.fill(panelLeft + 272, row1Y, panelLeft + 390, row1Y + 17, 0xCC121E26);
        g.renderOutline(panelLeft + 272, row1Y, 118, 17, 0xFF42C880);
        g.drawCenteredString(this.font, "§c♥ §fЖизней: §e" + ClientDropState.maxLivesPerPlayer,
                panelLeft + 331, row1Y + 5, 0xFFFFFF);

        // Заголовок раздела подсветки команд на всю карту
        int sec = ClientDropState.teamRevealIntervalSec;
        String statusStr = ClientDropState.teamRevealEnabled ? "§aВКЛ" : "§cВЫКЛ";
        g.drawString(this.font,
                String.format("§eПодсветка команд на 5с (%s§e): §fраз в §b%d:%02d §7(%d сек)",
                        statusStr, sec / 60, sec % 60, sec),
                panelLeft + 14, panelTop + 183, 0xFFFFFF);

        int[] counts = new int[TeamManager.MAX_TEAMS + 1];
        for (Map.Entry<UUID, Integer> e : ClientDropState.PLAYER_TEAMS.entrySet()) {
            int t = e.getValue();
            if (t >= 1 && t <= TeamManager.MAX_TEAMS) counts[t]++;
        }

        super.render(g, mouseX, mouseY, partialTick);

        int colW = 196;
        for (int t = 1; t <= TeamManager.MAX_TEAMS; t++) {
            int col = (t - 1) / 5;
            int row = (t - 1) % 5;
            int bx = panelLeft + 14 + col * (colW + 12);
            int by = panelTop + 58 + row * 20;
            String cnt = String.format("§f[%d/%d]", counts[t], ClientDropState.maxTeamSize);
            g.drawString(this.font, cnt, bx + colW - 30, by + 5, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
