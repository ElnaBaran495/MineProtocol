package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.entity.KoaziEntity;
import com.Baran.MineProtocol.entity.LandFox;
import com.Baran.MineProtocol.entity.NappoEntity;
import com.Baran.MineProtocol.entity.SeaFish;
import com.Baran.MineProtocol.entity.UriboEntity;
import com.Baran.MineProtocol.entity.summon.SummonEntity;
import com.Baran.MineProtocol.imagine.BKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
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
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.entity.GlowSquid;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownTrident;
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

    private static final ItemStack FIRE = new ItemStack(Items.FIRE_CHARGE);
    private static final ItemStack SNOWBALL = new ItemStack(Items.SNOWBALL);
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
        if (look == SummonEntity.BOTTLE || look == SummonEntity.SNOWBALL || look == SummonEntity.FIREBALL || look == SummonEntity.BIG_FIREBALL) return null;
        if (look == SummonEntity.BULLET) return new ShulkerBullet(EntityType.SHULKER_BULLET, level);
        if (look == SummonEntity.SKULL) return new WitherSkull(EntityType.WITHER_SKULL, level);
        if (look == SummonEntity.FANGS) return new EvokerFangs(EntityType.EVOKER_FANGS, level) {
            @Override
            public float getAnimationProgress(float partialTick) {
                return Mth.clamp((summon.tickCount + partialTick) / 20.0F, 0.01F, 1.0F);
            }
        };
        if (look == SummonEntity.ARROW || look == SummonEntity.BOLT) return new Arrow(EntityType.ARROW, level);
        if (look == SummonEntity.TRIDENT) return new ThrownTrident(EntityType.TRIDENT, level);
        if (look == SummonEntity.SMALL_SLIME) return new Slime(EntityType.SLIME, level);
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
            case COW -> new Cow(EntityType.COW, level);
            case MOOSHROOM -> new MushroomCow(EntityType.MOOSHROOM, level);
            case SHEEP -> new Sheep(EntityType.SHEEP, level);
            case RABBIT -> new Rabbit(EntityType.RABBIT, level) {
                @Override
                public float getJumpCompletion(float partialTick) {
                    return hop(summon, partialTick);
                }
            };
            case HORSE -> {
                // 後ろ足で立ち上がる
                Horse horse = new Horse(EntityType.HORSE, level) {
                    @Override
                    public float getStandAnim(float partialTick) {
                        return Mth.sin(Mth.clamp((summon.tickCount + partialTick - 6.0F) / 30.0F, 0.0F, 1.0F) * Mth.PI);
                    }
                };
                horse.setVariant(Variant.BROWN);
                yield horse;
            }
            case GOAT -> new Goat(EntityType.GOAT, level);
            case PIGLIN -> {
                Piglin piglin = new Piglin(EntityType.PIGLIN, level);
                // ネザーの外でも、ふるえないようにする
                piglin.setImmuneToZombification(true);
                piglin.setDancing(true);
                yield piglin;
            }
            case ZOMBIFIED_PIGLIN -> {
                ZombifiedPiglin piglin = new ZombifiedPiglin(EntityType.ZOMBIFIED_PIGLIN, level);
                piglin.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                piglin.setAggressive(true);
                yield piglin;
            }
            case IRON_GOLEM -> new IronGolem(EntityType.IRON_GOLEM, level) {
                // 1秒に1回、両腕を振り上げる（SummonEntity の shield と同じ間隔）
                @Override
                public int getAttackAnimationTick() {
                    return summon.tickCount < 24 ? 0 : Math.max(0, 10 - (summon.tickCount - 24) % 20);
                }
            };
            case AJI -> new KoaziEntity(ModEntities.KOAZI.get(), level) {
                // 空中でも、泳いでいる姿で描く
                @Override
                public boolean isInWater() {
                    return true;
                }
            };
            case OCELOT -> new Ocelot(EntityType.OCELOT, level);
            case FOX -> new Fox(EntityType.FOX, level);
            // 音楽を聞いたときのように踊る
            case PARROT -> new Parrot(EntityType.PARROT, level) {
                @Override
                public boolean isPartyParrot() {
                    return true;
                }
            };
            case BAT -> new Bat(EntityType.BAT, level) {
                @Override
                public boolean isResting() {
                    return false;
                }
            };
            case TURTLE -> new Turtle(EntityType.TURTLE, level);
            case AXOLOTL -> new Axolotl(EntityType.AXOLOTL, level);
            case FROG -> new Frog(EntityType.FROG, level);
            case SQUID -> new Squid(EntityType.SQUID, level);
            case GLOW_SQUID -> new GlowSquid(EntityType.GLOW_SQUID, level);
            case CAMEL -> new Camel(EntityType.CAMEL, level);
            case SNIFFER -> new Sniffer(EntityType.SNIFFER, level);
            case STRIDER -> new Strider(EntityType.STRIDER, level);
            case SNOW_GOLEM -> new SnowGolem(EntityType.SNOW_GOLEM, level);
            case ALLAY -> new Allay(EntityType.ALLAY, level);
            case VILLAGER -> new Villager(EntityType.VILLAGER, level);
            case WOLF -> new Wolf(EntityType.WOLF, level);
            case POLAR_BEAR -> new PolarBear(EntityType.POLAR_BEAR, level) {
                // 立ち上がって、たたきつける（SummonEntity の slam と同じ時間）
                @Override
                public float getStandingAnimationScale(float partialTick) {
                    float age = summon.tickCount + partialTick;
                    return Mth.clamp((age - 4.0F) / 8.0F, 0.0F, 1.0F) * Mth.clamp((21.0F - age) / 3.0F, 0.0F, 1.0F);
                }
            };
            case BEE -> new Bee(EntityType.BEE, level);
            case LLAMA -> new Llama(EntityType.LLAMA, level);
            case DOLPHIN -> new Dolphin(EntityType.DOLPHIN, level);
            case PANDA -> new Panda(EntityType.PANDA, level);
            case SUZUME -> fish(ModEntities.SUZUME.get(), level);
            case KUJYAKU -> fish(ModEntities.KUJYAKU.get(), level);
            case HUGU -> fish(ModEntities.HUGU.get(), level);
            case ANKOU -> fish(ModEntities.ANKOU.get(), level);
            case KATUO -> fish(ModEntities.KATUO.get(), level);
            case TUNA -> fish(ModEntities.TUNA.get(), level);
            case HUSK -> {
                Husk husk = new Husk(EntityType.HUSK, level);
                husk.setAggressive(true);
                yield husk;
            }
            case DROWNED -> {
                Drowned drowned = new Drowned(EntityType.DROWNED, level);
                drowned.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
                drowned.setAggressive(true);
                yield drowned;
            }
            case STRAY -> {
                Stray stray = new Stray(EntityType.STRAY, level);
                stray.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                stray.setAggressive(true);
                yield stray;
            }
            case CAVE_SPIDER -> new CaveSpider(EntityType.CAVE_SPIDER, level);
            case WITCH -> new Witch(EntityType.WITCH, level);
            case PHANTOM -> {
                Phantom phantom = new Phantom(EntityType.PHANTOM, level);
                phantom.setPhantomSize(3);
                yield phantom;
            }
            case SLIME -> cube(new Slime(EntityType.SLIME, level));
            case MAGMA_CUBE -> cube(new MagmaCube(EntityType.MAGMA_CUBE, level));
            case BLAZE -> new Blaze(EntityType.BLAZE, level);
            case GHAST -> new Ghast(EntityType.GHAST, level) {
                @Override
                public boolean isCharging() {
                    return body.pose == SummonEntity.HIT;
                }
            };
            case WITHER_SKELETON -> {
                WitherSkeleton skeleton = new WitherSkeleton(EntityType.WITHER_SKELETON, level);
                skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                skeleton.setAggressive(true);
                yield skeleton;
            }
            case HOGLIN -> {
                Hoglin hoglin = new Hoglin(EntityType.HOGLIN, level) {
                    @Override
                    public int getAttackAnimationRemainingTicks() {
                        return body.pose == SummonEntity.HIT ? 10 - (summon.tickCount - body.poseStart) % 10 : 0;
                    }
                };
                // ネザーの外でも、ふるえないようにする
                hoglin.setImmuneToZombification(true);
                yield hoglin;
            }
            case PIGLIN_BRUTE -> {
                PiglinBrute brute = new PiglinBrute(EntityType.PIGLIN_BRUTE, level);
                brute.setImmuneToZombification(true);
                brute.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
                brute.setAggressive(true);
                yield brute;
            }
            case GUARDIAN -> new Guardian(EntityType.GUARDIAN, level);
            case SHULKER -> new Shulker(EntityType.SHULKER, level) {
                // ふたを開けて弾を撃つ
                @Override
                public float getClientPeekAmount(float partialTick) {
                    return Mth.clamp((summon.tickCount + partialTick - 4.0F) / 8.0F, 0.0F, 1.0F);
                }
            };
            case ZOMBIE_VILLAGER -> {
                ZombieVillager villager = new ZombieVillager(EntityType.ZOMBIE_VILLAGER, level);
                villager.setAggressive(true);
                yield villager;
            }
            case LAND_FOX -> new LandFox(ModEntities.LAND_FOX.get(), level) {
                @Override
                public boolean crouching() {
                    return body.pose == SummonEntity.SWELL;
                }

                @Override
                public boolean leaping() {
                    return body.pose == SummonEntity.HIT;
                }
            };
            case PILLAGER -> {
                Pillager pillager = new Pillager(EntityType.PILLAGER, level);
                pillager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                yield pillager;
            }
            case ZOGLIN -> new Zoglin(EntityType.ZOGLIN, level) {
                // 突き上げるたびに、姿勢が変わる
                @Override
                public int getAttackAnimationRemainingTicks() {
                    return body.poseStart > 0 ? Math.max(0, 10 - (summon.tickCount - body.poseStart)) : 0;
                }
            };
            case VINDICATOR -> {
                Vindicator vindicator = new Vindicator(EntityType.VINDICATOR, level);
                vindicator.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                vindicator.setAggressive(true);
                yield vindicator;
            }
            case SILVERFISH -> new Silverfish(EntityType.SILVERFISH, level);
            case ENDERMITE -> new Endermite(EntityType.ENDERMITE, level);
            case VEX -> {
                Vex vex = new Vex(EntityType.VEX, level);
                vex.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                vex.setIsCharging(true);
                yield vex;
            }
            case EVOKER -> new Evoker(EntityType.EVOKER, level) {
                @Override
                public IllagerArmPose getArmPose() {
                    return IllagerArmPose.SPELLCASTING;
                }
            };
            case RAVAGER -> new Ravager(EntityType.RAVAGER, level) {
                // 口を開けて雄たけびを上げる（SummonEntity の roar と同じ時間）
                @Override
                public int getRoarTick() {
                    return summon.tickCount < 6 ? 0 : Math.max(0, 20 - (summon.tickCount - 6));
                }
            };
            case ELDER_GUARDIAN -> new ElderGuardian(EntityType.ELDER_GUARDIAN, level);
            case WITHER -> new WitherBoss(EntityType.WITHER, level) {
                // 左右の頭も、体と同じ方を向く
                @Override
                public float getHeadYRot(int head) {
                    return yBodyRot;
                }
            };
            case WARDEN -> new Warden(EntityType.WARDEN, level);
            case ENDER_DRAGON -> new EnderDragon(EntityType.ENDER_DRAGON, level);
            // NPCは NpcBody が描く
            default -> null;
        };
    }

    private static Slime cube(Slime slime) {
        slime.setSize(4, true);
        return slime;
    }

    private static SeaFish fish(EntityType<SeaFish> type, Level level) {
        SeaFish fish = new SeaFish(type, level);
        fish.swimming = true;
        return fish;
    }

    // 呼び出した魚の大きさ。シマフグはふくらみ、マグロは巨大
    private static float fishSize(SummonEntity summon, SeaFish fish, Body body, float partialTick) {
        float since = summon.tickCount - body.poseStart + partialTick;
        return switch (fish.kind()) {
            case "hugu" -> {
                // 口の下のお腹だけが、3回に分けて、ぷくっ、ぷくっとふくらむ
                float t = body.pose == SummonEntity.SWELL ? Mth.clamp(since / 16.0F, 0.0F, 1.0F) * 3.0F : 0.0F, step = (float) Math.floor(t);
                fish.puff = Math.min(1.0F, (step + Mth.sqrt(Math.min(1.0F, (t - step) * 1.6F))) / 3.0F);
                yield 3.0F;
            }
            case "kujyaku" -> 2.0F;
            case "ankou" -> 2.2F;
            case "katuo" -> 1.8F;
            case "tuna" -> 3.0F;
            default -> 1.0F;
        };
    }

    // ウサギが跳ねる動き（0〜1を繰り返す）
    private static float hop(SummonEntity summon, float partialTick) {
        return (summon.tickCount + partialTick) % 12.0F / 12.0F;
    }

    // アジの群れ：主人のまわりを、高さを変えながら回る
    private void school(SummonEntity summon, LivingEntity fish, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = summon.tickCount + partialTick, size = Mth.clamp(age / APPEAR, 0.05F, 1.0F);
        for (int i = 0; i < 7; i++) {
            float angle = age * 0.22F + i * Mth.TWO_PI / 7.0F, radius = 1.5F + i % 2 * 0.35F;
            // 進む向きに、頭を向ける
            float yaw = angle * Mth.RAD_TO_DEG;
            fish.yBodyRot = fish.yBodyRotO = fish.yHeadRot = fish.yHeadRotO = yaw;
            fish.tickCount = summon.tickCount + i * 3;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * radius, 0.7F + i % 3 * 0.35F + Mth.sin(age * 0.15F + i) * 0.15F, Mth.sin(angle) * radius);
            pose.scale(size, size, size);
            entityRenderDispatcher.getRenderer(fish).render(fish, yaw, partialTick, pose, buffer, light);
            pose.popPose();
        }
    }

    // ハチの群れ：中心のまわりを、ばらばらの高さで飛び回る
    private void swarm(SummonEntity summon, Bee bee, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = summon.tickCount + partialTick, size = Mth.clamp(age / APPEAR, 0.05F, 1.0F) * 0.8F;
        for (int i = 0; i < 5; i++) {
            float angle = age * (0.25F + i * 0.03F) + i * Mth.TWO_PI / 5.0F, radius = 0.9F + Mth.sin(age * 0.2F + i * 2.0F) * 0.35F;
            float yaw = angle * Mth.RAD_TO_DEG;
            bee.yBodyRot = bee.yBodyRotO = bee.yHeadRot = bee.yHeadRotO = yaw;
            bee.tickCount = summon.tickCount + i * 5;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * radius, 0.8F + i * 0.22F + Mth.sin(age * 0.3F + i) * 0.15F, Mth.sin(angle) * radius);
            pose.scale(size, size, size);
            entityRenderDispatcher.getRenderer(bee).render(bee, yaw, partialTick, pose, buffer, light);
            pose.popPose();
        }
    }

    // エンダーマイトの群れ：地面をはい回る
    private void crawl(SummonEntity summon, Endermite mite, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = summon.tickCount + partialTick, size = Mth.clamp(age / APPEAR, 0.05F, 1.0F) * 1.3F;
        for (int i = 0; i < 7; i++) {
            float angle = age * (i % 2 == 0 ? 0.16F : -0.2F) + i * Mth.TWO_PI / 7.0F, radius = 0.5F + i % 3 * 0.35F;
            float yaw = angle * Mth.RAD_TO_DEG + (i % 2 == 0 ? 0.0F : 180.0F);
            mite.yBodyRot = mite.yBodyRotO = mite.yHeadRot = mite.yHeadRotO = yaw;
            mite.tickCount = summon.tickCount + i * 5;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * radius, Math.abs(Mth.sin(age * 0.4F + i * 1.7F)) * 0.2F, Mth.sin(angle) * radius);
            pose.scale(size, size, size);
            entityRenderDispatcher.getRenderer(mite).render(mite, yaw, partialTick, pose, buffer, light);
            pose.popPose();
        }
    }

    // エンダードラゴンは大きいので、画面の外に体の中心があっても描く
    @Override
    public boolean shouldRender(SummonEntity summon, Frustum frustum, double x, double y, double z) {
        return summon.look() == BKind.ENDER_DRAGON.ordinal() || super.shouldRender(summon, frustum, x, y, z);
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
        if (body.look == SummonEntity.SNOWBALL || body.look == SummonEntity.FIREBALL || body.look == SummonEntity.BIG_FIREBALL) {
            boolean fire = body.look != SummonEntity.SNOWBALL;
            pose.pushPose();
            if (body.look == SummonEntity.BIG_FIREBALL) pose.scale(4.5F, 4.5F, 4.5F);
            else if (fire) pose.scale(1.6F, 1.6F, 1.6F);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            Minecraft.getInstance().getItemRenderer().renderStatic(fire ? FIRE : SNOWBALL, ItemDisplayContext.GROUND, fire ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, pose, buffer, summon.level(), 0);
            pose.popPose();
            return;
        }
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
        if (mob instanceof KoaziEntity fish) {
            fish.setPos(summon.position());
            school(summon, fish, partialTick, pose, buffer, light);
            return;
        }
        if (mob instanceof Bee bee) {
            bee.setPos(summon.position());
            swarm(summon, bee, partialTick, pose, buffer, light);
            return;
        }
        if (mob instanceof Endermite mite) {
            mite.setPos(summon.position());
            crawl(summon, mite, partialTick, pose, buffer, light);
            return;
        }
        if (mob instanceof SeaFish fish && fish.kind().equals("suzume")) {
            fish.setPos(summon.position());
            school(summon, fish, partialTick, pose, buffer, light);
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
            // ヴィンディケーターは、走る間ずっと斧を振る
            if (mob instanceof Vindicator && body.pose == SummonEntity.HIT) swing = since % 6.0F / 6.0F;
            living.attackAnim = living.oAttackAnim = swing;
            // ウォーデンは、34ティック目に衝撃波を放つ動き
            if (mob instanceof Warden warden) warden.sonicBoomAnimationState.startIfStopped(0);
            if (mob instanceof EnderDragon dragon) {
                // ドラゴンのモデルは、前とうしろが逆
                for (double[] place : dragon.positions) {
                    place[0] = summon.getYRot() + 180.0F;
                    place[1] = summon.getY();
                }
                dragon.posPointer = 0;
                dragon.oFlapTime = summon.tickCount * 0.05F;
                dragon.flapTime = dragon.oFlapTime + 0.05F;
            }
            // ネコは、頭を下げて前足をなめる
            if (mob instanceof Cat cat) {
                float lick = 20.0F + Mth.sin((summon.tickCount + partialTick) * 0.6F) * 12.0F;
                cat.setXRot(lick);
                cat.xRotO = lick;
            }
            // ヤギは、頭を下げて突進する
            if (mob instanceof Goat goat) {
                goat.setXRot(35.0F);
                goat.xRotO = 35.0F;
            }
            living.setOnGround(true);
            // スライムは、跳んでいる間は縦にのび、地面ではつぶれる
            if (mob instanceof Slime slime) {
                float squish = summon.getY() > summon.yo + 0.05D ? 0.6F : summon.getY() < summon.yo - 0.05D ? 0.3F : -0.2F + Mth.sin((summon.tickCount + partialTick) * 0.5F) * 0.15F;
                slime.oSquish = slime.squish = Mth.lerp(0.25F, slime.squish, squish);
            }
            // オオカミは上を向いて遠吠えし、パンダは1回転がる
            if (mob instanceof Wolf wolf) {
                float up = -45.0F * Mth.sin(Mth.clamp((summon.tickCount + partialTick - 5.0F) / 34.0F, 0.0F, 1.0F) * Mth.PI);
                wolf.setXRot(up);
                wolf.xRotO = up;
            }
            if (mob instanceof Panda panda) panda.rollCounter = summon.tickCount >= 6 && summon.tickCount < 37 ? summon.tickCount - 5 : 0;
            // カエルは舌を出し、スニッファーはにおいをかぎ続ける
            if (mob instanceof Frog frog && body.pose == SummonEntity.HIT) frog.tongueAnimationState.startIfStopped(summon.tickCount);
            if (mob instanceof Sniffer sniffer) sniffer.scentingAnimationState.startIfStopped(summon.tickCount);
            // イカは、足を開いたり閉じたりする
            if (mob instanceof Squid squid) squid.tentacleAngle = squid.oldTentacleAngle = 0.35F + Mth.sin((summon.tickCount + partialTick) * 0.25F) * 0.3F;
            // ニワトリは、鳴くときに羽をばたつかせる
            if (mob instanceof Chicken chicken) {
                chicken.flapSpeed = chicken.oFlapSpeed = summon.tickCount >= 12 && summon.tickCount < 36 ? 1.0F : 0.0F;
                chicken.flap = chicken.oFlap = (summon.tickCount + partialTick) * 1.2F;
            }
        }
        pose.pushPose();
        // 飛ぶものと泳ぐものは、少し浮かせる
        if (mob instanceof Bat || mob instanceof Squid || mob instanceof Dolphin || mob instanceof Guardian) pose.translate(0.0F, (mob instanceof Bat ? 1.2F : 0.5F) + Mth.sin((summon.tickCount + partialTick) * 0.15F) * 0.12F, 0.0F);
        if (mob instanceof Allay) pose.translate(0.0F, 0.3F, 0.0F);
        if (mob instanceof Rabbit) pose.translate(0.0F, Mth.sin(hop(summon, partialTick) * Mth.PI) * 0.5F, 0.0F);
        // 出てくるときは、すばやく大きくなる
        if (body.look != SummonEntity.ARROW && body.look != SummonEntity.TRIDENT && body.look != SummonEntity.BULLET
                && body.look != SummonEntity.BOLT && body.look != SummonEntity.FANGS && body.look != SummonEntity.SKULL) {
            float size = Mth.clamp((summon.tickCount + partialTick) / APPEAR, 0.05F, 1.0F);
            if (mob instanceof Ghast) size *= 0.45F;
            if (mob instanceof EnderDragon || mob instanceof ElderGuardian) size *= 0.6F;
            if (mob instanceof WitherBoss || mob instanceof Ravager || mob instanceof Warden) size *= 0.8F;
            if (mob instanceof Silverfish) size *= 1.6F;
            if (mob instanceof SeaFish fish) {
                size *= fishSize(summon, fish, body, partialTick);
                // 地面にめりこまないように、大きさに合わせて浮かせる
                pose.translate(0.0F, fish.kind().equals("tuna") ? 1.0F : 0.5F, 0.0F);
            }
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
