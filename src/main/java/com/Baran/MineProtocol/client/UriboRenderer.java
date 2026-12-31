package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.UriboEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class UriboRenderer extends MobRenderer<UriboEntity, UriboModel> {

    // もとの形は高さ10ドット（0.6ブロック）と小さいので、少し大きく描く
    private static final float SCALE = 1.3F;

    public UriboRenderer(EntityRendererProvider.Context context) {
        super(context, new UriboModel(context.bakeLayer(UriboModel.LAYER)), 0.35F);
    }

    @Override
    protected void scale(UriboEntity uribo, PoseStack pose, float partialTick) {
        float size = SCALE * uribo.size();
        pose.scale(size, size, size);
        shadowRadius = 0.35F * uribo.size();
    }

    @Override
    public ResourceLocation getTextureLocation(UriboEntity uribo) {
        return new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/uribo/" + uribo.skin() + ".png");
    }
}
