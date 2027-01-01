package com.Baran.MineProtocol.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

// 魚の絵（1枚の平らな絵）を、1ドットずつ箱にしてふくらませた立体。
// 体の真ん中は厚く、ふちとひれは薄い。色は絵のドットをそのまま使うので、絵を差し替えれば形も変わる
public class FishShape {

    private final TextureAtlasSprite sprite;
    private final int width, height;
    // それぞれのドットの、厚みの半分（0なら何もない）と、面の向き
    private final float[][] half;
    private final Vector3f[][] normal;

    // fat：一番厚い所の、厚みの半分（ドット）
    public FishShape(TextureAtlasSprite sprite, float fat) {
        this.sprite = sprite;
        width = sprite.contents().width();
        height = sprite.contents().height();
        half = new float[width][height];
        normal = new Vector3f[width][height];
        float[][] edge = new float[width][height];
        float deepest = 1.0F;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                edge[x][y] = edge(x, y);
                deepest = Math.max(deepest, edge[x][y]);
            }
        }
        float unit = width / 16.0F;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (edge[x][y] <= 0.0F) continue;
                // ふちからの深さで、丸くふくらませる。ふちから1ドットはひれや尾なので、薄いまま
                float t = Mth.clamp((edge[x][y] - 1.0F) / Math.max(1.0F, deepest - 1.0F), 0.0F, 1.0F);
                half[x][y] = Math.max(0.45F, fat * Mth.sqrt(1.0F - (1.0F - t) * (1.0F - t))) * unit;
            }
        }
        // となりとの段差をならす
        float[][] smooth = new float[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (half[x][y] <= 0.0F) continue;
                float sum = half[x][y] * 2.0F, count = 2.0F;
                for (int[] d : SIDES) {
                    if (half(x + d[0], y + d[1]) <= 0.0F) continue;
                    sum += half(x + d[0], y + d[1]);
                    count++;
                }
                smooth[x][y] = sum / count;
            }
        }
        for (int x = 0; x < width; x++) half[x] = smooth[x];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) normal[x][y] = new Vector3f(half(x - 1, y) - half(x + 1, y), half(x, y + 1) - half(x, y - 1), 1.6F * unit).normalize();
        }
    }

    private static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    private boolean solid(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height && (sprite.getPixelRGBA(0, x, y) >>> 24) > 25;
    }

    // 一番近い何もない場所までの遠さ
    private float edge(int x, int y) {
        if (!solid(x, y)) return 0.0F;
        float best = 99.0F;
        for (int i = -width; i <= width; i++) {
            for (int j = -height; j <= height; j++) {
                if (i * i + j * j < best * best && !solid(x + i, y + j)) best = Mth.sqrt(i * i + j * j);
            }
        }
        return best;
    }

    private float half(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? 0.0F : half[x][y];
    }

    // ---------- シマフグのお腹 ----------
    // ふくらむのは、口の下の白い所だけ（絵の左下。x は3から、y は10から下）。目や口や背中は動かさない

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    // その場所が、どれくらいお腹か（0〜1）
    private static float belly(float x, float y) {
        return Math.min(smooth((x - 2.6F) / 1.6F), smooth((y - 9.9F) / 1.3F));
    }

    private static float length(float x, float y) {
        return Mth.sqrt(x * x + y * y);
    }

    // 厚み：お腹は、風船のように丸く厚くなる
    private float puffed(int x, int y, float puff) {
        float h = half(x, y);
        if (h <= 0.0F || puff <= 0.0F) return h;
        float r = length(x + 0.5F - 5.4F, y + 0.5F - 12.4F) / 3.6F;
        return r >= 1.0F ? h : h + puff * 4.8F * belly(x + 0.5F, y + 0.5F) * Mth.sqrt(1.0F - r * r);
    }

    // 頭の先と尾の先の場所。絵の真ん中が0で、左下（頭）から右上（尾）へ測る。1が絵の一辺
    public float[] ends() {
        float head = 9.0F, tail = -9.0F;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (half[x][y] <= 0.0F) continue;
                float at = ((x + 0.5F) / width - (y + 0.5F) / height) * 0.7071F;
                head = Math.min(head, at);
                tail = Math.max(tail, at);
            }
        }
        return new float[]{head, tail};
    }

    // wave：体をくねらせる動きの進み具合、power：その大きさ（0なら動かない。マイナスなら、尾を止めて頭のほうを振る）、puff：お腹のふくらみ（0〜1）
    public void render(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, float wave, float power, float puff) {
        Matrix4f at = pose.pose();
        Matrix3f turn = pose.normal();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                float h = puffed(x, y, puff);
                if (h <= 0.0F) continue;
                float u = sprite.getU((x + 0.5F) * 16.0F / width), v = sprite.getV((y + 0.5F) * 16.0F / height);
                Vector3f n = normal[x][y];
                for (int side = -1; side <= 1; side += 2) {
                    point(at, turn, out, x, y, h * side, n.x, n.y, n.z * side, u, v, light, overlay, wave, power, puff);
                    point(at, turn, out, x, y + 1, h * side, n.x, n.y, n.z * side, u, v, light, overlay, wave, power, puff);
                    point(at, turn, out, x + 1, y + 1, h * side, n.x, n.y, n.z * side, u, v, light, overlay, wave, power, puff);
                    point(at, turn, out, x + 1, y, h * side, n.x, n.y, n.z * side, u, v, light, overlay, wave, power, puff);
                    // となりのほうが薄い所には、段の横の面を作る
                    for (int[] d : SIDES) {
                        float low = puffed(x + d[0], y + d[1], puff);
                        if (low >= h) continue;
                        int x0 = d[0] > 0 ? x + 1 : x, x1 = d[0] < 0 ? x : x + 1, y0 = d[1] > 0 ? y + 1 : y, y1 = d[1] < 0 ? y : y + 1;
                        // 段の面も、表の面に近い向きにして、影がきつくならないようにする
                        float nx = d[0] * 0.6F + n.x, ny = -d[1] * 0.6F + n.y, nz = n.z * side;
                        point(at, turn, out, x0, y0, low * side, nx, ny, nz, u, v, light, overlay, wave, power, puff);
                        point(at, turn, out, x1, y1, low * side, nx, ny, nz, u, v, light, overlay, wave, power, puff);
                        point(at, turn, out, x1, y1, h * side, nx, ny, nz, u, v, light, overlay, wave, power, puff);
                        point(at, turn, out, x0, y0, h * side, nx, ny, nz, u, v, light, overlay, wave, power, puff);
                    }
                }
            }
        }
    }

    private void point(Matrix4f at, Matrix3f turn, VertexConsumer out, float x, float y, float z, float nx, float ny, float nz, float u, float v, int light, int overlay, float wave, float power, float puff) {
        // 頭（左下）が0、尾（右上）が1。尾に近いほど大きく振れる
        float s = (x / width + 1.0F - y / height) / 2.0F;
        float far = power < 0.0F ? 1.0F - s : s, bend = Mth.sin(wave - far * 3.5F) * Math.abs(power) * far * far;
        if (puff > 0.0F) {
            // のどを中心に、お腹を外へ広げる
            float grow = 1.0F + puff * 1.9F * smooth(1.0F - length(x - 5.4F, y - 12.4F) / 6.5F) * belly(x, y);
            x = 4.2F + (x - 4.2F) * grow;
            y = 10.6F + (y - 10.6F) * grow;
        }
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        out.vertex(at, x / width - 0.5F, 0.5F - y / height, z / width + bend).color(255, 255, 255, 255).uv(u, v).overlayCoords(overlay).uv2(light)
                .normal(turn, nx / length, ny / length, nz / length).endVertex();
    }
}
