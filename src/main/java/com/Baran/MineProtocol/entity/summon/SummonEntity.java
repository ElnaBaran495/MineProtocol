package com.Baran.MineProtocol.entity.summon;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.imagine.BImagines;
import com.Baran.MineProtocol.imagine.BKind;
import com.Baran.MineProtocol.weapon.CrowdControl;
import com.Baran.MineProtocol.weapon.SkillTools;
import com.Baran.MineProtocol.weapon.WeaponCombat;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Bイマジンで呼び出したMob。技を1つ出したら消える。
// 本物のMobではなく見た目だけの体なので、攻撃されず、敵からも狙われず、ワールドにも保存されない。描くのは SummonRenderer
public class SummonEntity extends Entity {

    // 見た目：BKind の番号。ARROW はスケルトンが撃った矢、BOTTLE はフェステが投げた瓶
    public static final int ARROW = 100, BOTTLE = 101;
    // 姿勢
    public static final int NORMAL = 0, HIT = 1, SWELL = 2;

    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(SummonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(SummonEntity.class, EntityDataSerializers.INT);

    // 近くの敵を探す広さと、1体の敵に当たる回数の上限（矢とエンダーマン）
    private static final double RANGE = 12.0D;
    private static final int MAX_HITS = 3;
    // クリーパーが爆発するまで
    public static final int SWELL_TICKS = 14;
    private static final int CREEPER_MIN = 30;

    private UUID owner;
    private BKind kind = BKind.ZOMBIE;
    private int index;
    // 呼び出したときの攻撃力（あとで武器を持ち替えても変わらない）
    private float attack;
    private Vec3 home = Vec3.ZERO, goal = Vec3.ZERO;
    private LivingEntity target;
    private int age, doneAt = -1, act;
    private Map<UUID, Integer> hits = new HashMap<>();
    private boolean counted;

    public SummonEntity(EntityType<? extends SummonEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    // ---------- 呼び出す ----------

    // 呼び出した数を返す。敵がいないと使えない技で、近くに敵がいなければ 0
    public static int summon(ServerPlayer player, BKind kind) {
        Vec3 look = WeaponCombat.flatLook(player), right = new Vec3(-look.z, 0, look.x);
        switch (kind) {
            case ZOMBIE -> {
                List<LivingEntity> near = near(player, RANGE);
                if (near.isEmpty()) return 0;
                int count = 3;
                for (int i = 0; i < count; i++) {
                    LivingEntity target = near.get(i % near.size());
                    Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 180.0F + (i - (count - 1) / 2.0F) * 70.0F);
                    SummonEntity zombie = create(player, kind, target.position().add(side.scale(2.2D + target.getBbWidth() / 2)));
                    zombie.target = target;
                    zombie.index = i;
                    zombie.home = zombie.position();
                    zombie.face(target.position());
                    zombie.setPos(zombie.home.add(0, -1.9D, 0));
                    player.level().addFreshEntity(zombie);
                }
                SkillTools.sound(player, near.get(0).position(), SoundEvents.ZOMBIE_AMBIENT, 1.0F, 0.8F);
                return count;
            }
            case ENDERMAN -> {
                if (near(player, 10.0D).isEmpty()) return 0;
            }
            case EINRAIN_B -> {
                if (near(player, SEAL_RANGE).isEmpty()) return 0;
            }
            default -> {
            }
        }
        Vec3 at = switch (kind) {
            case SKELETON -> player.position().add(right.scale(1.3D)).add(look.scale(0.4D));
            case SPIDER -> player.position().add(right.scale(-1.5D)).add(look.scale(0.8D));
            case CREEPER -> player.position().add(look.scale(1.2D));
            // 回復と結界のエリアは、自分も入る場所に作る
            case NAPPO_B, PINK_URIBO, EINRAIN_A -> player.position().add(look.scale(1.5D));
            default -> player.position().add(right.scale(1.3D)).add(look.scale(0.6D));
        };
        SummonEntity mob = create(player, kind, at);
        mob.setYRot(player.getYRot());
        mob.home = mob.position();
        mob.goal = SkillTools.aim(player, 20.0D);
        player.level().addFreshEntity(mob);
        SkillTools.burst(player, ParticleTypes.CLOUD, mob.position().add(0, 0.8D, 0), 10, 0.3D, 0.02D);
        SkillTools.burst(player, ParticleTypes.END_ROD, mob.position().add(0, 0.8D, 0), 8, 0.4D, 0.03D);
        SkillTools.sound(player, SoundEvents.EVOKER_PREPARE_SUMMON, 1.6F);
        return 1;
    }

    private static SummonEntity create(ServerPlayer player, BKind kind, Vec3 at) {
        SummonEntity mob = new SummonEntity(ModEntities.SUMMON.get(), player.level());
        mob.owner = player.getUUID();
        mob.kind = kind;
        mob.attack = strength(player);
        mob.entityData.set(LOOK, kind.ordinal());
        mob.setPos(mob.ground(at.add(0, 0.3D, 0), at));
        mob.counted = true;
        return mob;
    }

    // 威力のもと。斧のように1発が軽い武器でも弱くならないように、武器種の倍率をかける前の、シリーズの攻撃力を使う。
    // 武器を持っていないときは、一番弱い武器と同じ
    private static float strength(ServerPlayer player) {
        double base = WeaponSeries.ADVENTURERS.attack;
        if (player.getMainHandItem().getItem() instanceof WeaponItem weapon) base = weapon.series().attack;
        return (float) Math.max(base, WeaponCombat.attack(player, 1.0D));
    }

    // 見えている敵を、近い順に
    private static List<LivingEntity> near(ServerPlayer player, double range) {
        return WeaponCombat.targets(player, player.getBoundingBox().inflate(range, 5.0D, range)).stream()
                .filter(e -> e.distanceTo(player) <= range && player.hasLineOfSight(e))
                .sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
    }

    // ---------- 毎ティックの動き ----------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            follow();
            return;
        }
        ServerPlayer player = owner == null ? null : level().getServer().getPlayerList().getPlayer(owner);
        // 主人がいなくなったら消える。どこかで止まってしまったときのために、長くても15秒で消える
        if (player == null || !player.isAlive() || player.level() != level() || ++age > 300) {
            discard();
            return;
        }
        if (look() == ARROW) {
            arrow(player);
            return;
        }
        if (look() == BOTTLE) {
            bottle(player);
            return;
        }
        if (doneAt >= 0) {
            if (age >= doneAt) vanish(player);
            return;
        }
        switch (kind) {
            case ZOMBIE -> zombie(player);
            case SKELETON -> skeleton(player);
            case SPIDER -> spider(player);
            case CREEPER -> creeper(player);
            case ENDERMAN -> enderman(player);
            case NAPPO_A -> dance(player);
            case NAPPO_B -> heal(player, 4.5D, 1.5F, 200);
            case PINK_URIBO -> heal(player, 4.0D, 1.0F, 160);
            case CAT -> groom(player);
            case CHICKEN -> crow(player);
            case FESTE_A -> toss(player);
            case FESTE_B -> cheer(player);
            case EINRAIN_A -> fortress(player);
            case EINRAIN_B -> seal(player);
        }
    }

    private void done(int ticks) {
        doneAt = age + ticks;
    }

    private void vanish(ServerPlayer player) {
        SkillTools.burst(player, ParticleTypes.CLOUD, position().add(0, 0.9D, 0), 8, 0.3D, 0.02D);
        SkillTools.burst(player, ParticleTypes.END_ROD, position().add(0, 0.9D, 0), 6, 0.3D, 0.03D);
        discard();
    }

    // 地面から出て、敵につかみかかる
    private void zombie(ServerPlayer player) {
        int rise = 12 + index * 3;
        if (age <= rise) {
            setPos(home.add(0, -1.9D * (1.0D - (double) age / rise), 0));
            if (age % 2 == 0) dirt(player, home, 5);
            return;
        }
        if (target == null || !target.isAlive()) {
            target = near(player, RANGE).stream().findFirst().orElse(null);
            if (target == null) {
                done(5);
                return;
            }
        }
        face(target.position());
        boolean close = distanceToSqr(target) < Mth.square(1.4D + target.getBbWidth() / 2);
        if (!close && age < rise + 40) {
            walk(target.position(), 0.42D);
            return;
        }
        if (close) {
            pose(HIT);
            damage(player, target, 2.5D);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), player);
            SkillTools.sound(player, position(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.5F, 1.4F);
        }
        done(10);
    }

    // 主人の横で弓を引き、狙った方向へ扇の形に矢を撃つ
    private void skeleton(ServerPlayer player) {
        if (age <= 14) setYRot(player.getYRot());
        if (age != 14) return;
        int count = 5;
        Vec3 from = position().add(0, 1.5D, 0), aim = SkillTools.aim(player, 28.0D).add(0, 0.9D, 0);
        Vec3 way = aim.subtract(from).normalize();
        // 自分のすぐ近くを狙ったときは、見ている方向へ撃つ
        if (aim.distanceTo(from) < 2.0D) way = player.getLookAngle();
        face(position().add(way));
        for (int i = 0; i < count; i++) {
            SummonEntity arrow = new SummonEntity(ModEntities.SUMMON.get(), level());
            arrow.owner = owner;
            arrow.kind = kind;
            arrow.attack = attack;
            arrow.hits = hits;
            arrow.goal = way.yRot((i - (count - 1) / 2.0F) * 7.0F * Mth.DEG_TO_RAD).scale(1.6D);
            arrow.entityData.set(LOOK, ARROW);
            arrow.setPos(from);
            arrow.setYRot((float) (Mth.atan2(arrow.goal.x, arrow.goal.z) * Mth.RAD_TO_DEG));
            arrow.setXRot((float) (Mth.atan2(arrow.goal.y, arrow.goal.horizontalDistance()) * Mth.RAD_TO_DEG));
            level().addFreshEntity(arrow);
        }
        pose(HIT);
        SkillTools.sound(player, position(), SoundEvents.SKELETON_SHOOT, 1.0F, 0.9F);
        done(16);
    }

    private void arrow(ServerPlayer player) {
        Vec3 from = position(), to = from.add(goal);
        HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        LivingEntity hit = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, to).inflate(0.6D))) {
            if (!e.getBoundingBox().inflate(0.35D).contains(from) && e.getBoundingBox().inflate(0.35D).clip(from, to).isEmpty()) continue;
            if (e.distanceToSqr(from) < best) {
                hit = e;
                best = e.distanceToSqr(from);
            }
        }
        if (hit != null) {
            if (hits.merge(hit.getUUID(), 1, Integer::sum) <= MAX_HITS) damage(player, hit, 2.0D);
            SkillTools.sound(player, to, SoundEvents.ARROW_HIT, 0.7F, 1.1F);
            discard();
            return;
        }
        setPos(to);
        if (block.getType() != HitResult.Type.MISS || age >= 18) {
            SkillTools.burst(player, ParticleTypes.CRIT, to, 3, 0.1D, 0.02D);
            discard();
        }
    }

    // 狙った敵に飛びかかり、まわりに糸をまく
    private void spider(ServerPlayer player) {
        int ready = 8, fly = 12;
        if (age <= ready) {
            goal = SkillTools.aim(player, 16.0D);
            // 空を狙ったときは、その下の地面か、自分と同じ高さに降りる
            goal = ground(goal.add(0, 0.3D, 0), new Vec3(goal.x, home.y, goal.z));
            face(goal);
            return;
        }
        if (age == ready + 1) {
            SkillTools.sound(player, position(), SoundEvents.SPIDER_AMBIENT, 1.0F, 1.3F);
            double best = 3.0D;
            for (LivingEntity e : SkillTools.around(player, goal, 3.0D)) {
                if (e.position().distanceTo(goal) < best) {
                    target = e;
                    best = e.position().distanceTo(goal);
                }
            }
        }
        // 飛んでいる間も、逃げる敵を追いかける
        if (target != null && target.isAlive()) goal = target.position();
        double t = (double) (age - ready) / fly;
        Vec3 at = home.lerp(goal, Math.min(1.0D, t));
        face(goal);
        setPos(at.add(0, Math.sin(Math.min(1.0D, t) * Math.PI) * 2.5D, 0));
        if (t < 1.0D) return;

        pose(HIT);
        double radius = 3.5D;
        int hold = 50;
        for (LivingEntity e : SkillTools.around(player, goal, radius)) {
            // 飛びかかった敵と、着地した場所の敵は、大きなダメージを受ける
            if (e == target || e.position().distanceTo(goal) < 1.2D + e.getBbWidth() / 2) damage(player, e, 4.0D);
            if (!e.isAlive()) continue;
            CrowdControl.apply(e, CrowdControl.Type.BIND, hold);
            e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), player);
        }
        for (int i = 0; i < 3; i++) SkillTools.ring(player, ParticleTypes.ITEM_SNOWBALL, goal, radius * (i + 1) / 3.0D, 0.2D + i * 0.15D);
        SkillTools.burst(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()), goal.add(0, 0.4D, 0), 40, 1.6D, 0.05D);
        SkillTools.sound(player, goal, SoundEvents.WOOL_BREAK, 1.0F, 0.7F);
        SkillTools.sound(player, goal, SoundEvents.SPIDER_HURT, 0.7F, 0.8F);
        done(12);
    }

    // 狙った場所へ走って爆発する。ブロックやアイテムには影響しない
    private void creeper(ServerPlayer player) {
        if (act == 0) {
            boolean arrived = !walk(goal, 0.5D);
            face(goal);
            if (!arrived && age < 40) return;
            act = Math.max(age + SWELL_TICKS, CREEPER_MIN);
        }
        if (age < act - SWELL_TICKS) return;
        if (age == act - SWELL_TICKS) {
            pose(SWELL);
            SkillTools.sound(player, position(), SoundEvents.CREEPER_PRIMED, 1.0F, 1.0F);
        }
        if (age < act) return;
        double radius = 4.5D;
        for (LivingEntity e : SkillTools.around(player, position(), radius)) {
            damage(player, e, 10.0D);
            if (!e.isAlive() || CrowdControl.isBoss(e)) continue;
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4D ? Vec3.ZERO : away.normalize().scale(0.6D);
            e.setDeltaMovement(away.x, 0.35D, away.z);
            e.hurtMarked = true;
        }
        SkillTools.burst(player, ParticleTypes.EXPLOSION_EMITTER, position().add(0, 0.8D, 0), 1, 0.0D, 0.0D);
        SkillTools.burst(player, ParticleTypes.SMOKE, position().add(0, 0.8D, 0), 40, 1.4D, 0.05D);
        SkillTools.sound(player, position(), SoundEvents.GENERIC_EXPLODE, 1.0F, 1.0F);
        discard();
    }

    // 敵の背中へ次々にワープして殴る。同じ敵には3回まで
    private void enderman(ServerPlayer player) {
        int gap = 9, beat = age - 8;
        if (beat < 0) return;
        if (beat % gap == 0) {
            if (act >= 4) {
                done(4);
                return;
            }
            // まだ殴った回数の少ない敵から選ぶ
            target = near(player, 14.0D).stream().filter(e -> hits.getOrDefault(e.getUUID(), 0) < MAX_HITS)
                    .min(Comparator.comparingInt(e -> hits.getOrDefault(e.getUUID(), 0))).orElse(null);
            if (target == null) {
                done(6);
                return;
            }
            act++;
            SkillTools.burst(player, ParticleTypes.PORTAL, position().add(0, 1.4D, 0), 25, 0.4D, 0.3D);
            Vec3 back = target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(1.2D + target.getBbWidth() / 2));
            setPos(ground(back.add(0, 1.0D, 0), new Vec3(back.x, target.getY(), back.z)));
            face(target.position());
            SkillTools.burst(player, ParticleTypes.REVERSE_PORTAL, position().add(0, 1.4D, 0), 15, 0.3D, 0.05D);
            SkillTools.sound(player, position(), SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.2F);
        } else if (beat % gap == 4 && target != null) {
            hits.merge(target.getUUID(), 1, Integer::sum);
            pose(HIT);
            damage(player, target, 3.0D);
            if (target.isAlive()) WeaponCombat.expose(target, 200);
            SkillTools.sound(player, position(), SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 0.8F);
        } else if (beat % gap == gap - 1) {
            pose(NORMAL);
        }
    }

    // ---------- 支援系と回復系 ----------

    private static final int BUFF_TIME = 400;

    // ナッポα：踊って、主人の与えるダメージを上げる
    private void dance(ServerPlayer player) {
        music(player);
        if (age == 24) {
            long until = level().getGameTime() + BUFF_TIME;
            WeaponCombat.mark(player, "b_nappo_a", until);
            WeaponCombat.attackUp(player, until, 0.2F, false);
            blessed(player, SoundEvents.PLAYER_LEVELUP, 1.4F);
        }
        if (age >= 64) vanish(player);
    }

    // ナッポβとピンクウリボ：エリアを作り、中の味方を1秒に1回ずつ回復する
    private void heal(ServerPlayer player, double radius, float amount, int ticks) {
        int start = 10;
        if (kind == BKind.NAPPO_B) music(player);
        if (age == start) {
            SkillTools.area(player, position(), radius, SkillTools.HEAL, ticks);
            SkillTools.sound(player, position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.8F);
            if (kind == BKind.PINK_URIBO) SkillTools.sound(player, position(), SoundEvents.PIG_AMBIENT, 0.8F, 1.3F);
        }
        if (age > start && (age - start) % 20 == 0) {
            for (LivingEntity ally : WeaponCombat.allies(player, position(), radius)) {
                if (ally.position().distanceTo(position()) > radius + ally.getBbWidth() / 2) continue;
                ally.heal(amount);
                SkillTools.burst(player, ParticleTypes.HEART, ally.position().add(0, ally.getBbHeight() + 0.2D, 0), 1, 0.2D, 0.0D);
            }
        }
        if (age >= start + ticks) vanish(player);
    }

    // ネコ：毛づくろいをして、主人の受けるダメージを減らす
    private void groom(ServerPlayer player) {
        if (age == 6) SkillTools.sound(player, position(), SoundEvents.CAT_PURREOW, 1.0F, 1.0F);
        if (age == 24) {
            long until = level().getGameTime() + BUFF_TIME;
            WeaponCombat.mark(player, "b_cat", until);
            WeaponCombat.guard(player, until, 0.2F);
            blessed(player, SoundEvents.ARMOR_EQUIP_LEATHER, 1.2F);
        }
        if (age >= 60) vanish(player);
    }

    // ニワトリ：大きく鳴いて、主人が押されないようにする
    private void crow(ServerPlayer player) {
        if (age != 14 && age != 22 && age != 30) {
            if (age >= 50) vanish(player);
            return;
        }
        pose(HIT);
        SkillTools.sound(player, position(), SoundEvents.CHICKEN_AMBIENT, 1.4F, age == 30 ? 0.7F : 1.1F);
        SkillTools.burst(player, ParticleTypes.NOTE, position().add(0, 1.1D, 0), 3, 0.3D, 1.0D);
        if (age != 30) return;
        long until = level().getGameTime() + BUFF_TIME;
        WeaponCombat.mark(player, "b_chicken", until);
        WeaponCombat.armor(player, until);
        blessed(player, SoundEvents.ARMOR_EQUIP_IRON, 1.0F);
    }

    // ---------- NPC ----------

    private static final int BOTTLE_TICKS = 10, CHEER_TIME = 500, FORTRESS_TICKS = 240;
    private static final double BOTTLE_RADIUS = 4.0D, FORTRESS_RADIUS = 5.0D, SEAL_RANGE = 12.0D, SEAL_RADIUS = 1.8D;
    private static final int SEAL_TARGETS = 8;

    // フェステα：狙った場所へ瓶を投げる
    private void toss(ServerPlayer player) {
        if (age < 12) {
            goal = SkillTools.aim(player, 20.0D);
            face(goal);
        }
        if (age != 12) return;
        pose(HIT);
        SummonEntity bottle = new SummonEntity(ModEntities.SUMMON.get(), level());
        bottle.owner = owner;
        bottle.kind = kind;
        bottle.attack = attack;
        bottle.home = position().add(0, 1.6D, 0);
        bottle.goal = goal;
        bottle.entityData.set(LOOK, BOTTLE);
        bottle.setPos(bottle.home);
        bottle.setYRot(getYRot());
        level().addFreshEntity(bottle);
        SkillTools.sound(player, position(), SoundEvents.SPLASH_POTION_THROW, 1.2F, 0.8F);
        done(24);
    }

    private void bottle(ServerPlayer player) {
        double t = Math.min(1.0D, (double) age / BOTTLE_TICKS);
        setPos(home.lerp(goal, t).add(0, Math.sin(t * Math.PI) * 2.0D, 0));
        if (t < 1.0D) return;
        for (LivingEntity e : SkillTools.around(player, goal, BOTTLE_RADIUS)) {
            damage(player, e, 6.0D);
            if (e.isAlive()) CrowdControl.apply(e, CrowdControl.Type.STUN, 60);
        }
        SkillTools.burst(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), goal.add(0, 0.3D, 0), 40, 0.6D, 0.2D);
        SkillTools.burst(player, ParticleTypes.FLASH, goal.add(0, 0.8D, 0), 1, 0.0D, 0.0D);
        SkillTools.burst(player, ParticleTypes.FIREWORK, goal.add(0, 0.6D, 0), 40, 0.4D, 0.2D);
        SkillTools.ring(player, ParticleTypes.ELECTRIC_SPARK, goal, BOTTLE_RADIUS, 0.3D);
        SkillTools.sound(player, goal, SoundEvents.SPLASH_POTION_BREAK, 1.4F, 0.9F);
        SkillTools.sound(player, goal, SoundEvents.FIREWORK_ROCKET_BLAST, 1.2F, 1.2F);
        discard();
    }

    // フェステβ：主人を応援する
    private void cheer(ServerPlayer player) {
        face(player.position());
        if (age % 7 == 0 && age < 60) {
            SkillTools.burst(player, ParticleTypes.NOTE, position().add(0, 2.2D, 0), 1, 0.4D, 1.0D);
            SkillTools.sound(player, position(), SoundEvents.NOTE_BLOCK_PLING.value(), 0.7F, new float[]{1.0F, 1.26F, 1.5F, 2.0F}[age / 7 % 4]);
        }
        if (age == 20) {
            long until = level().getGameTime() + CHEER_TIME;
            WeaponCombat.mark(player, "b_feste_b", until);
            WeaponCombat.attackUp(player, until, 0.25F, false);
            WeaponCombat.quick(player, until, 0.2F);
            WeaponCombat.armor(player, until);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, CHEER_TIME, 0));
            blessed(player, SoundEvents.PLAYER_LEVELUP, 1.2F);
        }
        if (age >= 64) vanish(player);
    }

    // アインレインα：敵の飛び道具を消し、中の味方を守る結界
    private void fortress(ServerPlayer player) {
        int start = 14;
        if (age < start) return;
        Vec3 center = position();
        long now = level().getGameTime(), end = now + start + FORTRESS_TICKS - age;
        if (age == start) {
            SkillTools.area(player, center, FORTRESS_RADIUS, SkillTools.BUFF, FORTRESS_TICKS);
            SkillTools.sound(player, center, SoundEvents.BEACON_ACTIVATE, 1.2F, 1.4F);
        }
        AABB box = AABB.ofSize(center.add(0, 1.5D, 0), FORTRESS_RADIUS * 2 + 2, 8.0D, FORTRESS_RADIUS * 2 + 2);
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, box, e -> e.getOwner() instanceof Enemy)) {
            // 速い矢が通り抜けないように、次に進む場所でも調べる
            Vec3 at = shot.position();
            if (at.distanceTo(center) > FORTRESS_RADIUS && at.add(shot.getDeltaMovement()).distanceTo(center) > FORTRESS_RADIUS) continue;
            SkillTools.burst(player, ParticleTypes.ENCHANTED_HIT, at, 10, 0.2D, 0.1D);
            SkillTools.sound(player, at, SoundEvents.SHIELD_BLOCK, 0.7F, 1.6F);
            shot.discard();
        }
        if (age % 5 == 0) {
            for (LivingEntity ally : WeaponCombat.allies(player, center, FORTRESS_RADIUS + 6.0D)) {
                boolean inside = age < start + FORTRESS_TICKS && ally.position().distanceTo(center) <= FORTRESS_RADIUS + ally.getBbWidth() / 2;
                if (inside) WeaponCombat.barrier(ally, now + 8, 0.3F);
                if (inside) WeaponCombat.mark(ally, "b_einrain_a", end);
                else if (WeaponCombat.marked(ally, "b_einrain_a") > now) WeaponCombat.mark(ally, "b_einrain_a", 0);
            }
        }
        if (age % 10 == 0) SkillTools.ring(player, ParticleTypes.END_ROD, center, FORTRESS_RADIUS, 0.2D + age / 10 % 4 * 0.7D);
        if (age >= start + FORTRESS_TICKS) vanish(player);
    }

    // アインレインβ：まわりの敵の足元に結界を広げる
    private List<LivingEntity> sealed = List.of();

    private void seal(ServerPlayer player) {
        int start = 14, beat = age - start;
        if (beat < 0) return;
        if (beat == 0) {
            pose(HIT);
            sealed = near(player, SEAL_RANGE).stream().limit(SEAL_TARGETS).toList();
            SkillTools.sound(player, position(), SoundEvents.EVOKER_CAST_SPELL, 1.2F, 1.2F);
        }
        if (beat % 10 != 0) return;
        if (beat >= 40) {
            done(6);
            return;
        }
        long until = level().getGameTime() + 200;
        // 重なっている敵が、何人分もの結界に当たらないように、1回ごとに1人1発
        Set<LivingEntity> struck = new HashSet<>();
        for (LivingEntity center : sealed) {
            if (!center.isAlive() || center.level() != level()) continue;
            SkillTools.ring(player, ParticleTypes.ENCHANT, center.position(), SEAL_RADIUS, 0.2D);
            SkillTools.ring(player, ParticleTypes.SNOWFLAKE, center.position(), SEAL_RADIUS * 0.6D, 0.1D);
            struck.addAll(SkillTools.around(player, center.position(), SEAL_RADIUS));
            struck.add(center);
        }
        for (LivingEntity e : struck) {
            damage(player, e, 1.5D);
            if (!e.isAlive()) continue;
            WeaponCombat.weaken(e, until, 0.15F);
            WeaponCombat.chill(e, until);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0), player);
            SkillTools.burst(player, ParticleTypes.END_ROD, e.position().add(0, 0.2D, 0), 6, 0.3D, 0.08D);
        }
        if (!struck.isEmpty()) SkillTools.sound(player, struck.iterator().next().position(), SoundEvents.AMETHYST_CLUSTER_HIT, 1.3F, 0.8F + beat * 0.02F);
    }

    private void music(ServerPlayer player) {
        if (age % 8 != 0 || age > 64) return;
        SkillTools.burst(player, ParticleTypes.NOTE, position().add(0, 1.3D, 0), 1, 0.3D, 1.0D);
        SkillTools.sound(player, position(), SoundEvents.NOTE_BLOCK_BIT.value(), 0.6F, new float[]{1.0F, 1.26F, 1.5F, 1.26F}[age / 8 % 4]);
    }

    private void blessed(ServerPlayer player, SoundEvent sound, float pitch) {
        SkillTools.spiralUp(player, ParticleTypes.HAPPY_VILLAGER, player.position(), 0.8D, 1.8D, 0.0F);
        SkillTools.sound(player, sound, pitch);
    }

    // クライアント：届いた位置へ、1ティックかけて動く（描画がなめらかにつながる）
    private Vec3 next;
    private float nextYaw, nextPitch;

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        next = new Vec3(x, y, z);
        nextYaw = yaw;
        nextPitch = pitch;
    }

    private void follow() {
        if (next == null) return;
        boolean far = next.distanceToSqr(position()) > 16.0D;
        setPos(next);
        setYRot(nextYaw);
        setXRot(nextPitch);
        // ワープしたときは、途中を通らない
        if (far) setOldPosAndRot();
        next = null;
    }

    // ---------- 道具 ----------

    private void damage(ServerPlayer player, LivingEntity e, double power) {
        WeaponCombat.deal(player, e, (float) (attack * power));
    }

    private void pose(int pose) {
        entityData.set(POSE, pose);
    }

    private void face(Vec3 to) {
        double x = to.x - getX(), z = to.z - getZ();
        if (x * x + z * z > 1.0E-4D) setYRot((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F);
    }

    // 地面に沿って進む。着いたか、壁で進めなければ false
    private boolean walk(Vec3 to, double speed) {
        Vec3 way = to.subtract(position()).multiply(1, 0, 1);
        double left = way.length();
        if (left < 0.3D) return false;
        Vec3 next = position().add(way.scale(Math.min(speed, left) / left));
        // 1ブロックの段は登れる。それより高い壁では止まる
        Vec3 chest = position().add(0, 1.3D, 0), ahead = next.add(way.normalize().scale(0.3D)).add(0, 1.3D, 0);
        if (level().clip(new ClipContext(chest, ahead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) return false;
        setPos(ground(next.add(0, 1.2D, 0), next.add(0, -0.4D, 0)));
        return true;
    }

    // from の真下の地面。4ブロック以内になければ other
    private Vec3 ground(Vec3 from, Vec3 other) {
        HitResult hit = level().clip(new ClipContext(from, from.add(0, -4.0D, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? other : hit.getLocation();
    }

    private void dirt(ServerPlayer player, Vec3 at, int count) {
        BlockState state = level().getBlockState(BlockPos.containing(at.x, at.y - 0.5D, at.z));
        ParticleOptions dust = new BlockParticleOption(ParticleTypes.BLOCK, state.isAir() ? Blocks.DIRT.defaultBlockState() : state);
        SkillTools.burst(player, dust, at.add(0, 0.1D, 0), count, 0.3D, 0.05D);
    }

    public int look() {
        return entityData.get(LOOK);
    }

    public int pose() {
        return entityData.get(POSE);
    }

    // ---------- Entity の決まり ----------

    @Override
    protected void defineSynchedData() {
        entityData.define(LOOK, 0);
        entityData.define(POSE, NORMAL);
    }

    // 消えたときは、どんな理由でも1回だけ数える（クールタイムがここから始まる）
    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (!counted || level().isClientSide || level().getServer() == null) return;
        counted = false;
        BImagines.gone(level().getServer(), owner, kind);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
