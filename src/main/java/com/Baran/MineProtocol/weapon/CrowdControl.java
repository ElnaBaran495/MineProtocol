package com.Baran.MineProtocol.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// スタン（動けず攻撃もできない）と拘束（動けない）、眠り（スタンと同じだが、攻撃されると解ける）。同じ敵に3回かけると60秒効かなくなる。ボスには最初から効かない
public class CrowdControl {

    public enum Type { STUN, BIND, SLEEP }

    private static final int MAX_COUNT = 3;
    private static final int RESET_TICKS = 1200;
    private static final Set<EntityType<?>> BOSSES = Set.of(EntityType.ENDER_DRAGON, EntityType.WITHER, EntityType.WARDEN, EntityType.ELDER_GUARDIAN);

    private record Hold(Type type, long until) {
    }

    private static final Map<UUID, Hold> HELD = new HashMap<>();

    public static boolean apply(LivingEntity target, Type type, int ticks) {
        if (target.level().isClientSide || BOSSES.contains(target.getType())) return false;
        long now = target.level().getGameTime();
        CompoundTag root = target.getPersistentData();
        String key = "MineProtocolCC_" + type.name();
        CompoundTag data = root.getCompound(key);
        int count = now - data.getLong("Last") > RESET_TICKS ? 0 : data.getInt("Count");
        if (count >= MAX_COUNT) return false;
        data.putInt("Count", count + 1);
        data.putLong("Last", now);
        root.put(key, data);

        Hold old = HELD.get(target.getUUID());
        // スタン中に拘束をかけても、スタンは弱くならない
        if (old == null || old.until <= now || old.type != Type.STUN || type == Type.STUN) {
            HELD.put(target.getUUID(), new Hold(type, now + ticks));
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, true));
        return true;
    }

    // 怯み：0.5秒だけ止める。回数は数えない。もっと長いスタンや拘束は上書きしない
    public static void stagger(LivingEntity target) {
        if (isBoss(target) || !target.isAlive()) return;
        long until = target.level().getGameTime() + 10;
        Hold old = HELD.get(target.getUUID());
        if (old == null || old.until < until) HELD.put(target.getUUID(), new Hold(Type.STUN, until));
    }

    public static boolean isBoss(Entity entity) {
        return BOSSES.contains(entity.getType());
    }

    public static boolean isStunned(Entity entity) {
        if (entity == null || HELD.isEmpty()) return false;
        Hold hold = HELD.get(entity.getUUID());
        return hold != null && hold.type != Type.BIND && entity.level().getGameTime() < hold.until;
    }

    // 攻撃されたら目を覚ます
    public static void wake(LivingEntity target) {
        if (HELD.isEmpty()) return;
        Hold hold = HELD.get(target.getUUID());
        if (hold == null || hold.type != Type.SLEEP) return;
        HELD.remove(target.getUUID());
        target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    // from の止まっている状態を、残り時間のまま to にもかける
    public static void copyHold(LivingEntity from, LivingEntity to) {
        Hold hold = HELD.get(from.getUUID());
        long now = from.level().getGameTime();
        if (hold != null && hold.until > now) apply(to, hold.type, (int) (hold.until - now));
    }

    // 悪い状態になっているか（止まっている、燃えている、毒、遅い、弱い）
    public static boolean isIll(LivingEntity target) {
        return isHeld(target) || target.isOnFire() || target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || target.hasEffect(MobEffects.POISON)
                || target.hasEffect(MobEffects.WEAKNESS) || BowMoreSkills.poisoned(target);
    }

    // スタン・拘束・怯みで止まっているか
    public static boolean isHeld(Entity entity) {
        Hold hold = HELD.get(entity.getUUID());
        return hold != null && entity.level().getGameTime() < hold.until;
    }

    // ---------- 挑発：敵の狙いを自分に固定し、武器で受けるダメージを+10%にする ----------

    private record Taunt(UUID player, long until) {
    }

    private static final Map<UUID, Taunt> TAUNTED = new HashMap<>();

    public static void taunt(ServerPlayer player, LivingEntity target, int ticks) {
        if (!target.isAlive()) return;
        TAUNTED.put(target.getUUID(), new Taunt(player.getUUID(), target.level().getGameTime() + ticks));
        WeaponCombat.expose(target, ticks);
        if (target instanceof Mob mob) mob.setTarget(player);
        SkillTools.burst(player, ParticleTypes.ANGRY_VILLAGER, target.position().add(0, target.getBbHeight() + 0.3D, 0), 2, 0.2D, 0.0D);
    }

    private static void tauntTick(LivingEntity entity) {
        Taunt taunt = TAUNTED.get(entity.getUUID());
        if (taunt == null) return;
        long now = entity.level().getGameTime();
        if (now >= taunt.until || !entity.isAlive()) {
            TAUNTED.remove(entity.getUUID());
            return;
        }
        if (now % 10 != 0 || !(entity instanceof Mob mob)) return;
        Player player = entity.level().getPlayerByUUID(taunt.player);
        if (player != null && player.isAlive() && !player.getAbilities().invulnerable) mob.setTarget(player);
    }

    // 敵の処理の直前に毎回呼ぶ
    public static void tick(LivingEntity entity) {
        if (!TAUNTED.isEmpty()) tauntTick(entity);
        if (HELD.isEmpty()) return;
        Hold hold = HELD.get(entity.getUUID());
        if (hold == null) return;
        if (entity.level().getGameTime() >= hold.until || !entity.isAlive()) {
            HELD.remove(entity.getUUID());
            return;
        }
        entity.setDeltaMovement(0, Math.min(0, entity.getDeltaMovement().y), 0);
        // 眠っている間は、頭の上に音符を出す
        if (hold.type == Type.SLEEP && entity.tickCount % 15 == 0 && entity.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.NOTE, entity.getX(), entity.getY() + entity.getBbHeight() + 0.4D, entity.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
        }
        if (hold.type != Type.BIND && entity instanceof Mob mob) {
            // ここで止めた行動は、バニラの処理が5ティックごとに元へ戻す
            mob.goalSelector.setControlFlag(Goal.Flag.MOVE, false);
            mob.goalSelector.setControlFlag(Goal.Flag.LOOK, false);
            mob.goalSelector.setControlFlag(Goal.Flag.JUMP, false);
            mob.getNavigation().stop();
            if (mob instanceof Creeper creeper) creeper.setSwellDir(-1);
        }
    }

    public static void forget(Entity entity) {
        if (!HELD.isEmpty()) HELD.remove(entity.getUUID());
        if (!TAUNTED.isEmpty()) TAUNTED.remove(entity.getUUID());
    }
}
