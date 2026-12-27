package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.ModKeyBindings;
import com.Baran.MineProtocol.client.QuestUi;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.WeaponData;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

// スキルの説明を見る画面。武器を持っていればその武器から開き、上のボタンでほかの武器も見られる
public class SkillScreen extends Screen {

    private static final int PANEL_W = 340, PANEL_H = 238;
    private static final int LIST_Y = 47, ROW_H = 28;

    private WeaponKind kind = WeaponKind.SWORD;
    private WeaponSeries series = WeaponSeries.DRAGON_NAIL;
    private int left, top;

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
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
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

        for (int i = 0; i < 6; i++) row(g, i);

        int y = top + LIST_Y + ROW_H * 6 + 2;
        for (var line : font.split(Component.translatable("skillinfo.mineprotocol." + kind.id + ".gauge"), PANEL_W - 16)) {
            g.drawString(font, line, left + 8, y, QuestUi.HEADER, false);
            y += 9;
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    // 0：左クリック、1：右クリック、2〜5：スキル1〜4
    private void row(GuiGraphics g, int i) {
        int x = left + 6, y = top + LIST_Y + i * ROW_H, w = PANEL_W - 12;
        String key = "skillinfo.mineprotocol." + kind.id + "." + i;
        g.fill(x, y, x + w, y + ROW_H - 1, QuestUi.ROW);
        Component name, button;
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
        g.drawString(font, Component.literal("[").append(button).append("]"), tx + font.width(name) + 5, y + 1, QuestUi.TEXT_DIM, false);

        Component stat = Component.translatable(key + ".stat");
        int sx = x + w - 5 - font.width(stat);
        g.drawString(font, stat, sx, y + 1, QuestUi.READY, false);
        if (i >= 2) plug(g, i - 2, sx);

        int ty = y + 10;
        for (var line : font.split(Component.translatable(key + ".desc"), w - 34)) {
            g.drawString(font, line, tx, ty, QuestUi.TEXT, false);
            ty += 9;
        }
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
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
