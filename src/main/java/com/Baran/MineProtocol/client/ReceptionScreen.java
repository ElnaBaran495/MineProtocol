package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.QuestActionPacket;
import com.Baran.MineProtocol.quest.PlayerQuestData;
import com.Baran.MineProtocol.quest.QuestDefinition;
import com.Baran.MineProtocol.quest.QuestDefinition.Category;
import com.Baran.MineProtocol.weapon.WeaponKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// 受付嬢の画面。上に種類のタブ、左に依頼の一覧、右に詳細と「受注する／報告する」ボタン
public class ReceptionScreen extends Screen {

    private static final int PANEL_W = 340;
    private static final int PANEL_H = 232;
    private static final int LIST_W = 140;
    private static final int ROW_H = 17;
    private static final int VISIBLE_ROWS = 9;
    private static final int LIST_Y = 46;
    private static final int FILTER_Y = 45;

    // タブ：チュートリアル／通常（隠しも含む）／クラス／昇格／釣り
    private static final Category[] TABS = {Category.TUTORIAL, Category.NORMAL, Category.CLASS, Category.PROMOTION, Category.FISHING};
    private static final int[] TAB_W = {78, 46, 46, 46, 46};

    // 背景の猫の模様のうち、1匹だけがボタン（下から2段目の左から4匹目）。5回押すと隠し依頼が出る
    private static final int SECRET_ROW = 8;
    private static final int SECRET_COL = 3;
    private static final int SECRET_CLICKS = 5;

    // 通常タブの絞り込み：並び順、ランク（0は全部）、系統（null は全部）、名前の検索
    private boolean sortHighFirst = true;
    private int rankFilter;
    private QuestDefinition.Kind kindFilter;
    private EditBox searchBox;
    private QuestUi.QuestButton sortButton, rankButton, kindButton;
    // クラスタブの絞り込み：武器種（null は全部）。依頼のIDの「c_武器種_」で見分ける
    private WeaponKind weaponFilter;
    private QuestUi.QuestButton weaponButton;

    private final int npcId;
    private int tab;
    private List<ResourceLocation> rows = new ArrayList<>();
    private ResourceLocation selected;
    private int scroll;
    private int catClicks;
    private int left, top;
    private QuestUi.QuestButton actionButton, abandonButton;
    private boolean confirmAbandon;
    private ResourceLocation confirmTarget;

