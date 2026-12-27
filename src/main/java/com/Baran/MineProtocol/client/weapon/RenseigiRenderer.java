package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.block.TenkyuRenseigiBlockEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// 転球練成儀の、浮かぶ球体と、そのまわりを回る2つの輪
public class RenseigiRenderer implements BlockEntityRenderer<TenkyuRenseigiBlockEntity> {

    private static final ResourceLocation ORB = new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/renseigi_orb.png");
    private static final ResourceLocation RING = new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/renseigi_ring.png");
    private static final int STACKS = 10, SLICES = 16, SEGMENTS = 28;

    public RenseigiRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TenkyuRenseigiBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = (block.getLevel() == null ? 0 : block.getLevel().getGameTime() % 72000L) + partialTick;
        pose.pushPose();
        pose.translate(0.5D, 1.25D + Mth.sin(time * 0.06F) * 0.06D, 0.5D);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.5F));
        sphere(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ORB)), 0.22F);
        pose.popPose();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.2F));
        pose.mulPose(Axis.XP.rotationDegrees(65.0F));
        ring(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RING)), 0.36F, light);
        pose.popPose();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-time * 1.7F));
        pose.mulPose(Axis.ZP.rotationDegrees(55.0F));
        ring(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RING)), 0.44F, light);
        pose.popPose();

        pose.popPose();
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int light, float nx, float ny, float nz) {
        buffer.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.normal(), nx, ny, nz).endVertex();
    }

    private static void spherePoint(PoseStack.Pose pose, VertexConsumer buffer, float r, int stack, int slice) {
        float phi = Mth.PI * stack / STACKS, theta = Mth.TWO_PI * slice / SLICES;
        float x = Mth.sin(phi) * Mth.cos(theta), y = Mth.cos(phi), z = Mth.sin(phi) * Mth.sin(theta);
        // 球は自分で光って見えるように、いつも最大の明るさにする
        vertex(pose, buffer, x * r, y * r, z * r, (float) slice / SLICES, (float) stack / STACKS, LightTexture.FULL_BRIGHT, x, y, z);
    }

    private static void sphere(PoseStack stackPose, VertexConsumer buffer, float r) {
        PoseStack.Pose pose = stackPose.last();
        for (int i = 0; i < STACKS; i++) {
            for (int j = 0; j < SLICES; j++) {
                spherePoint(pose, buffer, r, i, j);
                spherePoint(pose, buffer, r, i + 1, j);
                spherePoint(pose, buffer, r, i + 1, j + 1);
                spherePoint(pose, buffer, r, i, j + 1);
            }
        }
    }

    // 四角い断面の輪。水平な輪を描き、傾きは呼び出し側で付ける
    private static void ring(PoseStack stackPose, VertexConsumer buffer, float r, int light) {
        PoseStack.Pose pose = stackPose.last();
        float half = 0.018F, in = r - half, out = r + half;
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            float u0 = (i % 4) / 4.0F, u1 = u0 + 0.25F;
            quad(pose, buffer, light, u0, u1, 0, 1, 0, ca * in, half, sa * in, ca * out, half, sa * out, cb * out, half, sb * out, cb * in, half, sb * in);
            quad(pose, buffer, light, u0, u1, 0, -1, 0, ca * out, -half, sa * out, ca * in, -half, sa * in, cb * in, -half, sb * in, cb * out, -half, sb * out);
            quad(pose, buffer, light, u0, u1, ca, 0, sa, ca * out, half, sa * out, ca * out, -half, sa * out, cb * out, -half, sb * out, cb * out, half, sb * out);
            quad(pose, buffer, light, u0, u1, -ca, 0, -sa, ca * in, -half, sa * in, ca * in, half, sa * in, cb * in, half, sb * in, cb * in, -half, sb * in);
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, float u0, float u1, float nx, float ny, float nz,
                             float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
        vertex(pose, buffer, x1, y1, z1, u0, 0, light, nx, ny, nz);
        vertex(pose, buffer, x2, y2, z2, u0, 1, light, nx, ny, nz);
        vertex(pose, buffer, x3, y3, z3, u1, 1, light, nx, ny, nz);
        vertex(pose, buffer, x4, y4, z4, u1, 0, light, nx, ny, nz);
    }
}
