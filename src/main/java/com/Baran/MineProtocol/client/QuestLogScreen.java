package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.QuestActionPacket;
import com.Baran.MineProtocol.quest.PlayerQuestData;
import com.Baran.MineProtocol.quest.QuestDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// 受注中の依頼の一覧（Iキー）。上に冒険者ランク、左のチェックで左上に表示する依頼を選ぶ
public class QuestLogScreen extends Screen {

    private static final int PANEL_W = 340;
    private static final int PANEL_H = 240;
    private static final int LIST_W = 140;
    private static final int ROW_H = 17;
    private static final int VISIBLE_ROWS = 9;
    private static final int LIST_Y = 58;
    private static final ResourceLocation NONE = new ResourceLocation("mineprotocol", "none");

    private List<ResourceLocation> rows = List.of();
    private ResourceLocation selected;
    private boolean confirmAbandon;
    private int scroll;
    private int left, top;
    private QuestUi.QuestButton hudButton, abandonButton;

    public QuestLogScreen() {
        super(Component.translatable("quest.mineprotocol.ui.log"));
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        hudButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 104, top + 3, 88, 14, Component.empty(),
                b -> ModNetwork.CHANNEL.sendToServer(
                        new QuestActionPacket(QuestActionPacket.Action.HUD, NONE, 0, !ClientQuestData.hudHidden()))));
        abandonButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 98, top + PANEL_H - 24, 90, 18,
                Component.empty(), b -> onAbandon()));
        refresh();
    }

    private void refresh() {
        rows = ClientQuestData.acceptedIds();
        if (selected == null || !rows.contains(selected)) {
            selected = rows.isEmpty() ? null : rows.get(0);
            confirmAbandon = false;
        }
        scroll = Math.max(0, Math.min(scroll, rows.size() - VISIBLE_ROWS));
        hudButton.setMessage(Component.translatable(ClientQuestData.hudHidden()
                ? "quest.mineprotocol.ui.hud_off" : "quest.mineprotocol.ui.hud_on"));
        abandonButton.visible = selected != null;
        abandonButton.setMessage(Component.translatable(confirmAbandon
                ? "quest.mineprotocol.ui.abandon_confirm" : "quest.mineprotocol.ui.abandon"));
    }

    // 破棄はうっかり押さないように2回押しで確定
    private void onAbandon() {
        if (selected == null) return;
        if (!confirmAbandon) {
            confirmAbandon = true;
        } else {
            ModNetwork.CHANNEL.sendToServer(new QuestActionPacket(QuestActionPacket.Action.ABANDON, selected, 0, false));
            confirmAbandon = false;
        }
        refresh();
    }

    @Override
    public void tick() {
        refresh();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyBindings.QUEST_LOG.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void renderRank(GuiGraphics g) {
        int x = left + 6, y = top + 26, w = PANEL_W - 12;
        g.fillGradient(x, y, x + w, y + 26, 0x60E6C36A, 0x20E6C36A);
        g.fill(x, y + 25, x + w, y + 26, QuestUi.GOLD_DARK);

        g.drawString(font, Component.translatable("quest.mineprotocol.ui.rank_title"), x + 6, y + 4, QuestUi.TEXT_DIM, false);
        g.pose().pushPose();
        g.pose().translate(x + 8, y + 13, 0);
        g.pose().scale(1.5F, 1.5F, 1.0F);
        g.drawString(font, "★" + ClientQuestData.rank(), 0, 0, QuestUi.GOLD, true);
        g.pose().popPose();

        int barX = x + 90, barW = w - 100;
        int rank = ClientQuestData.rank();
        Component status;
        float ratio;
        int color = 0xFF6FA8E8;
        if (rank >= PlayerQuestData.MAX_RANK) {
            status = Component.translatable("quest.mineprotocol.ui.rank_max");
            ratio = 1.0F;
            color = QuestUi.GOLD;
        } else {
            int need = ClientQuestData.clearsNeeded();
            int have = Math.min(ClientQuestData.clears(), need);
            ratio = need == 0 ? 1.0F : (float) have / need;
            if (have >= need) {
                status = Component.translatable("quest.mineprotocol.ui.rank_exam");
                color = QuestUi.READY;
            } else {
                status = Component.translatable("quest.mineprotocol.ui.rank_next", need - have, have + "/" + need);
            }
        }
        g.drawString(font, status, barX, y + 4, QuestUi.TEXT, false);
        QuestUi.drawBar(g, barX, y + 15, barW, 5, ratio, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        QuestUi.drawPanel(g, font, left, top, PANEL_W, PANEL_H, Component.translatable("quest.mineprotocol.ui.log_title",
                ClientQuestData.acceptedCount() + "/" + PlayerQuestData.MAX_ACCEPTED));
        QuestUi.drawCatPattern(g, left, top + 22, PANEL_W, PANEL_H - 22);
        renderRank(g);

        int listX = left + 6;
        int listY = top + LIST_Y;
        g.fill(listX - 1, listY - 1, listX + LIST_W + 1, listY + VISIBLE_ROWS * ROW_H, 0x50000000);
        if (rows.isEmpty()) {
            g.drawString(font, Component.translatable("quest.mineprotocol.ui.no_accepted"), listX + 6, listY + 6, QuestUi.TEXT_DIM, false);
        }
        for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
            ResourceLocation id = rows.get(scroll + i);
            QuestDefinition quest = ClientQuestData.get(id);
            int y = listY + i * ROW_H;
            boolean hovered = mouseX >= listX && mouseX < listX + LIST_W && mouseY >= y && mouseY < y + ROW_H - 1;
            int color = ClientQuestData.isDone(id) ? QuestUi.READY : QuestUi.TEXT;
            QuestUi.drawRow(g, font, listX, y, LIST_W, ROW_H - 1, "", QuestUi.categoryColor(quest.category()),
                    id.equals(selected), hovered, color);

            // チェックボックス
            int bx = listX + 5, by = y + 3;
            g.fill(bx, by, bx + 10, by + 10, QuestUi.GOLD_DARK);
            g.fill(bx + 1, by + 1, bx + 9, by + 9, 0xFF15111C);
            if (ClientQuestData.isPinned(id)) g.fill(bx + 2, by + 2, bx + 8, by + 8, QuestUi.GOLD);
            int badge = quest.category() == QuestDefinition.Category.NORMAL ? font.width("★" + quest.rank()) + 10 : 0;
            g.drawString(font, QuestUi.fit(font, quest.title(), LIST_W - 26 - badge), listX + 19, y + 4, color, false);
            QuestUi.drawRankBadge(g, font, listX + LIST_W - 2, y, ROW_H - 1, quest);
        }
        if (rows.size() > VISIBLE_ROWS) {
            int barH = VISIBLE_ROWS * ROW_H - 1;
            int thumbH = Math.max(10, barH * VISIBLE_ROWS / rows.size());
            int thumbY = listY + (barH - thumbH) * scroll / Math.max(1, rows.size() - VISIBLE_ROWS);
            g.fill(listX + LIST_W + 2, thumbY, listX + LIST_W + 4, thumbY + thumbH, QuestUi.GOLD_DARK);
        }
        g.drawString(font, Component.translatable("quest.mineprotocol.ui.pin_hint", PlayerQuestData.MAX_PINNED),
                listX, top + PANEL_H - 16, QuestUi.TEXT_DIM, false);

        ItemStack hovered = ItemStack.EMPTY;
        if (selected != null) {
            QuestDefinition quest = ClientQuestData.get(selected);
            hovered = QuestUi.drawDetail(g, font, quest, ClientQuestData.progress(selected),
                    left + LIST_W + 18, top + LIST_Y, PANEL_W - LIST_W - 26, mouseX, mouseY);
            if (ClientQuestData.isDone(selected)) {
                g.drawString(font, Component.translatable("quest.mineprotocol.ui.go_report"),
                        left + LIST_W + 18, top + PANEL_H - 38, QuestUi.READY, false);
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int listX = left + 6;
        int listY = top + LIST_Y;
        if (mouseX >= listX && mouseX < listX + LIST_W && mouseY >= listY && mouseY < listY + VISIBLE_ROWS * ROW_H) {
            int index = scroll + (int) ((mouseY - listY) / ROW_H);
            if (index < rows.size()) {
                ResourceLocation id = rows.get(index);
                if (mouseX < listX + 17) {
                    ModNetwork.CHANNEL.sendToServer(new QuestActionPacket(QuestActionPacket.Action.PIN, id, 0,
                            !ClientQuestData.isPinned(id)));
                } else {
                    if (!id.equals(selected)) confirmAbandon = false;
                    selected = id;
                }
                refresh();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(delta), rows.size() - VISIBLE_ROWS));
        return true;
    }
}
