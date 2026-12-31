package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.entity.NappoEntity;
import com.Baran.MineProtocol.entity.UriboEntity;
import com.Baran.MineProtocol.entity.summon.SummonEntity;
import com.Baran.MineProtocol.imagine.BKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

// Bイマジンで呼び出したMobの見た目。画面の中だけのMobを1体用意して、バニラの描画にそのまま描かせる
public class SummonRenderer extends EntityRenderer<SummonEntity> {

    private static final int APPEAR = 4, SWING = 8;

    private static final ItemStack BOTTLE = PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.SWIFTNESS);

    private static class Body {
        Entity mob;
        int look = -1, tick = -1, pose, poseStart;
    }

    private final Map<SummonEntity, Body> bodies = new HashMap<>();
    private final NpcBody feste, einrain;

    public SummonRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4F;
        feste = new NpcBody(context, "feste");
        einrain = new NpcBody(context, "einrain");
    }

    private static Entity create(SummonEntity summon, Body body, int look) {
        Level level = summon.level();
        if (look == SummonEntity.BOTTLE) return null;
        if (look == SummonEntity.ARROW) return new Arrow(EntityType.ARROW, level);
        return switch (BKind.values()[Math.min(look, BKind.values().length - 1)]) {
            case ZOMBIE -> {
                Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
                zombie.setAggressive(true);
                yield zombie;
            }
            case SKELETON -> {
                Skeleton skeleton = new Skeleton(EntityType.SKELETON, level);
                skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                skeleton.setAggressive(true);
                yield skeleton;
            }
            case SPIDER -> new Spider(EntityType.SPIDER, level);
            case CREEPER -> new Creeper(EntityType.CREEPER, level) {
                @Override
                public float getSwelling(float partialTick) {
                    return body.pose == SummonEntity.SWELL ? Mth.clamp((summon.tickCount - body.poseStart + partialTick) / SummonEntity.SWELL_TICKS, 0.0F, 1.0F) : 0.0F;
                }
            };
            case ENDERMAN -> new EnderMan(EntityType.ENDERMAN, level) {
                @Override
                public boolean isCreepy() {
                    return true;
                }
            };
            case NAPPO_A -> nappo(level, "purple");
            case NAPPO_B -> nappo(level, "green");
            case PINK_URIBO -> new UriboEntity(ModEntities.URIBO.get(), level) {
                @Override
                public String skin() {
                    return "pink";
                }

                // 現れてすぐ、横たわる
                @Override
                public float restAmount(float partialTick) {
                    return Mth.clamp((summon.tickCount + partialTick - 4.0F) / 7.0F, 0.0F, 1.0F);
                }
            };
            case CAT -> {
                Cat cat = new Cat(EntityType.CAT, level);
                CatVariant tabby = BuiltInRegistries.CAT_VARIANT.get(CatVariant.TABBY);
                if (tabby != null) cat.setVariant(tabby);
                cat.setInSittingPose(true);
                yield cat;
            }
            case CHICKEN -> new Chicken(EntityType.CHICKEN, level);
            // NPCは NpcBody が描く
            default -> null;
        };
    }

    // 踊り続けるナッポ
    private static NappoEntity nappo(Level level, String skin) {
        return new NappoEntity(ModEntities.NAPPO.get(), level) {
            @Override
            public String skin() {
                return skin;
            }

            @Override
            public int act() {
                return DANCE;
            }

            @Override
            public float actTime(float age) {
                return age % DANCE_TICKS;
            }
        };
    }

    @Override
    public void render(SummonEntity summon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        if (!bodies.containsKey(summon)) {
            // 消えたものを片付けてから足す
            bodies.keySet().removeIf(Entity::isRemoved);
            bodies.put(summon, new Body());
        }
        Body body = bodies.get(summon);
        if (body.look != summon.look()) {
            body.look = summon.look();
            body.mob = create(summon, body, body.look);
        }
        if (body.pose != summon.pose()) {
            body.pose = summon.pose();
            body.poseStart = summon.tickCount;
        }
        Entity mob = body.mob;
        if (body.look == SummonEntity.BOTTLE) {
            // 回りながら飛ぶ瓶
            pose.pushPose();
            pose.translate(0.0F, 0.15F, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-summon.getYRot()));
            pose.mulPose(Axis.XP.rotationDegrees((summon.tickCount + partialTick) * 40.0F));
            Minecraft.getInstance().getItemRenderer().renderStatic(BOTTLE, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffer, summon.level(), 0);
            pose.popPose();
            return;
        }
        if (mob == null) {
            BKind kind = BKind.values()[body.look];
            float age = summon.tickCount + partialTick, size = Mth.clamp(age / APPEAR, 0.05F, 1.0F);
            pose.pushPose();
            pose.scale(size, size, size);
            (kind == BKind.FESTE_A || kind == BKind.FESTE_B ? feste : einrain).render(kind, age, body.pose == SummonEntity.HIT ? age - body.poseStart : -1.0F,
                    Mth.rotLerp(partialTick, summon.yRotO, summon.getYRot()), pose, buffer, light);
            pose.popPose();
            return;
        }
        mob.setPos(summon.position());
        mob.tickCount = summon.tickCount;
        mob.setYRot(summon.getYRot());
        mob.yRotO = summon.yRotO;
        mob.setXRot(summon.getXRot());
        mob.xRotO = summon.xRotO;
        if (mob instanceof LivingEntity living) {
            living.yBodyRot = living.yHeadRot = summon.getYRot();
            living.yBodyRotO = living.yHeadRotO = summon.yRotO;
            if (body.tick != summon.tickCount) {
                double x = summon.getX() - summon.xo, z = summon.getZ() - summon.zo;
                living.walkAnimation.update(Math.min(1.0F, (float) Math.sqrt(x * x + z * z) * 4.0F), 0.4F);
                body.tick = summon.tickCount;
            }
            // 殴る動き
            float since = summon.tickCount - body.poseStart + partialTick;
            float swing = body.pose == SummonEntity.HIT && since < SWING ? since / SWING : 0.0F;
            living.attackAnim = living.oAttackAnim = swing;
            // ネコは、頭を下げて前足をなめる
            if (mob instanceof Cat cat) {
                float lick = 20.0F + Mth.sin((summon.tickCount + partialTick) * 0.6F) * 12.0F;
                cat.setXRot(lick);
                cat.xRotO = lick;
            }
            // ニワトリは、鳴くときに羽をばたつかせる
            if (mob instanceof Chicken chicken) {
                chicken.flapSpeed = chicken.oFlapSpeed = summon.tickCount >= 12 && summon.tickCount < 36 ? 1.0F : 0.0F;
                chicken.flap = chicken.oFlap = (summon.tickCount + partialTick) * 1.2F;
            }
        }
        pose.pushPose();
        // 出てくるときは、すばやく大きくなる
        if (body.look != SummonEntity.ARROW) {
            float size = Mth.clamp((summon.tickCount + partialTick) / APPEAR, 0.05F, 1.0F);
            pose.scale(size, size, size);
        }
        entityRenderDispatcher.getRenderer(mob).render(mob, Mth.rotLerp(partialTick, summon.yRotO, summon.getYRot()), partialTick, pose, buffer, light);
        pose.popPose();
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(SummonEntity summon) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
