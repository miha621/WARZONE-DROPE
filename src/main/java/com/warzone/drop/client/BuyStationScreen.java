package com.warzone.drop.client;

import com.warzone.drop.data.TeamManager;
import com.warzone.drop.data.WarzonePlayerData;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.BuyItemC2SPacket;
import com.warzone.drop.network.ModMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

/**
 * Станция покупок Warzone (v3.7.0):
 * - Показывает лимит шприцов самореанимации (макс. 3 на игрока за раунд)
 *   и лимит возрождения союзников (макс. 2 раза на команду за раунд)!
 */
public class BuyStationScreen extends Screen {
    private int panelLeft, panelTop, panelW = 352, panelH = 250;
    private Button selfReviveBtn;
    private Button buybackBtn;

    public BuyStationScreen() {
        super(Component.literal("Станция покупок Warzone"));
    }

    @Override
    protected void init() {
        super.init();
        panelLeft = (this.width - panelW) / 2;
        panelTop = (this.height - panelH) / 2;

        String[] items = {
                "Сменный фильтр (2:00)        §a$200 §7/ 1 изумр.",
                "Бронепластины ×3             §a$300 §7/ 2 изумр.",
                "Тактический противогаз       §a$400 §7/ 3 изумр.",
                "БПЛА-разведчик (25с)         §a$500 §7/ 4 изумр.",
                getSelfReviveLabel(),
                "Ящик снабжения (Loadout)     §a$800 §7/ 6 изумр.",
                getBuybackLabel()
        };

        for (int i = 0; i < items.length; i++) {
            final int id = i;
            Button btn = this.addRenderableWidget(Button.builder(Component.literal(items[i]), b ->
                    ModMessages.sendToServer(new BuyItemC2SPacket(id)))
                    .bounds(panelLeft + 14, panelTop + 44 + i * 24, panelW - 28, 20).build());
            if (i == 4) this.selfReviveBtn = btn;
            if (i == 6) this.buybackBtn = btn;
        }

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> this.onClose())
                .bounds(panelLeft + panelW / 2 - 50, panelTop + panelH - 26, 100, 18).build());
    }

    private String getSelfReviveLabel() {
        int left = ClientDropState.localSelfRevivesLeft;
        String col = left > 0 ? "§e" : "§c";
        return "3D Шприц самореанимации  §a$600 " + col + "[" + left + "/" + WarzonePlayerData.MAX_SELF_REVIVES_PER_ROUND + "]";
    }

    private String getBuybackLabel() {
        int left = ClientDropState.localBuybacksLeft;
        String col = left > 0 ? "§e" : "§c";
        return "§a✚ Возродить напарника  §e$400 " + col + "[" + left + "/" + TeamManager.MAX_TEAM_BUYBACKS + "]";
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (this.selfReviveBtn != null) this.selfReviveBtn.setMessage(Component.literal(getSelfReviveLabel()));
        if (this.buybackBtn != null) this.buybackBtn.setMessage(Component.literal(getBuybackLabel()));

        this.renderBackground(g);
        g.fill(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH, 0xEE0A131A);
        g.renderOutline(panelLeft, panelTop, panelW, panelH, 0xFF38C8F0);
        g.fill(panelLeft + 1, panelTop + 1, panelLeft + panelW - 1, panelTop + 22, 0xFF102430);
        g.drawCenteredString(this.font, "§b[WARZONE] §fСТАНЦИЯ ПОКУПОК", panelLeft + panelW / 2, panelTop + 7, 0xFFFFFF);

        Minecraft mc = Minecraft.getInstance();
        int cash = 0, emeralds = 0;
        String deadMateName = null;
        if (mc.player != null) {
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack s = mc.player.getInventory().getItem(i);
                if (s.is(ModItems.WARZONE_CASH.get())) cash += s.getCount() * 100;
                else if (s.is(Items.EMERALD)) emeralds += s.getCount();
            }
            int myTeam = ClientDropState.getPlayerTeam(mc.player.getUUID());
            if (myTeam > 0) {
                for (UUID uid : ClientDropState.ELIMINATED_SPECTATORS) {
                    if (!uid.equals(mc.player.getUUID()) && ClientDropState.getPlayerTeam(uid) == myTeam) {
                        deadMateName = ClientDropState.PLAYER_NAMES.getOrDefault(uid, "Союзник");
                        break;
                    }
                }
            }
        }
        String bal = String.format("§7Баланс: §a$%d  §7|  Изумр.: §a%d", cash, emeralds)
                + (deadMateName != null ? ("  §7|  §cВыбыл: §e" + deadMateName) : "");
        g.drawCenteredString(this.font, bal, panelLeft + panelW / 2, panelTop + 28, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
