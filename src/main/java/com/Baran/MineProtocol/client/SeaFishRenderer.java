package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.SeaFish;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

// 追加した魚の見た目。アイテムの絵をふくらませた立体（FishShape）を、頭を進む向きに合わせて描く。
// 絵はどれも、左下が頭、右上が尾、左上が背中
public class SeaFishRenderer extends EntityRenderer<SeaFish> {

    // 絵ごとに、立体を1回だけ作る。絵を読み込み直したとき（F3+T）は、作り直す
    private record Made(TextureAtlasSprite sprite, FishShape shape) {
    }

    private static final Map<String, Made> SHAPES = new HashMap<>();

    public SeaFishRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.25F;
    }

    // 体の厚み（一番厚い所の半分。単位はドット）
    private static float fat(String kind) {
        return switch (kind.startsWith("oo") ? kind.substring(2) : kind) {
            case "koazi", "maazi" -> 1.9F;
            case "suzume" -> 1.5F;
            case "kujyaku" -> 2.2F;
            case "hugu" -> 3.2F;
            case "ankou" -> 3.0F;
            default -> 2.5F;
        };
    }

    // 魚のアイテムの立体（手に持って見せるときにも使う）
    public static FishShape shape(ItemStack stack, Level level) {
        String kind = ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
        TextureAtlasSprite sprite = Minecraft.getInstance().getItemRenderer().getModel(stack, level, null, 0).getParticleIcon(ModelData.EMPTY);
        Made made = SHAPES.get(kind);
        if (made == null || made.sprite != sprite) {
            made = new Made(sprite, new FishShape(sprite, fat(kind)));
            SHAPES.put(kind, made);
        }
        return made.shape;
    }

    @Override
    public void render(SeaFish fish, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = fish.tickCount + partialTick, size = fish.size();
        boolean lying = !fish.isInWater() && !fish.swimming;
        pose.pushPose();
        pose.translate(0.0F, lying ? 0.06F : fish.getBbHeight() / 2.0F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, fish.yBodyRotO, fish.yBodyRot)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, fish.xRotO, fish.getXRot())));
        // 尾を左右に振って泳ぐ。大きい魚ほど、ゆっくり
        float wave = age * 0.6F / Math.max(0.6F, size);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(wave) * 3.0F));
        // 陸に上がったときと倒れたときは、横たわる
        if (lying || fish.deathTime > 0) pose.mulPose(Axis.ZP.rotationDegrees(lying ? 90.0F : Math.min(1.0F, (fish.deathTime + partialTick) / 10.0F) * 90.0F));
        // 絵の頭（左下）を前に向ける
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-45.0F));
        pose.scale(size, size, size);
        shape(fish.look(), fish.level()).render(pose.last(), buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(fish))), light, OverlayTexture.pack(0.0F, fish.hurtTime > 0 || fish.deathTime > 0), wave, fish.deathTime > 0 ? 0.0F : lying ? 0.1F : 0.22F, fish.puff);
        pose.popPose();
        super.render(fish, yaw, partialTick, pose, buffer, light);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(SeaFish fish) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
