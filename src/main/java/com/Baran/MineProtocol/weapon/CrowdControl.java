package com.Baran.MineProtocol.weapon;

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

// スタン（動けず攻撃もできない）と拘束（動けない）。同じ敵に3回かけると60秒効かなくなる。ボスには最初から効かない
public class CrowdControl {

    public enum Type { STUN, BIND }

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
        return hold != null && hold.type == Type.STUN && entity.level().getGameTime() < hold.until;
    }

    // スタン・拘束・怯みで止まっているか
    public static boolean isHeld(Entity entity) {
        Hold hold = HELD.get(entity.getUUID());
        return hold != null && entity.level().getGameTime() < hold.until;
    }

    // 敵の処理の直前に毎回呼ぶ
    public static void tick(LivingEntity entity) {
        if (HELD.isEmpty()) return;
        Hold hold = HELD.get(entity.getUUID());
        if (hold == null) return;
        if (entity.level().getGameTime() >= hold.until || !entity.isAlive()) {
            HELD.remove(entity.getUUID());
            return;
        }
        entity.setDeltaMovement(0, Math.min(0, entity.getDeltaMovement().y), 0);
        if (hold.type == Type.STUN && entity instanceof Mob mob) {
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
    }
}
