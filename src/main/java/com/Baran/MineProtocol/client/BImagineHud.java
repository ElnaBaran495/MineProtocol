package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.imagine.BImagineItem;
import com.Baran.MineProtocol.imagine.ImagineInventory;
import com.Baran.MineProtocol.network.BImagineStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.Arrays;

// 着けているBイマジンのアイコンと残り時間を、いつも出す。スキルのアイコンと同じ高さの右側（満腹度の上）
public class BImagineHud {

    private static final int ICON = 16, GAP = 5;

    // スキルのアイコンの高さ（WeaponHud が毎回入れる）
    public static int row;

    private static final ItemStack[] ITEMS = new ItemStack[ImagineInventory.B_SLOTS];
    private static final int[] LEFT = new int[ITEMS.length], TOTAL = new int[ITEMS.length];

    static {
        clear();
    }

    public static void setState(BImagineStatePacket msg) {
        for (int i = 0; i < ITEMS.length; i++) {
            ITEMS[i] = msg.items()[i];
            LEFT[i] = msg.left()[i];
            TOTAL[i] = msg.total()[i];
        }
    }

    public static void clear() {
        Arrays.fill(ITEMS, ItemStack.EMPTY);
        Arrays.fill(LEFT, 0);
    }

    public static void tick() {
        for (int i = 0; i < LEFT.length; i++) if (LEFT[i] > 0) LEFT[i]--;
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        Font font = mc.font;
        int right = screenWidth / 2 + 91, time = mc.player.tickCount;
        // 水の中の泡や乗り物の体力が出ているときは、その上に出す
        int y = Math.min(row, screenHeight - gui.rightHeight - ICON + 7);
        for (int i = 0; i < ITEMS.length; i++) {
            if (!(ITEMS[i].getItem() instanceof BImagineItem)) continue;
            int x = right - (ITEMS.length - i) * (ICON + GAP) + GAP;
            boolean active = LEFT[i] < 0;
            // 呼び出している間は、ふちが光る
            g.fill(x - 1, y - 1, x + ICON + 1, y + ICON + 1, active && time / 4 % 2 == 0 ? 0xFF8FE8FF : active ? 0xFF3C8FB0 : 0xC0201A28);
            g.renderItem(ITEMS[i], x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (LEFT[i] > 0) {
                int h = Math.max(1, Math.min(ICON, Math.round((float) ICON * LEFT[i] / Math.max(1, TOTAL[i]))));
                g.fill(x, y, x + ICON, y + ICON, 0x70000000);
                g.fill(x, y + ICON - h, x + ICON, y + ICON, 0x90000000);
                String text = String.valueOf((LEFT[i] + 19) / 20);
                g.drawString(font, text, x + (ICON - font.width(text)) / 2 + 1, y + 4, 0xFFFFFFFF, true);
            } else if (!active) {
                String key = ModKeyBindings.BATTLE[i].getTranslatedKeyMessage().getString();
                if (key.length() <= 2) {
                    g.pose().translate(x + ICON - font.width(key) * 0.6F, y + ICON - 5, 0);
                    g.pose().scale(0.6F, 0.6F, 1.0F);
                    g.drawString(font, key, 0, 0, 0xFFFFFFFF, true);
                }
            }
            g.pose().popPose();
        }
    }
}
