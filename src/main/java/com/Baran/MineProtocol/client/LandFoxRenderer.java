package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.LandFox;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class LandFoxRenderer extends MobRenderer<LandFox, LandFoxModel> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/land_fox.png");

    public LandFoxRenderer(EntityRendererProvider.Context context) {
        super(context, new LandFoxModel(context.bakeLayer(ModelLayers.WOLF)), 0.5F);
    }

    @Override
    protected void scale(LandFox fox, PoseStack pose, float partialTick) {
        pose.scale(fox.size(), fox.size(), fox.size());
        shadowRadius = 0.5F * fox.size();
    }

    @Override
    public ResourceLocation getTextureLocation(LandFox fox) {
        return TEXTURE;
    }
}
