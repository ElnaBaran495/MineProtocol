package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.ShopTradePacket;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import com.Baran.MineProtocol.shop.ShopCatalog;
import com.Baran.MineProtocol.shop.ShopEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 記念品交換所の画面。「買う」「売る」の2つのタブを切り替えて使う。
 * この画面は表示とクリックの受付だけで、実際の売り買いはサーバー（ShopLogic）が行う。
 */
public class ShopScreen extends Screen {

    // 画面の大きさとレイアウト
    private static final int PANEL_W = 276;
    private static final int PANEL_H = 214;
    private static final int ROW_H = 22;
    private static final int VISIBLE_ROWS = 6;
    private static final int BUTTON_W = 38;

    // 色（0xAARRGGBB）
    private static final int COLOR_PANEL = 0xF0202430;
    private static final int COLOR_BORDER = 0xFF6A7FB0;
    private static final int COLOR_ROW_A = 0xFF2C3142;
    private static final int COLOR_ROW_B = 0xFF262A39;
    private static final int COLOR_HEADER = 0xFF3D4A6E;
    private static final int COLOR_BUTTON = 0xFF3E7D4E;
    private static final int COLOR_BUTTON_HOVER = 0xFF54A868;
    private static final int COLOR_BUTTON_OFF = 0xFF4A4A4A;

    private final int villagerId;
    private boolean buyTab = true;
    private int scroll = 0;
    private List<Row> rows = new ArrayList<>();

    private int left, top;
    private Button buyTabButton, sellTabButton;

    // 1行分：カテゴリの見出し、または商品（entryIndex は ShopCatalog の何番目か）
    private record Row(String header, int entryIndex) {
        boolean isHeader() { return header != null; }
    }

    public ShopScreen(int villagerId) {
        super(Component.translatable("shop.mineprotocol.title"));
        this.villagerId = villagerId;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;

        buyTabButton = addRenderableWidget(Button.builder(Component.translatable("shop.mineprotocol.tab.buy"),
                b -> switchTab(true)).bounds(left + 6, top + 20, 60, 16).build());
        sellTabButton = addRenderableWidget(Button.builder(Component.translatable("shop.mineprotocol.tab.sell"),
                b -> switchTab(false)).bounds(left + 68, top + 20, 60, 16).build());
        rebuildRows();
    }

    private void switchTab(boolean buy) {
        buyTab = buy;
        scroll = 0;
        rebuildRows();
    }

    // カテゴリが変わるところに見出しの行を挟む
    private void rebuildRows() {
        rows = new ArrayList<>();
        List<ShopEntry> entries = currentEntries();
        String last = null;
        for (int i = 0; i < entries.size(); i++) {
            String category = entries.get(i).category();
            if (!category.equals(last)) {
                rows.add(new Row(category, -1));
                last = category;
            }
            rows.add(new Row(null, i));
        }
        buyTabButton.active = !buyTab;
        sellTabButton.active = buyTab;
    }

    private List<ShopEntry> currentEntries() {
        return buyTab ? ShopCatalog.buy() : ShopCatalog.sell();
    }

    private int maxScroll() {
        return Math.max(0, rows.size() - VISIBLE_ROWS);
    }

    // 村人がいなくなったり離れすぎたら閉じる
    @Override
    public void tick() {
        Entity villager = minecraft.level == null ? null : minecraft.level.getEntity(villagerId);
        if (villager == null || !villager.isAlive() || minecraft.player.distanceToSqr(villager) > 8 * 8) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ===== 描画 =====

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        // 枠と背景
        g.fill(left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, COLOR_BORDER);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, COLOR_PANEL);
        g.drawString(font, title, left + 8, top + 7, 0xFFFFE08A, false);

        renderWallet(g);

        // 一覧
        int listX = left + 6;
        int listY = top + 42;
        int listW = PANEL_W - 18;
        ItemStack hovered = ItemStack.EMPTY;

        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int rowIndex = scroll + i;
            if (rowIndex >= rows.size()) break;
            Row row = rows.get(rowIndex);
            int y = listY + i * ROW_H;

            if (row.isHeader()) {
                g.fill(listX, y, listX + listW, y + ROW_H - 2, COLOR_HEADER);
                g.drawString(font, Component.translatable("shop.mineprotocol.category." + row.header()),
                        listX + 6, y + 6, 0xFFFFFFFF, false);
                continue;
            }

            ShopEntry entry = currentEntries().get(row.entryIndex());
            g.fill(listX, y, listX + listW, y + ROW_H - 2, (rowIndex % 2 == 0) ? COLOR_ROW_A : COLOR_ROW_B);

