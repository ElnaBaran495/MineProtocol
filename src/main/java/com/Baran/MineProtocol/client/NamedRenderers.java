package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.entity.named.NamedHoglin;
import com.Baran.MineProtocol.entity.named.NamedSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.BlazeRenderer;
import net.minecraft.client.renderer.entity.GhastRenderer;
import net.minecraft.client.renderer.entity.WitherSkeletonRenderer;
import net.minecraft.client.renderer.entity.GuardianRenderer;
import net.minecraft.client.renderer.entity.ShulkerRenderer;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.client.renderer.entity.DrownedRenderer;
import net.minecraft.client.renderer.entity.StrayRenderer;
import net.minecraft.client.renderer.entity.CaveSpiderRenderer;
import net.minecraft.client.renderer.entity.WitchRenderer;
import net.minecraft.client.renderer.entity.PhantomRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.MagmaCubeRenderer;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.model.HoglinModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Witch;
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
        event.registerEntityRenderer(ModEntities.NAMED_PIGLIN.get(), context -> new BigPiglin(context, "piglin", ModelLayers.PIGLIN, ModelLayers.PIGLIN_INNER_ARMOR, ModelLayers.PIGLIN_OUTER_ARMOR, false));
        event.registerEntityRenderer(ModEntities.NAMED_ZOMBIFIED_PIGLIN.get(), context -> new BigPiglin(context, "zombified_piglin", ModelLayers.ZOMBIFIED_PIGLIN, ModelLayers.ZOMBIFIED_PIGLIN_INNER_ARMOR, ModelLayers.ZOMBIFIED_PIGLIN_OUTER_ARMOR, true));
        event.registerEntityRenderer(ModEntities.NAMED_IRON_GOLEM.get(), BigGolem::new);
        event.registerEntityRenderer(ModEntities.NAMED_BLAZE.get(), BigBlaze::new);
        event.registerEntityRenderer(ModEntities.NAMED_GHAST.get(), BigGhast::new);
        event.registerEntityRenderer(ModEntities.NAMED_WITHER_SKELETON.get(), BigWitherSkeleton::new);
        event.registerEntityRenderer(ModEntities.NAMED_GUARDIAN.get(), BigGuardian::new);
        event.registerEntityRenderer(ModEntities.NAMED_SHULKER.get(), BigShulker::new);
        event.registerEntityRenderer(ModEntities.NAMED_ZOMBIE_VILLAGER.get(), BigZombieVillager::new);
        event.registerEntityRenderer(ModEntities.NAMED_HOGLIN.get(), BigHoglin::new);
        event.registerEntityRenderer(ModEntities.NAMED_PIGLIN_BRUTE.get(), context -> new BigPiglin(context, "piglin_brute", ModelLayers.PIGLIN_BRUTE, ModelLayers.PIGLIN_BRUTE_INNER_ARMOR, ModelLayers.PIGLIN_BRUTE_OUTER_ARMOR, false));
        event.registerEntityRenderer(ModEntities.NAMED_HUSK.get(), BigHusk::new);
        event.registerEntityRenderer(ModEntities.NAMED_DROWNED.get(), BigDrowned::new);
        event.registerEntityRenderer(ModEntities.NAMED_STRAY.get(), BigStray::new);
        event.registerEntityRenderer(ModEntities.NAMED_CAVE_SPIDER.get(), BigCaveSpider::new);
        event.registerEntityRenderer(ModEntities.NAMED_WITCH.get(), BigWitch::new);
        // ファントム、スライム、マグマキューブは、自分の大きさの値で大きくなる
        event.registerEntityRenderer(ModEntities.NAMED_PHANTOM.get(), PhantomRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_SLIME.get(), SlimeRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_MAGMA_CUBE.get(), MagmaCubeRenderer::new);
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

    private static class BigPiglin extends PiglinRenderer {

        private final ResourceLocation texture;

        BigPiglin(EntityRendererProvider.Context context, String name, ModelLayerLocation body, ModelLayerLocation inner, ModelLayerLocation outer, boolean oneEar) {
            super(context, body, inner, outer, oneEar);
            shadowRadius *= SIZE;
            texture = new ResourceLocation("textures/entity/piglin/" + name + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(Mob entity) {
            return texture;
        }

        @Override
        protected void scale(Mob entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(SIZE, SIZE, SIZE);
        }
    }

    // もともと大きいので、1.3倍にとどめる
    private static class BigGolem extends IronGolemRenderer {

        BigGolem(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.3F;
        }

        @Override
        protected void scale(IronGolem entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.3F, 1.3F, 1.3F);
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

    private static class BigHusk extends HuskRenderer {

        BigHusk(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.4F;
        }

        @Override
        protected void scale(Zombie entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.4F, 1.4F, 1.4F);
        }
    }

    private static class BigDrowned extends DrownedRenderer {

        BigDrowned(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.5F;
        }

        @Override
        protected void scale(Drowned entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.5F, 1.5F, 1.5F);
        }
    }

    private static class BigStray extends StrayRenderer {

        BigStray(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.5F;
        }

        @Override
        protected void scale(AbstractSkeleton entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.5F, 1.5F, 1.5F);
        }
    }

    private static class BigCaveSpider extends CaveSpiderRenderer {

        BigCaveSpider(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 2.0F;
        }

        @Override
        protected void scale(CaveSpider entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(2.0F, 2.0F, 2.0F);
        }
    }

    private static class BigWitch extends WitchRenderer {

        BigWitch(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.5F;
        }

        @Override
        protected void scale(Witch entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.5F, 1.5F, 1.5F);
        }
    }

    private static class BigBlaze extends BlazeRenderer {

        BigBlaze(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.5F;
        }

        @Override
        protected void scale(Blaze entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.5F, 1.5F, 1.5F);
        }
    }

    private static class BigGhast extends GhastRenderer {

        BigGhast(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.25F;
        }

        @Override
        protected void scale(Ghast entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.25F, 1.25F, 1.25F);
        }
    }

    private static class BigWitherSkeleton extends WitherSkeletonRenderer {

        BigWitherSkeleton(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.45F;
        }

        @Override
        protected void scale(AbstractSkeleton entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.45F, 1.45F, 1.45F);
        }
    }

    private static class BigGuardian extends GuardianRenderer {

        BigGuardian(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.5F;
        }

        @Override
        protected void scale(Guardian entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.5F, 1.5F, 1.5F);
        }
    }

    private static class BigShulker extends ShulkerRenderer {

        BigShulker(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.3F;
        }

        @Override
        protected void scale(Shulker entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.3F, 1.3F, 1.3F);
        }
    }

    private static class BigZombieVillager extends ZombieVillagerRenderer {

        BigZombieVillager(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius *= 1.5F;
        }

        @Override
        protected void scale(ZombieVillager entity, PoseStack pose, float partialTick) {
            super.scale(entity, pose, partialTick);
            pose.scale(1.5F, 1.5F, 1.5F);
        }
    }

    // ネームドのホグリンは、普通のホグリンとは別の生き物なので、モデルだけを借りる
    private static class BigHoglin extends MobRenderer<NamedHoglin, HoglinModel<NamedHoglin>> {

        private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/hoglin/hoglin.png");

        BigHoglin(EntityRendererProvider.Context context) {
            super(context, new HoglinModel<>(context.bakeLayer(ModelLayers.HOGLIN)), 1.0F);
        }

        @Override
        public ResourceLocation getTextureLocation(NamedHoglin entity) {
            return TEXTURE;
        }

        @Override
        protected void scale(NamedHoglin entity, PoseStack pose, float partialTick) {
            pose.scale(1.4F, 1.4F, 1.4F);
        }
    }
}
