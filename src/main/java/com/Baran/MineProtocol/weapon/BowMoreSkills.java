package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 弓の追加スキル（サーバー側）。押している間は弓を引き、離すと放つ（ハンタースピリットとサジタリウスは、押したらすぐに使う）。数値の調整はこのファイルの上のほうだけでできる
public class BowMoreSkills {

    // スキルの番号（WeaponKind の extras の順番）
    private static final int STAMPEDE = 6, HUNTER = 7, GROUND = 8, DUST = 9, HYPNO = 10, HEALING = 11, RESONANCE = 12, REFRESH = 13, SAGITTARIUS = 14;

    // 配列は {G1, G2, G3, G4} の値
    static final double AREA_RANGE = 26.0D;
    private static final int CHARGE_STEP = 14;

    private static final int[] STAMPEDE_COOLDOWN = {260, 200, 200, 200}, STAMPEDE_COUNT = {4, 4, 6, 6};
    private static final double STAMPEDE_POWER = 0.4D, STAMPEDE_BLAST = 0.3D, STAMPEDE_ILL = 1.5D;
    private static final double VENOM_POWER = 0.15D, VENOM_STRONG = 0.2D, VENOM_WEAK = 0.1D;
    private static final int VENOM_TICKS = 120, VENOM_LONG = 220, STAMPEDE_UP_TICKS = 400;
    static final float STAMPEDE_UP = 1.05F;

    private static final int[] HUNTER_COOLDOWN = {600, 600, 600, 500}, HUNTER_TICKS = {200, 300, 300, 300};
    static final int HUNTER_CURE_COOLDOWN = 180;
    private static final float[] HUNTER_GAUGE = {2.0F, 2.0F, 3.0F, 3.0F};
    private static final double CURE_RADIUS = 3.5D;
    public static final double WIDE_CURE = 5.5D;

    private static final int GROUND_COOLDOWN = 500, GROUND_FAST_COOLDOWN = 400, GROUND_HITS = 20, GROUND_LONG = 26;
    private static final double GROUND_POWER = 0.14D;
    private static final double[] GROUND_RADIUS = {3.2D, 4.4D, 4.4D, 4.4D};

    private static final int DUST_COOLDOWN = 360;
    private static final int[] DUST_SECONDS = {6, 9, 9, 9}, DUST_GAP = {20, 20, 20, 10};
    private static final double DUST_POWER = 0.3D, DUST_RADIUS = 3.2D, DUST_WIDE = 4.8D;

    private static final int[] HYPNO_COOLDOWN = {500, 400, 400, 400}, HYPNO_TICKS = {200, 200, 300, 300};
    private static final double HYPNO_POWER = 1.5D, HYPNO_AREA = 3.0D;

    private static final int HEALING_COOLDOWN = 600, HEALING_FAST_COOLDOWN = 400;
    private static final float[] HEALING_AMOUNT = {8.0F, 9.0F, 9.0F, 9.0F}, HEALING_CHARGED = {1.0F, 1.35F, 1.8F};   // 後ろはためた段階ごとの倍率
    private static final double[] HEALING_RADIUS = {3.0D, 3.7D, 4.5D};    // ためた段階ごと

    private static final int[] RESONANCE_COOLDOWN = {300, 300, 300, 260};
    private static final double[] RESONANCE_RADIUS = {4.0D, 6.0D, 6.0D, 6.0D};
    private static final double RESONANCE_POWER = 1.0D, RESONANCE_SPREAD = 0.6D, RESONANCE_WIDE = 9.0D;

    private static final int[] REFRESH_COOLDOWN = {600, 520, 520, 520};
    private static final double[] REFRESH_RADIUS = {4.0D, 4.0D, 6.0D, 6.0D};

    private static final int SAGITTARIUS_COOLDOWN = 1400, SAGITTARIUS_TICKS = 600;
    private static final int[] SAGITTARIUS_ARROWS = {2, 3, 4, 4};
    private static final float SAGITTARIUS_POWER = 0.25F, SAGITTARIUS_HEAD = 1.25F, SAGITTARIUS_SHARP = 1.6F, SAGITTARIUS_BODY = 0.85F;
    private static final String MARK = "MineProtocolSagittarius", VENOM = "MineProtocolVenom", VENOM_RATE = "MineProtocolVenomRate";

    // ---------- 予測円（クライアントでも使う） ----------

