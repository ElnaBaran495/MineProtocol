package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.ModKeyBindings;
import com.Baran.MineProtocol.client.QuestUi;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponStates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;

// HPと防具の上に、スキルのアイコン4つと武器のゲージを出す。leftHeight を使うので、ハートの段が増えても重ならない
public class WeaponHud {

    private static final int ICON = 16;
    private static final int TEXTURE = 32;    // アイコンの画像の大きさ。画面には ICON の大きさに縮めて出す
    private static final int GAP = 5;
    private static final int BAR_W = ICON * 4 + GAP * 3;

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        if (!(mc.player.getMainHandItem().getItem() instanceof WeaponItem weapon)) return;
        Font font = mc.font;
        int left = screenWidth / 2 - 91;

        int y = screenHeight - gui.leftHeight - ICON + 7;
        for (int i = 0; i < 4; i++) drawSkill(g, font, weapon.kind(), i, left + i * (ICON + GAP), y);
        gui.leftHeight += ICON + 3;

        if (weapon.kind() == WeaponKind.SWORD) {
            int barY = screenHeight - gui.leftHeight + 3;
            boolean broken = ClientWeaponData.broken() > 0;
            // 割れている間は、直るまでの時間を赤い棒で出す
            float ratio = broken ? 1.0F - (float) ClientWeaponData.broken() / WeaponStates.BREAK_TICKS : ClientWeaponData.shield() / WeaponStates.MAX_SHIELD;
            QuestUi.drawBar(g, left, barY, BAR_W, 4, ratio, broken ? 0xFFE04040 : ratio < 0.3F ? 0xFFFFA030 : 0xFF6FB8FF);
            gui.leftHeight += 8;
        }
    }

    private static void drawSkill(GuiGraphics g, Font font, WeaponKind kind, int skill, int x, int y) {
        g.fill(x - 1, y - 1, x + ICON + 1, y + ICON + 1, 0xC0201A28);
        g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + kind.skills[skill] + ".png"), x, y, ICON, ICON, 0, 0, TEXTURE, TEXTURE, TEXTURE, TEXTURE);
        int remain = ClientWeaponData.cooldown(skill);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (remain > 0) {
            int h = Math.max(1, Math.round(ICON * ClientWeaponData.cooldownRatio(skill)));
            g.fill(x, y, x + ICON, y + ICON, 0x70000000);
            g.fill(x, y + ICON - h, x + ICON, y + ICON, 0x90000000);
            String text = String.valueOf((remain + 19) / 20);
            g.drawString(font, text, x + (ICON - font.width(text)) / 2 + 1, y + 4, 0xFFFFFFFF, true);
        } else {
            // 使えるときは、右下に小さくキーの名前を出す
            String key = ModKeyBindings.SKILLS[skill].getTranslatedKeyMessage().getString();
            if (key.length() <= 2) {
                g.pose().translate(x + ICON - font.width(key) * 0.6F, y + ICON - 5, 0);
                g.pose().scale(0.6F, 0.6F, 1.0F);
                g.drawString(font, key, 0, 0, 0xFFFFFFFF, true);
            }
        }
        g.pose().popPose();
    }
}
