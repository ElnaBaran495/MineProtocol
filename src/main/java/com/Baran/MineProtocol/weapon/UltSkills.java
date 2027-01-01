package com.Baran.MineProtocol.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// ULTスキル（必殺技）。武器種ごとに1つで、最初から使える。数値の調整はこのファイルの上のほうだけでできる
public class UltSkills {

    // クールタイムの番号（0〜3 がスキル、4 が右クリック）
    public static final int SLOT = 5;
    private static final int CREATIVE_COOLDOWN = 200;   // クリエイティブでは10秒

    // 「ピキーン！」のあと、技が始まるまでの時間（0.4秒）
    private static final int FLASH_WAIT = 8;

    // 剣：グリッターモード
    private static final int GLITTER_TICKS = 600, SHARE_TICKS = 200;
    private static final float GLITTER_HEAL = 0.5F;
    public static final float GLITTER_GUARD = 0.7F;    // 受けるダメージの倍率
    private static final double SHARE_RADIUS = 8.0D;
    // 斧：ヴォルテクスインパクト
    private static final int VORTEX_HITS = 10, VORTEX_GAP = 4;
    private static final double VORTEX_POWER = 0.8D, VORTEX_RADIUS = 4.2D, VORTEX_FINISH = 6.0D, VORTEX_FINISH_RADIUS = 5.0D;
    // 弓：モータルグラビティ
    private static final int GRAVITY_TICKS = 160;
    private static final double GRAVITY_POWER = 0.5D, GRAVITY_RADIUS = 7.0D, GRAVITY_RANGE = 32.0D;
    // 杖：メテオインフェルノ
    private static final int METEOR_CHANT = 30, METEOR_BURN = 8;
    private static final double METEOR_POWER = 8.0D, METEOR_BURN_POWER = 0.4D, METEOR_RADIUS = 7.0D, METEOR_RANGE = 32.0D;
    // ハンマー：グランドバスター
    private static final int BUSTER_WINDUP = 12, BUSTER_PULSES = 10;
    private static final double BUSTER_POWER = 3.0D, BUSTER_ZONE_POWER = 0.15D, BUSTER_RADIUS = 6.0D;
    // 槍：エンドオブジャベリン
    private static final double JAVELIN_SWEEP = 2.0D, JAVELIN_POWER = 6.0D, JAVELIN_RANGE = 40.0D;

    // 武器種ごとのクールタイム（原作と同じ秒数）
    private static int cooldown(WeaponKind kind) {
        return 20 * switch (kind) {
            case SWORD -> 190;
            case AXE -> 120;
            case BOW -> 210;
            case STAFF -> 140;
            case HAMMER -> 180;
            case SPEAR -> 160;
            case GUITAR -> 170;
        };
    }

    // カットインの帯の色
    private static int color(WeaponKind kind) {
        return switch (kind) {
            case SWORD -> 0xFFC83C;
            case AXE -> 0xE8483C;
            case BOW -> 0x4FC46A;
            case STAFF -> 0x9A5CF0;
            case HAMMER -> 0xF08A30;
            case SPEAR -> 0x3CA0F0;
            case GUITAR -> 0xF05AA8;
        };
    }

    public static void press(ServerPlayer player) {
        WeaponKind kind = WeaponSkills.held(player);
        WeaponStates.State state = WeaponStates.get(player);
        if (kind == null || state.kind != kind) return;
        long now = now(player);
        if (kind == WeaponKind.SWORD && state.glitterShare && now < state.glitterUntil) {
            SkillWait.cast(player, state, SLOT, () -> share(player, state));
            return;
        }
        if (!state.ready(kind, SLOT, now) || state.holding != -1 || state.onLand != null || now < state.rampartUntil) return;
        state.holdCooldown(kind, SLOT, player.getAbilities().instabuild ? CREATIVE_COOLDOWN : cooldown(kind), now, false);
        player.stopUsingItem();
        flash(player);
        cutIn(player, color(kind));
        // 音がはっきり聞こえるように、一拍おいてから技を始める
        SkillWait.cast(player, state, SLOT, () -> later(player, FLASH_WAIT, () -> start(player, state, kind)));
    }