    // ためられる段階の数
    private static int levels(int skill, int grade, int branch) {
        return switch (skill) {
            case DUST -> grade >= 3 ? 1 : 0;
            case HYPNO, RESONANCE -> branch == 1 ? 1 : 0;
            case HEALING -> grade >= 4 ? 2 : grade >= 3 ? 1 : 0;
            default -> 0;
        };
    }

    public static int level(int skill, int grade, int branch, long held) {
        return AxeSkills.chargeLevel(held, levels(skill, grade, branch), CHARGE_STEP);
    }

    // エリアの半径。0 ならエリアなし
    public static double areaRadius(int skill, int grade, int branch, int level) {
        return switch (skill) {
            case GROUND -> GROUND_RADIUS[grade - 1];
            case DUST -> level > 0 ? DUST_WIDE : DUST_RADIUS;
            case HEALING -> HEALING_RADIUS[level];
            case REFRESH -> branch == 1 ? REFRESH_RADIUS[grade - 1] : 0.0D;
            default -> 0.0D;
        };
    }

    // 弓を引かずに、押したらすぐに使うスキル（自分を強くするだけなので）
    public static boolean instant(int skill) {
        return skill == HUNTER || skill == SAGITTARIUS;
    }

    // 自分のまわりにできるエリアの半径。0 ならちがうスキル
    public static double selfRadius(int skill, int grade, int branch) {
        return skill == REFRESH && branch != 1 ? REFRESH_RADIUS[grade - 1] : 0.0D;
    }

    public static int color(int skill) {
        return skill == HEALING || skill == REFRESH ? 0x40A0FF : 0xFF4040;
    }

    // ---------- 放つ ----------

    static void charging(ServerPlayer player, int skill, long held) {
        AxeSkills.charging(player, held, levels(skill, grade(player, skill), branch(player, skill)), CHARGE_STEP);
    }

