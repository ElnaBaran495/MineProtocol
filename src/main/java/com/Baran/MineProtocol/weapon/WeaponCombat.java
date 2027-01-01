package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.entity.NpcEntity;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

// 武器の攻撃で共通の処理（当ててよい相手、スキルのダメージ、属性の追加効果）
public class WeaponCombat {

    private static final int ELEMENT_COOLDOWN = 100;
    private static final String ELEMENT_KEY = "MineProtocolElement";
    private static final String EARTH_KEY = "MineProtocolEarth";
    public static final String ATTACK_UP = "MineProtocolAttackUp", WEAK_POINT = "MineProtocolWeak";
    // 効果の強さ（書いてなければ10%）。ツインフラッシュの段階で変わる
    public static final String ATTACK_UP_RATE = "MineProtocolAttackUpRate", WEAK_POINT_RATE = "MineProtocolWeakRate";
    // クレセントライトG2：武器で受けるダメージ+10%
    public static final String EXPOSED = "MineProtocolExposed";
    private static boolean chaining;
    // スキルで当てている間は true。通常攻撃の倍率と、ノックバックを重ねないために使う
    public static boolean skill, noKnockback;
    // 毒のように、眠っている敵を起こさないダメージを与えている間は true
    public static boolean quiet;

    public static boolean isChaining() {
        return chaining;
    }

    // 武器の攻撃を当てない相手：ほかのプレイヤー、村人、NPC、飼っている動物
    public static boolean isProtected(Entity target) {
        return target instanceof Player || target instanceof AbstractVillager || target instanceof NpcEntity
                || target instanceof OwnableEntity pet && pet.getOwnerUUID() != null
                || target instanceof AbstractHorse horse && horse.isTamed();
    }

    // スキルが当たる相手：敵と、自分を狙っている生き物（近くの牛などは巻き込まない）
    public static boolean canHit(Player player, LivingEntity target) {
        if (target == player || !target.isAlive() || target instanceof ArmorStand || isProtected(target)) return false;
        return target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == player;
    }

    // 通常攻撃が当たる相手：守られている相手以外
    public static boolean canStrike(Player player, LivingEntity target) {
        return target != player && target.isAlive() && !(target instanceof ArmorStand) && !isProtected(target);
    }

    public static List<LivingEntity> targets(Player player, AABB area) {
        return player.level().getEntitiesOfClass(LivingEntity.class, area, e -> canHit(player, e));
    }

    // 正面の範囲。angle は cos の値（小さいほど広い）
    public static List<LivingEntity> targetsInFront(Player player, double range, double angle) {
        Vec3 look = flatLook(player);
        return targets(player, player.getBoundingBox().inflate(range, 1.5D, range)).stream().filter(e -> {
            Vec3 to = e.position().subtract(player.position()).multiply(1, 0, 1);
            double reach = range + e.getBbWidth() / 2;
            return to.lengthSqr() <= reach * reach && (to.lengthSqr() < 1.0D || to.normalize().dot(look) >= angle) && player.hasLineOfSight(e);
        }).toList();
    }

    public static Vec3 flatLook(Player player) {
        return Vec3.directionFromRotation(0, player.getYRot());
    }

    // power は攻撃力に対する倍率（150% なら 1.5）。連続で当たるように無敵時間を消してから当てる
    public static boolean skillHit(ServerPlayer player, LivingEntity target, double power) {
        target.invulnerableTime = 0;
        skill = true;
        try {
            return target.hurt(player.damageSources().playerAttack(player), attack(player, power));
        } finally {
            skill = false;
        }
    }

    public static float attack(Player player, double power) {
        // 武器をしまったあとに続いているエリアなどは、使ったときの武器の攻撃力で計算する
        if (player instanceof ServerPlayer server) {
            WeaponStates.State state = WeaponStates.get(server);
            WeaponStates.Gear gear = state.kind == null || WeaponSkills.held(server) == state.kind ? null : state.gear.get(state.kind);
            if (gear != null) return (float) (gear.attack() * power);
        }
        return (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * power);
    }

    // 剣以外のスキル。何回も当てるので、敵を押さない。返り値は実際に減らしたHP（当たらなければ -1）
    public static float hit(ServerPlayer player, LivingEntity target, double power) {
        return deal(player, target, attack(player, power));
    }

