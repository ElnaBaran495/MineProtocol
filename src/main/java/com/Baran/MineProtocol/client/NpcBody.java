package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.imagine.BKind;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

// Bイマジンで呼び出すNPCの体（細い腕のスキン）。
// スキンの外側の層は、1ドットずつ小さな箱にして浮き出させるので、髪や服が立体に見える
public class NpcBody {

    // 浮き出させる厚み（ドット）
    private static final float HEAD = 0.9F, CLOTH = 0.6F;

    // 平らな面1枚。角4つの位置、向き、絵の場所
    private record Quad(float[] at, float nx, float ny, float nz, float u, float v) {
    }

    private record Limb(ModelPart part, List<Quad> layer) {
    }

    private final ResourceLocation skin;
    private final Limb head, body, rightArm, leftArm, rightLeg, leftLeg;
    private final List<Limb> limbs;

    public NpcBody(EntityRendererProvider.Context context, String name) {
        skin = new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/npc/" + name + ".png");
        ModelPart root = context.bakeLayer(ModelLayers.PLAYER_SLIM);
        NativeImage image = null;
        try (InputStream in = context.getResourceManager().open(skin)) {
            image = NativeImage.read(in);
        } catch (IOException e) {
            // 絵が読めなくても、浮き出しなしで描く
        }
        head = limb(root, "head", image, 32, 0, -4, -8, -4, 8, 8, 8, HEAD);
        body = limb(root, "body", image, 16, 32, -4, 0, -2, 8, 12, 4, CLOTH);
        rightArm = limb(root, "right_arm", image, 40, 32, -2, -2, -2, 3, 12, 4, CLOTH);
        leftArm = limb(root, "left_arm", image, 48, 48, -1, -2, -2, 3, 12, 4, CLOTH);
        rightLeg = limb(root, "right_leg", image, 0, 32, -2, 0, -2, 4, 12, 4, CLOTH);
        leftLeg = limb(root, "left_leg", image, 0, 48, -2, 0, -2, 4, 12, 4, CLOTH);
        limbs = List.of(head, body, rightArm, leftArm, rightLeg, leftLeg);
        if (image != null) image.close();
    }

    // ---------- 外側の層を箱にする ----------

    private static boolean solid(NativeImage image, int x, int y) {
        return (image.getPixelRGBA(x, y) >>> 24) >= 128;
    }

    private static Limb limb(ModelPart root, String name, NativeImage image, int u, int v, float x, float y, float z, int w, int h, int d, float t) {
        List<Quad> quads = new ArrayList<>();
        if (image != null) {
            float x1 = x + w, y1 = y + h, z1 = z + d;
            // 前、うしろ、右、左、上、下。絵の横と縦が、体のどちら向きに並ぶかを渡す
            face(quads, image, u + d, v + d, w, h, new float[]{x, y, z}, new float[]{1, 0, 0}, new float[]{0, 1, 0}, new float[]{0, 0, -t});
            face(quads, image, u + d * 2 + w, v + d, w, h, new float[]{x1, y, z1}, new float[]{-1, 0, 0}, new float[]{0, 1, 0}, new float[]{0, 0, t});
            face(quads, image, u, v + d, d, h, new float[]{x, y, z1}, new float[]{0, 0, -1}, new float[]{0, 1, 0}, new float[]{-t, 0, 0});
            face(quads, image, u + d + w, v + d, d, h, new float[]{x1, y, z}, new float[]{0, 0, 1}, new float[]{0, 1, 0}, new float[]{t, 0, 0});
            face(quads, image, u + d, v, w, d, new float[]{x, y, z1}, new float[]{1, 0, 0}, new float[]{0, 0, -1}, new float[]{0, -t, 0});
            face(quads, image, u + d + w, v, w, d, new float[]{x, y1, z1}, new float[]{1, 0, 0}, new float[]{0, 0, -1}, new float[]{0, t, 0});
        }
        return new Limb(root.getChild(name), quads);
    }

