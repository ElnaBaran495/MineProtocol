package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 弓のスキル（サーバー側）。矢はバニラの見た目だけを使い、ダメージはこちらで計算する
public class BowSkills {

    private static final int DRAW_TICKS = 10;
    private static final double HEAD_POWER = 1.3D;
    private static final float[] CURE = {4.0F, 6.0F, 8.0F};
    private static final int CURE_COOLDOWN = 400;
    // ベーススキルの強化。左クリックは、G2で4発目の威力アップ、G3で4発目が範囲攻撃。右クリックは、G2でゲージ、G3で回復量アップ
    private static final float FOURTH_POWER = 1.3F, FOURTH_AREA = 0.6F, HEAL_FASTER = 1.5F, CURE_MORE = 1.3F;
    private static final double FOURTH_RADIUS = 2.5D;
    public static final String FOURTH = "MineProtocolFourth";
    private static final double[] STRIKE_POWER = {2.0D, 3.0D, 4.5D, 6.0D, 7.5D, 9.0D};   // ためた段階ごと（段階の数は AxeSkills.CHARGE_LEVELS）
    private static final int STRIKE_COOLDOWN = 240;
    // ここから下の配列は {G1, G2, G3, G4} の値
    private static final double[] STRIKE_HEAD = {HEAD_POWER, HEAD_POWER, HEAD_POWER, 1.6D};
    private static final double[] SHOWER_POWER = {0.4D, 0.4D, 0.5D, 0.5D}, SHOWER_RADIUS = {3.0D, 3.8D, 3.8D, 3.8D};
    private static final int[] SHOWER_HITS = {6, 6, 6, 10};
    private static final int SHOWER_COOLDOWN = 200;
    private static final double WAVE_SIDE_POWER = 0.8D;
    private static final double[] WAVE_POWER = {1.5D, 1.5D, 2.0D, 2.0D}, WAVE_RADIUS = {2.2D, 3.0D, 3.0D, 3.8D};
    private static final int[] WAVE_COOLDOWN = {240, 240, 240, 160};
    private static final int TWIN_COOLDOWN = 400;
    private static final int[] TWIN_ALLY_TICKS = {320, 400, 400, 400}, TWIN_ENEMY_TICKS = {200, 280, 280, 280}, TWIN_PULSES = {7, 7, 13, 13};
    private static final double[] TWIN_RATE = {0.10D, 0.10D, 0.10D, 0.15D};

    // α・β
    private static final int STRIKE_FAST_STEP = 10;
    private static final double SHOWER_NARROW = 0.7D, SHOWER_NARROW_POWER = 1.6D;
    private static final int SHOWER_FAST_COOLDOWN = 140;
    private static final double WAVE_MORE_POWER = 0.5D, WAVE_MORE_SIDE = 0.3D, WAVE_WIDER = 1.2D;
    private static final double TWIN_WIDE = 5.0D, TWIN_BEAM_RANGE = 30.0D, TWIN_BEAM_WIDTH = 1.5D, TWIN_BEAM_RATE = 0.05D;

    // エリアを作るスキルの、届く距離と半径（スキル1〜4、右クリック）。0 はエリアなし。予測円もこの値を使う
    private static final double[] AREA_RANGE = {0, 28.0D, 0, 24.0D, 20.0D}, AREA_RADIUS = {0, 3.0D, 0, 3.5D, 3.5D};

    // エリアを作る場所までの距離。0 ならエリアなし
    public static double areaRange(int skill) {
        return skill >= WeaponKind.EXTRA ? BowMoreSkills.AREA_RANGE : AREA_RANGE[skill];
    }

    // エリアの半径。grade は段階、branch は 1 がα、2 がβ。0 ならエリアなし
    public static double areaRadius(int skill, int grade, int branch) {
        return switch (skill) {
            case 1 -> SHOWER_RADIUS[grade - 1] * (branch == 2 ? SHOWER_NARROW : 1.0D);
            case 3 -> branch == 1 ? TWIN_WIDE : branch == 2 ? 0.0D : AREA_RADIUS[3];
            default -> AREA_RADIUS[skill];
        };
    }

