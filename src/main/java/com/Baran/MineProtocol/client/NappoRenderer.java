package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.NappoEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class NappoRenderer extends MobRenderer<NappoEntity, NappoModel> {

    // もとのモデルは葉っぱの先まで37ドット。それを16ドット（1ブロック）に縮める
    private static final float SCALE = 16.0F / 37.0F;

    public NappoRenderer(EntityRendererProvider.Context context) {
        super(context, new NappoModel(context.bakeLayer(NappoModel.LAYER)), 0.25F);
    }

    @Override
    protected void scale(NappoEntity nappo, PoseStack pose, float partialTick) {
        float size = SCALE * nappo.size();
        pose.scale(size, size, size);
        shadowRadius = 0.25F * nappo.size();
    }

    @Override
    public ResourceLocation getTextureLocation(NappoEntity nappo) {
        return new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/nappo/" + nappo.skin() + ".png");
    }
}
