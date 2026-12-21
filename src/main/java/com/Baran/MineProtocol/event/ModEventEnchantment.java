package com.Baran.MineProtocol.event;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class ModEventEnchantment {

    // 矢に記録するエンチャントレベルのキー
    private static final String ARROW_HEAL = "mineprotocol_healing_arrow";
    private static final String ARROW_TWIN = "mineprotocol_twin_flash";
    private static final String ARROW_REFRESH = "mineprotocol_refresh_area";

    // シールドダッシュの状態を保存するキー
    private static final String DASH_UNTIL = "mineprotocol_dash_until";
    private static final String DASH_READY = "mineprotocol_dash_ready";
    private static final int DASH_TICKS = 8;      // 当たり判定が続く時間
    private static final int DASH_COOLDOWN = 40;  // 次のダッシュまで2秒

    // 味方かどうか：敵Mob（Enemy）以外はすべて味方として扱う
    private static boolean isAlly(LivingEntity entity) {
        return !(entity instanceof Enemy);
    }

    private static int mainHandLevel(LivingEntity entity, Enchantment enchantment) {
        return entity.getMainHandItem().getEnchantmentLevel(enchantment);
    }

    // ===== 近接（剣で直接殴ったときだけ発動） =====

    @SubscribeEvent
    public static void onMeleeHurt(LivingHurtEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (direct != attacker) return; // 矢などの飛び道具では発動しない
        LivingEntity target = event.getEntity();

        // ドレインスパイラル：Lvごとにハート1個回復
        int drain = mainHandLevel(attacker, ModEnchantments.DRAIN_SPIRAL.get());
        if (drain > 0) {
            attacker.heal(drain * 2.0f);
        }

        // デスペラード：ダメージ増加の代わりに自分もダメージ
        int desperado = mainHandLevel(attacker, ModEnchantments.DESPERADO.get());
        if (desperado > 0) {
            event.setAmount(event.getAmount() * (1.0f + 0.2f * desperado));
            float selfDamage = desperado * 2.0f;
            if (attacker.getHealth() > selfDamage) {
                attacker.hurt(attacker.level().damageSources().magic(), selfDamage);
            } else {
                attacker.setHealth(1.0f);
            }
        }

        // バインドスラッシュ：鈍化V
        int bind = mainHandLevel(attacker, ModEnchantments.BIND_SLASH.get());
        if (bind > 0) {
            int duration = 20 * (3 + (bind - 1) * 2);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 4));
        }
    }

    // ブルータルブロウ：正面の敵にも範囲ダメージ
    @SubscribeEvent
    public static void onBrutalBlow(AttackEntityEvent event) {
        Player attacker = event.getEntity();
        Level level = attacker.level();
        if (level.isClientSide) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;

        int lv = mainHandLevel(attacker, ModEnchantments.BRUTAL_BLOW.get());
        if (lv <= 0) return;

        double range = 3.0 * (1.0 + 0.5 * lv);
        AABB area = attacker.getBoundingBox().inflate(range, 1.0, range);
        Vec3 look = attacker.getLookAngle().normalize();

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (entity == attacker || entity == target || isAlly(entity)) continue;
            if (!attacker.hasLineOfSight(entity)) continue;
            Vec3 toEntity = entity.position().subtract(attacker.position()).normalize();
            if (look.dot(toEntity) < 0.5) continue; // 正面60度くらいの範囲だけ
            entity.hurt(level.damageSources().playerAttack(attacker), 2.0f + lv);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    // ===== 弓（撃った時点のエンチャントを矢に記録する） =====

    @SubscribeEvent
    public static void onArrowSpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof LivingEntity shooter)) return;

        ItemStack bow = findBow(shooter);
        if (bow.isEmpty()) return;

        CompoundTag data = arrow.getPersistentData();
        data.putInt(ARROW_HEAL, bow.getEnchantmentLevel(ModEnchantments.HEALING_ARROW.get()));
        data.putInt(ARROW_TWIN, bow.getEnchantmentLevel(ModEnchantments.TWIN_FLASH.get()));
        data.putInt(ARROW_REFRESH, bow.getEnchantmentLevel(ModEnchantments.REFRESH_AREA.get()));
    }

    // 引いている最中の弓を優先し、なければ手に持っている弓
    private static ItemStack findBow(LivingEntity shooter) {
        if (shooter.getUseItem().getItem() instanceof BowItem) return shooter.getUseItem();
        if (shooter.getMainHandItem().getItem() instanceof BowItem) return shooter.getMainHandItem();
        if (shooter.getOffhandItem().getItem() instanceof BowItem) return shooter.getOffhandItem();
        return ItemStack.EMPTY;
    }

    // ヒーリングアロー・ツインフラッシュ・リフレッシュエリア：味方に当たったら支援、敵には普通に刺さる
    @SubscribeEvent
    public static void onArrowImpact(ProjectileImpactEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (arrow.level().isClientSide) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target)) return;

        CompoundTag data = arrow.getPersistentData();
        int heal = data.getInt(ARROW_HEAL);
        int twin = data.getInt(ARROW_TWIN);
        int refresh = data.getInt(ARROW_REFRESH);
        if (heal + twin + refresh <= 0) return;
        if (!isAlly(target)) return;

        if (heal > 0) {
            target.heal(heal * 2.0f);
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        if (twin > 0) {
            int duration = 20 * (30 + (twin - 1) * 5);
            target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 0));
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        if (refresh > 0) {
            // 悪い効果だけを消す
            target.getActiveEffects().stream()
                    .filter(e -> e.getEffect().getCategory() == MobEffectCategory.HARMFUL)
                    .map(MobEffectInstance::getEffect)
                    .toList()
                    .forEach(target::removeEffect);
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0f, 1.0f);
        }

        // 矢を消して、ダメージは与えない
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
    }

    // ===== ヤギの角笛（吹いたとき。角笛自体のクールダウンがそのまま使われる） =====

    @SubscribeEvent
    public static void onUseHorn(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        Level level = player.level();
        ItemStack horn = event.getItemStack();
        if (level.isClientSide || !horn.is(Items.GOAT_HORN)) return;

        AABB area = new AABB(player.blockPosition()).inflate(16);

        // ブレイブノート：味方に攻撃力上昇I、自分にII
        int brave = horn.getEnchantmentLevel(ModEnchantments.BRAVE_NOTE.get());
        if (brave > 0) {
            int duration = 20 * (20 + (brave - 1) * 5);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ModEventEnchantment::isAlly)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, e == player ? 1 : 0));
            }
        }

        // ハルシオンノート：味方に再生
        int halcyon = horn.getEnchantmentLevel(ModEnchantments.HALCYON_NOTE.get());
        if (halcyon > 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ModEventEnchantment::isAlly)) {
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 3, halcyon - 1));
            }
        }

        // ソリットゲイン：味方に衝撃吸収
        int solid = horn.getEnchantmentLevel(ModEnchantments.SOLID_GAIN.get());
        if (solid > 0) {
            int duration = 20 * (10 + (solid - 1) * 10);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ModEventEnchantment::isAlly)) {
                e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 0));
            }
        }

        // ブレイキングビート：何かを狙っている敵Mobにダメージ
        int beat = horn.getEnchantmentLevel(ModEnchantments.BREAKING_BEAT.get());
        if (beat > 0) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
                if (mob instanceof Enemy && mob.getTarget() != null) {
                    mob.hurt(level.damageSources().indirectMagic(player, player), beat * 2.0f);
                }
            }
        }

        if (brave + halcyon + solid + beat > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.2f, 1.0f);
        }
    }

    // ===== 盾 =====

    // シールドダッシュ：盾を構えた瞬間に前へ踏み込む
    @SubscribeEvent
    public static void onStartBlocking(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;
        ItemStack shield = event.getItem();
        if (!(shield.getItem() instanceof ShieldItem)) return;
        int lv = shield.getEnchantmentLevel(ModEnchantments.SHIELD_DASH.get());
        if (lv <= 0) return;

        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(DASH_READY)) return;

        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        double speed = 0.6 + 0.15 * lv;
        player.setDeltaMovement(flat.x * speed, player.getDeltaMovement().y, flat.z * speed);
        player.hurtMarked = true; // 速度の変更をクライアントへ送る

        data.putLong(DASH_UNTIL, now + DASH_TICKS);
        data.putLong(DASH_READY, now + DASH_COOLDOWN);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        Level level = player.level();
        if (level.isClientSide) return;

        // シールドダッシュの当たり判定（ダッシュ中だけ）
        long now = level.getGameTime();
        if (now <= player.getPersistentData().getLong(DASH_UNTIL) && player.isBlocking()) {
            int lv = player.getUseItem().getEnchantmentLevel(ModEnchantments.SHIELD_DASH.get());
            Vec3 look = player.getLookAngle();
            AABB hitBox = player.getBoundingBox().move(look.x, 0, look.z).inflate(0.4);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, hitBox)) {
                if (target == player || isAlly(target)) continue;
                target.hurt(level.damageSources().playerAttack(player), 1.0f + lv);
                target.knockback(0.5, -look.x, -look.z);
            }
        }

        // ヘイトコレクト：オフハンドの盾で防御している間、周りの敵の狙いを自分に向ける（0.5秒ごと）
        if (player.tickCount % 10 == 0) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getEnchantmentLevel(ModEnchantments.HATE_COLLECT.get()) > 0
                    && player.isBlocking() && player.getUseItem() == offhand) {
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8))) {
                    if (mob instanceof Enemy && mob.getTarget() != player) {
                        mob.setTarget(player);
                    }
                }
            }
        }
    }
}
