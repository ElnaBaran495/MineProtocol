package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 杖の追加スキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる（使うEPは WeaponKind の cost）
public class StaffMoreSkills {

    // スキルの番号（WeaponKind の extras の順番）。CONCENTRATE は最初から使えるコンセントレイト
    private static final int CONCENTRATE = 1, FIRE = 6, SHARD = 7, GRENADE = 8, MINE = 9, BLAZE = 10, SPHERE = 11, FOLLOW = 12, ARC = 13, UPPER = 14;

    // 配列は {G1, G2, G3, G4} の値。FIRE_POWER・FIRE_RADIUS・GRENADE_POWER はためた段階ごと
    private static final int EP_SKILL_GAP = 10;
    private static final int[] CHARGE_LEVELS = {1, 1, 2, 2}, CHARGE_STEP = {16, 13, 13, 13};
    private static final double[] QUICK = {1.0D, 1.0D, 0.75D, 0.6D};      // クイックチャージ：ためる時間の倍率

    private static final double[] FIRE_POWER = {1.3D, 1.8D, 2.6D}, FIRE_RADIUS = {1.5D, 2.0D, 2.6D};
    private static final double FIRE_G4 = 1.2D, FIRE_LINGER = 0.28D;
    private static final int FIRE_LINGER_HITS = 5, FIRE_QUICK_TICKS = 100;
    private static final float FIRE_REFUND = 10.0F;

    private static final double SHARD_POWER = 1.2D;
    private static final double[] SHARD_RADIUS = {3.2D, 4.4D, 4.4D, 4.4D};

    private static final double[] GRENADE_POWER = {1.1D, 1.5D, 2.1D};
    private static final double GRENADE_RADIUS = 3.4D, GRENADE_WIDER = 1.2D, GRENADE_G4 = 1.16D;
    private static final int GRENADE_QUICK_TICKS = 600;
    private static final float GRENADE_REFUND = 5.0F;

    private static final double[] MINE_POWER = {0.6D, 0.75D, 0.75D, 0.95D}, MINE_RADIUS = {1.6D, 1.6D, 2.3D, 2.3D};
    private static final double MINE_WIDER = 0.8D, MINE_STILL = 1.2D, MINE_ILL = 1.2D;
    private static final int MINE_MAX = 6, MINE_LIFE = 200;

    private static final double[] BLAZE_POWER = {0.7D, 0.7D, 0.8D, 0.8D};
    private static final float[] BLAZE_EP = {2.0F, 1.5F, 1.5F, 1.5F};     // 2ティックごと（1秒に20、15）
    private static final double BLAZE_RANGE = 5.5D;

    private static final int SPHERE_COOLDOWN = 500;
    private static final int[] SPHERE_TICKS = {400, 400, 400, 500}, SPHERE_GAP = {20, 20, 16, 16};
    private static final double[] SPHERE_POWER = {0.3D, 0.3D, 0.3D, 0.4D};
    private static final double SPHERE_RANGE = 5.0D, SPHERE_WIDE = 7.5D;

    private static final int[] FOLLOW_COOLDOWN = {1400, 1200, 1200, 1200}, FOLLOW_TICKS = {500, 500, 740, 740};
    private static final int FOLLOW_FAST_COOLDOWN = 1100;
    private static final double[] FOLLOW_POWER = {0.2D, 0.2D, 0.2D, 0.28D};
    private static final double FOLLOW_NORMAL = 0.5D;      // 左クリックのときの倍率

    private static final int[] ARC_COUNT = {4, 5, 6, 6};
    private static final double[] ARC_POWER = {0.5D, 0.5D, 0.5D, 0.6D};
    private static final double ARC_BLAST = 0.2D;

    private static final int UPPER_COOLDOWN = 500, UPPER_FAST_COOLDOWN = 400, UPPER_SLOW_COOLDOWN = 600;
    private static final double UPPER_POWER = 1.8D, UPPER_STRONG = 1.4D;
    private static final double[] UPPER_RADIUS = {2.6D, 3.4D, 3.4D, 4.2D};