            // 商品のアイコンと名前
            g.renderItem(entry.goods(), listX + 2, y + 2);
            g.renderItemDecorations(font, entry.goods(), listX + 2, y + 2);
            String name = font.plainSubstrByWidth(entry.goods().getHoverName().getString(), 120);
            g.drawString(font, name, listX + 22, y + 2, 0xFFFFFFFF, false);
            if (!buyTab) {
                int owned = countInInventory(entry.goods().getItem());
                g.drawString(font, Component.translatable("shop.mineprotocol.owned", owned),
                        listX + 22, y + 11, 0xFFAAAAAA, false);
            }
            if (isInside(mouseX, mouseY, listX, y, 140, ROW_H - 2)) {
                hovered = entry.goods();
            }

            // 値段（通貨のアイコン＋数）
            int priceX = listX + listW - BUTTON_W - 58;
            ItemStack currency = new ItemStack(entry.currency());
            g.renderItem(currency, priceX, y + 2);
            g.drawString(font, (buyTab ? "-" : "+") + entry.price(), priceX + 18, y + 6,
                    buyTab ? 0xFFFF9A9A : 0xFF9AFF9A, false);
            if (isInside(mouseX, mouseY, priceX, y + 2, 16, 16)) {
                hovered = currency;
            }

            // ボタン
            int bx = listX + listW - BUTTON_W - 2;
            int by = y + 2;
            boolean enabled = canTrade(entry);
            boolean hover = enabled && isInside(mouseX, mouseY, bx, by, BUTTON_W, 16);
            g.fill(bx, by, bx + BUTTON_W, by + 16, !enabled ? COLOR_BUTTON_OFF : hover ? COLOR_BUTTON_HOVER : COLOR_BUTTON);
            g.drawCenteredString(font, Component.translatable(buyTab ? "shop.mineprotocol.do_buy" : "shop.mineprotocol.do_sell"),
                    bx + BUTTON_W / 2, by + 4, enabled ? 0xFFFFFFFF : 0xFF999999);
        }

        renderScrollbar(g, listX + listW + 2, listY);

        g.drawString(font, Component.translatable(buyTab ? "shop.mineprotocol.hint.buy" : "shop.mineprotocol.hint.sell"),
                left + 8, top + PANEL_H - 14, 0xFFAAAAAA, false);

        super.render(g, mouseX, mouseY, partialTick); // タブのボタン

        if (!hovered.isEmpty()) {
            g.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    // 右上に手持ちのGC・ローズオーブ・BPポイントを表示
    private void renderWallet(GuiGraphics g) {
        Item[] currencies = {MineProtocolItems.GC.get(), MineProtocolItems.ROSE.get(), MineProtocolItems.BPP.get()};
        int x = left + PANEL_W - 8;
        for (int i = currencies.length - 1; i >= 0; i--) {
            String text = String.valueOf(countInInventory(currencies[i]));
            x -= font.width(text);
            g.drawString(font, text, x, top + 24, 0xFFFFFFFF, false);
            x -= 17;
            g.renderItem(new ItemStack(currencies[i]), x, top + 20);
            x -= 6;
        }
    }

    private void renderScrollbar(GuiGraphics g, int x, int y) {
        int trackH = VISIBLE_ROWS * ROW_H - 2;
        g.fill(x, y, x + 4, y + trackH, 0xFF15171F);
        if (maxScroll() == 0) return;
        int thumbH = Math.max(12, trackH * VISIBLE_ROWS / rows.size());
        int thumbY = y + (trackH - thumbH) * scroll / maxScroll();
        g.fill(x, thumbY, x + 4, thumbY + thumbH, 0xFF8A9BC8);
    }

    // ===== 操作 =====

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int listX = left + 6;
            int listY = top + 42;
            int listW = PANEL_W - 18;
            for (int i = 0; i < VISIBLE_ROWS; i++) {
                int rowIndex = scroll + i;
                if (rowIndex >= rows.size()) break;
                Row row = rows.get(rowIndex);
                if (row.isHeader()) continue;

                int bx = listX + listW - BUTTON_W - 2;
                int by = listY + i * ROW_H + 2;
                if (isInside(mouseX, mouseY, bx, by, BUTTON_W, 16)) {
                    ShopEntry entry = currentEntries().get(row.entryIndex());
                    if (canTrade(entry)) {
                        ModNetwork.CHANNEL.sendToServer(new ShopTradePacket(villagerId, buyTab, row.entryIndex(), hasShiftDown()));
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // ===== 補助 =====

    // 手持ちで1回分の取引ができるか（ボタンを灰色にするかどうか。最終判断はサーバー）
    private boolean canTrade(ShopEntry entry) {
        if (buyTab) {
            return countInInventory(entry.currency()) >= entry.price();
        }
        return countInInventory(entry.goods().getItem()) >= entry.goods().getCount();
    }

    private int countInInventory(Item item) {
        return minecraft.player == null ? 0 : minecraft.player.getInventory().countItem(item);
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
