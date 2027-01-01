package com.Baran.MineProtocol.weapon;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

// 飛んでいくもの（魔法の弾、ハンマーの玉、投げた槍、衝撃波）。見た目は粒子か、アイテムの表示だけ
public class WeaponShot {

    public Vec3 pos;
    // 撃ったときの武器種（WeaponSkills が入れる）
    WeaponKind kind;
    // どのスキルで撃ったか（SkillWait が入れる）
    int cast = SkillWait.UNSET;
    private Vec3 velocity;
    private LivingEntity target;
    private int life;
    private double radius = 0.5D;
    private boolean pierce, normalAttack, ghost;
    private ParticleOptions particle;
    private Entity display;
    private Consumer<LivingEntity> onHit = e -> {
    };
    private Consumer<Vec3> onEnd = p -> {
    };
    private final Set<Integer> hit = new HashSet<>();

    public WeaponShot(Vec3 pos, Vec3 velocity, double range) {
        this.pos = pos;
        this.velocity = velocity;
        this.life = (int) Math.ceil(range / velocity.length());
    }

    public WeaponShot radius(double radius) {
        this.radius = radius;
        return this;
    }

    // 敵を追いかける（null なら、まっすぐ飛ぶ）
    public WeaponShot homing(LivingEntity target) {
        this.target = target;
        return this;
    }

    // 飛んでいる時間を直接決める。動かないものや、早く終わらせたいときに使う
    public WeaponShot life(int ticks) {
        this.life = ticks;
        return this;
    }

    // 敵を貫通する
    public WeaponShot pierce() {
        this.pierce = true;
        return this;
    }

    // 途中の敵には当たらず、onEnd だけを使う
    public WeaponShot ghost() {
        this.ghost = true;
        return this;
    }

    // 通常攻撃なので、牛などにも当たる
    public WeaponShot normalAttack() {
        this.normalAttack = true;
        return this;
    }

    public WeaponShot particle(ParticleOptions particle) {
        this.particle = particle;
        return this;
    }

    public WeaponShot display(Entity display) {
        this.display = display;
        return this;
    }

    public WeaponShot onHit(Consumer<LivingEntity> onHit) {
        this.onHit = onHit;
        return this;
    }

    // 敵かブロックに当たるか、届くところまで飛んだとき
    public WeaponShot onEnd(Consumer<Vec3> onEnd) {
        this.onEnd = onEnd;
        return this;
    }

    // true を返したら終わり
    public boolean tick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (target != null && target.isAlive()) {
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.5D, 0).subtract(pos);
            if (to.lengthSqr() > 0.01D) velocity = velocity.normalize().lerp(to.normalize(), 0.35D).normalize().scale(velocity.length());
        }
        Vec3 next = pos.add(velocity);
        HitResult block = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean ended = block.getType() != HitResult.Type.MISS;
        if (ended) next = block.getLocation();

        LivingEntity first = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(radius + 1.0D),
                e -> !ghost && (normalAttack ? WeaponCombat.canStrike(player, e) : WeaponCombat.canHit(player, e)))) {
            AABB box = e.getBoundingBox().inflate(radius);
            if (!box.contains(pos) && box.clip(pos, next).isEmpty()) continue;
            if (pierce) {
                if (hit.add(e.getId())) onHit.accept(e);
            } else if (e.distanceToSqr(pos) < best) {
                first = e;
                best = e.distanceToSqr(pos);
            }
        }
        if (first != null) {
            next = first.position().add(0, first.getBbHeight() * 0.5D, 0);
            onHit.accept(first);
            ended = true;
        }

        if (particle != null) {
            for (int i = 0; i < 4; i++) {
                Vec3 p = pos.lerp(next, i / 4.0D);
                level.sendParticles(particle, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
        pos = next;
        if (display != null) display.setPos(pos);
        if (!ended && --life > 0) return false;
        remove();
        onEnd.accept(pos);
        return true;
    }

    public void remove() {
        if (display != null) display.discard();
    }
}
