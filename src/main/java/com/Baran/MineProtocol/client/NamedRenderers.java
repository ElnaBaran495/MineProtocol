package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.entity.named.NamedSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.client.event.EntityRenderersEvent;

// ネームドエネミーの見た目。バニラのモデルを1.5倍の大きさで描く
public class NamedRenderers {

    private static final float SIZE = 1.5F;

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.NAMED_ZOMBIE.get(), BigZombie::new);
        event.registerEntityRenderer(ModEntities.NAMED_SKELETON.get(), BigSkeleton::new);
        event.registerEntityRenderer(ModEntities.NAMED_SPIDER.get(), BigSpider::new);
        event.registerEntityRenderer(ModEntities.NAMED_CREEPER.get(), BigCreeper::new);
        event.registerEntityRenderer(ModEntities.NAMED_ENDERMAN.get(), BigEnderman::new);
    }

    private static class BigZombie extends ZombieRenderer {

        BigZombie(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= SIZE;
        }

        @Override
        protected void scale(Zombie entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(SIZE, SIZE, SIZE);
        }
    }

    private static class BigSkeleton extends SkeletonRenderer {

        BigSkeleton(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= SIZE;
        }

        @Override
        protected void scale(AbstractSkeleton entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(SIZE, SIZE, SIZE);
        }
    }

    private static class BigSpider extends SpiderRenderer<NamedSpider> {

        BigSpider(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= SIZE;
        }

        @Override
        protected void scale(NamedSpider entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(SIZE, SIZE, SIZE);
        }
    }

    private static class BigCreeper extends CreeperRenderer {

        BigCreeper(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= SIZE;
        }

        @Override
        protected void scale(Creeper entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(SIZE, SIZE, SIZE);
        }
    }

    private static class BigEnderman extends EndermanRenderer {

        BigEnderman(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= SIZE;
        }

        @Override
        protected void scale(EnderMan entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(SIZE, SIZE, SIZE);
        }
    }
}
