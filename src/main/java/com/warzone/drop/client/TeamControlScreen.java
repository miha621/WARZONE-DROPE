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
 * Вкладка «Команды» Командного компьютера (v2.7.0):
 * - Размер команды (1..4), до 10 команд, авто-разделение.
 * - Настройка жизней на каждого игрока (по умолчанию 5; при 0 жизней -> наблюдатель за напарником!).
 * - Урон по союзникам и поломка брони от своих полностью отключены!
 */
public class TeamControlScreen extends Screen {
    private final BlockPos origin;
    private int panelLeft, panelTop, panelW = 424, panelH = 264;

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
        int bw = 93;
        for (int i = 0; i < 4; i++) {
            final int sz = i + 1;
            this.addRenderableWidget(Button.builder(Component.literal(modes[i]), b ->
                    ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_MAX_SIZE, sz)))
                    .bounds(panelLeft + 14 + i * (bw + 8), panelTop + 30, bw, 17).build());
        }

        // Сетка 10 команд (2 колонки по 5 команд)
        int colW = 192;
        for (int t = 1; t <= TeamManager.MAX_TEAMS; t++) {
            final int teamId = t;
            int col = (t - 1) / 5;
            int row = (t - 1) % 5;
            int bx = panelLeft + 14 + col * (colW + 12);
            int by = panelTop + 62 + row * 21;
            String color = TeamManager.TEAM_FORMATS[teamId].toString();
            this.addRenderableWidget(Button.builder(Component.literal(color + "Вступить в Команду #" + teamId), b ->
                    ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_JOIN_TEAM, teamId)))
                    .bounds(bx, by, colW, 18).build());
        }

        // Нижний ряд управления: Авто-разделение | Выйти (Соло) | Настройка Жизней (- / +)
        this.addRenderableWidget(Button.builder(Component.literal("§aАвто-разделение"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_AUTO_ASSIGN, 0)))
                .bounds(panelLeft + 14, panelTop + 174, 118, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§7Выйти (Соло)"), b ->
                ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_JOIN_TEAM, 0)))
                .bounds(panelLeft + 138, panelTop + 174, 100, 18).build());

        // Настройка числа жизней на игрока (- / +)
        this.addRenderableWidget(Button.builder(Component.literal("§c-1"), b -> {
            int next = Math.max(1, ClientDropState.maxLivesPerPlayer - 1);
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_LIVES, next));
        }).bounds(panelLeft + 246, panelTop + 174, 28, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§a+1"), b -> {
            int next = ClientDropState.maxLivesPerPlayer + 1;
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_SET_LIVES, next));
        }).bounds(panelLeft + 382, panelTop + 174, 28, 18).build());

        // Вкладки к Высадке, Зоне + Тест вертолёта
        this.addRenderableWidget(Button.builder(Component.literal("§e✈ Высадка C-130"), b ->
                Minecraft.getInstance().setScreen(new FlightControlScreen(origin)))
                .bounds(panelLeft + 14, panelTop + 214, 128, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§2☢ Газовая зона"), b ->
                Minecraft.getInstance().setScreen(new ZoneControlScreen(origin)))
                .bounds(panelLeft + 148, panelTop + 214, 128, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("§6★ Тест Вертолёта"), b -> {
            ModMessages.sendToServer(new TeamActionC2SPacket(TeamActionC2SPacket.ACT_TEST_EXTRACTION, 0));
            this.onClose();
        }).bounds(panelLeft + 282, panelTop + 214, 128, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(panelLeft + panelW / 2 - 50, panelTop + 238, 100, 17).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0B1218);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38C8FF);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF102430);
        g.drawCenteredString(this.font, "§b★ КОМАНДЫ И ЖИЗНИ WARZONE (ДО 10 КОМАНД ПО 1–4 ИГРОКА)", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        Minecraft mc = Minecraft.getInstance();
        int myTeam = mc.player != null ? ClientDropState.getPlayerTeam(mc.player.getUUID()) : 0;
        String myStr = myTeam > 0 ? (TeamManager.TEAM_FORMATS[myTeam] + "Команда #" + myTeam) : "§7Соло (без команды)";

        g.drawCenteredString(this.font,
                String.format("§7Макс. в команде: §e%d чел.  §7|  Вы: %s  §7|  §aУрон по своим: ВЫКЛ",
                        ClientDropState.maxTeamSize, myStr),
                panelLeft + panelW / 2, panelTop + 50, 0xFFFFFF);

        // Отображение значения жизней между кнопками -1 и +1
        g.fill(panelLeft + 276, panelTop + 174, panelLeft + 380, panelTop + 192, 0xCC121E26);
        g.renderOutline(panelLeft + 276, panelTop + 174, 104, 18, 0xFF42C880);
        g.drawCenteredString(this.font, "§c♥ §fЖизней: §e" + ClientDropState.maxLivesPerPlayer,
                panelLeft + 328, panelTop + 179, 0xFFFFFF);

        g.drawCenteredString(this.font,
                "§7При 0 жизней игрок становится наблюдателем; напарник может возродить его на Станции покупок!",
                panelLeft + panelW / 2, panelTop + 199, 0xAAAAAA);

        int[] counts = new int[TeamManager.MAX_TEAMS + 1];
        for (Map.Entry<UUID, Integer> e : ClientDropState.PLAYER_TEAMS.entrySet()) {
            int t = e.getValue();
            if (t >= 1 && t <= TeamManager.MAX_TEAMS) counts[t]++;
        }

        super.render(g, mouseX, mouseY, partialTick);

        int colW = 192;
        for (int t = 1; t <= TeamManager.MAX_TEAMS; t++) {
            int col = (t - 1) / 5;
            int row = (t - 1) % 5;
            int bx = panelLeft + 14 + col * (colW + 12);
            int by = panelTop + 62 + row * 21;
            String cnt = String.format("§f[%d/%d]", counts[t], ClientDropState.maxTeamSize);
            g.drawString(this.font, cnt, bx + colW - 30, by + 5, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
