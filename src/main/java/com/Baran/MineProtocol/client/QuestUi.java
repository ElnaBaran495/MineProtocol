package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.quest.QuestDefinition;
import com.Baran.MineProtocol.quest.QuestObjective;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

// 受付嬢の画面・依頼一覧・左上の表示で共通の色と描き方
public class QuestUi {

    public static final int GOLD = 0xFFE6C36A;
    public static final int GOLD_DARK = 0xFF9C7A32;
    public static final int RED = 0xFF8A2A35;
    public static final int RED_DARK = 0xFF4E1720;
    public static final int BG_TOP = 0xF2302838;
    public static final int BG_BOTTOM = 0xF21A1622;
    public static final int ROW = 0xC0282233;
    public static final int ROW_HOVER = 0xD0372E45;
    public static final int ROW_SELECTED = 0xE04A3A5E;
    public static final int TEXT = 0xFFF2EEE6;
    public static final int TEXT_DIM = 0xFF9A93A6;
    public static final int READY = 0xFF7CFC7C;
    public static final int HEADER = 0xFFB8C8F0;

    public static int categoryColor(QuestDefinition.Category category) {
        return switch (category) {
            case TUTORIAL -> 0xFF6FCF7F;
            case NORMAL -> 0xFF6FA8E8;
            case PROMOTION -> GOLD;
            case FISHING -> 0xFF5FD3D0;
            case HIDDEN -> 0xFFE88FC0;
            case CLASS -> 0xFFE8834F;
        };
    }

    // ---------- 枠 ----------

