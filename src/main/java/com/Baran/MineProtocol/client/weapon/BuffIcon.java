package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.effect.WeaponBuffEffect;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.registries.ForgeRegistries;

// 画面右上のポーション効果の枠に、スキルのアイコンと残りの秒数を出す
public class BuffIcon implements IClientMobEffectExtensions {

    @Override
    public boolean renderGuiIcon(MobEffectInstance instance, Gui gui, GuiGraphics g, int x, int y, float z, float alpha) {
        icon(instance, g, x + 3, y + 3);
        Font font = Minecraft.getInstance().font;
        String text = String.valueOf((instance.getDuration() + 19) / 20);
        // 残り3秒からは赤くする
        int color = instance.endsWithin(60) ? 0xFFFF5555 : 0xFFFFFFFF;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.drawString(font, text, x + 23 - font.width(text), y + 15, color, true);
        g.pose().popPose();
        return true;
    }

    @Override
    public boolean renderInventoryIcon(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics g, int x, int y, int blitOffset) {
        icon(instance, g, x, y + 7);
        return true;
    }

    private static void icon(MobEffectInstance instance, GuiGraphics g, int x, int y) {
        String skill = ((WeaponBuffEffect) instance.getEffect()).skill();
        // Bイマジンの効果は、そのイマジンのアイコンをそのまま使う
        if (skill.startsWith("b_")) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MineProtocol.MOD_ID, skill));
            g.renderItem(new ItemStack(item), x + 1, y + 1);
            return;
        }
        g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/gui/skill/" + skill + ".png"), x, y, 18, 18, 0, 0, 32, 32, 32, 32);
    }
}
