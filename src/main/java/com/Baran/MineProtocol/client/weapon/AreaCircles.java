package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.SkillFxPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

// スキルのエリアの範囲を、光る円と低い光の壁で見せる（まわりのプレイヤーにも見える）。赤が攻撃、紫がバフ、青が回復
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class AreaCircles {

    private static final float FADE_IN = 3.0F, FADE_OUT = 8.0F, WALL = 0.9F;

    private record Area(int owner, boolean follow, ResourceKey<Level> level, Vec3 pos, float radius, int color, long start, long end) {
    }

    private static final List<Area> AREAS = new ArrayList<>();

    public static void receive(SkillFxPacket msg) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        switch (msg.type()) {
            case SkillFxPacket.BOTH_HANDS -> ShieldRender.swingBoth(msg.owner(), now);
            case SkillFxPacket.CLEAR -> AREAS.removeIf(a -> a.owner == msg.owner());
            default -> {
                boolean follow = msg.type() == SkillFxPacket.AURA;
                // 一緒に動く円は、続いている間は出し直さずに延ばす
                boolean longer = follow && AREAS.removeIf(a -> a.follow && a.owner == msg.owner());
                AREAS.add(new Area(msg.owner(), follow, level.dimension(), msg.pos(), msg.radius(), msg.color(), longer ? now - (long) FADE_IN : now, now + msg.ticks()));
            }
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || AREAS.isEmpty()) return;
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        AREAS.removeIf(a -> now >= a.end || now < a.start - 100 || a.level != level.dimension());
        if (AREAS.isEmpty()) return;
        float time = now + event.getPartialTick();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        for (Area a : AREAS) {
            Vec3 pos = a.pos;
            if (a.follow) {
                Entity owner = level.getEntity(a.owner);
                if (owner == null) continue;
                pos = owner.getPosition(event.getPartialTick());
            }
            // 出るときと消えるときは、少しずつ変える
            float alpha = Mth.clamp(Math.min((time - a.start) / FADE_IN, (a.end - time) / FADE_OUT), 0.0F, 1.0F);
            float glow = alpha * (0.85F + 0.15F * Mth.sin(time * 0.25F));
            Vec3 offset = pos.subtract(event.getCamera().getPosition());
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(offset.x, offset.y + 0.07D, offset.z);
            Matrix4f matrix = pose.last().pose();
            AimCircle.band(matrix, 0, a.radius, a.color, 0.10F * alpha, 0.26F * alpha);
            AimCircle.band(matrix, a.radius - 0.16F, a.radius, a.color, 0.95F * glow, 0.95F * glow);
            // 坂や段差でも見えるように、壁は少し下から立てる
            AimCircle.wall(matrix, a.radius, -0.6F, WALL, a.color, 0.55F * glow);
            pose.popPose();
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
