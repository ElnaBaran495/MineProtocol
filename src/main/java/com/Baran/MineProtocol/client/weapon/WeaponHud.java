package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.BImagineHud;
import com.Baran.MineProtocol.client.ModKeyBindings;
import com.Baran.MineProtocol.client.QuestUi;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.GuitarSkills;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponStates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;

// HPと防具の上に、スキルのアイコン4つと必殺技と武器のゲージを出す。leftHeight を使うので、ハートの段が増えても重ならない
public class WeaponHud {

    private static final int ICON = 16;
    private static final int TEXTURE = 32;    // アイコンの画像の大きさ。画面には ICON の大きさに縮めて出す
    private static final int GAP = 5;
    private static final int BAR_W = ICON * 4 + GAP * 3;

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        Font font = mc.font;
        int left = screenWidth / 2 - 91;

        int y = screenHeight - gui.leftHeight - ICON + 7;
        // Bイマジンのアイコンは、武器を持っていなくても同じ高さの右側に出す
        BImagineHud.row = y;
        if (!(mc.player.getMainHandItem().getItem() instanceof WeaponItem weapon)) return;
        for (int i = 0; i < 4; i++) drawSkill(g, font, weapon.kind(), i, left + i * (ICON + GAP), y);
        // 必殺技。使えるときは金色のふちが光る
        int x = left + 4 * (ICON + GAP) + 3;
        g.fill(x - 2, y - 2, x + ICON + 2, y + ICON + 2, ClientWeaponData.cooldown(4) == 0 && mc.player.tickCount / 8 % 2 == 0 ? 0xFFFFE9A0 : 0xFFB8892E);
        drawSkill(g, font, weapon.kind(), 4, x, y);
        gui.leftHeight += ICON + 3;

