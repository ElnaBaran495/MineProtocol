package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.NappoSpit;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.LlamaSpitModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// ナッポの毒。形はラマのつばと同じ小さな粒の集まりで、色は紫
public class NappoSpitRenderer extends EntityRenderer<NappoSpit> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/nappo/spit.png");

    private final LlamaSpitModel<NappoSpit> model;

    public NappoSpitRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new LlamaSpitModel<>(context.bakeLayer(ModelLayers.LLAMA_SPIT));
    }

    @Override
    public void render(NappoSpit spit, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0D, 0.12D, 0.0D);
        // くるくる回りながら飛ぶ
        float turn = (spit.tickCount + partialTick) * 24.0F;
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, spit.yRotO, spit.getYRot()) - 90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(turn));
        pose.scale(0.85F, 0.85F, 0.85F);
        model.renderToBuffer(pose, buffer.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(spit, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(NappoSpit spit) {
        return TEXTURE;
    }
}
