package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.NpcEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

// プレイヤーと同じ体の形でNPCを描く。イマジン研究所だけ太い腕、ほかは細い腕
public class NpcRenderer extends HumanoidMobRenderer<NpcEntity, PlayerModel<NpcEntity>> {

    private final PlayerModel<NpcEntity> slim;
    private final PlayerModel<NpcEntity> wide;

    public NpcRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
        this.slim = this.model;
        this.wide = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
    }

    @Override
    public void render(NpcEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        this.model = entity.getNpcType() == NpcEntity.Type.LAB ? wide : slim;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(NpcEntity entity) {
        return new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/npc/" + entity.getNpcType().id + ".png");
    }
}
