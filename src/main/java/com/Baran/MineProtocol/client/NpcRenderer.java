package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.NpcEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

// プレイヤーと同じ体の形（細い腕）でNPCを描く
public class NpcRenderer extends HumanoidMobRenderer<NpcEntity, PlayerModel<NpcEntity>> {

    public NpcRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(NpcEntity entity) {
        return new ResourceLocation(MineProtocol.MOD_ID, "textures/entity/npc/" + entity.getNpcType().id + ".png");
    }
}
