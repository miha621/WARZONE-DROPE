package com.warzone.drop.client;

import com.warzone.drop.data.TeamManager;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.TeamActionC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Вкладка «Команды» Командного компьютера:
 * - Выбор размера команды: 1 (Соло), 2 (Дуо), 3 (Трио), 4 (Квартет).
 * - Выбор любой из 10 команд (#1 .. #10), выход в Соло, авто-распределение всех игроков.
 * - Дружественный огонь вкл/выкл + кнопка теста катсцены Вертолёта победы!
 */
public class TeamControlScreen extends Screen {
    private final BlockPos origin;
    private int panelLeft, panelTop, panelW = 420, panelH = 258;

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
        int bw = 92;
        for (int i = 0; i < 4; i++) {
            final int sz = i + 1;
            this.addRenderableWidget(Button.builder(Component.literal(modes[i]), b ->
                    ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_MAX_SIZE, sz)))
                    .bounds(panelLeft + 14 + i * (bw + 8), panelTop + 34, bw, 18).build());
        }

        // Сетка 10 команд (2 колонки по 5 команд)
        int colW = 190;
        for (int t = 1; t <= TeamManager.MAX_TEAMS; t++) {
            final int teamId = t;
            int col = (t - 1) / 5;
            int row = (t - 1) % 5;
            int bx = panelLeft + 14 + col * (colW + 12);
            int by = panelTop + 66 + row * 22;
            String color = TeamManager.TEAM_FORMATS[teamId].toString();
            this.addRenderableWidget(Button.builder(Component.literal(color + "Вступить в Команду #" + teamId), b ->
                    ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_JOIN_TEAM, teamId)))
                    .bounds(bx, by, colW, 19).build());
        }

        // Нижний ряд управления
        this.addRenderableWidget(Button.builder(Component.literal("§aАвто-разделение"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_AUTO_ASSIGN, 0)))
                .bounds(panelLeft + 14, panelTop + 184, 126, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§7Выйти (Соло)"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_JOIN_TEAM, 0)))
                .bounds(panelLeft + 146, panelTop + 184, 126, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§eОгонь по своим"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_TOGGLE_FF, 0)))
                .bounds(panelLeft + 278, panelTop + 184, 128, 18).build());

        // Вкладки к Высадке, Зоне + Тест вертолёта эвакуации
        this.addRenderableWidget(Button.builder(Component.literal("§e✈ Высадка C-130"), b ->
                Minecraft.getInstance().setScreen(new FlightControlScreen(origin)))
                .bounds(panelLeft + 14, panelTop + 210, 126, 19).build());

        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Газовая зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(origin)))
                .bounds(panelLeft + 146, panelTop + 210, 126, 19).build());

        this.addRenderableWidget(Button.builder(Component.literal("§6★ Тест Вертолёта"), b -> {
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_TEST_EXTRACTION, 0));
            this.onClose();
        }).bounds(panelLeft + 278, panelTop + 210, 128, 19).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(panelLeft + panelW / 2 - 50, panelTop + 234, 100, 17).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0B1218);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38C8FF);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF102430);
        g.drawCenteredString(this.font, "§b★ КОМАНДЫ WARZONE (ДО 10 КОМАНД ПО 1–4 ИГРОКА)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        Minecraft mc = Minecraft.getInstance();
        int myTeam = mc.player != null ? ClientDropState.getPlayerTeam(mc.player.getUUID()) : 0;
        String myStr = myTeam > 0 ? (TeamManager.TEAM_FORMATS[myTeam] + "Команда #" + myTeam) : "§7Соло (без команды)";
        String ffStr = ClientDropState.friendlyFire ? "§cВКЛ" : "§aВЫКЛ";

        g.drawCenteredString(this.font,
                String.format("§7Макс. в команде: §e%d чел.  §7|  Вы: %s  §7|  Огонь по своим: %s",
                        ClientDropState.maxTeamSize, myStr, ffStr),
                panelLeft + panelW / 2, panelTop + 55, 0xFFFFFF);

        // Показываем счётчик игроков справа на кнопке каждой команды
        int[] counts = new int[TeamManager.MAX_TEAMS + 1];
        for (Map.Entry<UUID, Integer> e : ClientDropState.PLAYER_TEAMS.entrySet()) {
            int t = e.getValue();
            if (t >= 1 && t <= TeamManager.MAX_TEAMS) counts[t]++;
        }

        super.render(g, mouseX, mouseY, partialTick);

        int colW = 190;
        for (int t = 1; t <= TeamManager.MAX_TEAMS; t++) {
            int col = (t - 1) / 5;
            int row = (t - 1) % 5;
            int bx = panelLeft + 14 + col * (colW + 12);
            int by = panelTop + 66 + row * 22;
            String cnt = String.format("§f[%d/%d]", counts[t], ClientDropState.maxTeamSize);
            g.drawString(this.font, cnt, bx + colW - 30, by + 6, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
