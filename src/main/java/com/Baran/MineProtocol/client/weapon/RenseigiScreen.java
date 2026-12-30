package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.ClientQuestData;
import com.Baran.MineProtocol.client.QuestUi;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.RenseigiActionPacket;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import com.Baran.MineProtocol.weapon.PlugItem;
import com.Baran.MineProtocol.weapon.WeaponData;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponForge;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponRecipe;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// 転球練成儀の画面。タブは「武器を作る」「プラグ」「交換」の3つ
public class RenseigiScreen extends Screen {

    private static final int PANEL_W = 340, PANEL_H = 232;
    private static final int LIST_W = 140, ROW_H = 17, LIST_Y = 46, PLUG_ROWS = 10;
    private static final int TAB_W = 56;

    private final BlockPos pos;
    private int tab;    // 0：武器を作る、1：プラグ、2：交換
    private final List<Integer> picked = new ArrayList<>();    // 交換に出すプラグの、持ち物の番号（2つまで）
    private WeaponSeries selected = WeaponSeries.ADVENTURERS;
    private WeaponKind kind = WeaponKind.SWORD;
    private int scroll;
    private int left, top;
    private QuestUi.QuestButton craftButton, exchangeButton;

    public RenseigiScreen(BlockPos pos) {
        super(Component.translatable("block.mineprotocol.tenkyu_renseigi"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        craftButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 98, top + PANEL_H - 24, 90, 18,
                Component.translatable("weapon.mineprotocol.ui.craft"),
                b -> send(RenseigiActionPacket.Action.CRAFT, kind.ordinal(), selected.ordinal())));
        exchangeButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 98, top + PANEL_H - 24, 90, 18,
                Component.translatable("weapon.mineprotocol.ui.exchange"), b -> {
            send(RenseigiActionPacket.Action.EXCHANGE, picked.get(0), picked.get(1));
            picked.clear();
            updateButton();
        }));
        updateButton();
    }

    private void open(int next) {
        tab = next;
        scroll = 0;
        picked.clear();
        updateButton();
    }

    private void send(RenseigiActionPacket.Action action, int a, int b) {
        ModNetwork.CHANNEL.sendToServer(new RenseigiActionPacket(action, pos, a, b));
    }

    private int have(ItemStack wanted) {
        int n = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) if (stack.is(wanted.getItem())) n += stack.getCount();
        return n;
    }

    private void updateButton() {
        WeaponRecipe recipe = ClientWeaponData.recipe(selected);
        exchangeButton.visible = tab == 2;
        exchangeButton.active = tab == 2 && picked.size() == 2;
        craftButton.visible = tab == 0;
        craftButton.active = tab == 0 && recipe != null && ClientQuestData.rank() >= recipe.rank()
                && recipe.ingredients().stream().allMatch(s -> have(s) >= s.getCount());
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !WeaponForge.isNear(minecraft.player, pos)) {
            onClose();
            return;
        }
        scroll = Math.max(0, Math.min(scroll, plugSlots().size() - PLUG_ROWS));
        // 選んだあとに持ち物が変わったら、選び直してもらう
        var items = minecraft.player.getInventory().items;
        if (picked.stream().anyMatch(i -> !WeaponForge.isComposite(items.get(i)))
                || picked.size() == 2 && (!WeaponForge.canExchange(items.get(picked.get(0)), items.get(picked.get(1))) || picked.get(0).equals(picked.get(1)) && items.get(picked.get(0)).getCount() < 2)) picked.clear();
        updateButton();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // 持ち物の中でプラグが入っている番号（交換のタブでは複合プラグだけ）
    private List<Integer> plugSlots() {
        List<Integer> slots = new ArrayList<>();
        var items = minecraft.player.getInventory().items;
        for (int i = 0; i < items.size(); i++) {
            if (tab == 2 ? WeaponForge.isComposite(items.get(i)) : items.get(i).getItem() instanceof PlugItem) slots.add(i);
        }
        return slots;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        QuestUi.drawPanel(g, font, left, top, PANEL_W, PANEL_H, title);
        QuestUi.drawCatPattern(g, left, top + 22, PANEL_W, PANEL_H - 22);
        Component rank = Component.translatable("quest.mineprotocol.ui.rank_short", ClientQuestData.rank());
        g.drawString(font, rank, left + PANEL_W - 16 - font.width(rank), top + 6, QuestUi.GOLD, true);
        QuestUi.drawTab(g, font, left + 6, top + 26, TAB_W, Component.translatable("weapon.mineprotocol.ui.tab_craft"), tab == 0, false, QuestUi.GOLD);
        QuestUi.drawTab(g, font, left + 8 + TAB_W, top + 26, TAB_W, Component.translatable("weapon.mineprotocol.ui.tab_plug"), tab == 1, false, QuestUi.GOLD);
        QuestUi.drawTab(g, font, left + 10 + TAB_W * 2, top + 26, TAB_W, Component.translatable("weapon.mineprotocol.ui.tab_exchange"), tab == 2, false, QuestUi.GOLD);

        ItemStack hovered = tab == 2 ? renderExchange(g, mouseX, mouseY) : tab == 1 ? renderPlugs(g, mouseX, mouseY) : renderCraft(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- 武器を作る ----------

    private int kindX(WeaponKind k) {
        return left + 16 + TAB_W * 3 + k.ordinal() * 21;
    }

    private ItemStack renderCraft(GuiGraphics g, int mouseX, int mouseY) {
        int listX = left + 6, listY = top + LIST_Y;
        ItemStack hovered = ItemStack.EMPTY;
        // 武器種を選ぶボタン
        for (WeaponKind k : WeaponKind.values()) {
            int kx = kindX(k), ky = top + 25;
            g.fill(kx, ky, kx + 20, ky + 18, k == kind ? 0xF04A3A5E : 0xC0201A28);
            g.fill(kx, ky + 17, kx + 20, ky + 18, k == kind ? QuestUi.GOLD : 0x60E6C36A);
            g.renderItem(new ItemStack(WeaponDefs.weapon(k, selected)), kx + 2, ky);
            if (inside(mouseX, mouseY, kx, ky, 20, 18)) hovered = new ItemStack(WeaponDefs.weapon(k, selected));
        }
        g.fill(listX - 1, listY - 1, listX + LIST_W + 1, listY + WeaponSeries.values().length * ROW_H, 0x50000000);
        for (WeaponSeries series : WeaponSeries.values()) {
            int y = listY + series.ordinal() * ROW_H;
            WeaponRecipe recipe = ClientWeaponData.recipe(series);
            boolean can = recipe != null && ClientQuestData.rank() >= recipe.rank();
            ItemStack stack = new ItemStack(WeaponDefs.weapon(kind, series));
            QuestUi.drawRow(g, font, listX, y, LIST_W, ROW_H - 1, "", can ? series.color : 0xFF555555, series == selected,
                    inside(mouseX, mouseY, listX, y, LIST_W, ROW_H - 1), QuestUi.TEXT);
            g.renderItem(stack, listX + 4, y);
            g.drawString(font, QuestUi.fit(font, stack.getItem().getDescription().getString(), LIST_W - 26), listX + 22, y + 4,
                    can ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
        }

        int x = left + LIST_W + 18, y = top + LIST_Y, w = PANEL_W - LIST_W - 26;
        ItemStack result = new ItemStack(WeaponDefs.weapon(kind, selected));
        g.fill(x - 1, y - 1, x + 17, y + 17, 0x60000000);
        g.renderItem(result, x, y);
        g.drawString(font, QuestUi.fit(font, result.getItem().getDescription().getString(), w - 22), x + 22, y + 1, QuestUi.GOLD, true);
        g.drawString(font, selected.displayName(), x + 22, y + 11, QuestUi.TEXT_DIM, false);
        y += 24;
        g.drawString(font, Component.translatable("weapon.mineprotocol.ui.attack", String.valueOf(kind.attack(selected))), x, y, QuestUi.TEXT, false);
        g.drawString(font, Component.translatable("weapon.mineprotocol.tooltip.element", selected.element.displayName()), x + 80, y, QuestUi.TEXT, false);
        y += 12;
        g.drawString(font, Component.translatable("weapon.mineprotocol.ui.odds"), x, y, QuestUi.HEADER, false);
        y += 10;
        g.drawString(font, "◆40%  ◆◆35%", x, y, QuestUi.TEXT, false);
        y += 10;
        g.drawString(font, "◆◆◆20%  ◆◆◆◆5%", x, y, QuestUi.TEXT, false);
        y += 14;

        WeaponRecipe recipe = ClientWeaponData.recipe(selected);
        if (recipe != null) {
            if (ClientQuestData.rank() < recipe.rank()) {
                g.drawString(font, Component.translatable("imagine.mineprotocol.lab.need_rank", recipe.rank()), x, y, 0xFFFF7070, false);
                y += 12;
            }
            g.drawString(font, Component.translatable("imagine.mineprotocol.lab.materials"), x, y, QuestUi.HEADER, false);
            y += 11;
            int ix = x;
            for (ItemStack need : recipe.ingredients()) {
                if (ix + 34 > x + w) {
                    ix = x;
                    y += 28;
                }
                g.fill(ix - 1, y - 1, ix + 17, y + 17, 0x60000000);
                g.renderItem(need, ix, y);
                int have = have(need);
                String text = have + "/" + need.getCount();
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, text, ix + 8 - font.width(text) / 2, y + 17, have >= need.getCount() ? QuestUi.READY : 0xFFFF7070, true);
                g.pose().popPose();
                if (inside(mouseX, mouseY, ix, y, 16, 16)) hovered = need;
                ix += 40;
            }
        }
        g.drawString(font, Component.translatable("weapon.mineprotocol.ui.pity", WeaponForge.PITY - ClientWeaponData.pity(selected)),
                left + 7, top + PANEL_H - 12, QuestUi.GOLD, false);
        return hovered;
    }

    // ---------- プラグ ----------

    private ItemStack renderPlugs(GuiGraphics g, int mouseX, int mouseY) {
        int listX = left + 6, listY = top + LIST_Y;
        ItemStack weapon = WeaponForge.hotbarWeapon(minecraft.player), hovered = ItemStack.EMPTY;
        List<Integer> slots = plugSlots();
        g.fill(listX - 1, listY - 1, listX + LIST_W + 1, listY + PLUG_ROWS * ROW_H, 0x50000000);
        if (slots.isEmpty()) g.drawString(font, Component.translatable("weapon.mineprotocol.ui.no_plug"), listX + 6, listY + 6, QuestUi.TEXT_DIM, false);
        for (int i = 0; i < PLUG_ROWS && scroll + i < slots.size(); i++) {
            ItemStack plug = minecraft.player.getInventory().items.get(slots.get(scroll + i));
            int y = listY + i * ROW_H;
            PlugItem item = (PlugItem) plug.getItem();
            boolean can = !weapon.isEmpty() && WeaponForge.hasPaste(minecraft.player) && WeaponData.canAttach(weapon, item.type(), PlugItem.grade(plug));
            boolean over = inside(mouseX, mouseY, listX, y, LIST_W, ROW_H - 1);
            QuestUi.drawRow(g, font, listX, y, LIST_W, ROW_H - 1, "", 0xFF000000 | item.type().color, false, over && can, QuestUi.TEXT);
            g.renderItem(plug, listX + 4, y);
            g.renderItemDecorations(font, plug, listX + 4, y);
            g.drawString(font, QuestUi.fit(font, PlugItem.shortName(item.type(), PlugItem.grade(plug)).getString(), LIST_W - 28), listX + 24, y + 4, can ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
            if (over) hovered = plug;
        }

        // プラグを1つ着けるたびに1個使うユニオンペーストの残り
        g.renderItem(new ItemStack(MineProtocolItems.UNION_PASTE.get()), listX, top + PANEL_H - 17);
        g.drawString(font, Component.translatable("weapon.mineprotocol.ui.paste", WeaponForge.pasteCount(minecraft.player)), listX + 19, top + PANEL_H - 12,
                WeaponForge.hasPaste(minecraft.player) ? QuestUi.TEXT : 0xFFFF7070, false);

        int x = left + LIST_W + 18, y = top + LIST_Y, w = PANEL_W - LIST_W - 26;
        if (weapon.isEmpty()) {
            for (var line : font.split(Component.translatable("weapon.mineprotocol.ui.no_weapon"), w)) {
                g.drawString(font, line, x, y, QuestUi.TEXT_DIM, false);
                y += 11;
            }
            return hovered;
        }
        g.fill(x - 1, y - 1, x + 17, y + 17, 0x60000000);
        g.renderItem(weapon, x, y);
        if (inside(mouseX, mouseY, x, y, 16, 16)) hovered = weapon;
        g.drawString(font, QuestUi.fit(font, weapon.getHoverName().getString(), w - 22), x + 22, y + 1, QuestUi.GOLD, true);
        int sockets = WeaponData.sockets(weapon), used = WeaponData.usedSockets(weapon);
        g.drawString(font, Component.translatable("weapon.mineprotocol.ui.sockets", used, sockets), x + 22, y + 11, QuestUi.TEXT_DIM, false);

        List<WeaponData.Plug> plugs = WeaponData.plugs(weapon);
        int rowY = plugRowY();
        for (int i = 0; i < plugs.size(); i++) {
            WeaponData.Plug plug = plugs.get(i);
            ItemStack stack = PlugItem.create(plug.type(), plug.grade());
            boolean over = inside(mouseX, mouseY, x, rowY, w, 19);
            QuestUi.drawRow(g, font, x, rowY, w, 19, "", 0xFF000000 | plug.type().color, false, over, QuestUi.TEXT);
            g.renderItem(stack, x + 4, rowY + 1);
            g.drawString(font, QuestUi.fit(font, PlugItem.shortName(plug.type(), plug.grade()).getString(), w - 28), x + 24, rowY + 5, QuestUi.TEXT, false);
            if (over) hovered = stack;
            rowY += 21;
        }
        for (int i = used; i < sockets; i++) {
            g.drawString(font, Component.literal("◇ ").append(Component.translatable("weapon.mineprotocol.ui.empty")), x + 6, rowY + 5, QuestUi.TEXT_DIM, false);
            rowY += 14;
        }
        int hintY = top + PANEL_H - 36;
        for (var line : font.split(Component.translatable("weapon.mineprotocol.ui.plug_hint"), w)) {
            g.drawString(font, line, x, hintY, QuestUi.TEXT_DIM, false);
            hintY += 10;
        }
        return hovered;
    }

    // ---------- 交換：同じGの複合プラグ2つを、虎の巻1冊に ----------

    private int pickX(int i) {
        return left + LIST_W + 34 + i * 34;
    }

    private void pick(int slot) {
        var items = minecraft.player.getInventory().items;
        if (picked.size() == 2) picked.clear();
        // 同じ番号をもう一度押したとき、1つしかなければ選ぶのをやめる
        if (picked.contains(slot) && items.get(slot).getCount() < 2) picked.clear();
        // Gがちがうものを押したら、そちらから選び直す
        else {
            if (!picked.isEmpty() && !WeaponForge.canExchange(items.get(picked.get(0)), items.get(slot))) picked.clear();
            picked.add(slot);
        }
        updateButton();
    }

    private ItemStack renderExchange(GuiGraphics g, int mouseX, int mouseY) {
        int listX = left + 6, listY = top + LIST_Y;
        ItemStack hovered = ItemStack.EMPTY;
        var items = minecraft.player.getInventory().items;
        List<Integer> slots = plugSlots();
        g.fill(listX - 1, listY - 1, listX + LIST_W + 1, listY + PLUG_ROWS * ROW_H, 0x50000000);
        if (slots.isEmpty()) g.drawString(font, Component.translatable("weapon.mineprotocol.ui.no_composite"), listX + 6, listY + 6, QuestUi.TEXT_DIM, false);
        for (int i = 0; i < PLUG_ROWS && scroll + i < slots.size(); i++) {
            int slot = slots.get(scroll + i), y = listY + i * ROW_H;
            ItemStack plug = items.get(slot);
            PlugItem item = (PlugItem) plug.getItem();
            boolean over = inside(mouseX, mouseY, listX, y, LIST_W, ROW_H - 1);
            // 1つ目と違うGのものは暗くする
            boolean match = picked.size() != 1 || WeaponForge.canExchange(items.get(picked.get(0)), plug);
            QuestUi.drawRow(g, font, listX, y, LIST_W, ROW_H - 1, "", 0xFF000000 | item.type().color, picked.contains(slot), over, QuestUi.TEXT);
            g.renderItem(plug, listX + 4, y);
            g.renderItemDecorations(font, plug, listX + 4, y);
            g.drawString(font, QuestUi.fit(font, PlugItem.shortName(item.type(), PlugItem.grade(plug)).getString(), LIST_W - 28), listX + 24, y + 4, match ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
            if (over) hovered = plug;
        }

        int x = left + LIST_W + 18, y = top + LIST_Y, w = PANEL_W - LIST_W - 26;
        for (var line : font.split(Component.translatable("weapon.mineprotocol.ui.exchange_hint"), w)) {
            g.drawString(font, line, x, y, QuestUi.TEXT, false);
            y += 11;
        }
        y = top + LIST_Y + 43;
        for (int i = 0; i < 2; i++) {
            int px = pickX(i);
            g.fill(px - 3, y - 3, px + 19, y + 19, QuestUi.GOLD_DARK);
            g.fill(px - 2, y - 2, px + 18, y + 18, 0xFF201A28);
            if (i >= picked.size()) continue;
            ItemStack plug = items.get(picked.get(i));
            g.renderItem(plug, px, y);
            if (inside(mouseX, mouseY, px, y, 16, 16)) hovered = plug;
        }
        g.drawString(font, "+", pickX(0) + 23, y + 4, QuestUi.TEXT, false);
        g.drawString(font, "→", pickX(1) + 24, y + 4, QuestUi.GOLD, false);
        if (!picked.isEmpty()) {
            ItemStack result = WeaponForge.exchangeResult(PlugItem.grade(items.get(picked.get(0))));
            g.renderItem(result, pickX(1) + 40, y);
            if (inside(mouseX, mouseY, pickX(1) + 40, y, 16, 16)) hovered = result;
        }
        y += 30;
        for (String key : new String[]{"weapon.mineprotocol.ui.exchange_low", "weapon.mineprotocol.ui.exchange_high"}) {
            g.drawString(font, Component.translatable(key), x, y, QuestUi.HEADER, false);
            y += 12;
        }
        return hovered;
    }

    private int plugRowY() {
        return top + LIST_Y + 26;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (inside(mouseX, mouseY, left + 6, top + 26, TAB_W, 16)) {
            open(0);
            return true;
        }
        if (inside(mouseX, mouseY, left + 8 + TAB_W, top + 26, TAB_W, 16)) {
            open(1);
            return true;
        }
        if (inside(mouseX, mouseY, left + 10 + TAB_W * 2, top + 26, TAB_W, 16)) {
            open(2);
            return true;
        }
        if (tab == 2) {
            List<Integer> slots = plugSlots();
            int row = (int) Math.floor((mouseY - top - LIST_Y) / ROW_H);
            if (inside(mouseX, mouseY, left + 6, top + LIST_Y, LIST_W, PLUG_ROWS * ROW_H) && scroll + row < slots.size()) {
                pick(slots.get(scroll + row));
                return true;
            }
            for (int i = 0; i < picked.size(); i++) {
                if (inside(mouseX, mouseY, pickX(i) - 3, top + LIST_Y + 40, 22, 22)) {
                    picked.remove(i);
                    updateButton();
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (tab == 0) {
            for (WeaponKind k : WeaponKind.values()) {
                if (!inside(mouseX, mouseY, kindX(k), top + 25, 20, 18)) continue;
                kind = k;
                updateButton();
                return true;
            }
        }
        int listX = left + 6, listY = top + LIST_Y;
        if (inside(mouseX, mouseY, listX, listY, LIST_W, 10 * ROW_H)) {
            int index = (int) ((mouseY - listY) / ROW_H);
            if (tab == 0) {
                if (index < WeaponSeries.values().length) selected = WeaponSeries.values()[index];
                updateButton();
            } else {
                List<Integer> slots = plugSlots();
                if (scroll + index < slots.size()) send(RenseigiActionPacket.Action.ATTACH, slots.get(scroll + index), 0);
            }
            return true;
        }
        if (tab == 1) {
            ItemStack weapon = WeaponForge.hotbarWeapon(minecraft.player);
            int x = left + LIST_W + 18, w = PANEL_W - LIST_W - 26;
            for (int i = 0; i < WeaponData.plugs(weapon).size(); i++) {
                if (inside(mouseX, mouseY, x, plugRowY() + i * 21, w, 19)) {
                    send(RenseigiActionPacket.Action.DETACH, i, 0);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (tab != 0) scroll = Math.max(0, Math.min(scroll - (int) Math.signum(delta), plugSlots().size() - PLUG_ROWS));
        return true;
    }
}