    // from：絵の左上の角、a：絵の右へ1ドット、b：絵の下へ1ドット、out：外側へ
    private static void face(List<Quad> quads, NativeImage image, int u, int v, int w, int h, float[] from, float[] a, float[] b, float[] out) {
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                if (!solid(image, u + i, v + j)) continue;
                float cu = (u + i + 0.5F) / 64.0F, cv = (v + j + 0.5F) / 64.0F;
                float[] p = add(from, a, i, b, j), top = add(p, out, 1, out, 0);
                quads.add(quad(top, a, b, out, cu, cv));
                // 横の面は、となりが空いているところだけ
                if (i == 0 || !solid(image, u + i - 1, v + j)) quads.add(quad(p, b, out, minus(a), cu, cv));
                if (i == w - 1 || !solid(image, u + i + 1, v + j)) quads.add(quad(add(p, a, 1, a, 0), b, out, a, cu, cv));
                if (j == 0 || !solid(image, u + i, v + j - 1)) quads.add(quad(p, a, out, minus(b), cu, cv));
                if (j == h - 1 || !solid(image, u + i, v + j + 1)) quads.add(quad(add(p, b, 1, b, 0), a, out, b, cu, cv));
            }
        }
    }

    private static float[] add(float[] p, float[] a, float i, float[] b, float j) {
        return new float[]{p[0] + a[0] * i + b[0] * j, p[1] + a[1] * i + b[1] * j, p[2] + a[2] * i + b[2] * j};
    }

    private static float[] minus(float[] a) {
        return new float[]{-a[0], -a[1], -a[2]};
    }

    private static Quad quad(float[] p, float[] a, float[] b, float[] normal, float u, float v) {
        float[] q = add(p, a, 1, b, 0), r = add(p, a, 1, b, 1), s = add(p, a, 0, b, 1);
        float length = Mth.sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]);
        return new Quad(new float[]{p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2], s[0], s[1], s[2]},
                normal[0] / length, normal[1] / length, normal[2] / length, u, v);
    }

    // ---------- 動き ----------

    // age：現れてからの時間、hit：技を出してからの時間（まだなら負の値）
    public void render(BKind kind, float age, float hit, float yaw, PoseStack pose, MultiBufferSource buffers, int light) {
        for (Limb limb : limbs) limb.part.resetPose();
        float jump = animate(kind, age, hit);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(-0.9375F, -0.9375F, 0.9375F);
        pose.translate(0.0F, -1.501F - jump / 16.0F, 0.0F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(skin));
        for (Limb limb : limbs) {
            limb.part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.pushPose();
            limb.part.translateAndRotate(pose);
            Matrix4f matrix = pose.last().pose();
            Matrix3f normal = pose.last().normal();
            for (Quad q : limb.layer) {
                for (int i = 0; i < 12; i += 3) {
                    buffer.vertex(matrix, q.at[i] / 16.0F, q.at[i + 1] / 16.0F, q.at[i + 2] / 16.0F).color(255, 255, 255, 255).uv(q.u, q.v)
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normal, q.nx, q.ny, q.nz).endVertex();
                }
            }
            pose.popPose();
        }
        pose.popPose();
    }

    // 体を動かし、浮く高さ（ドット）を返す
    private float animate(BKind kind, float age, float hit) {
        ModelPart right = rightArm.part, left = leftArm.part;
        float breath = Mth.sin(age * 0.12F) * 0.04F;
        right.zRot = 0.08F + breath;
        left.zRot = -0.08F - breath;
        switch (kind) {
            case FESTE_A -> {
                // 振りかぶって、瓶を投げる
                float back = ease(age / 9.0F), go = hit < 0.0F ? 0.0F : ease(hit / 4.0F), rest = hit < 0.0F ? 0.0F : ease((hit - 5.0F) / 6.0F);
                right.xRot = Mth.lerp(rest, Mth.lerp(go, -3.4F * back, -0.6F), 0.0F);
                body.part.yRot = (0.5F * back - 0.9F * go) * (1.0F - rest);
                left.xRot = (-0.7F * back + 1.1F * go) * (1.0F - rest);
                rightLeg.part.xRot = 0.35F * back * (1.0F - rest);
                leftLeg.part.xRot = -0.35F * back * (1.0F - rest);
            }
            case FESTE_B -> {
                // 両手を上げて、跳ねながら応援する
                float in = ease(age / 5.0F), beat = age * 0.45F;
                right.xRot = -2.6F * in + Mth.sin(beat) * 0.5F * in;
                left.xRot = -2.6F * in - Mth.sin(beat) * 0.5F * in;
                right.zRot = -0.35F * in;
                left.zRot = 0.35F * in;
                head.part.zRot = Mth.sin(beat) * 0.12F * in;
                rightLeg.part.xRot = Mth.sin(beat) * 0.25F * in;
                leftLeg.part.xRot = -Mth.sin(beat) * 0.25F * in;
                return Math.abs(Mth.sin(beat)) * 3.5F * in;
            }
            case EINRAIN_A -> {
                // 胸の前で手を合わせて祈る。少し浮く
                float in = ease(age / 8.0F);
                right.xRot = left.xRot = -1.15F * in + breath;
                right.yRot = -0.55F * in;
                left.yRot = 0.55F * in;
                right.zRot = left.zRot = 0.0F;
                head.part.xRot = 0.3F * in;
                rightLeg.part.xRot = 0.12F * in;
                leftLeg.part.xRot = 0.22F * in;
                return (2.0F + Mth.sin(age * 0.12F)) * in;
            }
            case EINRAIN_B -> {
                // 右手を高く上げ、振り下ろして結界を広げる
                float up = ease(age / 8.0F), down = hit < 0.0F ? 0.0F : ease(hit / 4.0F);
                right.xRot = Mth.lerp(down, -2.9F * up, -1.3F);
                left.xRot = -0.5F * down;
                left.zRot = -0.5F * up;
                head.part.xRot = -0.2F * up + 0.35F * down;
                return 1.5F * up * (1.0F - down);
            }
            default -> {
            }
        }
        return 0.0F;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
