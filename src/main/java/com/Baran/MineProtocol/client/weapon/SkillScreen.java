package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.ModKeyBindings;
import com.Baran.MineProtocol.client.QuestUi;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.SkillUpgradePacket;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import com.Baran.MineProtocol.weapon.SkillGrades;
import com.Baran.MineProtocol.weapon.WeaponData;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

// スキルの説明を見る画面。武器を持っていればその武器から開き、上のボタンでほかの武器も見られる。
// スキルを押すと、段階（G1〜G4）ごとの効果を見て強化できる
public class SkillScreen extends Screen {

    private static final int PANEL_W = 340, PANEL_H = 238;
    private static final int LIST_Y = 47, ROW_H = 28;

    private WeaponKind kind = WeaponKind.SWORD;
    private WeaponSeries series = WeaponSeries.DRAGON_NAIL;
    private int left, top;
    private int detail = -1;    // 開いているスキル（0〜3）。-1 なら一覧
    private QuestUi.QuestButton upgradeButton, backButton;

    public SkillScreen(ItemStack held) {
        super(Component.translatable("skillinfo.mineprotocol.title"));
        if (held.getItem() instanceof WeaponItem weapon) {
            kind = weapon.kind();
            series = weapon.series();
        }
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        upgradeButton = addRenderableWidget(new QuestUi.QuestButton(left + PANEL_W - 128, top + PANEL_H - 25, 120, 18, Component.empty(),
                b -> ModNetwork.CHANNEL.sendToServer(new SkillUpgradePacket(kind.skills[detail]))));
        backButton = addRenderableWidget(new QuestUi.QuestButton(left + 8, top + PANEL_H - 25, 60, 18,
                Component.translatable("skillgrade.mineprotocol.back"), b -> open(-1)));
        updateButtons();
    }

    private void open(int skill) {
        detail = skill;
        updateButtons();
    }

    @Override
    public void tick() {
        updateButtons();
    }