    public static void drawPanel(GuiGraphics g, Font font, int x, int y, int w, int h, Component title) {
        g.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0x70000000);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, GOLD);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, RED_DARK);
        g.fillGradient(x, y, x + w, y + h, BG_TOP, BG_BOTTOM);
        g.fillGradient(x, y, x + w, y + 20, RED, RED_DARK);
        g.fill(x, y + 20, x + w, y + 21, GOLD);
        g.fill(x, y + 21, x + w, y + 22, GOLD_DARK);
        diamond(g, x + 8, y + 10, GOLD);
        diamond(g, x + w - 9, y + 10, GOLD);
        g.drawString(font, title, x + 16, y + 6, GOLD, true);
    }

    public static void diamond(GuiGraphics g, int cx, int cy, int color) {
        g.fill(cx - 1, cy - 2, cx + 1, cy + 2, color);
        g.fill(cx - 2, cy - 1, cx + 2, cy + 1, color);
    }

    // 7×6 ドットの猫の顔
    private static final String[] CAT = {
            "X.....X",
            "XX...XX",
            "XXXXXXX",
            "X.XXX.X",
            "XXX.XXX",
            ".XXXXX.",
    };

    public static void drawCat(GuiGraphics g, int x, int y, int color) {
        for (int row = 0; row < CAT.length; row++) {
            for (int col = 0; col < CAT[row].length(); col++) {
                if (CAT[row].charAt(col) == 'X') g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    // 背景いっぱいに薄く猫を並べる（22ドットおき、1段ごとに半分ずらす）
    public static void drawCatPattern(GuiGraphics g, int x, int y, int w, int h) {
        for (int row = 0; y + row * 22 + 6 < y + h; row++) {
            int offset = (row % 2) * 11;
            for (int col = 0; x + col * 22 + offset + 7 < x + w; col++) {
                drawCat(g, catPatternX(x, row, col), catPatternY(y, row), 0x16FFFFFF);
            }
        }
    }

    public static int catPatternX(int x, int row, int col) {
        return x + 4 + col * 22 + (row % 2) * 11;
    }

    public static int catPatternY(int y, int row) {
        return y + 4 + row * 22;
    }

    public static void drawTab(GuiGraphics g, Font font, int x, int y, int w, Component label, boolean selected,
                               boolean badge, int color) {
        g.fill(x, y, x + w, y + 16, selected ? 0xF04A3A5E : 0xC0201A28);
        g.fill(x, y, x + w, y + 2, selected ? color : (color & 0x00FFFFFF) | 0x60000000);
        int textW = font.width(label);
        g.drawString(font, label, x + (w - textW) / 2, y + 5, selected ? TEXT : TEXT_DIM, false);
        if (badge) {
            g.fill(x + w - 7, y + 3, x + w - 2, y + 8, READY);
        }
    }

    public static void drawRow(GuiGraphics g, Font font, int x, int y, int w, int h, String title, int stripe,
                               boolean selected, boolean hovered, int textColor) {
        g.fill(x, y, x + w, y + h, selected ? ROW_SELECTED : hovered ? ROW_HOVER : ROW);
        g.fill(x, y, x + 2, y + h, stripe);
        if (selected) g.fill(x + w - 2, y, x + w, y + h, GOLD);
        g.drawString(font, title, x + 7, y + (h - 8) / 2, textColor, false);
    }

    public static boolean hasRankBadge(QuestDefinition quest) {
        return quest.category() == QuestDefinition.Category.NORMAL || quest.category() == QuestDefinition.Category.CLASS;
    }

    // 通常依頼とクラス依頼の行の右端に「★3」のようにランクを出す
    public static int drawRankBadge(GuiGraphics g, Font font, int rowRight, int y, int h, QuestDefinition quest) {
        if (!hasRankBadge(quest)) return 0;
        String text = "★" + quest.rank();
        int w = font.width(text) + 6;
        int x = rowRight - 4 - w;
        g.fill(x, y + 3, x + w, y + h - 3, 0x806FA8E8);
        g.drawString(font, text, x + 3, y + (h - 8) / 2, TEXT, false);
        return w + 4;
    }

    public static void drawBar(GuiGraphics g, int x, int y, int w, int h, float ratio, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, GOLD_DARK);
        g.fill(x, y, x + w, y + h, 0xFF15111C);
        int fill = Math.round(w * Math.max(0, Math.min(1, ratio)));
        if (fill > 0) g.fillGradient(x, y, x + fill, y + h, color, (color & 0x00FFFFFF) | 0xA0000000);
    }

    // ---------- 依頼の中身 ----------

    // 「ゾンビを10体倒す　3/10」。progress が null なら進み具合は付けない
    public static MutableComponent objectiveLine(QuestObjective objective, int[] progress, int index) {
        MutableComponent line = objective.describe().copy();
        if (progress != null) {
            int value = index < progress.length ? progress[index] : 0;
            boolean done = value >= objective.count();
            if (objective.type().isFlag()) {
                line.append(Component.translatable(done ? "quest.mineprotocol.ui.flag_done" : "quest.mineprotocol.ui.flag_todo")
                        .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            } else {
                line.append(Component.literal("  " + Math.min(value, objective.count()) + "/" + objective.count())
                        .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
            }
        }
        return line;
    }

    // 右側の詳細欄を描き、報酬アイコンにマウスが乗っていればそのアイテムを返す
    public static ItemStack drawDetail(GuiGraphics g, Font font, QuestDefinition quest, int[] progress,
                                       int x, int y, int w, int mouseX, int mouseY) {
        // 種類のラベル
        Component chip = Component.translatable("quest.mineprotocol.category." + quest.category().name().toLowerCase());
        int chipW = font.width(chip) + 8;
        int color = categoryColor(quest.category());
        g.fill(x, y, x + chipW, y + 11, (color & 0x00FFFFFF) | 0x50000000);
        g.fill(x, y, x + 2, y + 11, color);
        g.drawString(font, chip, x + 5, y + 2, color, false);
        if (hasRankBadge(quest) || quest.category() == QuestDefinition.Category.PROMOTION) {
            g.drawString(font, Component.translatable("quest.mineprotocol.ui.rank_label", quest.rank()),
                    x + chipW + 6, y + 2, TEXT_DIM, false);
        }
        y += 15;

        for (FormattedCharSequence line : font.split(Component.literal(quest.title()), w)) {
            g.drawString(font, line, x, y, GOLD, true);
            y += 10;
        }
        g.fill(x, y + 1, x + w, y + 2, 0x60E6C36A);
        y += 5;
        if (!quest.flavor().isEmpty()) {
            for (FormattedCharSequence line : font.split(
                    Component.literal(quest.flavor()).withStyle(ChatFormatting.ITALIC), w)) {
                g.drawString(font, line, x, y, 0xFFC8C0B8, false);
                y += 10;
            }
        }

        y += 6;
        g.drawString(font, Component.translatable("quest.mineprotocol.ui.objective"), x, y, HEADER, false);
        y += 11;
        for (int i = 0; i < quest.objectives().size(); i++) {
            diamond(g, x + 3, y + 4, GOLD_DARK);
            for (FormattedCharSequence line : font.split(objectiveLine(quest.objectives().get(i), progress, i), w - 9)) {
                g.drawString(font, line, x + 9, y, TEXT, false);
                y += 10;
            }
        }

        y += 6;
        g.drawString(font, Component.translatable("quest.mineprotocol.ui.reward"), x, y, HEADER, false);
        y += 11;
        ItemStack hovered = ItemStack.EMPTY;
        int ix = x + 2;
        for (ItemStack reward : quest.rewards()) {
            if (ix + 18 > x + w) {
                ix = x + 2;
                y += 20;
            }
            g.fill(ix - 1, y - 1, ix + 17, y + 17, 0x60000000);
            g.renderItem(reward, ix, y);
            g.renderItemDecorations(font, reward, ix, y);
            if (mouseX >= ix && mouseX < ix + 16 && mouseY >= y && mouseY < y + 16) hovered = reward;
            ix += 21;
        }
        return hovered;
    }

    public static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, width - font.width("…")) + "…";
    }

    // 金の縁と赤のグラデーションのボタン
    public static class QuestButton extends Button {

        public QuestButton(int x, int y, int w, int h, Component message, OnPress onPress) {
            super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hover = active && isHoveredOrFocused();
            g.fill(x, y, x + w, y + h, active ? (hover ? GOLD : GOLD_DARK) : 0xFF555555);
            if (active) {
                g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, hover ? 0xFFB03A48 : RED, RED_DARK);
            } else {
                g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF2A2A2A);
            }
            Font font = net.minecraft.client.Minecraft.getInstance().font;
            int textW = font.width(getMessage());
            g.drawString(font, getMessage(), x + (w - textW) / 2, y + (h - 8) / 2, active ? TEXT : 0xFF8A8A8A, active);
        }
    }
}
