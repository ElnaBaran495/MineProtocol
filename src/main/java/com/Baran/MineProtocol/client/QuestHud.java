package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.quest.QuestDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.ArrayList;
import java.util.List;

// 画面左上に、チェックした依頼（最大3つ）の名前と進み具合を小さく出す
public class QuestHud {

    private static final float SCALE = 0.8F;

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.options.renderDebug || ClientQuestData.hudHidden()) return;
        List<ResourceLocation> pinned = ClientQuestData.pinnedIds();
        if (pinned.isEmpty()) return;

        Font font = mc.font;
        List<Component> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (ResourceLocation id : pinned) {
            QuestDefinition quest = ClientQuestData.get(id);
            int[] progress = ClientQuestData.progress(id);
            lines.add(Component.literal(quest.title()));
            colors.add(quest.isDone(progress) ? 0xFF7CFC7C : QuestUi.GOLD);
            for (int i = 0; i < quest.objectives().size(); i++) {
                lines.add(Component.literal(" ").append(QuestUi.objectiveLine(quest.objectives().get(i), progress, i)));
                colors.add(0xFFFFFFFF);
            }
        }

        int w = 0;
        for (Component line : lines) w = Math.max(w, font.width(line));
        int h = lines.size() * 10;

        g.pose().pushPose();
        g.pose().translate(4, 4, 0);
        g.pose().scale(SCALE, SCALE, 1.0F);
        g.fill(-4, -3, w + 3, h + 1, 0x70000000);
        g.fill(-4, -3, -3, h + 1, 0xC0E6C36A);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 0, i * 10, colors.get(i), true);
        }
        g.pose().popPose();
    }
}