    private int orbs() {
        int n = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) if (stack.is(MineProtocolItems.ROSE.get())) n += stack.getCount();
        return n;
    }

    private void updateButtons() {
        upgradeButton.visible = backButton.visible = detail >= 0;
        if (detail < 0) return;
        int grade = ClientWeaponData.grade(kind.skills[detail]), cost = SkillGrades.cost(grade);
        upgradeButton.setMessage(cost == 0 ? Component.translatable("skillgrade.mineprotocol.max") : Component.translatable("skillgrade.mineprotocol.upgrade", grade + 1));
        upgradeButton.active = cost > 0 && (minecraft.player.getAbilities().instabuild || orbs() >= cost);
    }

    // 段階で変わった説明があればそれを、なければ1つ前の段階の説明を使う
    private static Component text(String key, int grade) {
        for (int g = grade; g >= 2; g--) if (I18n.exists(key + ".g" + g)) return Component.translatable(key + ".g" + g);
        return Component.translatable(key);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // 強化の画面から Esc を押したら、一覧に戻る
        if (keyCode == 256 && detail >= 0) {
            open(-1);
            return true;
        }
        if (ModKeyBindings.SKILL_INFO.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private int kindX(WeaponKind k) {
        return left + 8 + k.ordinal() * 24;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        QuestUi.drawPanel(g, font, left, top, PANEL_W, PANEL_H, title);
        for (WeaponKind k : WeaponKind.values()) {
            int x = kindX(k), y = top + 25;
            g.fill(x, y, x + 22, y + 19, k == kind ? 0xF04A3A5E : 0xC0201A28);
            g.fill(x, y + 18, x + 22, y + 19, k == kind ? QuestUi.GOLD : 0x60E6C36A);
            g.renderItem(new ItemStack(WeaponDefs.weapon(k, series)), x + 3, y + 1);
        }
        g.drawString(font, Component.translatable("weapon.mineprotocol.kind." + kind.id), kindX(WeaponKind.SPEAR) + 32, top + 31, QuestUi.GOLD, true);

        if (detail >= 0) {
            renderDetail(g);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        Component hint = Component.translatable("skillinfo.mineprotocol.hint");
        g.drawString(font, hint, left + PANEL_W - 8 - font.width(hint), top + 31, QuestUi.TEXT_DIM, false);
        for (int i = 0; i < 6; i++) row(g, i, i >= 2 && rowAt(mouseX, mouseY) == i);

        int y = top + LIST_Y + ROW_H * 6 + 2;
        for (var line : font.split(Component.translatable("skillinfo.mineprotocol." + kind.id + ".gauge"), PANEL_W - 16)) {
            g.drawString(font, line, left + 8, y, QuestUi.HEADER, false);
            y += 9;
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    // 0：左クリック、1：右クリック、2〜5：スキル1〜4
    private void row(GuiGraphics g, int i, boolean hover) {
        int x = left + 6, y = top + LIST_Y + i * ROW_H, w = PANEL_W - 12;
        String key = "skillinfo.mineprotocol." + kind.id + "." + i;
        g.fill(x, y, x + w, y + ROW_H - 1, hover ? QuestUi.ROW_HOVER : QuestUi.ROW);
        Component name, button;
        int grade = i < 2 ? 1 : ClientWeaponData.grade(kind.skills[i - 2]);
        if (i < 2) {
            // マウスの絵。押すほうのボタンを光らせる
            int mx = x + 8, my = y + 6;
            g.fill(mx, my, mx + 12, my + 15, 0xFF8A8496);
            g.fill(mx + 1, my + 1, mx + 11, my + 14, 0xFF2A2433);
            g.fill(i == 0 ? mx + 1 : mx + 6, my + 1, i == 0 ? mx + 6 : mx + 11, my + 6, QuestUi.GOLD);
            name = Component.translatable(key + ".name");
            button = Component.translatable("skillinfo.mineprotocol." + (i == 0 ? "left" : "right"));
        } else {
            g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + kind.skills[i - 2] + ".png"), x + 3, y + 3, 21, 21, 0, 0, 32, 32, 32, 32);
            name = Component.translatable("skill.mineprotocol." + kind.skills[i - 2]);
            button = ModKeyBindings.SKILLS[i - 2].getTranslatedKeyMessage();
        }
        int tx = x + 29;
        g.drawString(font, name, tx, y + 1, QuestUi.GOLD, false);
        Component keyName = Component.literal("[").append(button).append("]");
        g.drawString(font, keyName, tx + font.width(name) + 5, y + 1, QuestUi.TEXT_DIM, false);
        if (i >= 2) g.drawString(font, "G" + grade, tx + font.width(name) + font.width(keyName) + 10, y + 1, gradeColor(grade), false);

        Component stat = text(key + ".stat", grade);
        int sx = x + w - 5 - font.width(stat);
        g.drawString(font, stat, sx, y + 1, QuestUi.READY, false);
        if (i >= 2) plug(g, i - 2, sx);

        int ty = y + 10;
        for (var line : font.split(text(key + ".desc", grade), w - 34)) {
            g.drawString(font, line, tx, ty, QuestUi.TEXT, false);
            ty += 9;
        }
    }

    private static int gradeColor(int grade) {
        return switch (grade) {
            case 2 -> 0xFF7FD8FF;
            case 3 -> 0xFFD59CFF;
            case 4 -> 0xFFFFD34D;
            default -> QuestUi.TEXT;
        };
    }

    // ---------- 段階を見て強化するページ ----------

    private void renderDetail(GuiGraphics g) {
        String skill = kind.skills[detail], key = "skillinfo.mineprotocol." + kind.id + "." + (detail + 2);
        int grade = ClientWeaponData.grade(skill), x = left + 10, y = top + 50;
        g.fill(left + 6, top + LIST_Y, left + PANEL_W - 6, top + LIST_Y + 50, QuestUi.ROW);
        g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + skill + ".png"), x, y + 5, 32, 32, 0, 0, 32, 32, 32, 32);
        Component name = Component.translatable("skill.mineprotocol." + skill);
        g.drawString(font, name, x + 40, y, QuestUi.GOLD, true);
        g.drawString(font, "G" + grade, x + 46 + font.width(name), y, gradeColor(grade), true);
        g.drawString(font, text(key + ".stat", grade), x + 40, y + 11, QuestUi.READY, false);
        int ty = y + 23;
        for (var line : font.split(text(key + ".desc", grade), PANEL_W - 66)) {
            g.drawString(font, line, x + 40, ty, QuestUi.TEXT, false);
            ty += 10;
        }

        // G2〜G4 で何が変わるか。持っている段階は明るく、次の段階は枠を付ける
        for (int n = 2; n <= SkillGrades.MAX; n++) {
            int ry = top + 101 + (n - 2) * 35, rx = left + 6, w = PANEL_W - 12;
            boolean have = grade >= n, next = grade + 1 == n;
            g.fill(rx, ry, rx + w, ry + 32, have ? QuestUi.ROW_SELECTED : QuestUi.ROW);
            g.fill(rx, ry, rx + 3, ry + 32, have || next ? gradeColor(n) : 0xFF555555);
            if (next) g.renderOutline(rx, ry, w, 32, QuestUi.GOLD);
            g.drawString(font, "G" + n, rx + 10, ry + 12, have || next ? gradeColor(n) : QuestUi.TEXT_DIM, true);
            var lines = font.split(Component.translatable("skillgrade.mineprotocol." + skill + "." + n), w - 100);
            int ly = ry + 16 - lines.size() * 5;
            for (var line : lines) {
                g.drawString(font, line, rx + 32, ly, have || next ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
                ly += 10;
            }
            if (have) {
                Component done = Component.translatable("skillgrade.mineprotocol.have");
                g.drawString(font, done, rx + w - 8 - font.width(done), ry + 12, QuestUi.READY, false);
            } else {
                int cost = SkillGrades.cost(n - 1);
                g.renderItem(new ItemStack(MineProtocolItems.ROSE.get()), rx + w - 48, ry + 8);
                g.drawString(font, "×" + cost, rx + w - 30, ry + 12, !next ? QuestUi.TEXT_DIM : orbs() >= cost ? QuestUi.READY : 0xFFFF7070, false);
            }
        }
        g.drawString(font, Component.translatable("skillgrade.mineprotocol.orbs", orbs()), left + 76, top + PANEL_H - 20, QuestUi.HEADER, false);
    }

    // マウスが乗っている行（一覧のとき）
    private int rowAt(double mouseX, double mouseY) {
        if (detail >= 0 || mouseX < left + 6 || mouseX >= left + PANEL_W - 6 || mouseY < top + LIST_Y) return -1;
        int i = (int) ((mouseY - top - LIST_Y) / ROW_H);
        return i < 6 ? i : -1;
    }

    // 手に持っている武器にスキル系のプラグが着いていれば、その効果も出す
    private void plug(GuiGraphics g, int skill, int right) {
        ItemStack held = minecraft.player.getMainHandItem();
        if (!(held.getItem() instanceof WeaponItem weapon) || weapon.kind() != kind) return;
        long power = Math.round(WeaponData.skillBonus(held, skill, true) * 100), cooldown = Math.round(WeaponData.skillBonus(held, skill, false) * 100);
        if (power <= 0 && cooldown <= 0) return;
        Component text = Component.translatable(power > 0 ? "skillinfo.mineprotocol.plug_power" : "skillinfo.mineprotocol.plug_cooldown", power > 0 ? power : cooldown);
        g.drawString(font, text, right - 6 - font.width(text), top + LIST_Y + (skill + 2) * ROW_H + 1, 0xFFFFD34D, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (WeaponKind k : WeaponKind.values()) {
            if (mouseX >= kindX(k) && mouseX < kindX(k) + 22 && mouseY >= top + 25 && mouseY < top + 44) {
                kind = k;
                updateButtons();
                return true;
            }
        }
        int row = rowAt(mouseX, mouseY);
        if (row >= 2) {
            open(row - 2);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
