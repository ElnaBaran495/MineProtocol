package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.imagine.EImagineItem;
import com.Baran.MineProtocol.imagine.ImagineMenu;
import com.Baran.MineProtocol.imagine.ImagineShape;
import com.Baran.MineProtocol.imagine.ImagineStats;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

// イマジンの画面。ソケットには形のシルエットを薄く出し、着けている効果の合計を真ん中に並べる
public class ImagineScreen extends AbstractContainerScreen<ImagineMenu> {

    public ImagineScreen(ImagineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 202;
        inventoryLabelY = ImagineMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        QuestUi.drawPanel(g, font, x, y, imageWidth, imageHeight, Component.empty());
        QuestUi.drawCatPattern(g, x, y + 22, imageWidth, imageHeight - 22);

        // Eイマジンのソケット
        g.fill(x + 6, y + 25, x + imageWidth - 6, y + 58, 0x50000000);
        ImagineShape[] shapes = ImagineShape.values();
        for (int i = 0; i < shapes.length; i++) {
            int sx = x + ImagineMenu.socketX(i), sy = y + ImagineMenu.SOCKET_Y;
            g.fill(sx - 3, sy - 3, sx + 19, sy + 19, QuestUi.GOLD_DARK);
            g.fill(sx - 2, sy - 2, sx + 18, sy + 18, 0xFF15111C);
            if (!menu.getSlot(i).hasItem()) {
                RenderSystem.enableBlend();
                g.setColor(1.0F, 1.0F, 1.0F, 0.25F);
                g.blit(new ResourceLocation(MineProtocol.MOD_ID, "textures/item/imagine_" + shapes[i].id + "_base.png"),
                        sx, sy, 0, 0, 16, 16, 16, 16);
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
            }
        }

        // インベントリの枠
        for (Slot slot : menu.slots) {
            if (slot.index < shapes.length) continue;
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF4A3F58);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF1E1928);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 16, 6, QuestUi.GOLD, true);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, QuestUi.TEXT_DIM, false);

        // 効果の合計（同じ効果はまとめて足す）
        Map<String, EImagineItem.Stat> kinds = new LinkedHashMap<>();
        Map<String, Double> sums = new LinkedHashMap<>();
        for (int i = 0; i < ImagineShape.values().length; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (!(stack.getItem() instanceof EImagineItem imagine)) continue;
            int star = EImagineItem.getStar(stack);
            for (EImagineItem.Stat stat : imagine.stats()) {
                double value = stat.value(star);
                if (value == 0) continue;
                String key = stat.attribute().get().getDescriptionId() + stat.operation();
                kinds.putIfAbsent(key, stat);
                sums.merge(key, value, Double::sum);
            }
        }
        g.drawString(font, Component.translatable("imagine.mineprotocol.ui.effects"), 8, 62, QuestUi.HEADER, false);
        if (sums.isEmpty()) {
            g.drawString(font, Component.translatable("imagine.mineprotocol.ui.no_effects"), 12, 74, QuestUi.TEXT_DIM, false);
        }
        int i = 0;
        for (Map.Entry<String, Double> e : sums.entrySet()) {
            if (i >= 6) break;
            EImagineItem.Stat base = kinds.get(e.getKey());
            EImagineItem.Stat total = new EImagineItem.Stat(base.attribute(), base.operation(),
                    new double[]{e.getValue(), e.getValue(), e.getValue()}, base.percent());
            // 列の幅に収まらない文は、収まるまで小さくして描く
            Component line = ImagineStats.describe(total, 1);
            int x = 12 + (i / 3) * 82, y = 74 + (i % 3) * 10, colWidth = 76;
            float scale = Math.min(1.0F, (float) colWidth / font.width(line));
            g.pose().pushPose();
            g.pose().translate(x, y + (1.0F - scale) * 4, 0);
            g.pose().scale(scale, scale, 1.0F);
            g.drawString(font, line, 0, 0, QuestUi.TEXT, false);
            g.pose().popPose();
            i++;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        // 空のソケットにマウスを乗せると、形の名前を出す
        ImagineShape[] shapes = ImagineShape.values();
        for (int i = 0; i < shapes.length; i++) {
            int sx = leftPos + ImagineMenu.socketX(i), sy = topPos + ImagineMenu.SOCKET_Y;
            if (!menu.getSlot(i).hasItem() && mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16 && menu.getCarried().isEmpty()) {
                g.renderTooltip(font, Component.translatable("imagine.mineprotocol.ui.socket", shapes[i].displayName()), mouseX, mouseY);
            }
        }
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyBindings.IMAGINE.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
