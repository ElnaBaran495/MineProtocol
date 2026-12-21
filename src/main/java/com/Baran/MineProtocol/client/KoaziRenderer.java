package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.KoaziEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.CodModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// 見た目：モデルはバニラのタラをそのまま借りて、テクスチャだけアジにする
public class KoaziRenderer extends MobRenderer<KoaziEntity, CodModel<KoaziEntity>> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/koazi.png");

    public KoaziRenderer(EntityRendererProvider.Context context) {
        super(context, new CodModel<>(context.bakeLayer(ModelLayers.COD)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(KoaziEntity entity) {
        return TEXTURE;
    }

    // 泳ぐときの体の揺れと、陸に上がったときに横倒しになる動き（バニラのタラと同じ）
    @Override
    protected void setupRotations(KoaziEntity entity, PoseStack pose, float ageInTicks, float bodyYaw, float partialTick) {
        super.setupRotations(entity, pose, ageInTicks, bodyYaw, partialTick);
        float swing = 4.3F * Mth.sin(0.6F * ageInTicks);
        pose.mulPose(Axis.YP.rotationDegrees(swing));
        if (!entity.isInWater()) {
            pose.translate(0.1F, 0.1F, -0.1F);
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
    }
}