    private static int strikeLevels(ServerPlayer player) {
        return at(player, 0, AxeSkills.CHARGE_LEVELS) + (alpha(player, 0) ? 1 : 0);
    }

    private static int strikeStep(ServerPlayer player) {
        return beta(player, 0) ? STRIKE_FAST_STEP : AxeSkills.CHARGE_STEP;
    }

    // 矢に付ける記録
    public static final String DAMAGE = "MineProtocolArrow", STRIKE = "MineProtocolStrike", HEAD = "MineProtocolHead";

    // スキル1〜4（0〜3）と右クリック（4）。押している間は弓を引き続け、離すと放つ
    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        if (BowMoreSkills.instant(skill)) {
            BowMoreSkills.fire(player, state, skill, 0);
            return;
        }
        draw(player, state);
        state.holding = skill;
        state.holdStart = now(player);
        sound(player, SoundEvents.CROSSBOW_LOADING_START, 0.8F + skill * 0.1F);
    }

    public static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (state.holding != skill) return;
        if (skill == 0) {
            strike(player, state);
            return;
        }
        // すぐに離しても、少しは引いてから放つ
        long wait = DRAW_TICKS - (now(player) - state.holdStart);
        if (wait <= 0) fire(player, state, skill);
        else later(player, (int) wait, () -> fire(player, state, skill));
    }

    private static void fire(ServerPlayer player, WeaponStates.State state, int skill) {
        if (state.holding != skill) return;
        state.holding = -1;
        undraw(player, state);
        switch (skill) {
            case 1 -> {
                cooldown(player, 1, alpha(player, 1) ? SHOWER_FAST_COOLDOWN : SHOWER_COOLDOWN);
                shower(player, aim(player, AREA_RANGE[1]));
            }
            case 2 -> {
                cooldown(player, 2, at(player, 2, WAVE_COOLDOWN));
                wave(player, state);
            }
            case 3 -> {
                cooldown(player, 3, TWIN_COOLDOWN);
                if (beta(player, 3)) twinBeam(player);
                else twinFlash(player, aim(player, AREA_RANGE[3]));
            }
            case 4 -> {
                startRight(player, now(player) < state.hunterUntil ? BowMoreSkills.HUNTER_CURE_COOLDOWN : CURE_COOLDOWN);
                float amount = CURE[stage(state.heal)] * (base(player, 1) >= 3 ? CURE_MORE : 1.0F);
                state.heal = 0;
                state.dirty = true;
                cure(player, aim(player, AREA_RANGE[4]), amount, BowMoreSkills.cureRadius(player, state));
            }
            default -> BowMoreSkills.fire(player, state, skill, now(player) - state.holdStart);
        }
    }

    // スキルのために弓を引く。引いている間に離しても、普通の矢は出ない
    private static void draw(ServerPlayer player, WeaponStates.State state) {
        player.stopUsingItem();
        state.skillDraw = true;
        player.startUsingItem(InteractionHand.MAIN_HAND);
    }

    private static void undraw(ServerPlayer player, WeaponStates.State state) {
        state.skillDraw = false;
        player.stopUsingItem();
    }

    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == 0) {
            int max = strikeLevels(player), step = strikeStep(player);
            AxeSkills.charging(player, now - state.holdStart, max, step);
            if (now - state.holdStart >= step * max + AxeSkills.CHARGE_WAIT) strike(player, state);
        }
        if (state.holding >= WeaponKind.EXTRA) BowMoreSkills.charging(player, state.holding, now - state.holdStart);
        // 何かの理由で弓を引くのが止まったら、離したことにする
        if (state.holding > 0 && !player.isUsingItem() && now - state.holdStart > DRAW_TICKS + 5) fire(player, state, state.holding);
        // 60秒ダメージを与えないと、回復ゲージが最初に戻る
        if (state.heal > 0 && now - state.healAt > 1200) {
            state.heal = 0;
            state.dirty = true;
        }
    }

    // 与えたダメージで回復ゲージが溜まる。いっぱいまで引いた矢10本分で満タン
    public static void addHeal(ServerPlayer player, WeaponStates.State state, float amount, long now) {
        state.heal = Math.min(100.0F, state.heal + 10.0F * (base(player, 1) >= 2 ? HEAL_FASTER : 1.0F) * BowMoreSkills.gauge(player, state, now) * amount / Math.max(1.0F, WeaponCombat.attack(player, 1.0D)));
        state.healAt = now;
        state.dirty = true;
    }

    // 回復ゲージの段階（0〜2）
    public static int stage(float heal) {
        return heal >= 100.0F ? 2 : heal >= 50.0F ? 1 : 0;
    }

    // 左クリック：アローラッシュ。引いた長さで威力と速さが変わる
    public static void shoot(ServerPlayer player, int drawn) {
        float power = BowItem.getPowerForTime(drawn);
        if (power < 0.1F) return;
        int grade = base(player, 0);
        boolean fourth = false;
        // 半分以上引いて撃った矢だけを数える
        if (grade >= 2 && power >= 0.5F) {
            WeaponStates.State state = WeaponStates.get(player);
            state.chain = (state.chain + 1) % 4;
            fourth = state.chain == 0;
        }
        Arrow arrow = arrow(player, WeaponCombat.attack(player, fourth ? power * FOURTH_POWER : power), power * 3.0F, false);
        BowMoreSkills.shoot(player, arrow, power);
        if (fourth) {
            arrow.getPersistentData().putBoolean(FOURTH, grade >= 3);
            burst(player, ParticleTypes.CRIT, player.getEyePosition().add(player.getLookAngle()), 12, 0.15D, 0.2D);
            sound(player, SoundEvents.CROSSBOW_SHOOT, 1.3F);
        }
        sound(player, SoundEvents.ARROW_SHOOT, 1.0F / (player.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
    }

    static Arrow arrow(ServerPlayer player, float damage, float speed, boolean strike) {
        Arrow arrow = new Arrow(player.level(), player);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, speed, strike ? 0.0F : 0.5F);
        arrow.setBaseDamage(0.0D);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setCritArrow(strike || speed >= 3.0F);
        arrow.setNoGravity(strike);
        CompoundTag data = arrow.getPersistentData();
        data.putFloat(DAMAGE, damage);
        data.putBoolean(STRIKE, strike);
        data.putFloat(HEAD, (float) (strike ? at(player, 0, STRIKE_HEAD) : HEAD_POWER));
        player.level().addFreshEntity(arrow);
        return arrow;
    }

    // アローラッシュG3：4発目が当たった場所で、まわりの敵にもダメージ。target は矢が直接当たった敵
    public static void fourthLand(ServerPlayer player, AbstractArrow arrow, Vec3 center, LivingEntity target) {
        CompoundTag data = arrow.getPersistentData();
        if (!data.getBoolean(FOURTH)) return;
        data.putBoolean(FOURTH, false);
        for (LivingEntity e : around(player, center, FOURTH_RADIUS)) if (e != target) WeaponCombat.deal(player, e, data.getFloat(DAMAGE) * FOURTH_AREA);
        ring(player, ParticleTypes.CRIT, center, FOURTH_RADIUS - 0.4D, 0.2D);
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.4D, 0), 2, 0.4D, 0.0D);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.6F);
    }

    // 矢が当たったとき（WeaponEvents から呼ぶ）。頭に当たると1.3倍（ストライクアローG4は1.6倍）
    public static void onArrowHit(ServerPlayer player, AbstractArrow arrow, LivingEntity target) {
        CompoundTag data = arrow.getPersistentData();
        float damage = data.getFloat(DAMAGE);
        Vec3 from = arrow.position(), to = from.add(arrow.getDeltaMovement().normalize().scale(8.0D));
        Optional<Vec3> hit = target.getBoundingBox().inflate(0.3D).clip(from, to);
        double y = hit.map(v -> v.y).orElse(arrow.getY());
        boolean head = target.getBbHeight() > 0.9F && y >= target.getEyeY() - target.getBbHeight() * 0.13D;
        if (head) damage *= data.getFloat(HEAD);
        fourthLand(player, arrow, target.position(), target);
        if (WeaponCombat.deal(player, target, damage) < 0) return;
        BowMoreSkills.arrowHit(player, data, target);
        if (data.getBoolean(STRIKE)) QuestLogic.onWeapon(player, "strike_arrow", 1);
        if (head) {
            burst(player, ParticleTypes.CRIT, new Vec3(target.getX(), target.getEyeY(), target.getZ()), 15, 0.2D, 0.3D);
            player.playNotifySound(SoundEvents.ARROW_HIT_PLAYER, player.getSoundSource(), 0.6F, 1.4F);
        }
    }

    private static void strike(ServerPlayer player, WeaponStates.State state) {
        int level = AxeSkills.chargeLevel(now(player) - state.holdStart, strikeLevels(player), strikeStep(player));
        state.holding = -1;
        undraw(player, state);
        cooldown(player, 0, STRIKE_COOLDOWN);
        arrow(player, WeaponCombat.attack(player, power(player, 0, STRIKE_POWER[level])), 3.8F, true);
        burst(player, ParticleTypes.CLOUD, player.getEyePosition().add(player.getLookAngle()), 6, 0.1D, 0.08D);
        swing(player);
        sound(player, SoundEvents.CROSSBOW_SHOOT, 0.9F - level * 0.1F);
    }

    // 右クリック：キュアアロー。ゲージの段階が高いほど、たくさん回復する
    public static void right(ServerPlayer player, WeaponStates.State state) {
        if (state.ready(WeaponKind.BOW, 4, now(player))) press(player, state, 4);
    }

    private static void cure(ServerPlayer player, Vec3 center, float amount, double radius) {
        area(player, center, radius, HEAL, 44);
        for (int i = 0; i < 4; i++) {
            lasting(player, 4 + i * 10, () -> {
                for (LivingEntity e : WeaponCombat.allies(player, center, radius)) {
                    if (e.getHealth() >= e.getMaxHealth()) continue;
                    e.heal(amount / 4.0F);
                    burst(player, ParticleTypes.HEART, e.position().add(0, e.getBbHeight(), 0), 3, 0.3D, 0.0D);
                }
                ring(player, ParticleTypes.HAPPY_VILLAGER, center, radius, 0.2D);
                sound(player, center, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
            });
        }
        lasting(player, 4, () -> {
            burst(player, ParticleTypes.TOTEM_OF_UNDYING, center.add(0, 0.5D, 0), 50, 0.6D, 0.5D);
            sound(player, center, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.8F);
        });
        for (int i = 0; i < 18; i++) {
            int n = i;
            lasting(player, 4 + i * 2, () -> {
                spiralUp(player, ParticleTypes.HAPPY_VILLAGER, center, radius - 0.1D, 3.0D, n * 20.0F);
                disc(player, ParticleTypes.END_ROD, center, radius - 0.3D, 5, 0.12D);
                disc(player, ParticleTypes.COMPOSTER, center, radius - 0.1D, 8, 0.1D);
            });
        }
        swing(player);
        sound(player, SoundEvents.ARROW_SHOOT, 1.4F);
    }

    private static void shower(ServerPlayer player, Vec3 center) {
        swing(player);
        sound(player, SoundEvents.CROSSBOW_SHOOT, 1.2F);
        double radius = areaRadius(1, grade(player, 1), branch(player, 1)), more = beta(player, 1) ? SHOWER_NARROW_POWER : 1.0D;
        area(player, center, radius, ATTACK, 8 + at(player, 1, SHOWER_HITS) * 10);
        for (int i = 0; i < at(player, 1, SHOWER_HITS); i++) {
            lasting(player, 8 + i * 10, () -> {
                hitAll(player, around(player, center, radius), power(player, 1, at(player, 1, SHOWER_POWER) * more), "lethal_shower");
                // 降ってくる矢は見た目だけ
                for (int n = 0; n < 14; n++) {
                    double a = player.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(player.getRandom().nextDouble()) * (radius - 0.2D);
                    Arrow arrow = new Arrow(player.level(), center.x + Math.cos(a) * r, center.y + 7.0D, center.z + Math.sin(a) * r);
                    arrow.setOwner(player);
                    arrow.shoot(0, -1, 0, 1.6F, 2.0F);
                    arrow.setBaseDamage(0.0D);
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                    arrow.getPersistentData().putFloat(DAMAGE, 0.0F);
                    player.level().addFreshEntity(arrow);
                }
                ring(player, ParticleTypes.CRIT, center, radius, 0.2D);
                ring(player, ParticleTypes.FLAME, center, radius + 0.3D, 0.1D);
                burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.3D, 0), 2, 1.6D, 0.0D);
                burst(player, ParticleTypes.CRIT, center.add(0, 0.5D, 0), 40, 1.6D, 0.4D);
                disc(player, ParticleTypes.CLOUD, center, radius, 10, 0.05D);
                sound(player, center, SoundEvents.ARROW_HIT, 1.0F, 1.2F);
                sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.4F, 1.8F);
            });
        }
    }

    private static void wave(ServerPlayer player, WeaponStates.State state) {
        Set<Integer> done = new HashSet<>();
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.2D, 0);
        double main = power(player, 2, at(player, 2, WAVE_POWER) + (alpha(player, 2) ? WAVE_MORE_POWER : 0.0D)), side = power(player, 2, WAVE_SIDE_POWER + (alpha(player, 2) ? WAVE_MORE_SIDE : 0.0D));
        double radius = at(player, 2, WAVE_RADIUS) + (beta(player, 2) ? WAVE_WIDER : 0.0D);
        // 真ん中の矢と、まわりの衝撃波。同じ敵にはどちらか1回だけ当たる
        state.shots.add(new WeaponShot(from, look.scale(2.0D), 30.0D).radius(radius).pierce().particle(ParticleTypes.CLOUD).onHit(e -> {
            if (!done.add(e.getId())) return;
            boolean direct = e.getBoundingBox().inflate(0.6D).clip(from, from.add(look.scale(32.0D))).isPresent();
            hitAll(player, List.of(e), direct ? main : side, "shock_wave");
            burst(player, ParticleTypes.EXPLOSION, e.position().add(0, e.getBbHeight() / 2, 0), 1, 0.0D, 0.0D);
        }));
        arrow(player, 0.0F, 3.0F, true);
        for (int i = 1; i <= 5; i++) {
            Vec3 p = from.add(look.scale(i * 2.5D));
            later(player, i, () -> burst(player, ParticleTypes.SWEEP_ATTACK, p, 3, radius * 0.4D, 0.0D));
        }
        swing(player);
        sound(player, SoundEvents.WARDEN_SONIC_BOOM, 1.6F);
    }

    private static void attackUp(LivingEntity target, long until, float rate) {
        target.getPersistentData().putLong(WeaponCombat.ATTACK_UP, until);
        target.getPersistentData().putFloat(WeaponCombat.ATTACK_UP_RATE, rate);
    }

    static void weakPoint(LivingEntity target, long until, float rate) {
        target.getPersistentData().putLong(WeaponCombat.WEAK_POINT, until);
        target.getPersistentData().putFloat(WeaponCombat.WEAK_POINT_RATE, rate);
    }

    // ツインフラッシュβ：エリアの代わりに、まっすぐ貫通する光の矢。自分と、通り道の味方と敵に効く
    private static void twinBeam(ServerPlayer player) {
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.3D, 0), to = clip(player, from, from.add(look.scale(TWIN_BEAM_RANGE)));
        long now = now(player);
        float rate = (float) at(player, 3, TWIN_RATE);
        attackUp(player, now + at(player, 3, TWIN_ALLY_TICKS), rate + (float) TWIN_BEAM_RATE);
        int hits = 0;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(TWIN_BEAM_WIDTH + 1.0D), e -> e != player && e.isAlive())) {
            AABB box = e.getBoundingBox().inflate(TWIN_BEAM_WIDTH);
            if (!box.contains(from) && box.clip(from, to).isEmpty()) continue;
            if (WeaponCombat.canHit(player, e)) {
                weakPoint(e, now + at(player, 3, TWIN_ENEMY_TICKS), rate);
                burst(player, ParticleTypes.WITCH, e.position().add(0, e.getBbHeight() / 2, 0), 12, 0.3D, 0.1D);
                hits++;
            } else if (WeaponCombat.isProtected(e)) {
                attackUp(e, now + at(player, 3, TWIN_ALLY_TICKS), rate + (float) TWIN_BEAM_RATE);
                burst(player, ParticleTypes.WAX_ON, e.position().add(0, 1, 0), 12, 0.3D, 0.1D);
            }
        }
        QuestLogic.onWeapon(player, "twin_flash", hits);
        double length = from.distanceTo(to);
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        for (double d = 1.0D; d < length; d += 0.6D) {
            Vec3 p = from.add(look.scale(d)), wave = side.scale(Math.sin(d) * 0.7D);
            burst(player, ParticleTypes.END_ROD, p, 1, 0.02D, 0.0D);
            burst(player, ParticleTypes.WAX_ON, p.add(wave), 1, 0.0D, 0.0D);
            burst(player, ParticleTypes.WITCH, p.subtract(wave), 1, 0.0D, 0.0D);
        }
        swing(player);
        sound(player, SoundEvents.CROSSBOW_SHOOT, 0.7F);
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.8F);
    }

    private static void twinFlash(ServerPlayer player, Vec3 center) {
        swing(player);
        sound(player, SoundEvents.ARROW_SHOOT, 0.7F);
        Set<Integer> counted = new HashSet<>();
        double radius = areaRadius(3, grade(player, 3), branch(player, 3));
        int pulses = at(player, 3, TWIN_PULSES), ally = at(player, 3, TWIN_ALLY_TICKS), enemy = at(player, 3, TWIN_ENEMY_TICKS);
        float rate = (float) at(player, 3, TWIN_RATE);
        area(player, center, radius, BUFF, pulses * 10);
        for (int i = 0; i < pulses; i++) {
            lasting(player, 4 + i * 10, () -> {
                long now = now(player);
                for (LivingEntity e : WeaponCombat.allies(player, center, radius)) attackUp(e, now + ally, rate);
                int hits = 0;
                for (LivingEntity e : around(player, center, radius)) {
                    weakPoint(e, now + enemy, rate);
                    if (counted.add(e.getId())) hits++;
                }
                QuestLogic.onWeapon(player, "twin_flash", hits);
                ring(player, ParticleTypes.END_ROD, center, radius - 0.1D, 0.2D);
                ring(player, ParticleTypes.WITCH, center, radius - 1.3D, 0.2D);
            });
        }
        // 味方用の金色と、敵用の紫のらせんが、逆向きに回りながら昇る
        for (int i = 0; i < pulses * 5 - 3; i++) {
            int n = i;
            lasting(player, 4 + i * 2, () -> {
                spiralUp(player, ParticleTypes.WAX_ON, center, radius - 0.1D, 3.5D, n * 18.0F);
                spiralUp(player, ParticleTypes.WITCH, center, radius - 1.1D, 3.5D, -n * 24.0F);
                disc(player, ParticleTypes.END_ROD, center, 3.2D, 4, 0.15D);
            });
        }
        lasting(player, 4, () -> {
            burst(player, ParticleTypes.FLASH, center.add(0, 1, 0), 1, 0.0D, 0.0D);
            burst(player, ParticleTypes.FIREWORK, center.add(0, 0.6D, 0), 70, 0.5D, 0.3D);
        });
        lasting(player, 4, () -> sound(player, center, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F));
    }
}
