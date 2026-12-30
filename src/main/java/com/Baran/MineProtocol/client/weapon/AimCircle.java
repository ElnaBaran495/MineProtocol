package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.BowSkills;
import com.Baran.MineProtocol.weapon.SkillTools;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

// 弓のスキルを引いている間、エリアができる場所を円で見せる（自分にだけ見える）
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class AimCircle {

    private static final int PARTS = 48;
    // スキルの色のルールと同じ：攻撃は赤、バフは紫、回復は青
    private static final int[] COLORS = {0, 0xFF4040, 0, 0xB060FF, 0x40A0FF};

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        int skill = WeaponClientEvents.drawnSkill();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || skill < 0 || mc.player == null || BowSkills.AREA_RADIUS[skill] == 0) return;
        float partial = event.getPartialTick();
        Vec3 center = SkillTools.aim(mc.player, mc.player.getEyePosition(partial), mc.player.getViewVector(partial), BowSkills.AREA_RANGE[skill]);
        Vec3 offset = center.subtract(event.getCamera().getPosition());
        String id = skill < 4 ? WeaponKind.BOW.skills[skill] : "";
        float radius = (float) BowSkills.areaRadius(skill, ClientWeaponData.grade(id), ClientWeaponData.branch(id));
        if (radius == 0) return;
        int color = COLORS[skill];

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(offset.x, offset.y + 0.06D, offset.z);
        Matrix4f matrix = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        // 坂や草に隠れないように、手前に物があっても描く
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        band(matrix, 0, radius, color, 0.12F, 0.22F);
        band(matrix, radius - 0.12F, radius, color, 0.9F, 0.9F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void band(Matrix4f matrix, float inner, float outer, int color, float innerAlpha, float outerAlpha) {
        float r = (color >> 16 & 255) / 255.0F, g = (color >> 8 & 255) / 255.0F, b = (color & 255) / 255.0F;
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= PARTS; i++) {
            float a = i * Mth.TWO_PI / PARTS, x = Mth.cos(a), z = Mth.sin(a);
            buffer.vertex(matrix, x * inner, 0, z * inner).color(r, g, b, innerAlpha).endVertex();
            buffer.vertex(matrix, x * outer, 0, z * outer).color(r, g, b, outerAlpha).endVertex();
        }
        Tesselator.getInstance().end();
    }
}
