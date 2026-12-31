package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.imagine.BImagineItem;
import com.Baran.MineProtocol.imagine.EImagineItem;
import com.Baran.MineProtocol.imagine.ImagineLab;
import com.Baran.MineProtocol.imagine.ImagineRecipe;
import com.Baran.MineProtocol.imagine.ImagineShape;
import com.Baran.MineProtocol.imagine.ImagineStats;
import com.Baran.MineProtocol.network.ImagineCraftPacket;
import com.Baran.MineProtocol.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// イマジン研究所の画面。左に作れるイマジンの一覧（形のタブつき）、右に効果・素材・★3までの回数と「作る」ボタン
public class ImagineLabScreen extends Screen {

    private static final int PANEL_W = 340;
    private static final int PANEL_H = 232;
    private static final int LIST_W = 140;
    private static final int ROW_H = 17;
    private static final int VISIBLE_ROWS = 9;
    private static final int LIST_Y = 46;
    private static final int TAB_W = 26;

    private final int npcId;
    private int tab = -1; // -1 は全部、0〜4 は形、5 はBイマジン
    private List<ImagineRecipe> rows = new ArrayList<>();
    private ImagineRecipe selected;
    private int scroll;
    private int left, top;
    private QuestUi.QuestButton craftButton;

    public ImagineLabScreen(int npcId) {
        super(Component.translatable("imagine.mineprotocol.lab.title"));
        this.npcId = npcId;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        craftButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 98, top + PANEL_H - 24, 90, 18,
                Component.translatable("imagine.mineprotocol.lab.craft"), b -> {
            if (selected != null) ModNetwork.CHANNEL.sendToServer(new ImagineCraftPacket(npcId, selected.id()));
        }));
        refresh();
    }

    private static final int B_TAB = ImagineShape.values().length;

    private static int tabOf(ImagineRecipe recipe) {
        return recipe.result() instanceof EImagineItem imagine ? imagine.shape().ordinal() : B_TAB;
    }

    // 作れるものを先に、まだ作れないもの（ランク不足）は下に灰色で並べる
    private void refresh() {
        List<ImagineRecipe> ok = new ArrayList<>();
        List<ImagineRecipe> locked = new ArrayList<>();
        for (ImagineRecipe recipe : ClientQuestData.recipes()) {
            if (tab >= 0 && tabOf(recipe) != tab) continue;
            if (ClientQuestData.canCraft(recipe)) ok.add(recipe);
            else if (!recipe.unlock()) locked.add(recipe);
        }
        rows = new ArrayList<>(ok);
        rows.addAll(locked);
        if (selected == null || !rows.contains(selected)) selected = rows.isEmpty() ? null : rows.get(0);
        scroll = Math.max(0, Math.min(scroll, rows.size() - VISIBLE_ROWS));
        craftButton.visible = selected != null;
        craftButton.active = selected != null && ClientQuestData.canCraft(selected) && hasAll(selected);
    }

    private int have(ItemStack wanted) {
        int n = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) if (stack.is(wanted.getItem())) n += stack.getCount();
        return n;
    }

    private boolean hasAll(ImagineRecipe recipe) {
        for (ItemStack need : recipe.ingredients()) if (have(need) < need.getCount()) return false;
        return true;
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
        return left + 6 + (index + 1) * (TAB_W + 2);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        QuestUi.drawPanel(g, font, left, top, PANEL_W, PANEL_H, title);
        QuestUi.drawCatPattern(g, left, top + 22, PANEL_W, PANEL_H - 22);

        Component rank = Component.translatable("quest.mineprotocol.ui.rank_short", ClientQuestData.rank());
        g.drawString(font, rank, left + PANEL_W - 16 - font.width(rank), top + 6, QuestUi.GOLD, true);

        // 形のタブ（全部＋5つの形＋Bイマジン）
        QuestUi.drawTab(g, font, left + 6, top + 26, TAB_W, Component.translatable("imagine.mineprotocol.lab.all"), tab == -1, false, QuestUi.GOLD);
        for (int i = 0; i < ImagineShape.values().length; i++) {
            int x = tabX(i);
            g.fill(x, top + 26, x + TAB_W, top + 42, i == tab ? 0xF04A3A5E : 0xC0201A28);
            g.fill(x, top + 26, x + TAB_W, top + 28, i == tab ? QuestUi.GOLD : 0x60E6C36A);
            g.blit(new net.minecraft.resources.ResourceLocation("mineprotocol", "textures/item/imagine_" + ImagineShape.values()[i].id + "_frame.png"),
                    x + 5, top + 27, 0, 0, 16, 16, 16, 16);
        }

        QuestUi.drawTab(g, font, tabX(B_TAB), top + 26, TAB_W, Component.literal("B"), tab == B_TAB, false, QuestUi.GOLD);

        int listX = left + 6, listY = top + LIST_Y;
        g.fill(listX - 1, listY - 1, listX + LIST_W + 1, listY + VISIBLE_ROWS * ROW_H, 0x50000000);
        if (rows.isEmpty()) g.drawString(font, Component.translatable("imagine.mineprotocol.lab.none"), listX + 6, listY + 6, QuestUi.TEXT_DIM, false);
        for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
            ImagineRecipe recipe = rows.get(scroll + i);
            int y = listY + i * ROW_H;
            boolean hovered = mouseX >= listX && mouseX < listX + LIST_W && mouseY >= y && mouseY < y + ROW_H - 1;
            boolean can = ClientQuestData.canCraft(recipe);
            String name = new ItemStack(recipe.result()).getItem().getDescription().getString();
            QuestUi.drawRow(g, font, listX, y, LIST_W, ROW_H - 1, "", can ? QuestUi.GOLD : 0xFF555555, recipe == selected, hovered, QuestUi.TEXT);
            g.renderItem(new ItemStack(recipe.result()), listX + 4, y);
            g.drawString(font, QuestUi.fit(font, name, LIST_W - 26), listX + 22, y + 4, can ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
        }
        if (rows.size() > VISIBLE_ROWS) {
            int barH = VISIBLE_ROWS * ROW_H - 1;
            int thumbH = Math.max(10, barH * VISIBLE_ROWS / rows.size());
            int thumbY = listY + (barH - thumbH) * scroll / Math.max(1, rows.size() - VISIBLE_ROWS);
            g.fill(listX + LIST_W + 2, thumbY, listX + LIST_W + 4, thumbY + thumbH, QuestUi.GOLD_DARK);
        }

        ItemStack hoveredItem = ItemStack.EMPTY;
        if (selected != null) hoveredItem = renderDetail(g, mouseX, mouseY);

        // 天井（選んでいるイマジンの分）。Bイマジンに★はない
        if (selected != null && selected.result() instanceof EImagineItem) {
            int remaining = ImagineLab.PITY - ClientQuestData.pity(selected.id());
            g.drawString(font, Component.translatable("imagine.mineprotocol.lab.pity", remaining), listX, top + PANEL_H - 16, QuestUi.GOLD, false);
        }

        super.render(g, mouseX, mouseY, partialTick);
        if (!hoveredItem.isEmpty()) g.renderTooltip(font, hoveredItem, mouseX, mouseY);
    }

    private ItemStack renderDetail(GuiGraphics g, int mouseX, int mouseY) {
        int x = left + LIST_W + 18, y = top + LIST_Y, w = PANEL_W - LIST_W - 26;
        ItemStack result = new ItemStack(selected.result());
        ItemStack hovered = ItemStack.EMPTY;

        g.fill(x - 1, y - 1, x + 17, y + 17, 0x60000000);
        g.renderItem(result, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) hovered = result;
        g.drawString(font, QuestUi.fit(font, result.getItem().getDescription().getString(), w - 22), x + 22, y + 1, QuestUi.GOLD, true);
        if (result.getItem() instanceof EImagineItem imagine) {
            g.drawString(font, imagine.shape().displayName(), x + 22, y + 11, QuestUi.TEXT_DIM, false);
            y += 22;
            // ★ごとの効果
            for (int star = 1; star <= EImagineItem.MAX_STAR; star++) {
                StringBuilder sb = new StringBuilder();
                for (EImagineItem.Stat stat : imagine.stats()) {
                    if (stat.value(star) == 0) continue;
                    if (sb.length() > 0) sb.append("、");
                    sb.append(ImagineStats.describe(stat, star).getString());
                }
                Component line = Component.literal("★".repeat(star) + " ").withStyle(star == 3 ? ChatFormatting.GOLD : ChatFormatting.YELLOW)
                        .append(Component.literal(sb.toString()).withStyle(ChatFormatting.WHITE));
                float scale = Math.min(1.0F, (float) w / font.width(line));
                g.pose().pushPose();
                g.pose().translate(x, y, 0);
                g.pose().scale(scale, scale, 1.0F);
                g.drawString(font, line, 0, 0, QuestUi.TEXT, false);
                g.pose().popPose();
                y += 10;
            }
        } else if (result.getItem() instanceof BImagineItem imagine) {
            g.drawString(font, imagine.typeText(), x + 22, y + 11, QuestUi.TEXT_DIM, false);
            y += 21;
            for (FormattedCharSequence line : font.split(imagine.describe(), w)) {
                g.drawString(font, line, x, y, QuestUi.TEXT, false);
                y += 9;
            }
            y += 2;
            g.drawString(font, imagine.power(), x, y, 0xFF8FB4FF, false);
            g.drawString(font, imagine.cooldownText(), x, y + 10, 0xFF8FB4FF, false);
            // アビリティは1行にまとめ、長ければ小さくする
            StringBuilder sb = new StringBuilder(imagine.abilityText().getString()).append("　");
            for (EImagineItem.Stat stat : imagine.stats()) sb.append(ImagineStats.describe(stat, 1).getString()).append(" ");
            float scale = Math.min(1.0F, (float) w / font.width(sb.toString()));
            g.pose().pushPose();
            g.pose().translate(x, y + 20, 0);
            g.pose().scale(scale, scale, 1.0F);
            g.drawString(font, sb.toString(), 0, 0, QuestUi.GOLD, false);
            g.pose().popPose();
            y += 30;
        } else {
            y += 22;
        }

        y += 4;
        if (!ClientQuestData.canCraft(selected)) {
            g.drawString(font, Component.translatable("imagine.mineprotocol.lab.need_rank", selected.rank()), x, y, 0xFFFF7070, false);
            y += 12;
        }
        g.drawString(font, Component.translatable("imagine.mineprotocol.lab.materials"), x, y, QuestUi.HEADER, false);
        y += 11;
        int ix = x;
        for (ItemStack need : selected.ingredients()) {
            if (ix + 34 > x + w) {
                ix = x;
                y += 24;
            }
            g.fill(ix - 1, y - 1, ix + 17, y + 17, 0x60000000);
            g.renderItem(need, ix, y);
            int have = have(need);
            String text = have + "/" + need.getCount();
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(font, text, ix + 8 - font.width(text) / 2, y + 17, have >= need.getCount() ? QuestUi.READY : 0xFFFF7070, true);
            g.pose().popPose();
            if (mouseX >= ix && mouseX < ix + 16 && mouseY >= y && mouseY < y + 16) hovered = need;
            ix += 36;
        }
        return hovered;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseY >= top + 26 && mouseY < top + 42) {
            if (mouseX >= left + 6 && mouseX < left + 6 + TAB_W) {
                tab = -1;
                scroll = 0;
                selected = null;
                refresh();
                return true;
            }
            for (int i = 0; i <= B_TAB; i++) {
                if (mouseX >= tabX(i) && mouseX < tabX(i) + TAB_W) {
                    tab = i;
                    scroll = 0;
                    selected = null;
                    refresh();
                    return true;
                }
            }
        }
        int listX = left + 6, listY = top + LIST_Y;
        if (mouseX >= listX && mouseX < listX + LIST_W && mouseY >= listY && mouseY < listY + VISIBLE_ROWS * ROW_H) {
            int index = scroll + (int) ((mouseY - listY) / ROW_H);
            if (index < rows.size()) {
                selected = rows.get(index);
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
