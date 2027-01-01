package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.weapon.CrowdControl;
import com.Baran.MineProtocol.weapon.SkillTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

// ネームドエネミー5体で共通の処理（HPバー、10分だれも戦わなければ消える、技の道具）
public class NamedCore {

    private static final int IDLE_LIMIT = 20 * 60 * 10;
    private static final double BAR_RANGE = 40.0D;

    public final Mob mob;
    public final NamedKind kind;
    public final ParticleOptions dust;
    private final ServerBossEvent bar;
    private int idle;

    public NamedCore(Mob mob, NamedKind kind) {
        this.mob = mob;
        this.kind = kind;
        this.dust = new DustParticleOptions(new Vector3f((kind.color >> 16 & 255) / 255.0F, (kind.color >> 8 & 255) / 255.0F, (kind.color & 255) / 255.0F), 1.3F);
        this.bar = new ServerBossEvent(mob.getDisplayName(), kind.bar, BossEvent.BossBarOverlay.PROGRESS);
    }

    // 毎回の処理。止められている間（スタンなど）は false を返すので、技を進めない
    public boolean tick() {
        if (mob instanceof NamedEnemy named && named.isReal()) {
            bar.setProgress(Mth.clamp(mob.getHealth() / mob.getMaxHealth(), 0.0F, 1.0F));
            if (mob.tickCount % 10 == 0) updateBar();
            idle = mob.getTarget() == null ? idle + 1 : 0;
            if (idle > IDLE_LIMIT) {
                burst(ParticleTypes.POOF, 25, 0.5D);
                mob.discard();
                return false;
            }
        }
        if (mob.tickCount % 6 == 0) {
            level().sendParticles(dust, mob.getX(), mob.getY(0.5D), mob.getZ(), 2, mob.getBbWidth() * 0.5D, mob.getBbHeight() * 0.3D, mob.getBbWidth() * 0.5D, 0.0D);
        }
        return !CrowdControl.isHeld(mob);
    }

    private void updateBar() {
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
            if (!player.isAlive() || player.level() != mob.level() || player.distanceToSqr(mob) > BAR_RANGE * BAR_RANGE) bar.removePlayer(player);
        }
        for (ServerPlayer player : level().players()) {
            if (player.isAlive() && player.distanceToSqr(mob) <= BAR_RANGE * BAR_RANGE) bar.addPlayer(player);
        }
    }

    public void close() {
        bar.removeAllPlayers();
    }

    public ServerLevel level() {
        return (ServerLevel) mob.level();
    }

    public boolean below(float rate) {
        return mob.getHealth() < mob.getMaxHealth() * rate;
    }

    // その場で止まる（落ちるのは止めない）
    public void stand() {
        mob.getNavigation().stop();
        mob.setDeltaMovement(0.0D, mob.getDeltaMovement().y, 0.0D);
    }

    public void face(Vec3 to) {
        double x = to.x - mob.getX(), z = to.z - mob.getZ();
        float yaw = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
    }

    // ---------- 技の道具 ----------

    // 範囲攻撃。当たるのはプレイヤーと、今狙っている相手だけ。村人や動物、地形には影響しない
    public void blast(Vec3 center, double radius, float damage, double up, boolean explosion) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Player || e == mob.getTarget())) {
            double distance = Math.sqrt(target.distanceToSqr(center));
            if (distance > radius || !target.isAlive()) continue;
            // 爆発は、中心から離れるほど弱くなり、壁の向こうには届かない
            if (explosion && !mob.hasLineOfSight(target)) continue;
            float amount = explosion ? damage * (float) (1.0D - 0.6D * distance / radius) : damage;
            if (!target.hurt(explosion ? mob.damageSources().explosion(mob, mob) : mob.damageSources().mobAttack(mob), amount)) continue;
            Vec3 away = target.position().subtract(center).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4D ? Vec3.ZERO : away.normalize().scale(0.5D);
            target.push(away.x, up, away.z);
            target.hurtMarked = true;
        }
    }

    // 範囲の中のプレイヤーに、悪い効果を付ける
    public void afflict(Vec3 center, double radius, MobEffect effect, int ticks, int level) {
        for (Player player : level().getEntitiesOfClass(Player.class, new AABB(center, center).inflate(radius), e -> e.isAlive() && e.distanceToSqr(center) <= radius * radius)) {
            player.addEffect(new MobEffectInstance(effect, ticks, level), mob);
        }
    }

    public void burn(Vec3 center, double radius, int seconds) {
        for (Player player : level().getEntitiesOfClass(Player.class, new AABB(center, center).inflate(radius), e -> e.isAlive() && e.distanceToSqr(center) <= radius * radius)) player.setSecondsOnFire(seconds);
    }

    // その場所の近くの地面。見つからなければ、そのまま
    public Vec3 floor(Vec3 at) {
        HitResult hit = level().clip(new ClipContext(at.add(0, 2.0D, 0), at.add(0, -5.0D, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    // 普通の仲間を呼ぶ（呼んだ分は、ネームドの数に入らない）
    public void call(EntityType<? extends Mob> type, int count) {
        for (int i = 0; i < count; i++) {
            Vec3 at = NamedSpawns.findSpot(level(), mob.position(), 2.0D, 5.0D, type, null);
            Mob friend = type.spawn(level(), BlockPos.containing(at == null ? mob.position() : at), MobSpawnType.MOB_SUMMONED);
            if (friend == null) continue;
            friend.getPersistentData().putBoolean(NamedSpawns.SUMMONED, true);
            if (mob.getTarget() != null) NamedSpawns.anger(friend, mob.getTarget());
            level().sendParticles(ParticleTypes.POOF, friend.getX(), friend.getY() + 0.8D, friend.getZ(), 10, 0.3D, 0.5D, 0.3D, 0.02D);
        }
    }

    // 地面の円（ここに当たる、という予告）
    public void ring(Vec3 center, double radius, ParticleOptions particle) {
        int count = (int) (radius * 9);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            level().sendParticles(particle, center.x + Math.cos(a) * radius, center.y + 0.15D, center.z + Math.sin(a) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    public void burst(ParticleOptions particle, int count, double spread) {
        level().sendParticles(particle, mob.getX(), mob.getY(0.5D), mob.getZ(), count, spread, mob.getBbHeight() * 0.3D, spread, 0.05D);
    }

    public void sound(Vec3 pos, SoundEvent event, float pitch) {
        level().playSound(null, pos.x, pos.y, pos.z, event, SoundSource.HOSTILE, SkillTools.VOLUME, pitch);
    }

    public void sound(SoundEvent event, float pitch) {
        sound(mob.position(), event, pitch);
    }
}