    // どの武器でも、押した瞬間に「ピキーン！」と鳴って光る
    private static void flash(ServerPlayer player) {
        sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 2.0F);
        sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F);
        sound(player, player.position(), SoundEvents.ANVIL_LAND, 0.35F, 2.0F);
        later(player, 2, () -> sound(player, SoundEvents.TRIDENT_RETURN, 1.8F));
        later(player, 3, () -> sound(player, player.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8F, 2.0F));
        Vec3 center = player.position().add(0, 1.2D, 0);
        burst(player, ParticleTypes.FLASH, center, 1, 0.0D, 0.0D);
        burst(player, ParticleTypes.END_ROD, center, 24, 0.1D, 0.25D);
        ring(player, ParticleTypes.ELECTRIC_SPARK, player.position(), 1.2D, 1.0D);
    }

    private static void start(ServerPlayer player, WeaponStates.State state, WeaponKind kind) {
        long now = now(player);
        switch (kind) {
            case SWORD -> glitter(player, state, now);
            case AXE -> vortex(player, state, now);
            case BOW -> gravity(player, state);
            case STAFF -> meteor(player, state, now);
            case HAMMER -> buster(player, state, now);
            case SPEAR -> javelin(player, state, now);
            case GUITAR -> GuitarSkills.cadenza(player, state, now);
        }
    }

    // ---------- 剣 ----------

    private static void glitter(ServerPlayer player, WeaponStates.State state, long now) {
        player.heal(player.getMaxHealth() * GLITTER_HEAL);
        state.shield = WeaponStates.maxShield(player);
        state.breakUntil = 0;
        state.glitterUntil = now + GLITTER_TICKS;
        state.glitterShare = true;
        state.dirty = true;
        burst(player, ParticleTypes.FLASH, player.position().add(0, 1, 0), 1, 0.0D, 0.0D);
        burst(player, ParticleTypes.TOTEM_OF_UNDYING, player.position().add(0, 1, 0), 60, 0.5D, 0.4D);
        for (int i = 0; i < 12; i++) {
            int n = i;
            later(player, i * 2, () -> spiralUp(player, ParticleTypes.WAX_ON, player.position(), 1.4D, 2.6D, n * 30.0F));
        }
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.4F);
        motion(player, Motions.SWORD_LIFT, 24);
        sound(player, SoundEvents.TOTEM_USE, 1.5F);
    }

    // もう一度押すと、まわりの味方と自分にダメージ軽減と再生
    private static void share(ServerPlayer player, WeaponStates.State state) {
        state.glitterShare = false;
        area(player, player.position(), SHARE_RADIUS, BUFF, 16);
        for (LivingEntity e : WeaponCombat.allies(player, player.position(), SHARE_RADIUS)) {
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SHARE_TICKS, 0));
            e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SHARE_TICKS, 1));
            burst(player, ParticleTypes.WAX_ON, e.position().add(0, 1, 0), 12, 0.4D, 0.1D);
        }
        for (int i = 1; i <= 4; i++) {
            double r = i * 2.0D;
            later(player, i * 2, () -> ring(player, ParticleTypes.END_ROD, player.position(), r, 0.3D));
        }
        motion(player, Motions.SWORD_LIFT, 16);
        sound(player, SoundEvents.BEACON_POWER_SELECT, 1.6F);
    }

    // グリッターモードの間は、体のまわりに光を出す
    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (now < state.glitterUntil && now % 6 == 0) burst(player, ParticleTypes.WAX_ON, player.position().add(0, 1, 0), 2, 0.4D, 0.0D);
    }

    // ---------- 斧 ----------

    private static void vortex(ServerPlayer player, WeaponStates.State state, long now) {
        state.armorUntil = Math.max(state.armorUntil, now + VORTEX_HITS * VORTEX_GAP + 40);
        sound(player, SoundEvents.RAVAGER_ROAR, 1.5F);
        turn(player, 6, VORTEX_HITS * VORTEX_GAP);
        for (int i = 0; i < VORTEX_HITS; i++) {
            int n = i;
            later(player, i * VORTEX_GAP, () -> {
                List<LivingEntity> targets = around(player, player.position(), VORTEX_RADIUS);
                hitAll(player, targets, VORTEX_POWER, null);
                targets.forEach(e -> pull(e, player.position(), 0.35D));
                for (int side = 0; side < 4; side++) {
                    Vec3 p = player.position().add(spinSide(player, n * 40 + side * 90).scale(VORTEX_RADIUS * 0.6D)).add(0, 0.6D + n % 3 * 0.4D, 0);
                    burst(player, ParticleTypes.SWEEP_ATTACK, p, 1, 0.0D, 0.0D);
                    burst(player, ParticleTypes.FLAME, p, 5, 0.3D, 0.04D);
                }
                ring(player, ParticleTypes.CRIT, player.position(), VORTEX_RADIUS, 0.3D + n * 0.15D);
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F + n * 0.07F);
            });
        }
        later(player, VORTEX_HITS * VORTEX_GAP + 2, () -> {
            leap(player, WeaponCombat.flatLook(player).scale(0.4D).add(0, 0.8D, 0), 10, () -> {
                Vec3 center = player.position();
                hitAll(player, around(player, center, VORTEX_FINISH_RADIUS), VORTEX_FINISH, null);
                burst(player, ParticleTypes.EXPLOSION_EMITTER, center.add(0, 0.5D, 0), 1, 0.0D, 0.0D);
                ring(player, ParticleTypes.LAVA, center, 3.0D, 0.2D);
                ring(player, ParticleTypes.FLAME, center, VORTEX_FINISH_RADIUS, 0.2D);
                axeLand(player);
                sound(player, SoundEvents.GENERIC_EXPLODE, 0.7F);
                sound(player, SoundEvents.ANVIL_LAND, 0.7F);
            });
            axeLeap(player);
            sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.5F);
        });
    }

    // ---------- 弓 ----------

    private static void gravity(ServerPlayer player, WeaponStates.State state) {
        swing(player);
        sound(player, SoundEvents.CROSSBOW_SHOOT, 0.5F);
        Vec3 look = player.getLookAngle();
        state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.2D, 0), look.scale(2.4D), GRAVITY_RANGE).particle(ParticleTypes.DRAGON_BREATH)
                .onEnd(p -> gravityWell(player, state, clip(player, p.add(0, 0.2D, 0), p.add(0, -12.0D, 0)))));
    }

    private static void gravityWell(ServerPlayer player, WeaponStates.State state, Vec3 center) {
        Vec3 core = center.add(0, 1.6D, 0);
        Entity ball = display(player, new ItemStack(Items.CRYING_OBSIDIAN), core, 1.4F, 1.4F);
        state.fx.add(ball);
        sound(player, center, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.5F, 0.6F);
        for (int t = 0; t < GRAVITY_TICKS; t += 2) {
            int n = t;
            lasting(player, t, () -> {
                // 外から中心へ、回りながら吸い込まれる粒子
                for (int k = 0; k < 4; k++) {
                    double r = GRAVITY_RADIUS * (1.0D - (n + k * 5) % 20 / 20.0D);
                    Vec3 p = core.add(Vec3.directionFromRotation(0, n * 13 + k * 90).scale(r)).add(0, (r - 3.0D) * 0.15D, 0);
                    burst(player, ParticleTypes.PORTAL, p, 6, 0.1D, 0.1D);
                    burst(player, ParticleTypes.WITCH, p, 1, 0.05D, 0.0D);
                }
                if (n % 20 == 0) ring(player, ParticleTypes.DRAGON_BREATH, center, GRAVITY_RADIUS, 0.2D);
                List<LivingEntity> targets = around(player, center, GRAVITY_RADIUS);
                if (n % 4 == 0) targets.forEach(e -> pull(e, center, 0.45D));
                if (n % 10 == 0) hitAll(player, targets, GRAVITY_POWER, null);
                if (n % 40 == 0) sound(player, center, SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.6F);
            });
        }
        lasting(player, GRAVITY_TICKS, () -> {
            ball.discard();
            state.fx.remove(ball);
            burst(player, ParticleTypes.REVERSE_PORTAL, core, 80, 0.4D, 0.4D);
            sound(player, center, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.5F);
        });
    }

    // ---------- 杖 ----------

    private static void meteor(ServerPlayer player, WeaponStates.State state, long now) {
        Vec3 center = aim(player, METEOR_RANGE);
        // 詠唱の間は動けない
        state.rootUntil = now + METEOR_CHANT;
        state.armorUntil = Math.max(state.armorUntil, state.rootUntil);
        state.dirty = true;
        motion(player, Motions.STAFF_PRAY, METEOR_CHANT + 2);
        sound(player, SoundEvents.EVOKER_PREPARE_SUMMON, 0.8F);
        for (int i = 0; i < METEOR_CHANT; i += 3) {
            int n = i;
            later(player, i, () -> {
                ring(player, ParticleTypes.ENCHANT, player.position(), 1.4D, 0.2D + n * 0.06D);
                ring(player, ParticleTypes.FLAME, center, METEOR_RADIUS * (1.0D - n / (double) METEOR_CHANT * 0.6D), 0.2D);
            });
        }
        later(player, METEOR_CHANT, () -> {
            motion(player, Motions.STAFF_DROP, 14);
            // 天井が低いところでは、天井から落とす
            Vec3 start = clip(player, center.add(0, 0.5D, 0), center.add(0, 24.0D, 0));
            Entity rock = display(player, new ItemStack(Items.MAGMA_BLOCK), start, 5.0F, 5.0F);
            sound(player, center, SoundEvents.GHAST_SHOOT, 3.0F, 0.4F);
            state.shots.add(new WeaponShot(start, new Vec3(0, -1.1D, 0), start.y - center.y + 0.5D).ghost().particle(ParticleTypes.LAVA).display(rock)
                    .onEnd(p -> meteorHit(player, center)));
        });
    }

    private static void meteorHit(ServerPlayer player, Vec3 center) {
        List<LivingEntity> targets = around(player, center, METEOR_RADIUS);
        hitAll(player, targets, METEOR_POWER, null);
        targets.forEach(e -> e.setSecondsOnFire(5));
        burst(player, ParticleTypes.EXPLOSION_EMITTER, center.add(0, 1, 0), 3, 2.0D, 0.0D);
        burst(player, ParticleTypes.LAVA, center.add(0, 0.5D, 0), 60, 2.5D, 0.2D);
        burst(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, center.add(0, 1, 0), 30, 2.5D, 0.05D);
        ring(player, ParticleTypes.FLAME, center, METEOR_RADIUS, 0.3D);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F);
        sound(player, center, SoundEvents.DRAGON_FIREBALL_EXPLODE, 2.0F, 0.7F);
        // 地形は壊さず、しばらく燃えるエリアだけを残す
        for (int i = 1; i <= METEOR_BURN; i++) {
            lasting(player, i * 10, () -> {
                hitAll(player, around(player, center, METEOR_RADIUS), METEOR_BURN_POWER, null);
                disc(player, ParticleTypes.FLAME, center, METEOR_RADIUS, 40, 0.05D);
                disc(player, ParticleTypes.LAVA, center, METEOR_RADIUS, 6, 0.0D);
                sound(player, center, SoundEvents.FIRE_AMBIENT, 1.5F, 0.8F);
            });
        }
    }

    // ---------- ハンマー ----------

    private static void buster(ServerPlayer player, WeaponStates.State state, long now) {
        state.armorUntil = Math.max(state.armorUntil, now + BUSTER_WINDUP + 10);
        state.rootUntil = now + BUSTER_WINDUP;
        state.dirty = true;
        sound(player, SoundEvents.RAVAGER_ROAR, 0.6F);
        for (int i = 0; i < BUSTER_WINDUP; i += 3) later(player, i, () -> ring(player, ParticleTypes.CRIT, player.position(), 1.6D, 1.0D));
        later(player, BUSTER_WINDUP - 1, () -> slam(player));
        later(player, BUSTER_WINDUP, () -> {
            Vec3 center = player.position().add(WeaponCombat.flatLook(player).scale(2.0D));
            BlockState ground = player.level().getBlockState(BlockPos.containing(player.position().add(0, -0.5D, 0)));
            Item block = ground.getBlock().asItem() == Items.AIR ? Items.COBBLED_DEEPSLATE : ground.getBlock().asItem();
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);

            List<LivingEntity> targets = around(player, center, BUSTER_RADIUS);
            hitAll(player, targets, BUSTER_POWER, null);
            for (LivingEntity e : targets) {
                if (CrowdControl.isBoss(e)) continue;
                e.setDeltaMovement(0, 0.95D, 0);
                e.hurtMarked = true;
            }
            // 地面から突き出した岩（見た目だけ。時間がたつと消える）
            List<Entity> rocks = new ArrayList<>();
            for (int i = 0; i < 14; i++) {
                double r = 1.5D + player.getRandom().nextDouble() * (BUSTER_RADIUS - 2.0D);
                Vec3 p = center.add(Vec3.directionFromRotation(0, i * 360.0F / 14.0F).scale(r));
                rocks.add(display(player, new ItemStack(block), p.add(0, 0.3D, 0), 0.9F, 1.4F + player.getRandom().nextFloat() * 1.6F));
                burst(player, dust, p.add(0, 0.5D, 0), 15, 0.4D, 0.2D);
            }
            state.fx.addAll(rocks);
            burst(player, ParticleTypes.EXPLOSION_EMITTER, center.add(0, 0.5D, 0), 1, 0.0D, 0.0D);
            ring(player, ParticleTypes.CLOUD, center, BUSTER_RADIUS, 0.2D);
            sound(player, center, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.5F);
            sound(player, center, SoundEvents.ANVIL_LAND, 1.5F, 0.4F);
            for (int i = 1; i <= BUSTER_PULSES; i++) {
                lasting(player, i * 10, () -> {
                    List<LivingEntity> zone = around(player, center, BUSTER_RADIUS);
                    hitAll(player, zone, BUSTER_ZONE_POWER, null);
                    zone.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2)));
                    for (int k = 0; k < 6; k++) {
                        Vec3 p = center.add(Vec3.directionFromRotation(0, player.getRandom().nextFloat() * 360.0F).scale(player.getRandom().nextDouble() * BUSTER_RADIUS));
                        burst(player, dust, p.add(0, 0.3D, 0), 10, 0.4D, 0.2D);
                    }
                    sound(player, center, SoundEvents.RAVAGER_STEP, 1.2F, 0.5F);
                });
            }
            lasting(player, BUSTER_PULSES * 10 + 5, () -> {
                rocks.forEach(Entity::discard);
                state.fx.removeAll(rocks);
                sound(player, center, SoundEvents.STONE_BREAK, 1.0F, 0.6F);
            });
        });
    }

    // ---------- 槍 ----------

    private static void javelin(ServerPlayer player, WeaponStates.State state, long now) {
        state.armorUntil = Math.max(state.armorUntil, now + 30);
        state.spearSkill = -1;
        List<LivingEntity> targets = WeaponCombat.targetsInFront(player, 6.0D, 0.0D);
        hitAll(player, targets, JAVELIN_SWEEP, null);
        targets.forEach(e -> SpearSkills.fillMarks(player, e));
        for (int i = -4; i <= 4; i++) {
            Vec3 p = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + i * 20).scale(4.0D)).add(0, 1.0D, 0);
            burst(player, ParticleTypes.SWEEP_ATTACK, p, 1, 0.0D, 0.0D);
            burst(player, ParticleTypes.END_ROD, p, 4, 0.3D, 0.05D);
        }
        swing(player);
        later(player, 8, () -> motion(player, Motions.SPEAR_CHARGE, 10));
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
        for (int i = 0; i < 4; i++) later(player, 3 + i * 3, () -> spiralUp(player, ParticleTypes.END_ROD, player.position(), 0.9D, 2.6D, player.tickCount * 25.0F));
        later(player, 15, () -> hurl(player, state));
    }

    private static void hurl(ServerPlayer player, WeaponStates.State state) {
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.3D, 0);
        state.shots.add(new WeaponShot(from, look.scale(2.0D), JAVELIN_RANGE).radius(1.6D).pierce().particle(ParticleTypes.END_ROD).display(spear(player, from, look, 5.0F))
                .onHit(e -> {
                    hitAll(player, List.of(e), JAVELIN_POWER, null);
                    SpearSkills.explode(player, e);
                }).onEnd(p -> {
                    burst(player, ParticleTypes.EXPLOSION_EMITTER, p, 1, 0.0D, 0.0D);
                    sound(player, p, SoundEvents.GENERIC_EXPLODE, 2.0F, 1.2F);
                }));
        // 巨大な槍を粒子で描く。穂先は太く、柄は長い
        double reach = from.distanceTo(clip(player, from, from.add(look.scale(JAVELIN_RANGE))));
        Vec3 side = look.cross(new Vec3(0, 1, 0)).lengthSqr() < 0.01D ? new Vec3(1, 0, 0) : look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look).normalize();
        for (int i = 1; i * 2.0D < reach + 2.0D; i++) {
            Vec3 tip = from.add(look.scale(i * 2.0D));
            later(player, i, () -> {
                for (int k = 0; k < 14; k++) {
                    Vec3 p = tip.subtract(look.scale(k * 0.4D));
                    burst(player, ParticleTypes.END_ROD, p, 1, 0.02D, 0.0D);
                    double w = k < 5 ? k * 0.18D : 0;
                    if (w == 0) continue;
                    burst(player, ParticleTypes.ELECTRIC_SPARK, p.add(side.scale(w)), 1, 0.0D, 0.0D);
                    burst(player, ParticleTypes.ELECTRIC_SPARK, p.add(side.scale(-w)), 1, 0.0D, 0.0D);
                    burst(player, ParticleTypes.ELECTRIC_SPARK, p.add(up.scale(w)), 1, 0.0D, 0.0D);
                    burst(player, ParticleTypes.ELECTRIC_SPARK, p.add(up.scale(-w)), 1, 0.0D, 0.0D);
                }
            });
        }
        motion(player, Motions.SPEAR_THROW, 14);
        sound(player, SoundEvents.TRIDENT_THUNDER, 1.4F);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_3, 0.8F);
    }
}
