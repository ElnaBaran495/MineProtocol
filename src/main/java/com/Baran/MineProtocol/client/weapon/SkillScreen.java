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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

// スキルの説明を見る画面。武器を持っていればその武器から開き、上のボタンでほかの武器も見られる。
// スキルを押すと、段階（G1〜G4）ごとの効果を見て強化でき、G3からはαとβを選べる。左クリックと右クリックのベーススキルはG3まで。
// 「入れ替え」の画面では、覚えたスキルの中から、4つのキーに置くものを選べる
public class SkillScreen extends Screen {

    private static final int PANEL_W = 340, PANEL_H = 238;
    private static final int LIST_Y = 47, ROW_H = 28;

    private WeaponKind kind = WeaponKind.SWORD;
    private WeaponSeries series = WeaponSeries.DRAGON_NAIL;
    private int left, top;
    private static final int ULT = 100, BASE = 101, SET = 200;
    private int confirm;        // もう一度押すとBPポイントを使って開けるもの（1：α、2：β、0：なし）
    // 開いているもの。スキルの番号（0〜3、追加スキルは6〜）、ULT、BASE（左クリックは101、右クリックは102）、SET（入れ替え）。-1 なら一覧
    private int detail = -1;
    private int back = -1;      // 「戻る」で開くもの
    private int slot;           // 入れ替えで選んでいるキー（0〜3）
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
                b -> ModNetwork.CHANNEL.sendToServer(new SkillUpgradePacket(skill(), 0))));
        backButton = addRenderableWidget(new QuestUi.QuestButton(left + 8, top + PANEL_H - 25, 60, 18,
                Component.translatable("skillgrade.mineprotocol.back"), b -> open(back)));
        updateButtons();
    }

    // 開いているスキルのID
    private String skill() {
        return detail >= BASE ? kind.base(detail - BASE) : kind.skill(detail);
    }

    private void open(int skill) {
        back = detail == SET && skill >= 0 && skill != ULT ? SET : -1;
        detail = skill;
        confirm = 0;
        updateButtons();
    }

    @Override
    public void tick() {
        updateButtons();
    }

    private int orbs() {
        return count(MineProtocolItems.ROSE.get());
    }

    private int count(Item item) {
        int n = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) if (stack.is(item)) n += stack.getCount();
        return n;
    }

    private void updateButtons() {
        backButton.visible = detail >= 0;
        upgradeButton.visible = detail >= 0 && detail != ULT && detail != SET;
        if (!upgradeButton.visible) return;
        if (detail < ULT && !ClientWeaponData.learned(kind, detail)) {
            upgradeButton.setMessage(Component.translatable("skillset.mineprotocol.quest"));
            upgradeButton.active = false;
            return;
        }
        int grade = ClientWeaponData.grade(skill()), cost = SkillGrades.cost(skill(), grade);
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
            open(back);
            return true;
        }
        if (ModKeyBindings.SKILL_INFO.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static final int ULT_W = 60;

    private int ultX() {
        return left + PANEL_W - 8 - ULT_W;
    }

    private int setX() {
        return ultX() - ULT_W - 4;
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
        QuestUi.drawTab(g, font, ultX(), top + 26, ULT_W, Component.translatable("skillinfo.mineprotocol.ult"), detail == ULT, false, 0xFFFFD34D);
        QuestUi.drawTab(g, font, setX(), top + 26, ULT_W, Component.translatable("skillset.mineprotocol.title"), detail == SET, false, 0xFF7FD8FF);

        if (detail >= 0) {
            if (detail == ULT) renderUlt(g); else if (detail == SET) renderSet(g, mouseX, mouseY); else renderDetail(g, mouseX, mouseY);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        Component hint = Component.translatable("skillinfo.mineprotocol.hint");
        g.drawString(font, hint, left + PANEL_W - 18 - font.width(hint), top + 6, QuestUi.TEXT_DIM, false);
        for (int i = 0; i < 6; i++) row(g, i, rowAt(mouseX, mouseY) == i);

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
        int index = i < 2 ? -1 : ClientWeaponData.slot(kind, i - 2);
        String id = i < 2 ? kind.base(i) : kind.skill(index), key = "skillinfo.mineprotocol." + kind.id + "." + (i < 2 ? i : index + 2);
        g.fill(x, y, x + w, y + ROW_H - 1, hover ? QuestUi.ROW_HOVER : QuestUi.ROW);
        Component name, button;
        int grade = ClientWeaponData.grade(id);
        if (i < 2) {
            mouse(g, x + 8, y + 6, i, 1);
            name = Component.translatable(key + ".name");
            button = Component.translatable("skillinfo.mineprotocol." + (i == 0 ? "left" : "right"));
        } else {
            g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + id + ".png"), x + 3, y + 3, 21, 21, 0, 0, 32, 32, 32, 32);
            name = Component.translatable("skill.mineprotocol." + id);
            button = ModKeyBindings.SKILLS[i - 2].getTranslatedKeyMessage();
        }
        int tx = x + 29;
        g.drawString(font, name, tx, y + 1, QuestUi.GOLD, false);
        Component keyName = Component.literal("[").append(button).append("]");
        g.drawString(font, keyName, tx + font.width(name) + 5, y + 1, QuestUi.TEXT_DIM, false);
        g.drawString(font, "G" + grade + (i < 2 ? "" : branchMark(id)), tx + font.width(name) + font.width(keyName) + 10, y + 1, gradeColor(grade), false);

        Component stat = text(key + ".stat", grade);
        int sx = x + w - 5 - font.width(stat);
        g.drawString(font, stat, sx, y + 1, QuestUi.READY, false);
        if (i >= 2) plug(g, index, sx, y + 1);

        int ty = y + 10;
        for (var line : font.split(text(key + ".desc", grade), w - 34)) {
            g.drawString(font, line, tx, ty, QuestUi.TEXT, false);
            ty += 9;
        }
    }

    // マウスの絵。押すほうのボタンを光らせる。s は大きさの倍率
    private static void mouse(GuiGraphics g, int x, int y, int button, int s) {
        g.fill(x, y, x + 12 * s, y + 15 * s, 0xFF8A8496);
        g.fill(x + s, y + s, x + 11 * s, y + 14 * s, 0xFF2A2433);
        g.fill(button == 0 ? x + s : x + 6 * s, y + s, button == 0 ? x + 6 * s : x + 11 * s, y + 6 * s, QuestUi.GOLD);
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

    private void renderDetail(GuiGraphics g, int mouseX, int mouseY) {
        boolean base = detail >= BASE;
        String skill = skill(), key = "skillinfo.mineprotocol." + kind.id + "." + (base ? detail - BASE : detail + 2);
        int grade = ClientWeaponData.grade(skill), x = left + 10, y = top + 50;
        g.fill(left + 6, top + LIST_Y, left + PANEL_W - 6, top + LIST_Y + 50, QuestUi.ROW);
        if (base) mouse(g, x + 4, y + 6, detail - BASE, 2);
        else g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + skill + ".png"), x, y + 5, 32, 32, 0, 0, 32, 32, 32, 32);
        Component name = SkillGrades.title(skill);
        g.drawString(font, name, x + 40, y, QuestUi.GOLD, true);
        g.drawString(font, "G" + grade + branchMark(skill), x + 46 + font.width(name), y, gradeColor(grade), true);
        g.drawString(font, text(key + ".stat", grade), x + 40, y + 11, QuestUi.READY, false);
        int ty = y + 23;
        for (var line : font.split(text(key + ".desc", grade), PANEL_W - 66)) {
            g.drawString(font, line, x + 40, ty, QuestUi.TEXT, false);
            ty += 10;
        }

        // G2〜G4 で何が変わるか。持っている段階は明るく、次の段階は枠を付ける
        for (int n = 2; n <= SkillGrades.max(skill); n++) {
            int ry = top + 100 + (n - 2) * 24, rx = left + 6, w = PANEL_W - 12;
            boolean have = grade >= n, next = grade + 1 == n;
            g.fill(rx, ry, rx + w, ry + 22, have ? QuestUi.ROW_SELECTED : QuestUi.ROW);
            g.fill(rx, ry, rx + 3, ry + 22, have || next ? gradeColor(n) : 0xFF555555);
            if (next) g.renderOutline(rx, ry, w, 22, QuestUi.GOLD);
            g.drawString(font, "G" + n, rx + 10, ry + 7, have || next ? gradeColor(n) : QuestUi.TEXT_DIM, true);
            var lines = font.split(Component.translatable("skillgrade.mineprotocol." + skill + "." + n), w - 100);
            int ly = ry + 12 - lines.size() * 5;
            for (var line : lines) {
                g.drawString(font, line, rx + 32, ly, have || next ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
                ly += 10;
            }
            if (have) {
                Component done = Component.translatable("skillgrade.mineprotocol.have");
                g.drawString(font, done, rx + w - 8 - font.width(done), ry + 7, QuestUi.READY, false);
            } else {
                int cost = SkillGrades.cost(skill, n - 1);
                g.renderItem(new ItemStack(MineProtocolItems.ROSE.get()), rx + w - 48, ry + 3);
                g.drawString(font, "×" + cost, rx + w - 30, ry + 7, !next ? QuestUi.TEXT_DIM : orbs() >= cost ? QuestUi.READY : 0xFFFF7070, false);
            }
        }
        if (!base) for (int b = 1; b <= 2; b++) renderBranch(g, skill, grade, b, branchAt(mouseX, mouseY) == b);
        // 持っているローズオーブとBPポイント
        g.renderItem(new ItemStack(MineProtocolItems.ROSE.get()), left + 78, top + PANEL_H - 24);
        g.drawString(font, "×" + orbs(), left + 96, top + PANEL_H - 20, QuestUi.HEADER, false);
        g.renderItem(new ItemStack(MineProtocolItems.BPP.get()), left + 134, top + PANEL_H - 24);
        g.drawString(font, "×" + count(MineProtocolItems.BPP.get()), left + 152, top + PANEL_H - 20, QuestUi.HEADER, false);
    }

    // ---------- α・β ----------

    private static final int BRANCH_Y = 172, BRANCH_H = 38, BRANCH_W = 162;

    private static String branchMark(String skill) {
        int branch = ClientWeaponData.branch(skill);
        return branch == 1 ? "α" : branch == 2 ? "β" : "";
    }

    private int branchX(int b) {
        return left + 6 + (b - 1) * (BRANCH_W + 4);
    }

    private int branchAt(double mouseX, double mouseY) {
        if (detail < 0 || detail >= ULT || mouseY < top + BRANCH_Y || mouseY >= top + BRANCH_Y + BRANCH_H) return 0;
        for (int b = 1; b <= 2; b++) if (mouseX >= branchX(b) && mouseX < branchX(b) + BRANCH_W) return b;
        return 0;
    }

    private void renderBranch(GuiGraphics g, String skill, int grade, int b, boolean hover) {
        int x = branchX(b), y = top + BRANCH_Y, color = b == 1 ? 0xFFFF8A5C : 0xFF5CC8FF;
        boolean ready = grade >= SkillGrades.BRANCH_GRADE, open = (ClientWeaponData.openBranches(skill) & b) != 0, active = ClientWeaponData.branch(skill) == b;
        g.fill(x, y, x + BRANCH_W, y + BRANCH_H, active ? QuestUi.ROW_SELECTED : hover && ready ? QuestUi.ROW_HOVER : QuestUi.ROW);
        g.fill(x, y, x + 3, y + BRANCH_H, ready ? color : 0xFF555555);
        if (active || confirm == b) g.renderOutline(x, y, BRANCH_W, BRANCH_H, active ? color : QuestUi.GOLD);
        g.drawString(font, b == 1 ? "α" : "β", x + 7, y + 2, ready ? color : QuestUi.TEXT_DIM, true);
        Component state = Component.translatable("skillbranch.mineprotocol." + (active ? "active" : open ? "switch" : !ready ? "locked" : confirm == b ? "confirm" : "buy"));
        g.drawString(font, state, x + BRANCH_W - 5 - font.width(state), y + 2, active ? QuestUi.READY : confirm == b ? QuestUi.GOLD : ready ? QuestUi.HEADER : QuestUi.TEXT_DIM, false);
        int ty = y + 11;
        for (var line : font.split(Component.translatable("skillbranch.mineprotocol." + skill + "." + b), BRANCH_W - 11)) {
            g.drawString(font, line, x + 7, ty, ready ? QuestUi.TEXT : QuestUi.TEXT_DIM, false);
            ty += 9;
        }
    }

    // 開けていないものは、まちがえてBPポイントを使わないように2回押してもらう
    private void clickBranch(int b) {
        String skill = kind.skill(detail);
        if (ClientWeaponData.grade(skill) < SkillGrades.BRANCH_GRADE) return;
        if ((ClientWeaponData.openBranches(skill) & b) == 0 && confirm != b) {
            confirm = b;
            return;
        }
        confirm = 0;
        ModNetwork.CHANNEL.sendToServer(new SkillUpgradePacket(skill, b));
    }

    // ---------- スキルの入れ替え ----------

    private static final int SLOT_Y = 47, SLOT_W = 80, SLOT_H = 26, CELL_Y = 77, CELL_W = 162, CELL_H = 19;

    private int slotX(int i) {
        return left + 6 + i * (SLOT_W + 2);
    }

    // 並んでいる順番（0〜12）から、スキルの番号
    private static int cellSkill(int cell) {
        return cell < 4 ? cell : cell + WeaponKind.EXTRA - 4;
    }

    private int cells() {
        return 4 + kind.extras.length;
    }

    private int cellAt(double mouseX, double mouseY) {
        for (int c = 0; c < cells(); c++) {
            int x = left + 6 + c % 2 * (CELL_W + 4), y = top + CELL_Y + c / 2 * CELL_H;
            if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H - 1) return c;
        }
        return -1;
    }

    // そのスキルを置いているキー（0〜3）。置いていなければ -1
    private int slotOf(int index) {
        for (int i = 0; i < 4; i++) if (ClientWeaponData.slot(kind, i) == index) return i;
        return -1;
    }

    private void renderSet(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < 4; i++) {
            int x = slotX(i), y = top + SLOT_Y;
            boolean chosen = slot == i;
            g.fill(x, y, x + SLOT_W, y + SLOT_H, chosen ? QuestUi.ROW_SELECTED : QuestUi.ROW);
            g.renderOutline(x, y, SLOT_W, SLOT_H, chosen ? QuestUi.GOLD : 0x60E6C36A);
            g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + kind.skill(ClientWeaponData.slot(kind, i)) + ".png"), x + 3, y + 3, 20, 20, 0, 0, 32, 32, 32, 32);
            g.drawString(font, Component.literal("[").append(ModKeyBindings.SKILLS[i].getTranslatedKeyMessage()).append("]"), x + 29, y + 9, chosen ? QuestUi.GOLD : QuestUi.TEXT, false);
        }
        int hover = cellAt(mouseX, mouseY);
        for (int c = 0; c < cells(); c++) {
            int index = cellSkill(c), x = left + 6 + c % 2 * (CELL_W + 4), y = top + CELL_Y + c / 2 * CELL_H, at = slotOf(index);
            String id = kind.skill(index);
            boolean learned = ClientWeaponData.learned(kind, index);
            g.fill(x, y, x + CELL_W, y + CELL_H - 1, at >= 0 ? QuestUi.ROW_SELECTED : hover == c ? QuestUi.ROW_HOVER : QuestUi.ROW);
            g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + id + ".png"), x + 2, y + 1, 16, 16, 0, 0, 32, 32, 32, 32);
            if (!learned) g.fill(x + 2, y + 1, x + 18, y + 17, 0xB0000000);
            Component name = Component.translatable("skill.mineprotocol." + id);
            g.drawString(font, name, x + 22, y + 5, learned ? QuestUi.GOLD : QuestUi.TEXT_DIM, false);
            if (learned) {
                int grade = ClientWeaponData.grade(id);
                g.drawString(font, "G" + grade + branchMark(id), x + 25 + font.width(name), y + 5, gradeColor(grade), false);
            }
            Component state = !learned ? Component.translatable("skillset.mineprotocol.locked") : at < 0 ? Component.empty()
                    : Component.literal("[").append(ModKeyBindings.SKILLS[at].getTranslatedKeyMessage()).append("]");
            g.drawString(font, state, x + CELL_W - 4 - font.width(state), y + 5, learned ? QuestUi.READY : QuestUi.TEXT_DIM, false);
        }
        g.drawString(font, Component.translatable("skillset.mineprotocol.hint"), left + 76, top + PANEL_H - 20, QuestUi.HEADER, false);
    }

    // 上のキーを選んでから、下のスキルを左クリックで置く。右クリックか、まだ覚えていないスキルなら、説明を開く
    private boolean clickSet(double mouseX, double mouseY, int button) {
        for (int i = 0; i < 4; i++) {
            if (mouseX >= slotX(i) && mouseX < slotX(i) + SLOT_W && mouseY >= top + SLOT_Y && mouseY < top + SLOT_Y + SLOT_H) {
                slot = i;
                return true;
            }
        }
        int cell = cellAt(mouseX, mouseY);
        if (cell < 0) return false;
        int index = cellSkill(cell);
        if (button == 1 || !ClientWeaponData.learned(kind, index)) open(index);
        else ModNetwork.CHANNEL.sendToServer(new SkillUpgradePacket(kind.skill(index), SkillUpgradePacket.EQUIP + slot));
        return true;
    }

    // 必殺技のページ
    private void renderUlt(GuiGraphics g) {
        String key = "skillinfo.mineprotocol." + kind.id + ".ult";
        int x = left + 10, y = top + LIST_Y + 6;
        g.fill(left + 6, top + LIST_Y, left + PANEL_W - 6, top + LIST_Y + 104, QuestUi.ROW);
        g.fill(x - 2, y - 2, x + 50, y + 50, 0xFFB8892E);
        g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + kind.ult() + ".png"), x, y, 48, 48, 0, 0, 32, 32, 32, 32);
        Component name = Component.translatable("skill.mineprotocol." + kind.ult());
        g.drawString(font, name, x + 60, y, QuestUi.GOLD, true);
        g.drawString(font, Component.literal("[").append(ModKeyBindings.ULT.getTranslatedKeyMessage()).append("]"), x + 66 + font.width(name), y, QuestUi.TEXT_DIM, false);
        g.drawString(font, Component.translatable(key + ".stat"), x + 60, y + 12, QuestUi.READY, false);
        int ty = y + 26;
        for (var line : font.split(Component.translatable(key + ".desc"), PANEL_W - 86)) {
            g.drawString(font, line, x + 60, ty, QuestUi.TEXT, false);
            ty += 11;
        }
    }

    // マウスが乗っている行（一覧のとき）
    private int rowAt(double mouseX, double mouseY) {
        if (detail >= 0 || mouseX < left + 6 || mouseX >= left + PANEL_W - 6 || mouseY < top + LIST_Y) return -1;
        int i = (int) ((mouseY - top - LIST_Y) / ROW_H);
        return i < 6 ? i : -1;
    }

    // 手に持っている武器にスキル系のプラグが着いていれば、その効果も出す
    private void plug(GuiGraphics g, int skill, int right, int y) {
        ItemStack held = minecraft.player.getMainHandItem();
        if (!(held.getItem() instanceof WeaponItem weapon) || weapon.kind() != kind) return;
        long power = Math.round(WeaponData.skillBonus(held, skill, true) * 100), cooldown = Math.round(WeaponData.skillBonus(held, skill, false) * 100);
        if (power <= 0 && cooldown <= 0) return;
        Component text = Component.translatable(power > 0 ? "skillinfo.mineprotocol.plug_power" : "skillinfo.mineprotocol.plug_cooldown", power > 0 ? power : cooldown);
        g.drawString(font, text, right - 6 - font.width(text), y, 0xFFFFD34D, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (WeaponKind k : WeaponKind.values()) {
            if (mouseX >= kindX(k) && mouseX < kindX(k) + 22 && mouseY >= top + 25 && mouseY < top + 44) {
                // 開いていた追加スキルは、ほかの武器種にはない
                if (kind != k && detail >= WeaponKind.EXTRA && detail < ULT) open(SET);
                kind = k;
                confirm = 0;
                updateButtons();
                return true;
            }
        }
        if (mouseX >= ultX() && mouseX < ultX() + ULT_W && mouseY >= top + 26 && mouseY < top + 42) {
            open(detail == ULT ? -1 : ULT);
            return true;
        }
        if (mouseX >= setX() && mouseX < setX() + ULT_W && mouseY >= top + 26 && mouseY < top + 42) {
            open(detail == SET ? -1 : SET);
            return true;
        }
        if (detail == SET && clickSet(mouseX, mouseY, button)) return true;
        int branch = branchAt(mouseX, mouseY);
        if (branch > 0) {
            clickBranch(branch);
            return true;
        }
        int row = rowAt(mouseX, mouseY);
        if (row >= 0) {
            open(row >= 2 ? ClientWeaponData.slot(kind, row - 2) : BASE + row);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
