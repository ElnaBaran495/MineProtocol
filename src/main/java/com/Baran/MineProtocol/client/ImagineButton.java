package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.OpenImaginePacket;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

// インベントリ画面の、イマジンの画面を開くボタン。レシピ本を開くと画面がずれるので、毎回位置を合わせる
public class ImagineButton extends AbstractButton {

    private final InventoryScreen screen;

    public ImagineButton(InventoryScreen screen) {
        super(screen.getGuiLeft() + 126, screen.getGuiTop() + 61, 20, 18, Component.translatable("imagine.mineprotocol.title"));
        this.screen = screen;
        setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("imagine.mineprotocol.ui.open")));
    }

    @Override
    public void onPress() {
        ModNetwork.CHANNEL.sendToServer(new OpenImaginePacket());
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        setX(screen.getGuiLeft() + 126);
        setY(screen.getGuiTop() + 61);
        boolean hover = isHoveredOrFocused();
        g.fill(getX(), getY(), getX() + width, getY() + height, hover ? QuestUi.GOLD : QuestUi.GOLD_DARK);
        g.fillGradient(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, hover ? 0xFFB03A48 : QuestUi.RED, QuestUi.RED_DARK);
        g.renderItem(new ItemStack(ImagineDefs.get("e_zombie")), getX() + 2, getY() + 1);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
