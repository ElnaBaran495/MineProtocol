package com.Baran.MineProtocol.client.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.client.gui.overlay.ForgeGui;

// 必殺技のカットイン。「ピキーン！」と同時に、自分のスキンの顔が入ったななめの帯が横切る。
// 照準が隠れないように、画面の上のほうに短い時間だけ出す
public class UltCutIn {

    // 全体の長さ、開く時間、閉じる時間（ミリ秒）
    private static final int LENGTH = 850, OPEN = 110, CLOSE = 160;
    // 帯の高さと、中心の高さ（画面の高さに対する割合）、かたむき
    private static final float HEIGHT = 0.26F, CENTER = 0.27F, TILT = -6.0F;
    // 顔の8ドットのうち、帯に見せる行（目が真ん中に来るようにする）
    private static final int TOP = 2, ROWS = 5;

    private static long start = -LENGTH;
    private static int color;

    public static void start(int color) {
        UltCutIn.color = color;
        start = Util.getMillis();
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        long time = Util.getMillis() - start;
        Minecraft mc = Minecraft.getInstance();
        if (time < 0 || time >= LENGTH || mc.options.hideGui || mc.player == null) return;
        AbstractClientPlayer player = mc.player;
        float open = ease(Math.min(1.0F, time / (float) OPEN)), close = Mth.clamp((LENGTH - time) / (float) CLOSE, 0.0F, 1.0F);
        float h = height * HEIGHT, reach = width * 0.75F;
        int alpha = (int) (close * 255.0F);

        g.pose().pushPose();
        g.pose().translate(width / 2.0F, height * CENTER, 300.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(TILT));
        // 開くときと閉じるときは、上下につぶす
        g.pose().scale(1.0F, open * close, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        int x = (int) reach, half = (int) (h / 2);
        g.fillGradient(-x, -half, x, half, tint(color, 0.95F, alpha * 9 / 10), tint(color, 0.45F, alpha * 9 / 10));
        // うしろへ流れる線
        for (int i = 0; i < 14; i++) {
            float speed = 0.9F + i % 5 * 0.35F, at = (i * 97 % 200) / 200.0F * reach * 2 - time * speed;
            float left = Mth.positiveModulo(at, reach * 2) - reach;
            int y = -half + 3 + i * 37 % Math.max(1, half * 2 - 6);
            g.fill((int) left, y, (int) left + 30 + i % 4 * 22, y + 1 + i % 2, alpha * (3 + i % 3) / 10 << 24 | 0xFFFFFF);
        }

        // 顔：右からすばやく入り、ゆっくり左へ流れ、最後に抜けていく
        float move = time < OPEN * 2 ? Mth.lerp(ease(time / (OPEN * 2.0F)), reach, width * 0.03F) : width * 0.03F - (time - OPEN * 2) * width * 0.00008F;
        if (close < 1.0F) move -= (1.0F - close) * (1.0F - close) * width * 0.4F;
        float dot = h / ROWS;
        ResourceLocation skin = player.getSkinTextureLocation();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, close);
        face(g, skin, move, dot, 8, 1.0F);
        // 髪など、外側の層は少し大きく重ねる
        if (player.isModelPartShown(PlayerModelPart.HAT)) face(g, skin, move, dot, 40, 1.07F);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // 帯の上下のふち
        for (int side = -1; side <= 1; side += 2) {
            int y = side * half;
            g.fill(-x, y - 2, x, y + 2, tint(color, 1.0F, alpha));
            g.fill(-x, y - 1, x, y + 1, alpha << 24 | 0xFFFFFF);
        }
        RenderSystem.disableBlend();
        g.pose().popPose();
    }

    private static void face(GuiGraphics g, ResourceLocation skin, float x, float dot, int u, float grow) {
        g.pose().pushPose();
        g.pose().translate(x, 0.0F, 0.0F);
        g.pose().scale(dot * grow, dot, 1.0F);
        g.pose().translate(-4.0F, -ROWS / 2.0F, 0.0F);
        g.blit(skin, 0, 0, 8, ROWS, u, 8 + TOP, 8, ROWS, 64, 64);
        g.pose().popPose();
    }

    private static float ease(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    private static int tint(int color, float light, int alpha) {
        return alpha << 24 | (int) ((color >> 16 & 255) * light) << 16 | (int) ((color >> 8 & 255) * light) << 8 | (int) ((color & 255) * light);
    }
}