    public ReceptionScreen(int npcId) {
        super(Component.translatable("quest.mineprotocol.ui.reception"));
        this.npcId = npcId;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        actionButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 98, top + PANEL_H - 24, 90, 18,
                Component.empty(), b -> onAction()));
        abandonButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 172, top + PANEL_H - 24, 70, 18,
                Component.empty(), b -> onAbandon()));

        int fy = top + FILTER_Y;
        sortButton = addRenderableWidget(new QuestUi.QuestButton(left + 6, fy, 56, 14, Component.empty(), b -> {
            sortHighFirst = !sortHighFirst;
            refresh();
        }));
        rankButton = addRenderableWidget(new QuestUi.QuestButton(left + 64, fy, 56, 14, Component.empty(), b -> {
            rankFilter = hasShiftDown() ? (rankFilter + PlayerQuestData.MAX_RANK) % (PlayerQuestData.MAX_RANK + 1)
                    : (rankFilter + 1) % (PlayerQuestData.MAX_RANK + 1);
            scroll = 0;
            refresh();
        }));
        kindButton = addRenderableWidget(new QuestUi.QuestButton(left + 122, fy, 56, 14, Component.empty(), b -> {
            QuestDefinition.Kind[] kinds = QuestDefinition.Kind.values();
            kindFilter = kindFilter == null ? kinds[0] : kindFilter.ordinal() + 1 < kinds.length ? kinds[kindFilter.ordinal() + 1] : null;
            scroll = 0;
            refresh();
        }));
        weaponButton = addRenderableWidget(new QuestUi.QuestButton(left + 6, fy, 80, 14, Component.empty(), b -> {
            WeaponKind[] kinds = WeaponKind.values();
            weaponFilter = weaponFilter == null ? kinds[0] : weaponFilter.ordinal() + 1 < kinds.length ? kinds[weaponFilter.ordinal() + 1] : null;
            scroll = 0;
            refresh();
        }));
        searchBox = addRenderableWidget(new EditBox(font, left + 182, fy + 1, PANEL_W - 190, 12, Component.empty()));
        searchBox.setMaxLength(30);
        searchBox.setHint(Component.translatable("quest.mineprotocol.ui.search"));
        searchBox.setResponder(text -> {
            scroll = 0;
            refresh();
        });
        refresh();
    }

    private static boolean inTab(QuestDefinition quest, Category tab) {
        Category c = quest.category();
        return c == tab || (tab == Category.NORMAL && c == Category.HIDDEN);
    }

    private List<ResourceLocation> idsFor(Category tabCategory) {
        List<ResourceLocation> ready = new ArrayList<>();
        List<ResourceLocation> available = new ArrayList<>();
        List<ResourceLocation> inProgress = new ArrayList<>();
        for (ResourceLocation id : ClientQuestData.acceptedIds()) {
            if (!inTab(ClientQuestData.get(id), tabCategory)) continue;
            if (ClientQuestData.isDone(id)) ready.add(id); else inProgress.add(id);
        }
        for (ResourceLocation id : ClientQuestData.availableIds()) {
            if (inTab(ClientQuestData.get(id), tabCategory)) available.add(id);
        }
        List<ResourceLocation> rest = new ArrayList<>(available);
        rest.addAll(inProgress);
        if (tabCategory == Category.NORMAL) {
            ready.removeIf(id -> !passesFilter(ClientQuestData.get(id)));
            rest.removeIf(id -> !passesFilter(ClientQuestData.get(id)));
            // 通常依頼はランクの高い順（または低い順）。同じランクの中は元の順番
            Comparator<ResourceLocation> byRank = Comparator.comparingInt(id -> ClientQuestData.get(id).rank());
            if (sortHighFirst) byRank = byRank.reversed();
            byRank = byRank.thenComparingInt(id -> ClientQuestData.get(id).order());
            ready.sort(byRank);
            rest.sort(byRank);
        }
        if (tabCategory == Category.CLASS && weaponFilter != null) {
            String prefix = "c_" + weaponFilter.id + "_";
            ready.removeIf(id -> !id.getPath().startsWith(prefix));
            rest.removeIf(id -> !id.getPath().startsWith(prefix));
        }
        List<ResourceLocation> list = new ArrayList<>(ready);
        list.addAll(rest);
        return list;
    }

    private boolean passesFilter(QuestDefinition quest) {
        if (rankFilter != 0 && quest.rank() != rankFilter) return false;
        if (kindFilter != null && quest.kind() != kindFilter) return false;
        String query = searchBox == null ? "" : searchBox.getValue().trim();
        return query.isEmpty() || quest.title().contains(query) || quest.flavor().contains(query);
    }

    private boolean isNormalTab() {
        return TABS[tab] == Category.NORMAL;
    }

    // 一覧の上に絞り込みのボタンがあるタブ
    private boolean hasFilter() {
        return isNormalTab() || TABS[tab] == Category.CLASS;
    }

    private int listY() {
        return top + (hasFilter() ? LIST_Y + 18 : LIST_Y);
    }

    private int visibleRows() {
        return hasFilter() ? VISIBLE_ROWS - 1 : VISIBLE_ROWS;
    }

    private boolean tabHasReady(Category tabCategory) {
        for (ResourceLocation id : ClientQuestData.acceptedIds()) {
            if (inTab(ClientQuestData.get(id), tabCategory) && ClientQuestData.isDone(id)) return true;
        }
        return false;
    }

    private void refresh() {
        boolean normal = isNormalTab();
        sortButton.visible = rankButton.visible = kindButton.visible = searchBox.visible = normal;
        weaponButton.visible = TABS[tab] == Category.CLASS;
        weaponButton.setMessage(Component.translatable(weaponFilter == null ? "quest.mineprotocol.ui.weapon_all" : "weapon.mineprotocol.kind." + weaponFilter.id));
        sortButton.setMessage(Component.translatable(sortHighFirst ? "quest.mineprotocol.ui.sort_high" : "quest.mineprotocol.ui.sort_low"));
        rankButton.setMessage(rankFilter == 0 ? Component.translatable("quest.mineprotocol.ui.filter_rank_all")
                : Component.literal("★" + rankFilter));
        kindButton.setMessage(Component.translatable(kindFilter == null ? "quest.mineprotocol.ui.kind.all"
                : "quest.mineprotocol.ui.kind." + kindFilter.name().toLowerCase()));

        rows = idsFor(TABS[tab]);
        if (selected == null || !rows.contains(selected)) selected = rows.isEmpty() ? null : rows.get(0);
        scroll = Math.max(0, Math.min(scroll, rows.size() - visibleRows()));

        // 破棄の確認は、選んでいる依頼が変わったら取り消す
        if (confirmTarget != null && !confirmTarget.equals(selected)) confirmAbandon = false;
        abandonButton.visible = selected != null && ClientQuestData.isAccepted(selected);
        abandonButton.setMessage(Component.translatable(confirmAbandon
                ? "quest.mineprotocol.ui.abandon_confirm" : "quest.mineprotocol.ui.abandon"));

        if (selected == null) {
            actionButton.visible = false;
            return;
        }
        actionButton.visible = true;
        if (ClientQuestData.isDone(selected)) {
            actionButton.setMessage(Component.translatable("quest.mineprotocol.ui.report"));
            actionButton.active = true;
        } else if (ClientQuestData.isAccepted(selected)) {
            actionButton.setMessage(Component.translatable("quest.mineprotocol.ui.in_progress"));
            actionButton.active = false;
        } else if (ClientQuestData.acceptedCount() >= PlayerQuestData.MAX_ACCEPTED) {
            actionButton.setMessage(Component.translatable("quest.mineprotocol.ui.full"));
            actionButton.active = false;
        } else {
            actionButton.setMessage(Component.translatable("quest.mineprotocol.ui.accept"));
            actionButton.active = true;
        }
    }

    private void onAction() {
        if (selected == null) return;
        QuestActionPacket.Action action = ClientQuestData.isDone(selected)
                ? QuestActionPacket.Action.REPORT : QuestActionPacket.Action.ACCEPT;
        ModNetwork.CHANNEL.sendToServer(new QuestActionPacket(action, selected, npcId, false));
    }

    // 受注中の依頼を破棄する。うっかり押さないように2回押しで確定
    private void onAbandon() {
        if (selected == null || !ClientQuestData.isAccepted(selected)) return;
        if (!confirmAbandon) {
            confirmAbandon = true;
            confirmTarget = selected;
        } else {
            ModNetwork.CHANNEL.sendToServer(new QuestActionPacket(QuestActionPacket.Action.ABANDON, selected, npcId, false));
            confirmAbandon = false;
        }
        refresh();
    }

    @Override
    public void tick() {
        Entity npc = minecraft.level == null ? null : minecraft.level.getEntity(npcId);
        if (npc == null || !npc.isAlive() || minecraft.player.distanceToSqr(npc) > 8 * 8) {
            onClose();
            return;
        }
        refresh();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int tabX(int index) {
        int x = left + 6;
        for (int i = 0; i < index; i++) x += TAB_W[i] + 2;
        return x;
    }


    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        QuestUi.drawPanel(g, font, left, top, PANEL_W, PANEL_H, title);
        QuestUi.drawCatPattern(g, left, top + 22, PANEL_W, PANEL_H - 22);

        Component rank = Component.translatable("quest.mineprotocol.ui.rank_short", ClientQuestData.rank());
        Component count = Component.translatable("quest.mineprotocol.ui.accepted_count",
                ClientQuestData.acceptedCount() + "/" + PlayerQuestData.MAX_ACCEPTED);
        g.drawString(font, rank, left + PANEL_W - 16 - font.width(rank), top + 6, QuestUi.GOLD, true);
        g.drawString(font, count, left + PANEL_W - 24 - font.width(rank) - font.width(count), top + 6, 0xFFE0D0D0, false);

        for (int i = 0; i < TABS.length; i++) {
            QuestUi.drawTab(g, font, tabX(i), top + 26, TAB_W[i],
                    Component.translatable("quest.mineprotocol.category." + TABS[i].name().toLowerCase()),
                    i == tab, tabHasReady(TABS[i]), QuestUi.categoryColor(TABS[i]));
        }

        int listX = left + 6;
        int listY = listY();
        int visibleRows = visibleRows();
        g.fill(listX - 1, listY - 1, listX + LIST_W + 1, listY + visibleRows * ROW_H, 0x50000000);
        if (rows.isEmpty()) {
            g.drawString(font, Component.translatable("quest.mineprotocol.ui.no_quest"), listX + 6, listY + 6, QuestUi.TEXT_DIM, false);
        }
        for (int i = 0; i < visibleRows && scroll + i < rows.size(); i++) {
            ResourceLocation id = rows.get(scroll + i);
            QuestDefinition quest = ClientQuestData.get(id);
            int y = listY + i * ROW_H;
            boolean hovered = mouseX >= listX && mouseX < listX + LIST_W && mouseY >= y && mouseY < y + ROW_H - 1;

            int color = QuestUi.TEXT;
            String mark = "";
            if (ClientQuestData.isDone(id)) {
                mark = "! ";
                color = QuestUi.READY;
            } else if (ClientQuestData.isAccepted(id)) {
                color = QuestUi.TEXT_DIM;
            }
            int badge = QuestUi.hasRankBadge(quest) ? font.width("★" + quest.rank()) + 10 : 0;
            QuestUi.drawRow(g, font, listX, y, LIST_W, ROW_H - 1,
                    mark + QuestUi.fit(font, quest.title(), LIST_W - 14 - badge - font.width(mark)),
                    QuestUi.categoryColor(quest.category()), id.equals(selected), hovered, color);
            QuestUi.drawRankBadge(g, font, listX + LIST_W - 2, y, ROW_H - 1, quest);
        }
        if (rows.size() > visibleRows) {
            int barH = visibleRows * ROW_H - 1;
            int thumbH = Math.max(10, barH * visibleRows / rows.size());
            int thumbY = listY + (barH - thumbH) * scroll / Math.max(1, rows.size() - visibleRows);
            g.fill(listX + LIST_W + 2, thumbY, listX + LIST_W + 4, thumbY + thumbH, QuestUi.GOLD_DARK);
        }

        ItemStack hovered = ItemStack.EMPTY;
        if (selected != null) {
            QuestDefinition quest = ClientQuestData.get(selected);
            hovered = QuestUi.drawDetail(g, font, quest, ClientQuestData.progress(selected),
                    left + LIST_W + 18, listY(), PANEL_W - LIST_W - 26, mouseX, mouseY);
        }

        super.render(g, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.length; i++) {
            int x = tabX(i);
            if (mouseX >= x && mouseX < x + TAB_W[i] && mouseY >= top + 26 && mouseY < top + 42) {
                if (tab != i) {
                    tab = i;
                    selected = null;
                    scroll = 0;
                    refresh();
                }
                return true;
            }
        }

        int listX = left + 6;
        int listY = listY();
        if (mouseX >= listX && mouseX < listX + LIST_W && mouseY >= listY && mouseY < listY + visibleRows() * ROW_H) {
            int index = scroll + (int) ((mouseY - listY) / ROW_H);
            if (index < rows.size()) {
                selected = rows.get(index);
                refresh();
                return true;
            }
        }
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        // 背景の猫はどれを押しても鳴く（どれがボタンか分からないように）。数えるのは1匹だけ
        int baseY = top + 22;
        for (int row = 0; baseY + row * 22 + 6 < top + PANEL_H; row++) {
            for (int col = 0; QuestUi.catPatternX(left, row, col) + 7 < left + PANEL_W; col++) {
                int cx = QuestUi.catPatternX(left, row, col), cy = QuestUi.catPatternY(baseY, row);
                if (mouseX >= cx - 1 && mouseX < cx + 8 && mouseY >= cy - 1 && mouseY < cy + 7) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CAT_AMBIENT,
                            0.85F + (col % 5) * 0.06F, 0.4F));
                    if (row == SECRET_ROW && col == SECRET_COL && !ClientQuestData.catUnlocked() && ++catClicks >= SECRET_CLICKS) {
                        catClicks = 0;
                        ModNetwork.CHANNEL.sendToServer(new QuestActionPacket(QuestActionPacket.Action.CAT,
                                new ResourceLocation("mineprotocol", "cat"), npcId, false));
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(delta), rows.size() - visibleRows()));
        return true;
    }
}