    static void fire(ServerPlayer player, WeaponStates.State state, int skill, long held) {
        int level = level(skill, grade(player, skill), branch(player, skill), held);
        double radius = areaRadius(skill, grade(player, skill), branch(player, skill), level);
        Vec3 center = radius > 0 ? aim(player, AREA_RANGE) : player.position();
        swing(player);
        if (!instant(skill)) sound(player, SoundEvents.CROSSBOW_SHOOT, 1.1F);
        switch (skill) {
            case STAMPEDE -> stampede(player, state);
            case HUNTER -> {
                cooldown(player, HUNTER, at(player, HUNTER, HUNTER_COOLDOWN));
                state.hunterUntil = now(player) + at(player, HUNTER, HUNTER_TICKS);
                if (beta(player, HUNTER)) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 900, 0, false, false, true));
                for (int i = 0; i < 3; i++) ring(player, ParticleTypes.HAPPY_VILLAGER, player.position(), 1.0D, 0.3D + i * 0.7D);
                sound(player, SoundEvents.BEACON_POWER_SELECT, 1.8F);
                sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
                QuestLogic.onWeapon(player, "hunter_spirit", 1);
            }
            case GROUND -> ground(player, center, radius);
            case DUST -> dust(player, center, radius);
            case HYPNO -> hypno(player, state, level > 0);
            case HEALING -> healing(player, center, radius, level);
            case RESONANCE -> resonance(player, state, level > 0);
            case REFRESH -> refresh(player, center, at(player, REFRESH, REFRESH_RADIUS));
            case SAGITTARIUS -> {
                cooldown(player, SAGITTARIUS, SAGITTARIUS_COOLDOWN);
                state.sagittariusUntil = now(player) + SAGITTARIUS_TICKS;
                ring(player, ParticleTypes.WAX_ON, player.position(), 1.2D, 0.2D);
                spiralUp(player, ParticleTypes.WAX_ON, player.position(), 1.0D, 2.6D, 0.0F);
                burst(player, ParticleTypes.FIREWORK, player.position().add(0, 1.5D, 0), 20, 0.4D, 0.1D);
                sound(player, SoundEvents.BEACON_ACTIVATE, 1.7F);
                QuestLogic.onWeapon(player, "sagittarius", 1);
            }
        }
    }

    // ---------- スタンピードアロー：敵を追いかける毒の矢 ----------

    private static void stampede(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, STAMPEDE, at(player, STAMPEDE, STAMPEDE_COOLDOWN));
        state.stampedeUntil = now(player) + STAMPEDE_UP_TICKS;
        List<LivingEntity> targets = inSight(player, 24.0D, 0.4D);
        int count = at(player, STAMPEDE, STAMPEDE_COUNT);
        double power = power(player, STAMPEDE, STAMPEDE_POWER);
        Vec3 from = player.getEyePosition().add(0, -0.2D, 0);
        for (int i = 0; i < count; i++) {
            // 横に広がってから追いかける。敵が何体かいれば、1体ずつに分かれる
            Vec3 look = Vec3.directionFromRotation(player.getXRot() - 8.0F, player.getYRot() + (i - (count - 1) / 2.0F) * 16.0F);
            LivingEntity target = targets.isEmpty() ? null : targets.get(i % targets.size());
            state.shots.add(new WeaponShot(from, look.scale(1.3D), 32.0D).radius(0.4D).homing(target).particle(ParticleTypes.HAPPY_VILLAGER).onHit(e -> {
                boolean strong = grade(player, STAMPEDE) >= 4 && CrowdControl.isIll(e);
                hitAll(player, List.of(e), power * (strong ? STAMPEDE_ILL : 1.0D), "stampede_arrow");
                venom(player, e);
                if (!beta(player, STAMPEDE)) return;
                List<LivingEntity> near = around(player, e.position(), 2.0D);
                hitAll(player, near, power(player, STAMPEDE, STAMPEDE_BLAST), null);
                near.forEach(o -> venom(player, o));
                burst(player, ParticleTypes.EXPLOSION, e.position().add(0, e.getBbHeight() / 2, 0), 1, 0.2D, 0.0D);
                sound(player, e.position(), SoundEvents.GENERIC_EXPLODE, 0.5F, 1.8F);
            }));
        }
        sound(player, SoundEvents.ARROW_SHOOT, 1.5F);
    }

    private static void venom(ServerPlayer player, LivingEntity target) {
        double power = alpha(player, STAMPEDE) ? VENOM_STRONG : beta(player, STAMPEDE) ? VENOM_WEAK : VENOM_POWER;
        poison(player, target, alpha(player, STAMPEDE) ? VENOM_LONG : VENOM_TICKS, power(player, STAMPEDE, power));
    }

    // 1秒ごとにダメージを与える毒。バニラの毒と違って、アンデッドにも効く。重ねると時間だけがのびる
    private static void poison(ServerPlayer player, LivingEntity target, int ticks, double power) {
        if (!target.isAlive()) return;
        CompoundTag data = target.getPersistentData();
        boolean running = poisoned(target);
        data.putLong(VENOM, now(player) + ticks);
        data.putDouble(VENOM_RATE, power);
        if (!running) lasting(player, 20, () -> poisonTick(player, target));
    }

    static boolean poisoned(LivingEntity target) {
        return target.getPersistentData().getLong(VENOM) > target.level().getGameTime();
    }

    private static void poisonTick(ServerPlayer player, LivingEntity target) {
        if (!target.isAlive() || target.level() != player.level() || target.getPersistentData().getLong(VENOM) < now(player)) return;
        WeaponCombat.quiet = true;
        try {
            WeaponCombat.hit(player, target, target.getPersistentData().getDouble(VENOM_RATE));
        } finally {
            WeaponCombat.quiet = false;
        }
        burst(player, ParticleTypes.ITEM_SLIME, target.position().add(0, target.getBbHeight() * 0.7D, 0), 6, 0.3D, 0.05D);
        lasting(player, 20, () -> poisonTick(player, target));
    }

    // 正面にいる敵を、照準に近い順に並べる
    static List<LivingEntity> inSight(ServerPlayer player, double range, double angle) {
        Vec3 from = player.getEyePosition(), look = player.getLookAngle();
        Comparator<LivingEntity> near = Comparator.comparingDouble(e -> -e.getEyePosition().subtract(from).normalize().dot(look));
        return WeaponCombat.targets(player, player.getBoundingBox().inflate(range)).stream()
                .filter(e -> e.distanceTo(player) <= range && e.getEyePosition().subtract(from).normalize().dot(look) > angle && player.hasLineOfSight(e)).sorted(near).limit(6).toList();
    }

    // ---------- エリアを作るスキル ----------

    // グラウンドブレイク：地面が割れて、しばらくダメージを与え続ける
    private static void ground(ServerPlayer player, Vec3 center, double radius) {
        boolean slow = beta(player, GROUND);
        cooldown(player, GROUND, slow ? GROUND_FAST_COOLDOWN : GROUND_COOLDOWN);
        int hits = alpha(player, GROUND) ? GROUND_LONG : GROUND_HITS;
        area(player, center, radius, ATTACK, 8 + hits * 10);
        BlockParticle rock = new BlockParticle(player);
        for (int i = 0; i < hits; i++) {
            int n = i;
            lasting(player, 8 + i * 10, () -> {
                List<LivingEntity> targets = around(player, center, radius);
                hitAll(player, targets, power(player, GROUND, GROUND_POWER), "ground_break");
                if (grade(player, GROUND) >= 3) targets.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow ? 300 : 160, 0)));
                if (grade(player, GROUND) >= 4) targets.forEach(e -> WeaponCombat.expose(e, 60));
                rock.burst(center, radius);
                ring(player, ParticleTypes.CRIT, center, radius, 0.1D);
                if (n % 3 == 0) sound(player, center, SoundEvents.GRAVEL_BREAK, 0.8F, 0.6F);
            });
        }
        lasting(player, 8, () -> sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 0.8F));
    }

    // 地面の土のかけら
    private record BlockParticle(ServerPlayer player) {
        void burst(Vec3 center, double radius) {
            var dirt = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState());
            for (int i = 0; i < 6; i++) {
                double r = Math.sqrt(player.getRandom().nextDouble()) * radius;
                Vec3 p = center.add(Vec3.directionFromRotation(0, player.getRandom().nextFloat() * 360.0F).scale(r));
                SkillTools.burst(player, dirt, p.add(0, 0.2D, 0), 8, 0.2D, 0.15D);
            }
        }
    }

    // ダストフォース：中の敵には、武器の属性の追加効果が何度も出る
    private static void dust(ServerPlayer player, Vec3 center, double radius) {
        cooldown(player, DUST, DUST_COOLDOWN);
        boolean slow = beta(player, DUST);
        int seconds = at(player, DUST, DUST_SECONDS) + (slow ? 3 : 0);
        area(player, center, radius, ATTACK, 6 + seconds * 20);
        for (int i = 0; i < seconds; i++) {
            lasting(player, 6 + i * 20, () -> {
                List<LivingEntity> targets = around(player, center, radius);
                targets.forEach(e -> WeaponCombat.dust(e, 25, at(player, DUST, DUST_GAP)));
                hitAll(player, targets, power(player, DUST, DUST_POWER), "dust_force");
                if (alpha(player, DUST)) targets.forEach(e -> WeaponCombat.expose(e, 40));
                if (slow) targets.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 240, 1)));
            });
        }
        for (int i = 0; i < seconds * 4; i++) {
            int n = i;
            lasting(player, 6 + i * 5, () -> {
                ring(player, ParticleTypes.ENCHANTED_HIT, center, radius, 0.15D);
                spiralUp(player, ParticleTypes.WITCH, center, radius * 0.7D, 1.6D, n * 30.0F);
                disc(player, ParticleTypes.ENCHANTED_HIT, center, radius, 5, 0.05D);
            });
        }
        sound(player, center, SoundEvents.EVOKER_PREPARE_ATTACK, 0.8F, 1.4F);
    }

    // ヒーリングアロー：触れた味方を1回ずつ回復する
    private static void healing(ServerPlayer player, Vec3 center, double radius, int level) {
        boolean fast = beta(player, HEALING);
        cooldown(player, HEALING, fast ? HEALING_FAST_COOLDOWN : HEALING_COOLDOWN);
        float amount = HEALING_AMOUNT[grade(player, HEALING) - 1] * HEALING_CHARGED[level] * (alpha(player, HEALING) ? 1.25F : fast ? 0.8F : 1.0F);
        int ticks = level >= 2 ? 180 : 100;
        area(player, center, radius, HEAL, ticks + 6);
        Set<Integer> healed = new HashSet<>();
        for (int i = 0; i < ticks / 5; i++) {
            int n = i;
            lasting(player, 6 + i * 5, () -> {
                int count = 0;
                for (LivingEntity e : WeaponCombat.allies(player, center, radius)) {
                    if (e.getHealth() >= e.getMaxHealth() || e.position().subtract(center).horizontalDistance() > radius + 0.5D || !healed.add(e.getId())) continue;
                    e.heal(amount);
                    count++;
                    burst(player, ParticleTypes.HEART, e.position().add(0, e.getBbHeight(), 0), 6, 0.4D, 0.0D);
                    sound(player, e.position(), SoundEvents.PLAYER_LEVELUP, 0.6F, 1.6F);
                }
                QuestLogic.onWeapon(player, "healing_arrow", count);
                ring(player, ParticleTypes.HAPPY_VILLAGER, center, radius, 0.15D);
                if (n % 2 == 0) spiralUp(player, ParticleTypes.END_ROD, center, radius - 0.3D, 2.4D, n * 20.0F);
            });
        }
        lasting(player, 6, () -> sound(player, center, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.8F));
    }

    // リフレッシュエリア：自分と味方の悪い効果と火を消す
    private static void refresh(ServerPlayer player, Vec3 center, double radius) {
        cooldown(player, REFRESH, at(player, REFRESH, REFRESH_COOLDOWN));
        boolean lasting = grade(player, REFRESH) >= 4;
        area(player, center, radius, HEAL, lasting ? 140 : 30);
        Set<Integer> regen = new HashSet<>();
        for (int i = 0; i < (lasting ? 7 : 1); i++) {
            lasting(player, 4 + i * 20, () -> {
                for (LivingEntity e : WeaponCombat.allies(player, center, radius)) {
                    if (e.position().subtract(center).horizontalDistance() > radius + 0.5D) continue;
                    e.clearFire();
                    e.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(m -> m.getCategory() == MobEffectCategory.HARMFUL).toList().forEach(e::removeEffect);
                    if (beta(player, REFRESH) && regen.add(e.getId())) e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, lasting ? 320 : 200, 1));
                    burst(player, ParticleTypes.SPLASH, e.position().add(0, 1.2D, 0), 15, 0.4D, 0.1D);
                }
                ring(player, ParticleTypes.SPLASH, center, radius, 0.3D);
                ring(player, ParticleTypes.END_ROD, center, radius, 0.1D);
                disc(player, ParticleTypes.BUBBLE_POP, center, radius, 20, 0.1D);
                sound(player, center, SoundEvents.BOTTLE_EMPTY, 0.9F, 1.2F);
            });
        }
        QuestLogic.onWeapon(player, "refresh_area", 1);
    }

    // ---------- 1体に当てるスキル ----------

    // ヒプノブラスト：当たった敵を眠らせる。攻撃されると目を覚ます
    private static void hypno(ServerPlayer player, WeaponStates.State state, boolean pierce) {
        cooldown(player, HYPNO, at(player, HYPNO, HYPNO_COOLDOWN));
        Vec3 look = player.getLookAngle();
        WeaponShot shot = new WeaponShot(player.getEyePosition().add(0, -0.2D, 0).add(look.scale(0.6D)), look.scale(2.2D), 32.0D).radius(pierce ? 0.7D : 0.4D).particle(ParticleTypes.WITCH)
                .onHit(e -> {
                    hitAll(player, List.of(e), power(player, HYPNO, HYPNO_POWER), "hypno_blast");
                    sleep(player, e);
                });
        if (grade(player, HYPNO) >= 4) shot.onEnd(p -> {
            // G4：当たった場所のまわりの敵も眠る
            around(player, p, HYPNO_AREA).forEach(e -> sleep(player, e));
            area(player, p, HYPNO_AREA, ATTACK, 14);
            ring(player, ParticleTypes.WITCH, p, HYPNO_AREA, 0.2D);
            disc(player, ParticleTypes.WITCH, p, HYPNO_AREA, 30, 0.05D);
        });
        state.shots.add(pierce ? shot.pierce() : shot);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
    }

    private static void sleep(ServerPlayer player, LivingEntity target) {
        if (!target.isAlive() || CrowdControl.isHeld(target)) return;
        if (!CrowdControl.apply(target, CrowdControl.Type.SLEEP, at(player, HYPNO, HYPNO_TICKS))) return;
        if (grade(player, HYPNO) >= 4) WeaponCombat.expose(target, 400);
        if (beta(player, HYPNO)) WeaponCombat.dull(target, 600);
        burst(player, ParticleTypes.NOTE, target.position().add(0, target.getBbHeight() + 0.3D, 0), 4, 0.3D, 0.0D);
    }

    // レゾナンスショット：当てた敵の悪い効果を、まわりの敵にも広げる
    private static void resonance(ServerPlayer player, WeaponStates.State state, boolean charged) {
        boolean hold = beta(player, RESONANCE);
        cooldown(player, RESONANCE, at(player, RESONANCE, RESONANCE_COOLDOWN) + (hold ? 100 : 0));
        double radius = charged ? RESONANCE_WIDE : at(player, RESONANCE, RESONANCE_RADIUS);
        Vec3 look = player.getLookAngle();
        state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.2D, 0).add(look.scale(0.6D)), look.scale(2.2D), 32.0D).radius(0.4D).particle(ParticleTypes.ENCHANTED_HIT).onHit(e -> {
            // 攻撃すると眠りが解けるので、広げてから当てる
            List<LivingEntity> near = around(player, e.position(), radius).stream().filter(o -> o != e).toList();
            if (grade(player, RESONANCE) >= 3) hitAll(player, near, power(player, RESONANCE, RESONANCE_SPREAD), null);
            for (LivingEntity o : near) {
                WeaponCombat.spread(e, o);
                if (hold) CrowdControl.copyHold(e, o);
                if (poisoned(e)) poison(player, o, (int) (e.getPersistentData().getLong(VENOM) - now(player)), e.getPersistentData().getDouble(VENOM_RATE));
                burst(player, ParticleTypes.ENCHANTED_HIT, o.position().add(0, o.getBbHeight() / 2, 0), 10, 0.3D, 0.2D);
            }
            hitAll(player, List.of(e), power(player, RESONANCE, RESONANCE_POWER), "resonance_shot");
            for (int i = 1; i <= 3; i++) {
                double r = radius * i / 3.0D;
                Vec3 center = e.position();
                later(player, i * 2, () -> ring(player, ParticleTypes.ENCHANTED_HIT, center, r, 0.6D));
            }
            sound(player, e.position(), SoundEvents.BELL_RESONATE, 1.0F, 1.4F);
        }));
        sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F);
    }

    // ---------- 自分を強くするスキル ----------

    // ハンタースピリットの間は、回復ゲージが溜まりやすい
    static float gauge(ServerPlayer player, WeaponStates.State state, long now) {
        return now < state.hunterUntil ? HUNTER_GAUGE[grade(player, HUNTER) - 1] : 1.0F;
    }

    static double cureRadius(ServerPlayer player, WeaponStates.State state) {
        return now(player) < state.hunterUntil && alpha(player, HUNTER) ? WIDE_CURE : CURE_RADIUS;
    }

    // サジタリウスの間に矢を撃ったとき：追撃の矢を足す
    static void shoot(ServerPlayer player, Arrow arrow, float power) {
        WeaponStates.State state = WeaponStates.get(player);
        if (now(player) >= state.sagittariusUntil) return;
        sharpen(player, arrow, true);
        int count = at(player, SAGITTARIUS, SAGITTARIUS_ARROWS) - (beta(player, SAGITTARIUS) ? 1 : 0);
        for (int i = 1; i <= count; i++) {
            later(player, i * 2, () -> {
                sharpen(player, BowSkills.arrow(player, WeaponCombat.attack(player, power * SAGITTARIUS_POWER), power * 3.0F, false), false);
                sound(player, SoundEvents.ARROW_SHOOT, 1.8F);
            });
        }
        burst(player, ParticleTypes.WAX_ON, player.getEyePosition().add(player.getLookAngle()), 5, 0.2D, 0.1D);
    }

    // 頭に当てたときのダメージを上げる。α：頭はもっと強く、体は弱く
    private static void sharpen(ServerPlayer player, Arrow arrow, boolean main) {
        CompoundTag data = arrow.getPersistentData();
        boolean sharp = alpha(player, SAGITTARIUS);
        float body = sharp ? SAGITTARIUS_BODY : 1.0F;
        data.putFloat(BowSkills.DAMAGE, data.getFloat(BowSkills.DAMAGE) * body);
        data.putFloat(BowSkills.HEAD, data.getFloat(BowSkills.HEAD) * (sharp ? SAGITTARIUS_SHARP : SAGITTARIUS_HEAD) / body);
        if (main) data.putBoolean(MARK, true);
    }

    static void arrowHit(ServerPlayer player, CompoundTag data, LivingEntity target) {
        if (!data.getBoolean(MARK) || target.getPersistentData().getLong(WeaponCombat.WEAK_POINT) > now(player) + 100) return;
        BowSkills.weakPoint(target, now(player) + (beta(player, SAGITTARIUS) ? 600 : 60), grade(player, SAGITTARIUS) >= 4 ? 0.10F : 0.05F);
    }
}