    public static float deal(ServerPlayer player, LivingEntity target, float amount) {
        return deal(player, target, player.damageSources().playerAttack(player), amount);
    }

    // 防具の効果を無視する攻撃
    public static float dealThrough(ServerPlayer player, LivingEntity target, float amount) {
        return deal(player, target, player.damageSources().sonicBoom(player), amount);
    }

    private static float deal(ServerPlayer player, LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
        float before = target.getHealth() + target.getAbsorptionAmount();
        skill = noKnockback = true;
        try {
            if (!target.hurt(source, amount)) return -1.0F;
        } finally {
            skill = noKnockback = false;
        }
        return Math.max(0.0F, before - target.getHealth() - target.getAbsorptionAmount());
    }

    // 味方：プレイヤー、飼っている動物、村人、NPC、ゴーレム
    public static List<LivingEntity> allies(ServerPlayer player, Vec3 center, double radius) {
        return player.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, radius * 2, 4.0D, radius * 2),
                e -> e.isAlive() && (isProtected(e) || e instanceof AbstractGolem && !(e instanceof Enemy)));
    }

    // ダストフォース：中の敵には、属性の追加効果が短い間隔で出る
    private static final String DUST = "MineProtocolDust", DUST_GAP = "MineProtocolDustGap";

    public static void dust(LivingEntity target, int ticks, int gap) {
        target.getPersistentData().putLong(DUST, target.level().getGameTime() + ticks);
        target.getPersistentData().putInt(DUST_GAP, gap);
        // 前に出た追加効果の待ち時間が残っていたら、なくす
        if (target.getPersistentData().getLong(ELEMENT_KEY) > target.level().getGameTime() + gap) target.getPersistentData().putLong(ELEMENT_KEY, 0);
    }

    // レゾナンスショット：from に付いている悪い効果を、to にも付ける
    public static void spread(LivingEntity from, LivingEntity to) {
        CompoundTag data = from.getPersistentData();
        long now = from.level().getGameTime();
        for (String key : new String[]{EXPOSED, EARTH_KEY, DULL}) if (data.getLong(key) > now) to.getPersistentData().putLong(key, data.getLong(key));
        if (data.getLong(WEAK_POINT) > now) {
            to.getPersistentData().putLong(WEAK_POINT, data.getLong(WEAK_POINT));
            to.getPersistentData().putFloat(WEAK_POINT_RATE, data.getFloat(WEAK_POINT_RATE));
        }
        if (from.isOnFire()) to.setSecondsOnFire(Math.max(1, from.getRemainingFireTicks() / 20));
        for (MobEffectInstance effect : from.getActiveEffects()) if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) to.addEffect(new MobEffectInstance(effect));
    }

    // エンハンスサークル：中にいる間、受けるダメージが減る。element なら火・雷・氷・爆発をさらに減らし、attack なら与えるダメージが上がる
    private static final String SHELTER = "MineProtocolShelter", SHELTER_RATE = "MineProtocolShelterRate", SHELTER_KIND = "MineProtocolShelterKind";

    public static void shelter(LivingEntity target, int ticks, float rate, boolean element, boolean attack) {
        CompoundTag data = target.getPersistentData();
        data.putLong(SHELTER, target.level().getGameTime() + ticks);
        data.putFloat(SHELTER_RATE, rate);
        data.putInt(SHELTER_KIND, element ? 1 : attack ? 2 : 0);
    }

    public static float sheltered(DamageSource source, LivingEntity target, float amount) {
        CompoundTag data = target.getPersistentData();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        if (data.getLong(GUARD) > target.level().getGameTime()) amount *= 1.0F - data.getFloat(GUARD_RATE);
        if (data.getLong(BARRIER) > target.level().getGameTime()) amount *= 1.0F - data.getFloat(BARRIER_RATE);
        if (data.getLong(SHELTER) <= target.level().getGameTime()) return amount;
        amount *= 1.0F - data.getFloat(SHELTER_RATE);
        boolean element = source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypeTags.IS_EXPLOSION);
        return data.getInt(SHELTER_KIND) == 1 && element ? amount * 0.7F : amount;
    }

    // テンペストラッシュG2：与えるダメージが25%下がる
    private static final String DULL = "MineProtocolDull";
    private static final float DULL_RATE = 0.75F;

    public static void dull(LivingEntity target, int ticks) {
        target.getPersistentData().putLong(DULL, target.level().getGameTime() + ticks);
    }

    // 与えるダメージが上がる効果を付ける。もっと強い効果が残っていれば、そのままにする。song はギターの演奏（表示を分けるため）
    public static final String SONG = "MineProtocolSong";

    public static void attackUp(LivingEntity target, long until, float rate, boolean song) {
        CompoundTag data = target.getPersistentData();
        if (data.getLong(ATTACK_UP) > target.level().getGameTime() && rate(target, ATTACK_UP_RATE) - 1.0F > rate + 0.001F) return;
        data.putLong(ATTACK_UP, until);
        if (target instanceof ServerPlayer player) SkillWait.busy(player, until);
        data.putFloat(ATTACK_UP_RATE, rate);
        data.putLong(SONG, song ? until : 0);
    }

    // ---------- ギターの演奏で、味方に付く効果 ----------

    private static final String GUARD = "MineProtocolGuard", GUARD_RATE = "MineProtocolGuardRate", HEAL_UP = "MineProtocolHealUp", HEAL_UP_RATE = "MineProtocolHealUpRate",
            DRAIN = "MineProtocolDrain", ARMOR = "MineProtocolArmor", MARK = "MineProtocolBuff_";

    // もっと強い効果が残っていれば、そのままにする
    private static void strong(LivingEntity target, String key, String rateKey, long until, float rate) {
        CompoundTag data = target.getPersistentData();
        if (data.getLong(key) > target.level().getGameTime() && data.getFloat(rateKey) > rate + 0.001F) return;
        data.putLong(key, until);
        data.putFloat(rateKey, rate);
        if (target instanceof ServerPlayer player) SkillWait.busy(player, until);
    }

    // 受けるダメージが減る
    public static void guard(LivingEntity target, long until, float rate) {
        strong(target, GUARD, GUARD_RATE, until, rate);
    }

    // 受ける回復が増える
    public static void healUp(LivingEntity target, long until, float rate) {
        strong(target, HEAL_UP, HEAL_UP_RATE, until, rate);
    }

    public static float healRate(LivingEntity target) {
        CompoundTag data = target.getPersistentData();
        return data.getLong(HEAL_UP) > target.level().getGameTime() ? 1.0F + data.getFloat(HEAL_UP_RATE) : 1.0F;
    }

    // 与えたダメージの一部を回復する
    public static void drain(LivingEntity target, long until) {
        target.getPersistentData().putLong(DRAIN, until);
    }

    public static boolean drains(LivingEntity target) {
        return target.getPersistentData().getLong(DRAIN) > target.level().getGameTime();
    }

    // ---------- Bイマジンの結界と応援 ----------

    private static final String BARRIER = "MineProtocolBarrier", BARRIER_RATE = "MineProtocolBarrierRate", QUICK = "MineProtocolQuick", QUICK_RATE = "MineProtocolQuickRate", CHILL = "MineProtocolChill";

    // 結界の中にいる間だけ、受けるダメージが減る。ほかの軽減とは別に数えるので、残り時間を消してしまうことがない
    public static void barrier(LivingEntity target, long until, float rate) {
        strong(target, BARRIER, BARRIER_RATE, until, rate);
    }

    // スキルのクールタイムが短くなる
    public static void quick(LivingEntity target, long until, float rate) {
        strong(target, QUICK, QUICK_RATE, until, rate);
    }

    public static float quickRate(LivingEntity target) {
        CompoundTag data = target.getPersistentData();
        return data.getLong(QUICK) > target.level().getGameTime() ? 1.0F - data.getFloat(QUICK_RATE) : 1.0F;
    }

    // 敵の受けるダメージが増える
    public static void weaken(LivingEntity target, long until, float rate) {
        strong(target, WEAK_POINT, WEAK_POINT_RATE, until, rate);
    }

    // 氷属性の武器で受けるダメージ+15%
    public static void chill(LivingEntity target, long until) {
        target.getPersistentData().putLong(CHILL, until);
    }

    // スーパーアーマー（押されない）
    public static void armor(LivingEntity target, long until) {
        target.getPersistentData().putLong(ARMOR, until);
    }

    public static boolean armored(LivingEntity target) {
        return target.getPersistentData().getLong(ARMOR) > target.level().getGameTime();
    }

    // 残り時間を、画面のアイコンで見せるための記録
    public static void mark(LivingEntity target, String skill, long until) {
        target.getPersistentData().putLong(MARK + skill, until);
        if (target instanceof ServerPlayer player) SkillWait.busy(player, until);
    }

    public static long marked(LivingEntity target, String skill) {
        return target.getPersistentData().getLong(MARK + skill);
    }

    // 武器で受けるダメージ+10%
    public static void expose(LivingEntity target, int ticks) {
        target.getPersistentData().putLong(EXPOSED, target.level().getGameTime() + ticks);
    }

    // ツインフラッシュの効果：味方の与ダメージ+10%、敵の被ダメージ+10%
    public static float buffs(Entity attacker, LivingEntity target, float amount) {
        long now = target.level().getGameTime();
        if (attacker != null && attacker.getPersistentData().getLong(ATTACK_UP) > now) amount *= rate(attacker, ATTACK_UP_RATE);
        if (attacker != null && attacker.getPersistentData().getLong(SHELTER) > now && attacker.getPersistentData().getInt(SHELTER_KIND) == 2) amount *= 1.1F;
        if (attacker != null && attacker.getPersistentData().getLong(DULL) > now) amount *= DULL_RATE;
        if (target.getPersistentData().getLong(WEAK_POINT) > now) amount *= rate(target, WEAK_POINT_RATE);
        return amount;
    }

    private static float rate(Entity entity, String key) {
        return 1.0F + (entity.getPersistentData().contains(key) ? entity.getPersistentData().getFloat(key) : 0.1F);
    }

    // 武器で当てたときのダメージを直し、属性の追加効果を出す。同じ敵には5秒に1回
    public static float onHit(ServerPlayer player, WeaponSeries series, LivingEntity target, float amount) {
        long now = target.level().getGameTime();
        if (target.getPersistentData().getLong(EARTH_KEY) > now) amount *= 1.15F;
        if (target.getPersistentData().getLong(EXPOSED) > now) amount *= 1.1F;
        if (series.element == WeaponElement.ICE && target.getPersistentData().getLong(CHILL) > now) amount *= 1.15F;
        if (series.element == WeaponElement.NONE || chaining || now < target.getPersistentData().getLong(ELEMENT_KEY)) return amount;
        boolean dusted = target.getPersistentData().getLong(DUST) > now;
        target.getPersistentData().putLong(ELEMENT_KEY, now + (dusted ? target.getPersistentData().getInt(DUST_GAP) : ELEMENT_COOLDOWN));
        ServerLevel level = player.serverLevel();
        double x = target.getX(), y = target.getY(0.6D), z = target.getZ();
        switch (series.element) {
            case FIRE -> target.setSecondsOnFire(3);
            case ICE -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                level.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 12, 0.3, 0.4, 0.3, 0.02);
            }
            case EARTH -> {
                target.getPersistentData().putLong(EARTH_KEY, now + 60);
                level.sendParticles(ParticleTypes.CRIT, x, y, z, 12, 0.3, 0.4, 0.3, 0.1);
            }
            case DARK -> {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                level.sendParticles(ParticleTypes.WITCH, x, y, z, 12, 0.3, 0.4, 0.3, 0.02);
            }
            case LIGHT -> {
                if (target.getMobType() == MobType.UNDEAD) amount *= 1.3F;
                level.sendParticles(ParticleTypes.END_ROD, x, y, z, 10, 0.3, 0.4, 0.3, 0.05);
            }
            case THUNDER -> chain(player, target, amount * 0.3F);
        }
        return amount;
    }

    // 雷：近くの敵1体に小さなダメージ
    private static void chain(ServerPlayer player, LivingEntity from, float damage) {
        LivingEntity next = null;
        for (LivingEntity e : targets(player, from.getBoundingBox().inflate(4.0D))) {
            if (e != from && (next == null || e.distanceToSqr(from) < next.distanceToSqr(from))) next = e;
        }
        if (next == null) return;
        Vec3 a = from.position().add(0, from.getBbHeight() * 0.6, 0), b = next.position().add(0, next.getBbHeight() * 0.6, 0);
        for (int i = 0; i <= 8; i++) {
            Vec3 p = a.lerp(b, i / 8.0D);
            player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        chaining = true;
        try {
            skill = true;
            next.hurt(player.damageSources().playerAttack(player), damage);
        } finally {
            skill = false;
            chaining = false;
        }
    }
}