    static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        long now = now(player);
        // EPを使うスキルは、0.5秒に1回まで続けて出せる
        if (skill != SPHERE && skill != FOLLOW && skill != UPPER) state.setCooldown(WeaponKind.STAFF, skill, now + EP_SKILL_GAP);
        switch (skill) {
            case FIRE, GRENADE -> {
                state.holding = skill;
                state.holdStart = now;
                sound(player, SoundEvents.FIRECHARGE_USE, 0.6F);
            }
            case SHARD -> shard(player);
            case MINE -> mines(player, state);
            case BLAZE -> {
                state.holding = BLAZE;
                state.holdStart = now;
                sound(player, SoundEvents.BLAZE_SHOOT, 0.7F);
            }
            case SPHERE -> {
                cooldown(player, SPHERE, SPHERE_COOLDOWN);
                state.sphereUntil = now + at(player, SPHERE, SPHERE_TICKS);
                state.sphereNext = now + 10;
                if (state.sphere != null) state.sphere.discard();
                state.sphere = display(player, new ItemStack(Items.SEA_LANTERN), player.position().add(0, 2.7D, 0), 0.45F, 0.45F);
                state.fx.add(state.sphere);
                motion(player, Motions.STAFF_LIFT, 14);
                sound(player, SoundEvents.BEACON_POWER_SELECT, 1.8F);
            }
            case FOLLOW -> {
                cooldown(player, FOLLOW, beta(player, FOLLOW) ? FOLLOW_FAST_COOLDOWN : at(player, FOLLOW, FOLLOW_COOLDOWN));
                state.bulletUntil = now + at(player, FOLLOW, FOLLOW_TICKS);
                state.crystals.forEach(Entity::discard);
                state.fx.removeAll(state.crystals);
                state.crystals.clear();
                int count = alpha(player, FOLLOW) ? 3 : 2;
                for (int i = 0; i < count; i++) state.crystals.add(display(player, new ItemStack(Items.AMETHYST_CLUSTER), orbit(player, i, count), 0.6F, 0.6F));
                state.fx.addAll(state.crystals);
                ring(player, ParticleTypes.END_ROD, player.position(), 1.2D, 1.4D);
                motion(player, Motions.STAFF_LIFT, 14);
                sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
                QuestLogic.onWeapon(player, "follow_bullet", 1);
            }
            case ARC -> arc(player);
            case UPPER -> upper(player);
        }
    }

    static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill < WeaponKind.EXTRA || state.holding != skill) return;
        state.holding = -1;
        if (skill == BLAZE) return;
        int max = at(player, skill, CHARGE_LEVELS), level = AxeSkills.chargeLevel(now(player) - state.holdStart, max, step(player, state, skill));
        // G3：最後までためると、EPが少し戻り、しばらくの間ためるのが速くなる
        if (level == 2) {
            StaffSkills.addEp(player, state, skill == FIRE ? FIRE_REFUND : GRENADE_REFUND);
            state.quickRate = at(player, skill, QUICK);
            state.quickUntil = Math.max(state.quickUntil, now(player) + (skill == FIRE ? FIRE_QUICK_TICKS : GRENADE_QUICK_TICKS));
        }
        if (skill == FIRE) fireBlast(player, state, level);
        else grenade(player, state, level);
    }

    private static int step(ServerPlayer player, WeaponStates.State state, int skill) {
        return Math.max(4, (int) (at(player, skill, CHARGE_STEP) * (now(player) < state.quickUntil ? state.quickRate : 1.0D)));
    }

    static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        int skill = state.holding;
        long held = now - state.holdStart;
        if (skill == FIRE || skill == GRENADE) {
            int max = at(player, skill, CHARGE_LEVELS), step = step(player, state, skill);
            AxeSkills.charging(player, held, max, step);
            keepMotion(player, held, Motions.STAFF_PRAY);
            if (now % 2 == 0) burst(player, ParticleTypes.FLAME, player.getEyePosition().add(player.getLookAngle()).add(0, -0.3D, 0), 1 + AxeSkills.chargeLevel(held, max, step) * 2, 0.15D, 0.01D);
            if (held >= step * max + AxeSkills.CHARGE_WAIT) release(player, state, skill);
        }
        if (skill == BLAZE) blaze(player, state, held);
        floating(player, state, now);
    }

    // まわりに浮いている物（サンダースフィアの玉と、フォローバレットの結晶）。ほかの物に持ち替えている間も動かす
    static void floating(ServerPlayer player, WeaponStates.State state, long now) {
        if (now < state.sphereUntil) {
            sphere(player, state, now);
        } else if (state.sphere != null) {
            state.sphere.discard();
            state.fx.remove(state.sphere);
            state.sphere = null;
        }
        if (state.crystals.isEmpty()) return;
        if (now >= state.bulletUntil) {
            state.crystals.forEach(Entity::discard);
            state.fx.removeAll(state.crystals);
            state.crystals.clear();
            return;
        }
        for (int i = 0; i < state.crystals.size(); i++) {
            Vec3 pos = orbit(player, i, state.crystals.size());
            state.crystals.get(i).setPos(pos);
            if (now % 3 == 0) burst(player, ParticleTypes.END_ROD, pos, 1, 0.05D, 0.0D);
        }
    }

    // 結晶は、頭の横をゆっくり回る
    private static Vec3 orbit(ServerPlayer player, int index, int count) {
        return player.position().add(Vec3.directionFromRotation(0, now(player) * 8 + index * 360.0F / count).scale(1.1D)).add(0, 1.8D, 0);
    }

    // ---------- 炎 ----------

    // ファイアブラスト：当たると爆発する火の玉。狭いが強い
    private static void fireBlast(ServerPlayer player, WeaponStates.State state, int level) {
        double power = power(player, FIRE, FIRE_POWER[level] * (grade(player, FIRE) >= 4 ? FIRE_G4 : 1.0D)), radius = FIRE_RADIUS[level];
        Vec3 look = player.getLookAngle();
        state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.25D, 0).add(look.scale(0.8D)), look.scale(1.5D), 26.0D).radius(0.4D + level * 0.15D).particle(ParticleTypes.FLAME).onEnd(p -> {
            boolean linger = beta(player, FIRE);
            // β：弱くなるかわりに、その場で5回当たる
            for (int i = 0; i < (linger ? FIRE_LINGER_HITS : 1); i++) {
                lasting(player, i * 4, () -> blast(player, p, radius, linger ? power * FIRE_LINGER : power, "fire_blast"));
            }
        }));
        motion(player, Motions.STAFF_PUSH, 10);
        sound(player, SoundEvents.BLAZE_SHOOT, 1.2F - level * 0.2F);
    }

    private static List<LivingEntity> blast(ServerPlayer player, Vec3 center, double radius, double power, String quest) {
        List<LivingEntity> targets = around(player, center, radius);
        hitAll(player, targets, power, quest);
        targets.forEach(e -> e.setSecondsOnFire(3));
        burst(player, ParticleTypes.EXPLOSION, center, 1 + (int) radius / 2, radius * 0.25D, 0.0D);
        burst(player, ParticleTypes.FLAME, center, (int) (radius * 14), radius * 0.35D, 0.08D);
        ring(player, ParticleTypes.FLAME, center, radius, 0.1D);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.4F - (float) radius * 0.1F);
        return targets;
    }

    // フレイムグレネード：ゆっくり飛んで、大きく爆発する
    private static void grenade(ServerPlayer player, WeaponStates.State state, int level) {
        double power = power(player, GRENADE, GRENADE_POWER[level] * (grade(player, GRENADE) >= 4 ? GRENADE_G4 : 1.0D));
        double radius = GRENADE_RADIUS + (alpha(player, GRENADE) ? GRENADE_WIDER : 0.0D);
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.25D, 0).add(look.scale(0.8D));
        state.shots.add(new WeaponShot(from, look.scale(0.75D), 18.0D).radius(0.5D).particle(ParticleTypes.FLAME).display(display(player, new ItemStack(Items.MAGMA_BLOCK), from, 0.5F, 0.5F)).onEnd(p -> {
            List<LivingEntity> targets = blast(player, p, radius, power, "flame_grenade");
            if (beta(player, GRENADE)) launch(player, targets, 0.55D);
        }));
        motion(player, Motions.STAFF_PUSH, 10);
        sound(player, SoundEvents.GHAST_SHOOT, 1.2F - level * 0.15F);
    }

    // 当てたときの押す力が消えてから、上に打ち上げる
    private static void launch(ServerPlayer player, List<LivingEntity> targets, double lift) {
        lasting(player, 1, () -> {
            for (LivingEntity e : targets) {
                if (CrowdControl.isBoss(e)) continue;
                e.setDeltaMovement(0, lift, 0);
                e.hurtMarked = true;
            }
        });
    }

    // ブレイズブラスト：押している間、火を吹き続ける。EPがなくなると止まる
    private static void blaze(ServerPlayer player, WeaponStates.State state, long held) {
        boolean moving = state.move.horizontalDistanceSqr() > 0.0025D && !alpha(player, BLAZE);
        if (held % 2 == 0) StaffSkills.addEp(player, state, -BLAZE_EP[grade(player, BLAZE) - 1] * (moving ? 1.5F : 1.0F));
        if (state.ep <= 0) {
            state.holding = -1;
            sound(player, SoundEvents.FIRE_EXTINGUISH, 1.2F);
            return;
        }
        keepMotion(player, held, Motions.STAFF_PRAY);
        long now = now(player);
        // G4：受けるダメージが減る。β：押されない
        if (grade(player, BLAZE) >= 4) {
            state.softRate = 0.7F;
            state.softUntil = now + 3;
        }
        if (beta(player, BLAZE)) state.armorUntil = Math.max(state.armorUntil, now + 3);
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.35D, 0);
        for (int i = 0; i < 5; i++) {
            // 数を0にすると、粒子が決めた向きへ飛ぶ
            Vec3 dir = look.add((player.getRandom().nextDouble() - 0.5D) * 0.35D, (player.getRandom().nextDouble() - 0.5D) * 0.25D, (player.getRandom().nextDouble() - 0.5D) * 0.35D), p = from.add(look.scale(0.8D));
            player.serverLevel().sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.42D);
        }
        if (held % 6 == 0) sound(player, SoundEvents.FIRECHARGE_USE, 1.4F);
        if (held % 10 != 0) return;
        List<LivingEntity> targets = WeaponCombat.targetsInFront(player, BLAZE_RANGE, 0.75D);
        hitAll(player, targets, power(player, BLAZE, at(player, BLAZE, BLAZE_POWER)), "blaze_blast");
        targets.forEach(e -> e.setSecondsOnFire(3));
    }

    // ---------- 氷と雷 ----------

    // アイスシャード：自分のまわりで氷がはじける
    private static void shard(ServerPlayer player) {
        double radius = at(player, SHARD, SHARD_RADIUS);
        int grade = grade(player, SHARD);
        List<LivingEntity> targets = around(player, player.position(), radius);
        hitAll(player, targets, power(player, SHARD, SHARD_POWER), "ice_shard");
        for (LivingEntity e : targets) {
            CrowdControl.stagger(e);
            if (grade >= 3) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, alpha(player, SHARD) ? 400 : 200, 1));
            if (beta(player, SHARD)) WeaponCombat.dull(e, 200);
        }
        if (grade >= 4) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0, false, false, true));
        var ice = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BLUE_ICE.defaultBlockState());
        for (int i = 0; i < 10; i++) {
            Vec3 dir = Vec3.directionFromRotation(0, i * 36);
            for (double d = 1.0D; d <= radius; d += 0.9D) burst(player, ice, player.position().add(dir.scale(d)).add(0, 0.3D + d * 0.15D, 0), 4, 0.1D, 0.05D);
        }
        ring(player, ParticleTypes.SNOWFLAKE, player.position(), radius, 0.4D);
        burst(player, ParticleTypes.SNOWFLAKE, player.position().add(0, 0.8D, 0), 50, radius * 0.4D, 0.1D);
        motion(player, Motions.STAFF_DROP, 12);
        sound(player, SoundEvents.GLASS_BREAK, 0.8F);
        sound(player, SoundEvents.PLAYER_HURT_FREEZE, 1.2F);
    }

    private static LivingEntity nearest(ServerPlayer player, Vec3 pos, double range) {
        return WeaponCombat.targets(player, player.getBoundingBox().inflate(range)).stream().filter(e -> e.position().distanceTo(pos) <= range && player.hasLineOfSight(e))
                .min(Comparator.comparingDouble(e -> e.position().distanceToSqr(pos))).orElse(null);
    }

    // サンダーマイン：ゆっくり敵を追いかける雷の玉を3つ置く。置けるのは6つまで
    private static void mines(ServerPlayer player, WeaponStates.State state) {
        boolean still = beta(player, MINE);
        double radius = at(player, MINE, MINE_RADIUS) + (alpha(player, MINE) ? MINE_WIDER : 0.0D), power = power(player, MINE, at(player, MINE, MINE_POWER) * (still ? MINE_STILL : 1.0D));
        Vec3 look = WeaponCombat.flatLook(player), side = new Vec3(-look.z, 0, look.x);
        state.mines.removeIf(m -> !state.shots.contains(m));
        // 古いものから、その場で爆発させる
        while (state.mines.size() > MINE_MAX - 3) state.mines.remove(0).life(1);
        for (int i = -1; i <= 1; i++) {
            Vec3 from = clip(player, player.getEyePosition(), player.position().add(look.scale(1.8D)).add(side.scale(i * 1.4D)).add(0, 1.0D, 0));
            WeaponShot mine = new WeaponShot(from, look.scale(still ? 0.001D : 0.2D), 1.0D).life(MINE_LIFE).radius(0.5D).homing(still ? null : nearest(player, from, 14.0D)).particle(ParticleTypes.ELECTRIC_SPARK)
                    .display(display(player, new ItemStack(Items.SEA_LANTERN), from, 0.35F, 0.35F)).onEnd(p -> {
                        List<LivingEntity> targets = around(player, p, radius);
                        targets.forEach(e -> hitAll(player, List.of(e), power * (CrowdControl.isIll(e) ? MINE_ILL : 1.0D), "thunder_mine"));
                        burst(player, ParticleTypes.ELECTRIC_SPARK, p, 40, radius * 0.4D, 0.4D);
                        burst(player, ParticleTypes.EXPLOSION, p, 1, 0.0D, 0.0D);
                        sound(player, p, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.7F);
                    });
            state.shots.add(mine);
            state.mines.add(mine);
        }
        swing(player);
        sound(player, SoundEvents.TRIDENT_THUNDER, 2.0F);
    }

    // サンダースフィア：頭の上の雷の玉が、近くの敵を自動で攻撃する
    private static void sphere(ServerPlayer player, WeaponStates.State state, long now) {
        Vec3 pos = player.position().add(0, 2.7D + Math.sin(now * 0.15D) * 0.1D, 0);
        if (state.sphere != null) state.sphere.setPos(pos);
        if (now % 3 == 0) burst(player, ParticleTypes.ELECTRIC_SPARK, pos, 3, 0.25D, 0.05D);
        if (now < state.sphereNext) return;
        LivingEntity target = nearest(player, player.position(), beta(player, SPHERE) ? SPHERE_WIDE : SPHERE_RANGE);
        if (target == null) return;
        state.sphereNext = now + (alpha(player, SPHERE) ? 12 : at(player, SPHERE, SPHERE_GAP));
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.6D, 0);
        List<LivingEntity> targets = around(player, target.position(), 1.4D);
        hitAll(player, targets, power(player, SPHERE, at(player, SPHERE, SPHERE_POWER)), "thunder_sphere");
        if (grade(player, SPHERE) >= 2) targets.forEach(CrowdControl::stagger);
        for (int i = 0; i <= 12; i++) burst(player, ParticleTypes.ELECTRIC_SPARK, pos.lerp(to, i / 12.0D), 2, 0.06D, 0.0D);
        sound(player, to, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.4F, 1.8F);
    }

    // ---------- エングラム ----------

    // フォローバレット：攻撃スキルか左クリックのたびに、浮いている結晶から敵を追いかける弾を飛ばす。左クリック（skill は -1）のときは威力が半分
    static void follow(ServerPlayer player, WeaponStates.State state, int skill) {
        if (now(player) >= state.bulletUntil || skill == CONCENTRATE || skill == SPHERE || skill == FOLLOW) return;
        int count = alpha(player, FOLLOW) ? 3 : 2;
        double power = power(player, FOLLOW, at(player, FOLLOW, FOLLOW_POWER) * (skill < 0 ? FOLLOW_NORMAL : 1.0D));
        // 自分の弾とは別に見えるように、少し遅れて1発ずつ撃つ
        for (int i = 0; i < count; i++) {
            int n = i;
            later(player, 3 + i * 2, () -> {
                List<LivingEntity> targets = BowMoreSkills.inSight(player, 24.0D, 0.3D);
                Vec3 from = orbit(player, n, count), to = player.getEyePosition().add(player.getLookAngle().scale(20.0D));
                state.shots.add(new WeaponShot(from, to.subtract(from).normalize().scale(1.2D), 30.0D).radius(0.5D).homing(targets.isEmpty() ? null : targets.get(n % targets.size()))
                        .particle(ParticleTypes.WITCH).display(display(player, new ItemStack(Items.AMETHYST_SHARD), from, 0.7F, 0.7F)).onHit(e -> {
                            hitAll(player, List.of(e), power, null);
                            if (beta(player, FOLLOW)) CrowdControl.stagger(e);
                            burst(player, ParticleTypes.ENCHANTED_HIT, e.position().add(0, e.getBbHeight() / 2, 0), 14, 0.25D, 0.3D);
                            sound(player, e.position(), SoundEvents.AMETHYST_BLOCK_BREAK, 0.7F, 1.6F);
                        }));
                burst(player, ParticleTypes.END_ROD, from, 5, 0.05D, 0.08D);
                sound(player, from, SoundEvents.SHULKER_SHOOT, 0.6F, 1.8F);
            });
        }
    }

    // アークバレット：魔法の弾を続けて撃つ
    private static void arc(ServerPlayer player) {
        motion(player, Motions.STAFF_LOOP, at(player, ARC, ARC_COUNT) * 3);
        for (int i = 0; i < at(player, ARC, ARC_COUNT); i++) {
            int n = i;
            later(player, i * 3, () -> {
                Vec3 look = player.getLookAngle(), side = new Vec3(-look.z, 0, look.x).normalize();
                Vec3 from = player.getEyePosition().add(side.scale(n % 2 == 0 ? 0.6D : -0.6D)).add(0, n % 3 * 0.25D - 0.2D, 0);
                Vec3 to = player.getEyePosition().add(look.scale(24.0D)).subtract(from).normalize();
                WeaponStates.get(player).shots.add(new WeaponShot(from, to.scale(1.7D), 26.0D).radius(0.4D).particle(ParticleTypes.ENCHANTED_HIT).onHit(e -> {
                    hitAll(player, List.of(e), power(player, ARC, at(player, ARC, ARC_POWER)), "arc_bullet");
                    if (grade(player, ARC) >= 4) WeaponCombat.expose(e, 300);
                    if (alpha(player, ARC)) CrowdControl.stagger(e);
                }).onEnd(p -> {
                    burst(player, ParticleTypes.ENCHANTED_HIT, p, 10, 0.2D, 0.2D);
                    if (!beta(player, ARC)) return;
                    hitAll(player, around(player, p, 1.8D), power(player, ARC, ARC_BLAST), null);
                    burst(player, ParticleTypes.EXPLOSION, p, 1, 0.0D, 0.0D);
                    sound(player, p, SoundEvents.GENERIC_EXPLODE, 0.4F, 1.9F);
                }));
                sound(player, SoundEvents.ILLUSIONER_CAST_SPELL, 1.4F + n * 0.1F);
            });
        }
    }

    // エングラムアッパー：狙った場所の地面から塊が突き出て、敵を打ち上げる
    private static void upper(ServerPlayer player) {
        boolean fast = alpha(player, UPPER), strong = beta(player, UPPER);
        cooldown(player, UPPER, fast ? UPPER_FAST_COOLDOWN : strong ? UPPER_SLOW_COOLDOWN : UPPER_COOLDOWN);
        double radius = at(player, UPPER, UPPER_RADIUS) - (strong ? 0.7D : 0.0D);
        Vec3 center = aim(player, 24.0D);
        WeaponStates.State state = WeaponStates.get(player);
        motion(player, Motions.STAFF_RISE, 14);
        ring(player, ParticleTypes.ENCHANTED_HIT, center, radius, 0.15D);
        sound(player, center, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F);
        lasting(player, 8, () -> {
            List<LivingEntity> targets = around(player, center, radius);
            hitAll(player, targets, power(player, UPPER, UPPER_POWER * (strong ? UPPER_STRONG : 1.0D)), "engram_upper");
            targets.forEach(e -> WeaponCombat.expose(e, 240));
            launch(player, targets, 0.95D);
            // 打ち上がったあとに、少しの間動けなくする
            if (grade(player, UPPER) >= 3) lasting(player, 14, () -> targets.forEach(CrowdControl::stagger));
            Vec3 bottom = center.add(0, 0.2D, 0);
            state.shots.add(new WeaponShot(bottom, new Vec3(0, 0.25D, 0), 1.0D).life(7).ghost().display(display(player, new ItemStack(Items.AMETHYST_CLUSTER), bottom, (float) radius * 1.1F, 3.0F)));
            ring(player, ParticleTypes.ENCHANTED_HIT, center, radius, 0.3D);
            burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.5D, 0), 3, 1.0D, 0.0D);
            for (int i = 0; i < 8; i++) burst(player, ParticleTypes.ENCHANTED_HIT, center.add(0, i * 0.5D, 0), 8, 0.4D, 0.1D);
            sound(player, center, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.6F);
            sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.0F);
        });
    }
}