        int barY = screenHeight - gui.leftHeight + 3;
        float gauge = ClientWeaponData.gauge();
        switch (weapon.kind()) {
            case SWORD -> {
                boolean broken = ClientWeaponData.broken() > 0;
                // 割れている間は、直るまでの時間を赤い棒で出す
                float ratio = broken ? 1.0F - (float) ClientWeaponData.broken() / WeaponStates.BREAK_TICKS : gauge / (ClientWeaponData.grade("sword_right") >= 3 ? WeaponStates.SHIELD_G3 : WeaponStates.MAX_SHIELD);
                QuestUi.drawBar(g, left, barY, BAR_W, 4, ratio, broken ? 0xFFE04040 : ratio < 0.3F ? 0xFFFFA030 : 0xFF6FB8FF);
            }
            case AXE -> QuestUi.drawBar(g, left, barY, BAR_W, 4, gauge / 100.0F, gauge >= 100.0F ? 0xFFFF5030 : 0xFFFF9A3C);
            case BOW -> drawStages(g, left, barY, gauge);
            case STAFF -> {
                QuestUi.drawBar(g, left, barY, BAR_W, 4, gauge / Math.max(WeaponStates.MAX_EP, gauge), 0xFF9A7CFF);
                String text = String.valueOf((int) gauge);
                g.drawString(font, text, left + BAR_W + 5, barY - 2, 0xFFD8CCFF, true);
            }
            case HAMMER -> drawMarks(g, left, barY, Math.max(WeaponStates.MAX_CARTRIDGE, (int) gauge), (int) gauge, 5, 0xFFFFC24A);
            case SPEAR -> drawMarks(g, left, barY, 3, (int) gauge, 12, 0xFF7FE8FF);
            case GUITAR -> {
                // ハイスピリットの間は、残り時間を金色で出す。満タンのときは点滅する
                boolean spirit = gauge > GuitarSkills.MAX_HEAT, full = gauge == GuitarSkills.MAX_HEAT;
                QuestUi.drawBar(g, left, barY, BAR_W, 4, (spirit ? gauge - 100.0F : gauge) / 100.0F,
                        spirit ? 0xFFFFD34D : full && mc.player.tickCount / 5 % 2 == 0 ? 0xFFFFF0B0 : full ? 0xFFFF5030 : 0xFFFF7FA8);
            }
        }
        gui.leftHeight += 8;
    }

    // 弓の回復ゲージ：段階が3つ。1段階目は最初から使える
    private static void drawStages(GuiGraphics g, int x, int y, float gauge) {
        int w = (BAR_W - 8) / 3;
        for (int i = 0; i < 3; i++) {
            float ratio = i == 0 ? 1.0F : Math.max(0.0F, Math.min(1.0F, (gauge - (i - 1) * 50.0F) / 50.0F));
            QuestUi.drawBar(g, x + i * (w + 4), y, w, 4, ratio, ratio >= 1.0F ? 0xFF6BE88A : 0xFF3F8F58);
        }
    }

    // ハンマーの弾と、槍の刻印。残っているぶんだけ光る
    private static void drawMarks(GuiGraphics g, int x, int y, int max, int count, int w, int color) {
        for (int i = 0; i < max; i++) {
            int mx = x + i * (w + 2);
            g.fill(mx - 1, y - 1, mx + w + 1, y + 6, 0xC0201A28);
            g.fill(mx, y, mx + w, y + 5, i < count ? color : 0xFF3A3444);
        }
    }

    private static void drawSkill(GuiGraphics g, Font font, WeaponKind kind, int skill, int x, int y) {
        // skill はキーの番号（0〜3、必殺技は4）、index は置いてあるスキルの番号
        int index = skill == 4 ? -1 : ClientWeaponData.slot(kind, skill);
        String id = skill == 4 ? kind.ult() : kind.skill(index);
        g.fill(x - 1, y - 1, x + ICON + 1, y + ICON + 1, 0xC0201A28);
        g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + id + ".png"), x, y, ICON, ICON, 0, 0, TEXTURE, TEXTURE, TEXTURE, TEXTURE);
        int remain = ClientWeaponData.cooldown(skill);
        // EPやカートリッジが足りないとき、盾が割れているときは暗くする
        boolean lack = skill < 4 && (kind.cost(index, ClientWeaponData.grade(id), ClientWeaponData.branch(id)) > ClientWeaponData.gauge()
                || kind == WeaponKind.SWORD && ClientWeaponData.broken() > 0 && (index == 0 || index == 2 || index == 8 || index == 9 || index == 13 && ClientWeaponData.grade(id) < 4));
        if (lack && remain == 0) g.fill(x, y, x + ICON, y + ICON, 0x90000000);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (remain < 0) {
            // 攻撃や効果が続いている間。終わるとクールタイムが始まる
            g.fill(x, y, x + ICON, y + ICON, 0x60000000);
            int color = Minecraft.getInstance().player.tickCount / 4 % 2 == 0 ? 0xFF8FE8FF : 0xFF3C8FB0;
            g.renderOutline(x - 1, y - 1, ICON + 2, ICON + 2, color);
        } else if (remain > 0) {
            int h = Math.max(1, Math.round(ICON * ClientWeaponData.cooldownRatio(skill)));
            g.fill(x, y, x + ICON, y + ICON, 0x70000000);
            g.fill(x, y + ICON - h, x + ICON, y + ICON, 0x90000000);
            String text = String.valueOf((remain + 19) / 20);
            g.drawString(font, text, x + (ICON - font.width(text)) / 2 + 1, y + 4, 0xFFFFFFFF, true);
        } else {
            // 使えるときは、右下に小さくキーの名前を出す
            String key = (skill == 4 ? ModKeyBindings.ULT : ModKeyBindings.SKILLS[skill]).getTranslatedKeyMessage().getString();
            if (key.length() <= 2) {
                g.pose().translate(x + ICON - font.width(key) * 0.6F, y + ICON - 5, 0);
                g.pose().scale(0.6F, 0.6F, 1.0F);
                g.drawString(font, key, 0, 0, 0xFFFFFFFF, true);
            }
        }
        g.pose().popPose();
    }
}
