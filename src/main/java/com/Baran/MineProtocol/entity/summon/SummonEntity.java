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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.common.Tags;
import org.joml.Vector3f;

import java.util.ArrayList;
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

    // 見た目：BKind の番号。ARROW はスケルトンが撃った矢、BOTTLE はフェステが投げた瓶、SNOWBALL はスノーゴーレムの雪玉、TRIDENT はドラウンドの槍、SMALL_SLIME は分かれたスライム、
    // FIREBALL と BIG_FIREBALL はブレイズとガストの火の玉、BULLET はシュルカーの弾、
    // BOLT はピリジャーの矢、FANGS はエヴォーカーの牙、SKULL はウィザーのドクロ
    public static final int ARROW = 100, BOTTLE = 101, SNOWBALL = 102, TRIDENT = 103, SMALL_SLIME = 104, FIREBALL = 105, BIG_FIREBALL = 106, BULLET = 107,
            BOLT = 108, FANGS = 109, SKULL = 110;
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
            case ZOMBIE, ZOMBIFIED_PIGLIN, CAVE_SPIDER -> {
                List<LivingEntity> near = near(player, RANGE);
                if (near.isEmpty()) return 0;
                int count = kind == BKind.CAVE_SPIDER ? 5 : 3;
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
                SkillTools.sound(player, near.get(0).position(), kind == BKind.ZOMBIE ? SoundEvents.ZOMBIE_AMBIENT : kind == BKind.CAVE_SPIDER ? SoundEvents.SPIDER_AMBIENT : SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, 1.0F, 0.8F);
                return count;
            }
            case SILVERFISH, VEX -> {
                List<LivingEntity> near = near(player, THROW_RANGE);
                if (near.isEmpty()) return 0;
                int count = kind == BKind.VEX ? 3 : 6;
                for (int i = 0; i < count; i++) {
                    SummonEntity mob = create(player, kind, player.position().add(right.scale((i - (count - 1) / 2.0F) * 0.9D)).add(look.scale(0.8D)));
                    mob.target = near.get(i % near.size());
                    mob.index = i;
                    mob.home = mob.position();
                    // シルバーフィッシュは、地面の中から始める
                    if (kind == BKind.SILVERFISH) mob.setPos(mob.target.position().add(0, -1.5D, 0));
                    mob.face(mob.target.position());
                    player.level().addFreshEntity(mob);
                }
                SkillTools.sound(player, kind == BKind.VEX ? SoundEvents.VEX_AMBIENT : SoundEvents.SILVERFISH_AMBIENT, 1.0F);
                return count;
            }
            case BEE, PHANTOM -> {
                if (near(player, RANGE).isEmpty()) return 0;
            }
            case ENDERMAN -> {
                if (near(player, 10.0D).isEmpty()) return 0;
            }
            case FROG, SNOW_GOLEM, LLAMA, PIGLIN_BRUTE, GUARDIAN, SHULKER, ZOMBIE_VILLAGER, ZOGLIN, ENDERMITE -> {
                if (near(player, THROW_RANGE).isEmpty()) return 0;
            }
            case SQUID -> {
                if (near(player, INK_RADIUS).isEmpty()) return 0;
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
            case ANKOU -> player.position().add(look.scale(4.0D));
            case CREEPER, POLAR_BEAR, KUJYAKU, HUGU -> player.position().add(look.scale(1.2D));
            // 回復と結界のエリアは、自分も入る場所に作る
            case NAPPO_B, PINK_URIBO, EINRAIN_A, IRON_GOLEM -> player.position().add(look.scale(1.5D));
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
        if (look() == FANGS) {
            snap(player);
            return;
        }
        if (look() == TRIDENT || look() == BOLT) {
            pierce(player);
            return;
        }
        if (look() == FIREBALL || look() == BIG_FIREBALL || look() == SKULL) {
            fireball(player);
            return;
        }
        if (look() == BULLET) {
            chase(player);
            return;
        }
        if (look() == SMALL_SLIME) {
            hop(player);
            return;
        }
        if (look() == ARROW || look() == SNOWBALL) {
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
            case ZOMBIE, ZOMBIFIED_PIGLIN, CAVE_SPIDER -> zombie(player);
            case SKELETON, STRAY -> skeleton(player);
            case HUSK -> sandstorm(player);
            case DROWNED -> harpoon(player);
            case WITCH -> brew(player);
            case PHANTOM -> dive(player);
            case SLIME, MAGMA_CUBE -> stomp(player);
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
            case AJI -> school(player);
            case COW, SHEEP, RABBIT, MOOSHROOM, HORSE, OCELOT, PARROT, TURTLE, AXOLOTL, GLOW_SQUID, CAMEL, STRIDER, VILLAGER, WOLF, DOLPHIN, PANDA -> bless(player);
            case POLAR_BEAR -> slam(player);
            case BEE -> sting(player);
            case LLAMA -> spit(player);
            case SUZUME -> nibble(player);
            case KUJYAKU -> spines(player);
            case HUGU -> puff(player);
            case ANKOU -> lure(player);
            case KATUO -> dash(player);
            case TUNA -> drop(player);
            case FOX -> fetch(player);
            case BAT -> echo(player);
            case FROG -> tongue(player);
            case SQUID -> ink(player);
            case SNIFFER -> sniff(player);
            case SNOW_GOLEM -> snow(player);
            case ALLAY -> comfort(player);
            case GOAT, HOGLIN -> ram(player);
            case LAND_FOX -> pounce(player);
            case PILLAGER -> crossbow(player);
            case ZOGLIN -> rampage(player);
            case VINDICATOR -> whirl(player);
            case SILVERFISH -> burrow(player);
            case ENDERMITE -> gnaw(player);
            case VEX -> haunt(player);
            case EVOKER -> fangs(player);
            case RAVAGER -> roar(player);
            case ELDER_GUARDIAN -> curse(player);
            case WITHER -> skulls(player);
            case WARDEN -> boom(player);
            case ENDER_DRAGON -> breath(player);
            case BLAZE -> volley(player);
            case GHAST -> bomb(player);
            case WITHER_SKELETON -> reap(player);
            case PIGLIN_BRUTE -> cleave(player);
            case GUARDIAN -> beam(player);
            case SHULKER -> bullets(player);
            case ZOMBIE_VILLAGER -> bite(player);
            case PIGLIN -> treasure(player);
            case IRON_GOLEM -> shield(player);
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
            if (kind == BKind.ZOMBIE) {
                damage(player, target, 2.5D);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), player);
                SkillTools.sound(player, position(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.5F, 1.4F);
            } else if (kind == BKind.CAVE_SPIDER) {
                // 洞窟グモ：1匹の威力は低いが、強い毒を付ける
                damage(player, target, 1.5D);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 2), player);
                SkillTools.burst(player, ParticleTypes.ITEM_SLIME, target.position().add(0, target.getBbHeight() * 0.5D, 0), 6, 0.2D, 0.05D);
                SkillTools.sound(player, position(), SoundEvents.SPIDER_HURT, 0.6F, 1.4F + index * 0.05F);
            } else {
                // ゾンビピグリン：金の剣で斬る。遅くはしないが、威力が高い
                damage(player, target, 3.5D);
                SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, target.position().add(0, 1, 0), 1, 0.2D, 0.0D);
                SkillTools.sound(player, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 0.9F + index * 0.15F);
            }
        }
        done(10);
    }

    // 主人の横で弓を引き、狙った方向へ扇の形に矢を撃つ
    private void skeleton(ServerPlayer player) {
        if (age <= 14) setYRot(player.getYRot());
        if (age != 14) return;
        int count = kind == BKind.STRAY ? 3 : 5;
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
        if (hit != null && look() == SNOWBALL) {
            damage(player, hit, 0.5D);
            if (hit.isAlive()) hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), player);
            SkillTools.burst(player, ParticleTypes.ITEM_SNOWBALL, to, 8, 0.15D, 0.05D);
            SkillTools.sound(player, to, SoundEvents.SNOW_BREAK, 0.9F, 1.1F);
            discard();
            return;
        }
        if (hit != null) {
            if (hits.merge(hit.getUUID(), 1, Integer::sum) <= MAX_HITS) damage(player, hit, kind == BKind.STRAY ? 3.0D : 2.0D);
            if (kind == BKind.STRAY && hit.isAlive()) {
                // ストレイの氷の矢：遅くして、氷属性に弱くする
                hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), player);
                WeaponCombat.chill(hit, level().getGameTime() + 100);
                BImagines.effect(player, kind, level().getGameTime() + 100);
                SkillTools.burst(player, ParticleTypes.SNOWFLAKE, to, 12, 0.3D, 0.05D);
            }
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
            BImagines.effect(player, kind, until);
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
            BImagines.effect(player, kind, until);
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
        BImagines.effect(player, kind, until);
        WeaponCombat.armor(player, until);
        blessed(player, SoundEvents.ARMOR_EQUIP_IRON, 1.0F);
    }

    // ---------- 家畜、ピグリン、ゴーレム、魚 ----------

    private static final double SHARE_RADIUS = 6.0D;
    // ピグリンの効果時間（60秒）
    private static final int TREASURE_TIME = 1200;

    // 家畜とアジの効果時間。0 は、その場で終わるもの
    private static int shareTime(BKind kind) {
        return switch (kind) {
            case COW -> 200;
            case SHEEP, DOLPHIN -> 600;
            case RABBIT, AJI, OCELOT, PARROT, WOLF, PANDA -> 400;
            case HORSE, CAMEL -> 300;
            case TURTLE -> 240;
            case AXOLOTL -> 160;
            case GLOW_SQUID, STRIDER, VILLAGER -> 1200;
            default -> 0;
        };
    }

    // 家畜：まわりの味方全員に、それぞれの効果を1回付ける
    private void bless(ServerPlayer player) {
        face(player.position());
        if (age == 8) SkillTools.sound(player, position(), switch (kind) {
            case SHEEP -> SoundEvents.SHEEP_AMBIENT;
            case RABBIT -> SoundEvents.RABBIT_JUMP;
            case HORSE -> SoundEvents.HORSE_ANGRY;
            case OCELOT -> SoundEvents.OCELOT_AMBIENT;
            case WOLF -> SoundEvents.WOLF_HOWL;
            case DOLPHIN -> SoundEvents.DOLPHIN_PLAY;
            case PANDA -> SoundEvents.PANDA_AMBIENT;
            case PARROT -> SoundEvents.PARROT_AMBIENT;
            case TURTLE -> SoundEvents.TURTLE_AMBIENT_LAND;
            case AXOLOTL -> SoundEvents.AXOLOTL_IDLE_AIR;
            case GLOW_SQUID -> SoundEvents.GLOW_SQUID_AMBIENT;
            case CAMEL -> SoundEvents.CAMEL_AMBIENT;
            case STRIDER -> SoundEvents.STRIDER_HAPPY;
            case VILLAGER -> SoundEvents.VILLAGER_CELEBRATE;
            default -> SoundEvents.COW_AMBIENT;
        }, 1.0F, 1.1F);
        if (age == 20) {
            BImagines.effect(player, kind, level().getGameTime() + shareTime(kind));
            SkillTools.area(player, player.position(), SHARE_RADIUS, kind == BKind.MOOSHROOM || kind == BKind.AXOLOTL ? SkillTools.HEAL : SkillTools.BUFF, 16);
            if (kind == BKind.GLOW_SQUID) reveal(player, 20.0D);
            if (kind == BKind.VILLAGER) fireworks(player);
            for (LivingEntity ally : WeaponCombat.allies(player, player.position(), SHARE_RADIUS)) {
                if (ally.distanceTo(player) <= SHARE_RADIUS + ally.getBbWidth() / 2) bless(player, ally);
            }
        }
        if (age >= 46) vanish(player);
    }

    private void bless(ServerPlayer player, LivingEntity ally) {
        Vec3 at = ally.position().add(0, ally.getBbHeight() * 0.6D, 0);
        switch (kind) {
            case COW -> {
                // 悪い効果を消し、10秒は受けないようにする
                for (MobEffectInstance effect : List.copyOf(ally.getActiveEffects())) {
                    if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) ally.removeEffect(effect.getEffect());
                }
                ally.clearFire();
                WeaponCombat.mark(ally, "b_cow", level().getGameTime() + shareTime(kind));
                SkillTools.burst(player, ParticleTypes.ITEM_SNOWBALL, at, 14, 0.4D, 0.05D);
            }
            case SHEEP -> {
                ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, shareTime(kind), 1));
                SkillTools.burst(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_WOOL.defaultBlockState()), at, 20, 0.5D, 0.05D);
            }
            case RABBIT -> {
                ally.addEffect(new MobEffectInstance(MobEffects.JUMP, shareTime(kind), 1));
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
                SkillTools.burst(player, ParticleTypes.CLOUD, ally.position().add(0, 0.2D, 0), 10, 0.3D, 0.04D);
            }
            case HORSE -> {
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, shareTime(kind), 2));
                SkillTools.burst(player, ParticleTypes.CLOUD, ally.position().add(0, 0.2D, 0), 12, 0.4D, 0.06D);
            }
            case WOLF -> {
                long until = level().getGameTime() + shareTime(kind);
                WeaponCombat.mark(ally, "b_wolf", until);
                WeaponCombat.attackUp(ally, until, 0.15F, false);
                SkillTools.burst(player, ParticleTypes.CRIT, at, 16, 0.4D, 0.2D);
            }
            case DOLPHIN -> {
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, shareTime(kind), 1));
                ally.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, shareTime(kind), 0));
                ally.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, shareTime(kind), 0));
                SkillTools.burst(player, ParticleTypes.SPLASH, at, 30, 0.5D, 0.1D);
            }
            case PANDA -> {
                long until = level().getGameTime() + shareTime(kind);
                WeaponCombat.mark(ally, "b_panda", until);
                WeaponCombat.guard(ally, until, 0.2F);
                SkillTools.burst(player, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BAMBOO)), at, 14, 0.4D, 0.05D);
            }
            case OCELOT -> {
                WeaponCombat.mark(ally, "b_ocelot", level().getGameTime() + shareTime(kind));
                SkillTools.burst(player, ParticleTypes.SMOKE, at, 14, 0.4D, 0.02D);
            }
            case PARROT -> {
                long until = level().getGameTime() + shareTime(kind);
                WeaponCombat.mark(ally, "b_parrot", until);
                WeaponCombat.quick(ally, until, 0.15F);
                SkillTools.burst(player, ParticleTypes.NOTE, at.add(0, 0.8D, 0), 4, 0.4D, 1.0D);
            }
            case TURTLE -> {
                long until = level().getGameTime() + shareTime(kind);
                WeaponCombat.mark(ally, "b_turtle", until);
                WeaponCombat.guard(ally, until, 0.3F);
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, shareTime(kind), 0));
                SkillTools.burst(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LIME_TERRACOTTA.defaultBlockState()), at, 20, 0.5D, 0.05D);
            }
            case AXOLOTL -> {
                // 水の中では、2倍長く続く
                int time = ally.isInWater() ? shareTime(kind) * 2 : shareTime(kind);
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, time, 1));
                if (ally == player) BImagines.effect(player, kind, level().getGameTime() + time);
                SkillTools.burst(player, ParticleTypes.HEART, at.add(0, 0.6D, 0), 3, 0.3D, 0.0D);
            }
            case GLOW_SQUID -> {
                ally.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, shareTime(kind), 0));
                SkillTools.burst(player, ParticleTypes.GLOW, at, 14, 0.5D, 0.02D);
            }
            case CAMEL -> {
                WeaponCombat.mark(ally, "b_camel", level().getGameTime() + shareTime(kind));
                SkillTools.burst(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at, 20, 0.5D, 0.05D);
            }
            case STRIDER -> {
                ally.clearFire();
                ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, shareTime(kind), 0));
                WeaponCombat.mark(ally, "b_strider", level().getGameTime() + shareTime(kind));
                SkillTools.burst(player, ParticleTypes.LAVA, ally.position().add(0, 0.2D, 0), 8, 0.3D, 0.0D);
            }
            case VILLAGER -> {
                ally.addEffect(new MobEffectInstance(MobEffects.LUCK, shareTime(kind), 1));
                ally.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, shareTime(kind), 0));
                SkillTools.burst(player, ParticleTypes.HAPPY_VILLAGER, at, 12, 0.5D, 0.02D);
            }
            default -> {
                // ムーシュルーム：シチューをふるまう
                ally.heal(8.0F);
                if (ally instanceof Player eater) eater.getFoodData().eat(6, 0.6F);
                SkillTools.burst(player, ParticleTypes.HEART, at.add(0, 0.6D, 0), 3, 0.3D, 0.0D);
                SkillTools.sound(player, ally.position(), SoundEvents.GENERIC_EAT, 0.8F, 1.0F);
            }
        }
    }

    // ---------- 依頼でもらう、友好的なMob ----------

    private static final double THROW_RANGE = 16.0D, INK_RADIUS = 7.0D, FETCH_RANGE = 16.0D;
    private static final int INK_TIME = 160, REVEAL_TIME = 300, SNIFF_RANGE = 12, SNIFF_MAX = 40, SNIFF_TIME = 240;
    private static final float COMFORT = 14.0F;

    // 敵を光らせる。壁の向こうにいても見える
    private void reveal(ServerPlayer player, double range) {
        for (LivingEntity e : WeaponCombat.targets(player, player.getBoundingBox().inflate(range))) {
            if (e.distanceTo(player) <= range) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TIME, 0), player);
        }
    }

    private void fireworks(ServerPlayer player) {
        for (int i = 0; i < 4; i++) {
            Vec3 at = player.position().add(Vec3.directionFromRotation(0, i * 90.0F + 45.0F).scale(2.5D)).add(0, 4.5D + i % 2, 0);
            SkillTools.burst(player, ParticleTypes.FIREWORK, at, 40, 0.1D, 0.2D);
            SkillTools.burst(player, ParticleTypes.FLASH, at, 1, 0.0D, 0.0D);
        }
        SkillTools.sound(player, player.position().add(0, 4, 0), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 1.0F);
        SkillTools.sound(player, player.position().add(0, 4, 0), SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.2F, 1.0F);
    }

    // キツネ：落ちているアイテムと経験値を、主人の足元に集める
    private void fetch(ServerPlayer player) {
        if (age == 6) SkillTools.sound(player, position(), SoundEvents.FOX_AMBIENT, 1.0F, 1.1F);
        if (age == 20) {
            pose(HIT);
            for (Entity e : level().getEntities(this, player.getBoundingBox().inflate(FETCH_RANGE))) {
                // 捨てたばかりのものには触らない
                if (!(e instanceof ExperienceOrb) && !(e instanceof ItemEntity item && !item.hasPickUpDelay())) continue;
                SkillTools.burst(player, ParticleTypes.POOF, e.position().add(0, 0.2D, 0), 3, 0.1D, 0.02D);
                e.setDeltaMovement(Vec3.ZERO);
                e.teleportTo(player.getX(), player.getY() + 0.2D, player.getZ());
            }
            SkillTools.sound(player, SoundEvents.ITEM_PICKUP, 0.7F);
        }
        if (age >= 44) vanish(player);
    }

    // コウモリ：超音波で、壁の向こうの敵も光らせる
    private void echo(ServerPlayer player) {
        if (age == 10 || age == 18 || age == 26) {
            SkillTools.sound(player, position(), SoundEvents.BAT_AMBIENT, 0.8F, 1.2F);
            SkillTools.ring(player, ParticleTypes.END_ROD, player.position(), (age - 2) * 0.25D, 1.0D);
        }
        if (age == 26) {
            reveal(player, 24.0D);
            BImagines.effect(player, kind, level().getGameTime() + REVEAL_TIME);
        }
        if (age >= 46) vanish(player);
    }

    // カエル：見ている方向に一番近い敵を、舌で主人の前まで引き寄せる
    private void tongue(ServerPlayer player) {
        if (age == 1) {
            Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
            target = near(player, THROW_RANGE).stream().filter(e -> !CrowdControl.isBoss(e))
                    .max(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look))).orElse(null);
        }
        if (target != null && target.isAlive()) face(target.position());
        if (age == 10) {
            pose(HIT);
            SkillTools.sound(player, position(), SoundEvents.FROG_TONGUE, 1.2F, 0.9F);
        }
        if (age == 14 && target != null && target.isAlive()) {
            Vec3 to = player.position().add(WeaponCombat.flatLook(player).scale(1.8D)).subtract(target.position()), from = position().add(0, 0.5D, 0);
            Vec3 line = target.getBoundingBox().getCenter().subtract(from);
            for (double d = 0.0D; d <= 1.0D; d += 0.05D) SkillTools.burst(player, ParticleTypes.ITEM_SLIME, from.add(line.scale(d)), 1, 0.0D, 0.0D);
            // 空中にいる間に進む分を考えて、主人の前に落ちる速さにする
            target.setDeltaMovement(to.x * 0.17D, Mth.clamp(0.35D + to.y * 0.1D, 0.3D, 0.9D), to.z * 0.17D);
            target.hurtMarked = true;
        }
        if (age == 24 && target != null && target.isAlive()) {
            CrowdControl.apply(target, CrowdControl.Type.STUN, 30);
            SkillTools.sound(player, target.position(), SoundEvents.FROG_EAT, 1.0F, 0.8F);
        }
        if (age >= 36) vanish(player);
    }

    // イカ：墨で敵の目をくらませる。敵は狙いを見失い、しばらく攻撃が外れやすくなる（ボスには効かない）
    private void ink(ServerPlayer player) {
        if (age == 16) {
            long until = level().getGameTime() + INK_TIME;
            for (LivingEntity e : SkillTools.around(player, player.position(), INK_RADIUS)) {
                if (CrowdControl.isBoss(e)) continue;
                WeaponCombat.mark(e, "b_squid", until);
                if (e instanceof Mob mob) mob.setTarget(null);
                SkillTools.burst(player, ParticleTypes.SQUID_INK, e.getEyePosition(), 14, 0.3D, 0.02D);
            }
            BImagines.effect(player, kind, until);
            for (int i = 1; i <= 3; i++) SkillTools.ring(player, ParticleTypes.SQUID_INK, player.position(), INK_RADIUS * i / 3.0D, 0.5D);
            SkillTools.sound(player, position(), SoundEvents.SQUID_SQUIRT, 1.2F, 0.9F);
        }
        if (age >= 40) vanish(player);
    }

    // スニッファー：近くの鉱石の場所を、壁の向こうからでも見えるように光らせる
    private final List<Entity> found = new ArrayList<>();

    private void sniff(ServerPlayer player) {
        if (age == 4) SkillTools.sound(player, position(), SoundEvents.SNIFFER_SCENTING, 1.2F, 1.0F);
        if (age == 24) {
            BlockPos center = player.blockPosition();
            List<BlockPos> ores = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-SNIFF_RANGE, -SNIFF_RANGE, -SNIFF_RANGE), center.offset(SNIFF_RANGE, SNIFF_RANGE, SNIFF_RANGE))) {
                if (ore(level().getBlockState(pos))) ores.add(pos.immutable());
            }
            ores.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
            for (BlockPos pos : ores.subList(0, Math.min(SNIFF_MAX, ores.size()))) found.add(SkillTools.glowBlock(player, pos));
            SkillTools.sound(player, position(), ores.isEmpty() ? SoundEvents.SNIFFER_IDLE : SoundEvents.SNIFFER_HAPPY, 1.2F, 1.0F);
        }
        // 掘った鉱石の光は消す
        if (age > 24 && age % 5 == 0) found.removeIf(e -> {
            boolean gone = !ore(level().getBlockState(SkillTools.glowPos(e)));
            if (gone) e.discard();
            return gone;
        });
        if (age >= 24 + SNIFF_TIME) vanish(player);
    }

    private static boolean ore(BlockState state) {
        return state.is(Tags.Blocks.ORES) || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_ore");
    }

    // スノーゴーレム：近くの敵に雪玉を投げ続けて、遅くする
    private void snow(ServerPlayer player) {
        int start = 10, beat = age - start;
        if (beat >= 160) {
            vanish(player);
            return;
        }
        if (beat < 0 || beat % 8 != 0) return;
        List<LivingEntity> near = near(player, THROW_RANGE);
        if (near.isEmpty()) return;
        LivingEntity enemy = near.get(beat / 8 % Math.min(3, near.size()));
        face(enemy.position());
        Vec3 from = position().add(0, 1.6D, 0), way = enemy.getBoundingBox().getCenter().subtract(from).normalize();
        SummonEntity ball = new SummonEntity(ModEntities.SUMMON.get(), level());
        ball.owner = owner;
        ball.kind = kind;
        ball.attack = attack;
        ball.goal = way.scale(1.3D);
        ball.entityData.set(LOOK, SNOWBALL);
        ball.setPos(from);
        level().addFreshEntity(ball);
        SkillTools.sound(player, position(), SoundEvents.SNOW_GOLEM_SHOOT, 0.8F, 1.0F);
    }

    // アレイ：HPの割合が一番低い味方のところへ飛んでいき、大きく回復する
    private LivingEntity friend;

    private void comfort(ServerPlayer player) {
        if (age == 6) {
            friend = WeaponCombat.allies(player, player.position(), 12.0D).stream().min(Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth())).orElse(player);
            SkillTools.sound(player, position(), SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1.2F, 1.0F);
        }
        if (age > 6 && age <= 20 && friend != null) {
            Vec3 to = friend.position().add(Vec3.directionFromRotation(0, friend.getYRot() + 60.0F).scale(0.9D)).add(0, friend.getBbHeight() * 0.6D, 0);
            face(friend.position());
            setPos(position().lerp(to, (age - 6) / 14.0D));
        }
        if (age == 22 && friend != null && friend.isAlive()) {
            friend.heal(COMFORT);
            SkillTools.spiralUp(player, ParticleTypes.HAPPY_VILLAGER, friend.position(), 0.8D, 1.8D, 0.0F);
            SkillTools.burst(player, ParticleTypes.HEART, friend.position().add(0, friend.getBbHeight(), 0), 6, 0.4D, 0.0D);
            SkillTools.sound(player, friend.position(), SoundEvents.ALLAY_ITEM_GIVEN, 1.2F, 1.0F);
        }
        if (age >= 44) vanish(player);
    }

    // ホッキョクグマ：立ち上がって、両腕を前にたたきつける
    private void slam(ServerPlayer player) {
        int hit = 20;
        if (age <= 8) setYRot(player.getYRot());
        if (age == 5) SkillTools.sound(player, position(), SoundEvents.POLAR_BEAR_WARNING, 1.0F, 1.0F);
        if (age != hit) return;
        double radius = 3.5D;
        long until = level().getGameTime() + 100;
        Vec3 center = position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.8D));
        for (LivingEntity e : SkillTools.around(player, center, radius)) {
            damage(player, e, 7.0D);
            if (!e.isAlive()) continue;
            WeaponCombat.chill(e, until);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), player);
        }
        BImagines.effect(player, kind, until);
        dirt(player, center, 20);
        SkillTools.burst(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), center.add(0, 0.2D, 0), 50, 1.4D, 0.1D);
        for (int i = 1; i <= 3; i++) SkillTools.ring(player, ParticleTypes.SNOWFLAKE, center, radius * i / 3.0D, 0.2D);
        SkillTools.sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.4F);
        SkillTools.sound(player, center, SoundEvents.GLASS_BREAK, 0.9F, 0.8F);
        done(20);
    }

    // ハチ：群れで敵を追いかけて刺し続け、毒を付ける。倒したら次の敵へ移る
    private void sting(ServerPlayer player) {
        int start = 12, beat = age - start;
        if (age == 2) SkillTools.sound(player, position(), SoundEvents.BEE_LOOP_AGGRESSIVE, 1.0F, 1.0F);
        if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
        if (target == null || beat >= 60) {
            done(6);
            return;
        }
        face(target.position());
        setPos(position().lerp(target.position(), 0.3D));
        if (beat < 0 || beat % 6 != 0 || distanceTo(target) > 2.5D) return;
        for (LivingEntity e : SkillTools.around(player, target.position(), 2.0D)) {
            damage(player, e, 0.6D);
            if (e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), player);
        }
        SkillTools.burst(player, ParticleTypes.CRIT, target.position().add(0, target.getBbHeight() * 0.6D, 0), 6, 0.3D, 0.1D);
        SkillTools.sound(player, target.position(), SoundEvents.BEE_STING, 0.9F, 0.9F + random.nextFloat() * 0.3F);
    }

    // ラマ：近くの敵に3回つばを吐いて、受けるダメージを増やす
    private void spit(ServerPlayer player) {
        int beat = age - 12;
        if (beat >= 0 && beat % 10 == 0 && act < 3) {
            List<LivingEntity> near = near(player, THROW_RANGE);
            if (!near.isEmpty()) {
                LivingEntity enemy = near.get(act % near.size());
                face(enemy.position());
                Vec3 from = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.9D)).add(0, 1.6D, 0), line = enemy.getBoundingBox().getCenter().subtract(from);
                int steps = (int) Math.ceil(line.length() * 2.0D);
                for (int i = 0; i <= steps; i++) SkillTools.burst(player, ParticleTypes.SPIT, from.add(line.scale((double) i / steps)), 1, 0.02D, 0.0D);
                long until = level().getGameTime() + 200;
                for (LivingEntity e : SkillTools.around(player, enemy.position(), 2.0D)) WeaponCombat.weaken(e, until, 0.2F);
                BImagines.effect(player, kind, until);
                SkillTools.burst(player, ParticleTypes.SPIT, enemy.getBoundingBox().getCenter(), 8, 0.3D, 0.05D);
                SkillTools.sound(player, position(), SoundEvents.LLAMA_SPIT, 1.0F, 1.0F);
            }
            act++;
        }
        if (age >= 54) vanish(player);
    }

    // ---------- 追加した魚 ----------

    // スズメダイ：群れで味方をつつき、少しずつ何度も回復する
    private void nibble(ServerPlayer player) {
        setPos(player.position());
        int beat = age - 10;
        if (age % 6 == 0) SkillTools.burst(player, ParticleTypes.BUBBLE_POP, player.position().add(0, 1, 0), 8, 1.0D, 0.0D);
        if (beat >= 100) {
            vanish(player);
            return;
        }
        if (beat < 0 || beat % 10 != 0) return;
        if (beat == 0) SkillTools.area(player, player.position(), SHARE_RADIUS, SkillTools.HEAL, 16);
        for (LivingEntity ally : WeaponCombat.allies(player, player.position(), SHARE_RADIUS)) {
            if (ally.distanceTo(player) > SHARE_RADIUS + ally.getBbWidth() / 2 || ally.getHealth() >= ally.getMaxHealth()) continue;
            ally.heal(1.0F);
            SkillTools.burst(player, ParticleTypes.HEART, ally.position().add(0, ally.getBbHeight() + 0.2D, 0), 1, 0.2D, 0.0D);
        }
        SkillTools.sound(player, player.position(), SoundEvents.TROPICAL_FISH_FLOP, 0.5F, 1.4F);
    }

    // クジャクカサゴ：ひれを広げて、毒のとげをまわり全部へ飛ばす
    private void spines(ServerPlayer player) {
        if (age == 6) SkillTools.sound(player, position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1.0F, 1.4F);
        if (age != 16) return;
        double radius = 5.0D;
        pose(HIT);
        for (int i = 0; i < 16; i++) {
            Vec3 way = Vec3.directionFromRotation(0, i * 22.5F);
            for (double d = 0.6D; d <= radius; d += 0.4D) SkillTools.burst(player, d > radius - 0.6D ? ParticleTypes.DAMAGE_INDICATOR : ParticleTypes.CRIT, position().add(way.scale(d)).add(0, 0.9D, 0), 1, 0.0D, 0.0D);
        }
        for (LivingEntity e : SkillTools.around(player, position(), radius)) {
            damage(player, e, 5.0D);
            if (e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 1), player);
        }
        SkillTools.sound(player, position(), SoundEvents.ARROW_SHOOT, 1.0F, 0.7F);
        SkillTools.sound(player, position(), SoundEvents.PUFFER_FISH_STING, 1.0F, 0.8F);
        done(18);
    }

    // シマフグ：大きくふくらんで、まわりの敵を弾き飛ばす
    private void puff(ServerPlayer player) {
        int burst = 24;
        if (age == 6) {
            pose(SWELL);
            SkillTools.sound(player, position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1.4F, 0.6F);
        }
        if (age != burst) return;
        double radius = 4.5D;
        for (LivingEntity e : SkillTools.around(player, position(), radius)) {
            damage(player, e, 6.0D);
            if (!e.isAlive() || CrowdControl.isBoss(e)) continue;
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4D ? WeaponCombat.flatLook(player) : away.normalize();
            double weight = 1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            e.setDeltaMovement(away.x * 1.5D * weight, 0.45D * weight, away.z * 1.5D * weight);
            e.hurtMarked = true;
        }
        SkillTools.burst(player, ParticleTypes.EXPLOSION, position().add(0, 1, 0), 3, 0.5D, 0.0D);
        SkillTools.burst(player, ParticleTypes.SPLASH, position().add(0, 1, 0), 60, 1.2D, 0.2D);
        SkillTools.ring(player, ParticleTypes.CLOUD, position(), radius, 0.3D);
        SkillTools.sound(player, position(), SoundEvents.PUFFER_FISH_BLOW_OUT, 1.4F, 0.6F);
        SkillTools.sound(player, position(), SoundEvents.GENERIC_EXPLODE, 0.6F, 1.5F);
        done(6);
    }

    // アンコウ：頭の明かりで、まわりの敵を1か所に集める
    private void lure(ServerPlayer player) {
        int start = 10, beat = age - start;
        double radius = 9.0D;
        if (beat >= 100) {
            vanish(player);
            return;
        }
        if (age % 4 == 0) SkillTools.burst(player, ParticleTypes.GLOW, position().add(0, 1.9D, 0), 3, 0.15D, 0.01D);
        if (beat < 0) return;
        if (beat == 0) {
            SkillTools.sound(player, position(), SoundEvents.BEACON_ACTIVATE, 0.8F, 1.3F);
        }
        if (beat % 5 != 0) return;
        for (LivingEntity e : SkillTools.around(player, position(), radius)) {
            SkillTools.pull(e, position(), 0.4D);
            if (beat % 20 == 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), player);
        }
        if (beat % 20 == 0) {
            SkillTools.ring(player, ParticleTypes.END_ROD, position(), radius * (1.0D - beat / 100.0D), 0.3D);
            SkillTools.sound(player, position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.7F);
        }
    }

    // カツオ：猛スピードで、狙った方向の敵を全部突き抜ける
    private void dash(ServerPlayer player) {
        int ready = 10, fly = 12;
        if (age <= ready) {
            goal = SkillTools.aim(player, 20.0D).subtract(position()).multiply(1, 0, 1);
            goal = goal.lengthSqr() < 1.0D ? WeaponCombat.flatLook(player) : goal.normalize();
            face(position().add(goal));
            if (age == ready) SkillTools.sound(player, position(), SoundEvents.DOLPHIN_JUMP, 1.2F, 1.2F);
            return;
        }
        Vec3 from = position(), to = from.add(goal.scale(1.6D));
        boolean wall = level().clip(new ClipContext(from.add(0, 1.0D, 0), to.add(0, 1.0D, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
        if (!wall) setPos(ground(to.add(0, 1.0D, 0), to));
        for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, position()).inflate(1.4D, 1.6D, 1.4D))) {
            if (hits.merge(e.getUUID(), 1, Integer::sum) > 1) continue;
            damage(player, e, 7.0D);
            SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, e.position().add(0, 1, 0), 1, 0.0D, 0.0D);
            SkillTools.sound(player, e.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.9F);
        }
        SkillTools.burst(player, ParticleTypes.SPLASH, position().add(0, 0.8D, 0), 14, 0.4D, 0.1D);
        SkillTools.burst(player, ParticleTypes.CLOUD, from.add(0, 0.8D, 0), 3, 0.2D, 0.02D);
        if (wall || age >= ready + fly) done(4);
    }

    // マグロ：巨大なマグロが、狙った場所に空から落ちてくる
    private static final double DROP_HEIGHT = 14.0D;

    private void drop(ServerPlayer player) {
        int ready = 14, fall = 10;
        double radius = 5.5D;
        if (age == 1) {
            goal = ground(goal.add(0, 0.5D, 0), goal);
            setXRot(80.0F);
            SkillTools.sound(player, goal, SoundEvents.ELDER_GUARDIAN_AMBIENT, 1.0F, 1.5F);
        }
        double t = Mth.clamp((double) (age - ready) / fall, 0.0D, 1.0D);
        setPos(goal.add(0, DROP_HEIGHT * (1.0D - t * t), 0));
        if (age < ready + fall) return;
        for (LivingEntity e : SkillTools.around(player, goal, radius)) {
            damage(player, e, 15.0D);
            if (e.isAlive()) CrowdControl.apply(e, CrowdControl.Type.STUN, 40);
        }
        dirt(player, goal, 60);
        SkillTools.burst(player, ParticleTypes.EXPLOSION, goal.add(0, 0.6D, 0), 6, 1.5D, 0.0D);
        SkillTools.burst(player, ParticleTypes.SPLASH, goal.add(0, 0.5D, 0), 120, 2.0D, 0.3D);
        for (int i = 1; i <= 3; i++) SkillTools.ring(player, ParticleTypes.CLOUD, goal, radius * i / 3.0D, 0.3D);
        SkillTools.sound(player, goal, SoundEvents.GENERIC_EXPLODE, 1.0F, 0.6F);
        SkillTools.sound(player, goal, SoundEvents.ANVIL_LAND, 0.6F, 0.5F);
        SkillTools.sound(player, goal, SoundEvents.GENERIC_SPLASH, 1.2F, 0.7F);
        done(16);
    }

    // ---------- 敵対Mob（1回目） ----------

    // ハスク：前に砂嵐を起こし、中の敵の攻撃力を下げる
    private void sandstorm(ServerPlayer player) {
        int start = 12, beat = age - start;
        double radius = 5.0D;
        if (age == 1) goal = ground(player.position().add(WeaponCombat.flatLook(player).scale(4.0D)).add(0, 1.0D, 0), player.position().add(WeaponCombat.flatLook(player).scale(4.0D)));
        if (age < start) {
            face(goal);
            return;
        }
        if (beat == 0) {
            pose(HIT);
            SkillTools.sound(player, position(), SoundEvents.HUSK_AMBIENT, 1.0F, 0.8F);
        }
        if (beat >= 60) {
            vanish(player);
            return;
        }
        ParticleOptions sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        for (int i = 0; i < 12; i++) {
            double a = beat * 0.5D + i * Math.PI / 6, r = radius * (0.2D + random.nextDouble() * 0.8D);
            SkillTools.burst(player, sand, goal.add(Math.cos(a) * r, random.nextDouble() * 2.5D, Math.sin(a) * r), 2, 0.2D, 0.0D);
        }
        if (beat % 10 != 0) return;
        for (LivingEntity e : SkillTools.around(player, goal, radius)) {
            damage(player, e, 1.0D);
            if (e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1), player);
        }
        SkillTools.sound(player, goal, SoundEvents.SAND_BREAK, 1.0F, 0.6F);
    }

    // ドラウンド：敵を貫く槍を投げる。水の中か雨なら、威力が上がる
    private void harpoon(ServerPlayer player) {
        if (age <= 14) face(SkillTools.aim(player, 28.0D));
        if (age != 14) return;
        pose(HIT);
        Vec3 from = position().add(0, 1.6D, 0), way = SkillTools.aim(player, 28.0D).add(0, 0.9D, 0).subtract(from);
        way = way.length() < 2.0D ? player.getLookAngle() : way.normalize();
        SummonEntity spear = new SummonEntity(ModEntities.SUMMON.get(), level());
        spear.owner = owner;
        spear.kind = kind;
        spear.attack = attack * (player.isInWaterOrRain() ? 1.5F : 1.0F);
        spear.goal = way.scale(1.9D);
        spear.entityData.set(LOOK, TRIDENT);
        spear.setPos(from);
        spear.setYRot((float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG));
        spear.setXRot((float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
        level().addFreshEntity(spear);
        SkillTools.sound(player, position(), SoundEvents.TRIDENT_THROW, 1.2F, 0.9F);
        done(16);
    }

    private void pierce(ServerPlayer player) {
        boolean bolt = look() == BOLT;
        Vec3 from = position(), to = from.add(goal);
        HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, to).inflate(0.8D))) {
            AABB box = e.getBoundingBox().inflate(0.5D);
            if (!box.contains(from) && box.clip(from, to).isEmpty() || hits.merge(e.getUUID(), 1, Integer::sum) > 1) continue;
            damage(player, e, bolt ? 2.5D : 6.0D);
            SkillTools.sound(player, e.position(), bolt ? SoundEvents.ARROW_HIT : SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
        }
        SkillTools.burst(player, bolt ? ParticleTypes.CRIT : ParticleTypes.SPLASH, to, 4, 0.1D, 0.0D);
        setPos(to);
        if (block.getType() == HitResult.Type.MISS && age < 16) return;
        SkillTools.sound(player, to, bolt ? SoundEvents.ARROW_HIT : SoundEvents.TRIDENT_HIT_GROUND, 1.0F, 1.0F);
        discard();
    }

    // ウィッチ：毒、鈍足、弱体化の薬を、狙った場所へ続けて投げる
    private void brew(ServerPlayer player) {
        if (age < 34) face(SkillTools.aim(player, 18.0D));
        if (age == 12 || age == 22 || age == 32) {
            pose(NORMAL);
            pose(HIT);
            SummonEntity bottle = new SummonEntity(ModEntities.SUMMON.get(), level());
            bottle.owner = owner;
            bottle.kind = kind;
            bottle.attack = attack;
            bottle.index = act++;
            bottle.home = position().add(0, 1.6D, 0);
            bottle.goal = SkillTools.aim(player, 18.0D);
            bottle.entityData.set(LOOK, BOTTLE);
            bottle.setPos(bottle.home);
            bottle.setYRot(getYRot());
            level().addFreshEntity(bottle);
            SkillTools.sound(player, position(), SoundEvents.WITCH_THROW, 1.0F, 1.0F);
        }
        if (age >= 50) vanish(player);
    }

    private void splash(ServerPlayer player) {
        double radius = 3.5D;
        MobEffectInstance[] effects = {new MobEffectInstance(MobEffects.POISON, 120, 1), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2), new MobEffectInstance(MobEffects.WEAKNESS, 120, 1)};
        for (LivingEntity e : SkillTools.around(player, goal, radius)) {
            damage(player, e, 2.5D);
            if (e.isAlive()) e.addEffect(new MobEffectInstance(effects[index % 3]), player);
        }
        SkillTools.burst(player, ParticleTypes.WITCH, goal.add(0, 0.5D, 0), 50, 1.2D, 0.1D);
        SkillTools.ring(player, ParticleTypes.WITCH, goal, radius, 0.3D);
        SkillTools.sound(player, goal, SoundEvents.SPLASH_POTION_BREAK, 1.0F, 0.8F + index * 0.15F);
        discard();
    }

    // ファントム：空から3回、ちがう向きで急降下する
    private void dive(ServerPlayer player) {
        int pass = 18, start = 6, beat = age - start;
        if (beat < 0) {
            setPos(position().add(0, 0.6D, 0));
            return;
        }
        if (beat % pass == 0) {
            if (act >= 3) {
                done(1);
                return;
            }
            target = near(player, THROW_RANGE).stream().min(Comparator.comparingInt(e -> hits.getOrDefault(e.getUUID(), 0))).orElse(null);
            if (target == null) {
                done(1);
                return;
            }
            act++;
            home = Vec3.directionFromRotation(0, player.getYRot() + act * 120.0F);
            goal = target.position();
            SkillTools.sound(player, goal, SoundEvents.PHANTOM_SWOOP, 1.0F, 1.0F);
        }
        // 前半だけ、逃げる敵を追いかける
        double t = (beat % pass - 9) / 9.0D;
        if (t < 0.0D && target != null && target.isAlive()) goal = target.position();
        setPos(goal.add(home.scale(t * 7.0D)).add(0, 0.6D + 5.0D * t * t, 0));
        face(position().add(home));
        setXRot((float) (-t * 50.0D));
        if (beat % pass != 9) return;
        for (LivingEntity e : SkillTools.around(player, goal, 2.0D)) {
            hits.merge(e.getUUID(), 1, Integer::sum);
            damage(player, e, 3.0D);
        }
        SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, goal.add(0, 1, 0), 2, 0.4D, 0.0D);
        SkillTools.burst(player, ParticleTypes.CLOUD, goal.add(0, 0.3D, 0), 14, 0.8D, 0.05D);
        SkillTools.sound(player, goal, SoundEvents.PHANTOM_BITE, 1.0F, 0.9F);
    }

    // スライムとマグマキューブ：高く跳んで、狙った場所を踏みつぶす
    private void stomp(ServerPlayer player) {
        int ready = 10, fly = 16;
        if (age <= ready) {
            goal = SkillTools.aim(player, 16.0D);
            goal = ground(goal.add(0, 0.3D, 0), new Vec3(goal.x, home.y, goal.z));
            face(goal);
            if (age == ready) SkillTools.sound(player, position(), kind == BKind.SLIME ? SoundEvents.SLIME_JUMP : SoundEvents.MAGMA_CUBE_JUMP, 1.2F, 0.7F);
            return;
        }
        double t = Math.min(1.0D, (double) (age - ready) / fly);
        setPos(home.lerp(goal, t).add(0, Math.sin(t * Math.PI) * 5.0D, 0));
        if (t < 1.0D) return;
        boolean slime = kind == BKind.SLIME;
        double radius = slime ? 4.0D : 4.5D;
        for (LivingEntity e : SkillTools.around(player, goal, radius)) {
            damage(player, e, slime ? 5.0D : 7.0D);
            if (!slime && e.isAlive()) e.setSecondsOnFire(6);
        }
        dirt(player, goal, 30);
        SkillTools.burst(player, slime ? ParticleTypes.ITEM_SLIME : ParticleTypes.FLAME, goal.add(0, 0.4D, 0), 50, 1.3D, 0.1D);
        SkillTools.ring(player, slime ? ParticleTypes.ITEM_SLIME : ParticleTypes.LAVA, goal, radius, 0.2D);
        SkillTools.sound(player, goal, slime ? SoundEvents.SLIME_SQUISH : SoundEvents.MAGMA_CUBE_SQUISH, 1.4F, 0.6F);
        SkillTools.sound(player, goal, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.2F);
        if (!slime) {
            done(12);
            return;
        }
        // スライムは、小さい4匹に分かれる
        for (int i = 0; i < 4; i++) {
            SummonEntity small = new SummonEntity(ModEntities.SUMMON.get(), level());
            small.owner = owner;
            small.kind = kind;
            small.attack = attack;
            small.index = i;
            small.entityData.set(LOOK, SMALL_SLIME);
            small.setPos(goal.add(Vec3.directionFromRotation(0, i * 90.0F + 45.0F).scale(0.8D)));
            level().addFreshEntity(small);
        }
        BImagines.effect(player, kind, level().getGameTime() + 46);
        discard();
    }

    // 分かれた小さいスライム：近くの敵へ跳ねて、4回ぶつかる
    private void hop(ServerPlayer player) {
        int beat = (age - 1) % 11;
        if (beat == 0) {
            if (age > 44) {
                vanish(player);
                return;
            }
            List<LivingEntity> near = SkillTools.around(player, position(), 7.0D);
            target = near.isEmpty() ? null : near.get((index + age) % near.size());
            home = position();
            goal = target == null ? home.add(Vec3.directionFromRotation(0, random.nextFloat() * 360.0F).scale(1.2D)) : target.position();
            goal = ground(goal.add(0, 1.0D, 0), goal);
            face(goal);
        }
        double t = beat / 10.0D;
        setPos(home.lerp(goal, t).add(0, Math.sin(t * Math.PI) * 1.4D, 0));
        if (beat != 10) return;
        if (target != null && target.isAlive() && target.position().distanceTo(goal) < 1.8D) damage(player, target, 0.5D);
        SkillTools.burst(player, ParticleTypes.ITEM_SLIME, goal.add(0, 0.2D, 0), 5, 0.2D, 0.05D);
        SkillTools.sound(player, goal, SoundEvents.SLIME_SQUISH_SMALL, 0.6F, 1.2F);
    }

    // ---------- 敵対Mob（2回目） ----------

    private SummonEntity shot(int look, Vec3 from, Vec3 speed) {
        return shot(look, from, speed, 0.0F, 0.0F);
    }

    // 向きは、出す前に決める（あとから変えると、画面では少しの間ちがう方を向く）
    private SummonEntity shot(int look, Vec3 from, Vec3 speed, float yaw, float pitch) {
        SummonEntity shot = new SummonEntity(ModEntities.SUMMON.get(), level());
        shot.owner = owner;
        shot.kind = kind;
        shot.attack = attack;
        shot.goal = speed;
        shot.entityData.set(LOOK, look);
        shot.setPos(from);
        shot.setYRot(yaw);
        shot.setXRot(pitch);
        level().addFreshEntity(shot);
        return shot;
    }

    // ブレイズ：狙った方向へ、火の玉を3発ずつ3回撃つ
    private void volley(ServerPlayer player) {
        if (age < 44) face(SkillTools.aim(player, 26.0D));
        if (age >= 52) {
            vanish(player);
            return;
        }
        int beat = age - 14;
        if (beat < 0 || beat % 12 > 4 || beat % 2 != 0 || beat >= 36) return;
        Vec3 from = position().add(0, 1.5D, 0), way = SkillTools.aim(player, 26.0D).add(0, 0.8D, 0).subtract(from);
        way = way.length() < 2.0D ? player.getLookAngle() : way.normalize();
        pose(HIT);
        shot(FIREBALL, from, way.yRot((beat % 12 / 2 - 1) * 0.07F).scale(1.5D));
        SkillTools.sound(player, position(), SoundEvents.BLAZE_SHOOT, 0.7F, 1.1F);
    }

    // ガスト：空に浮かび、大きな火の玉を1発撃つ
    private void bomb(ServerPlayer player) {
        setPos(home.add(0, 4.0D * Math.min(1.0D, age / 12.0D), 0));
        if (age < 26) face(SkillTools.aim(player, 26.0D));
        if (age == 16) {
            pose(HIT);
            SkillTools.sound(player, position(), SoundEvents.GHAST_WARN, 1.0F, 1.0F);
        }
        if (age == 26) {
            Vec3 from = position().add(0, 0.8D, 0), to = SkillTools.aim(player, 26.0D);
            shot(BIG_FIREBALL, from, to.subtract(from).normalize().scale(1.2D));
            SkillTools.sound(player, position(), SoundEvents.GHAST_SHOOT, 1.0F, 0.9F);
        }
        if (age >= 46) vanish(player);
    }

    private void fireball(ServerPlayer player) {
        boolean skull = look() == SKULL, big = look() == BIG_FIREBALL || skull;
        Vec3 from = position(), to = from.add(goal);
        HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean wall = block.getType() != HitResult.Type.MISS;
        if (wall) to = block.getLocation();
        LivingEntity hit = null;
        for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, to).inflate(big ? 1.0D : 0.5D))) {
            AABB box = e.getBoundingBox().inflate(big ? 0.9D : 0.4D);
            if (box.contains(from) || box.clip(from, to).isPresent()) hit = hit == null || e.distanceToSqr(from) < hit.distanceToSqr(from) ? e : hit;
        }
        setPos(to);
        SkillTools.burst(player, big ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, to, skull ? 1 : 2, 0.1D, 0.01D);
        if (hit == null && !wall && age < (big ? 30 : 20)) return;
        if (big) {
            double radius = skull ? 2.5D : 5.0D;
            for (LivingEntity e : SkillTools.around(player, to, radius)) {
                damage(player, e, skull ? 1.5D : 9.0D);
                if (!e.isAlive()) continue;
                if (skull) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), player);
                else e.setSecondsOnFire(4);
            }
            if (skull) {
                SkillTools.burst(player, ParticleTypes.EXPLOSION, to, 1, 0.2D, 0.0D);
                SkillTools.burst(player, ParticleTypes.SOUL, to, 6, 0.6D, 0.04D);
                SkillTools.sound(player, to, SoundEvents.GENERIC_EXPLODE, 0.7F, 1.3F);
                discard();
                return;
            }
            SkillTools.burst(player, ParticleTypes.EXPLOSION, to, 6, 1.4D, 0.0D);
            SkillTools.burst(player, ParticleTypes.FLAME, to, 60, 1.5D, 0.08D);
            SkillTools.sound(player, to, SoundEvents.GENERIC_EXPLODE, 1.0F, 0.9F);
        } else if (hit != null) {
            damage(player, hit, 1.0D);
            if (hit.isAlive()) hit.setSecondsOnFire(4);
            SkillTools.burst(player, ParticleTypes.FLAME, to, 8, 0.2D, 0.05D);
        }
        discard();
    }

    // ウィザースケルトン：前を大きく2回なぎ払い、衰弱を付ける
    private void reap(ServerPlayer player) {
        if (age <= 12) {
            face(SkillTools.aim(player, 12.0D));
            goal = Vec3.directionFromRotation(0, getYRot());
            return;
        }
        if (age < 18) walk(position().add(goal.scale(4.0D)), 0.5D);
        if (age == 18 || age == 28) {
            pose(NORMAL);
            pose(HIT);
            Vec3 center = position().add(goal.scale(2.2D));
            for (LivingEntity e : SkillTools.around(player, center, 3.5D)) {
                damage(player, e, 4.0D);
                if (e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1), player);
            }
            for (int i = -3; i <= 3; i++) SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, position().add(goal.yRot(i * 0.4F).scale(2.6D)).add(0, 1.2D, 0), 1, 0.0D, 0.0D);
            SkillTools.burst(player, ParticleTypes.LARGE_SMOKE, center.add(0, 1, 0), 20, 1.2D, 0.02D);
            SkillTools.sound(player, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, age == 18 ? 0.6F : 0.8F);
        }
        if (age == 23) pose(NORMAL);
        if (age >= 42) vanish(player);
    }

    // ピグリンブルート：一番近い敵に走り寄り、斧を力いっぱい振り下ろす
    private void cleave(ServerPlayer player) {
        if (act == 0) {
            if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
            if (target == null) {
                done(5);
                return;
            }
            face(target.position());
            if (age < 8) return;
            boolean close = distanceToSqr(target) < Mth.square(1.8D + target.getBbWidth() / 2);
            if (!close && age < 50 && walk(target.position(), 0.6D)) return;
            act = age + 10;
            SkillTools.sound(player, position(), SoundEvents.PIGLIN_BRUTE_ANGRY, 1.0F, 0.9F);
        }
        if (target != null) face(target.position());
        if (age != act) return;
        pose(HIT);
        if (target != null && target.isAlive() && distanceToSqr(target) < Mth.square(4.0D + target.getBbWidth() / 2)) {
            damage(player, target, 13.0D);
            SkillTools.burst(player, ParticleTypes.CRIT, target.position().add(0, target.getBbHeight() * 0.6D, 0), 40, 0.4D, 0.4D);
            SkillTools.burst(player, ParticleTypes.EXPLOSION, target.position().add(0, 0.8D, 0), 1, 0.0D, 0.0D);
        }
        dirt(player, position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.5D)), 30);
        SkillTools.sound(player, position(), SoundEvents.ANVIL_LAND, 0.6F, 0.7F);
        SkillTools.sound(player, position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.7F);
        done(18);
    }

    // ガーディアン：敵1体にビームを当て続ける。当てるほど威力が上がる
    private void beam(ServerPlayer player) {
        int start = 14, beat = age - start;
        if (target == null || !target.isAlive() || distanceTo(target) > 20.0F) {
            // 倒したら次の敵へ移る。威力は最初に戻る
            target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
            act = 0;
        }
        if (target == null || beat >= 72) {
            done(4);
            return;
        }
        face(target.position());
        if (beat < 0) return;
        Vec3 from = position().add(0, 1.0D, 0), line = target.getBoundingBox().getCenter().subtract(from);
        float heat = Math.min(1.0F, act / 7.0F);
        ParticleOptions light = new DustParticleOptions(new Vector3f(0.3F + 0.7F * heat, 0.9F - 0.3F * heat, 0.7F - 0.6F * heat), 0.8F + heat * 0.5F);
        int steps = (int) Math.ceil(line.length() * 3.0D);
        for (int i = 0; i <= steps; i++) SkillTools.burst(player, light, from.add(line.scale((double) i / steps)), 1, 0.02D, 0.0D);
        if (beat % 8 != 0) return;
        damage(player, target, 0.6D + 0.15D * act++);
        SkillTools.sound(player, position(), SoundEvents.GUARDIAN_ATTACK, 0.5F, 1.0F + act * 0.1F);
    }

    // シュルカー：敵を追いかける弾を4発撃つ
    private void bullets(ServerPlayer player) {
        if (age == 4) SkillTools.sound(player, position(), SoundEvents.SHULKER_OPEN, 1.0F, 1.0F);
        if (age >= 14 && age < 46 && (age - 14) % 8 == 0) {
            List<LivingEntity> near = near(player, THROW_RANGE);
            if (!near.isEmpty()) {
                SummonEntity bullet = shot(BULLET, position().add(0, 1.0D, 0), new Vec3(0, 0.35D, 0).add(Vec3.directionFromRotation(0, age * 45.0F).scale(0.25D)));
                bullet.target = near.get(act++ % near.size());
                SkillTools.sound(player, position(), SoundEvents.SHULKER_SHOOT, 0.9F, 1.0F);
            }
        }
        if (age >= 60) vanish(player);
    }

    private void chase(ServerPlayer player) {
        if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
        if (target == null || age > 80) {
            SkillTools.burst(player, ParticleTypes.CRIT, position(), 6, 0.1D, 0.05D);
            discard();
            return;
        }
        Vec3 to = target.getBoundingBox().getCenter().subtract(position());
        // だんだん敵のほうへ曲がる
        goal = goal.scale(0.8D).add(to.normalize().scale(0.16D + age * 0.004D));
        setPos(position().add(goal));
        SkillTools.burst(player, ParticleTypes.END_ROD, position(), 1, 0.02D, 0.0D);
        if (!target.getBoundingBox().inflate(0.5D).contains(position())) return;
        damage(player, target, 2.0D);
        if (target.isAlive() && !CrowdControl.isBoss(target)) target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 1), player);
        SkillTools.burst(player, ParticleTypes.EXPLOSION, position(), 1, 0.0D, 0.0D);
        SkillTools.sound(player, position(), SoundEvents.SHULKER_BULLET_HIT, 1.0F, 1.0F);
        discard();
    }

    // ゾンビ村人：敵に3回かみつき、主人のHPを回復する
    private void bite(ServerPlayer player) {
        if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
        if (target == null || act >= 3 || age > 100) {
            done(8);
            return;
        }
        face(target.position());
        if (age < 8 || walk(target.position(), 0.5D) && distanceToSqr(target) >= Mth.square(1.5D + target.getBbWidth() / 2)) return;
        if (distanceToSqr(target) >= Mth.square(2.2D + target.getBbWidth() / 2) || age % 11 != 0) return;
        act++;
        pose(act % 2 == 0 ? NORMAL : HIT);
        damage(player, target, 2.5D);
        player.heal(3.0F);
        SkillTools.burst(player, ParticleTypes.DAMAGE_INDICATOR, target.position().add(0, target.getBbHeight() * 0.7D, 0), 5, 0.2D, 0.1D);
        SkillTools.burst(player, ParticleTypes.HEART, player.position().add(0, 2.1D, 0), 1, 0.2D, 0.0D);
        SkillTools.sound(player, position(), SoundEvents.GENERIC_EAT, 1.0F, 0.7F);
    }

    // ---------- 敵対Mob（3回目） ----------

    // from から to までの線に、体が触れている敵
    private static List<LivingEntity> onLine(ServerPlayer player, Vec3 from, Vec3 to, double width) {
        return WeaponCombat.targets(player, new AABB(from, to).inflate(width)).stream().filter(e -> {
            AABB box = e.getBoundingBox().inflate(width);
            return box.contains(from) || box.clip(from, to).isPresent();
        }).toList();
    }

    private void shove(LivingEntity e, Vec3 way, double side, double up) {
        if (!e.isAlive() || CrowdControl.isBoss(e)) return;
        double weight = 1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        e.setDeltaMovement(way.x * side * weight, up * weight, way.z * side * weight);
        e.hurtMarked = true;
    }

    private SummonEntity shoot(int look, Vec3 from, Vec3 way, double speed) {
        // ドクロと矢では、絵の向きの決まりが違う
        if (look == SKULL) return shot(look, from, way.scale(speed), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) + 90.0F, (float) (Mth.atan2(way.horizontalDistance(), way.y) * Mth.RAD_TO_DEG) - 90.0F);
        return shot(look, from, way.scale(speed), (float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG), (float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    // ピリジャー：クロスボウで、敵を貫く矢を3本続けて撃つ
    private void crossbow(ServerPlayer player) {
        if (age < 32) face(SkillTools.aim(player, 28.0D));
        if (age == 4) SkillTools.sound(player, position(), SoundEvents.CROSSBOW_LOADING_START, 1.0F, 1.0F);
        if (age == 14 || age == 22 || age == 30) {
            Vec3 from = position().add(0, 1.5D, 0), way = SkillTools.aim(player, 28.0D).add(0, 0.9D, 0).subtract(from);
            shoot(BOLT, from, way.length() < 2.0D ? player.getLookAngle() : way.normalize(), 2.2D);
            SkillTools.sound(player, position(), SoundEvents.CROSSBOW_SHOOT, 1.0F, 1.0F);
        }
        if (age >= 42) vanish(player);
    }

    // ランドフォックス：低く構えてから飛びかかり、着地した所の敵をよろけさせる
    private void pounce(ServerPlayer player) {
        int ready = 12, fly = 9;
        if (age <= ready) {
            goal = SkillTools.aim(player, 14.0D);
            goal = ground(goal.add(0, 0.3D, 0), new Vec3(goal.x, home.y, goal.z));
            face(goal);
            if (age == 3) {
                pose(SWELL);
                SkillTools.sound(player, position(), SoundEvents.FOX_AGGRO, 1.0F, 1.0F);
            }
            if (age == ready) {
                // 狙った場所の近くに敵がいれば、その敵に飛びかかる
                target = SkillTools.around(player, goal, 3.0D).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(goal))).orElse(null);
                home = position();
                pose(HIT);
            }
            return;
        }
        if (target != null && target.isAlive()) goal = target.position();
        double t = Math.min(1.0D, (double) (age - ready) / fly);
        setPos(home.lerp(goal, t).add(0, Math.sin(t * Math.PI) * 2.2D, 0));
        face(goal);
        if (t < 1.0D) return;
        double radius = 2.5D;
        for (LivingEntity e : SkillTools.around(player, goal, radius)) {
            damage(player, e, 4.5D);
            if (e.isAlive()) CrowdControl.stagger(e);
        }
        pose(NORMAL);
        dirt(player, goal, 20);
        SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, goal.add(0, 0.8D, 0), 3, 0.6D, 0.0D);
        SkillTools.burst(player, ParticleTypes.CLOUD, goal.add(0, 0.2D, 0), 14, 0.8D, 0.05D);
        SkillTools.sound(player, goal, SoundEvents.FOX_BITE, 1.2F, 0.9F);
        SkillTools.sound(player, goal, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 0.9F);
        done(14);
    }

    // ゾグリン：近くの敵をでたらめに選び、5回突き上げる
    private void rampage(ServerPlayer player) {
        if (age == 2) SkillTools.sound(player, position(), SoundEvents.ZOGLIN_ANGRY, 1.0F, 1.0F);
        if (age < 8) return;
        if (target == null || !target.isAlive()) {
            List<LivingEntity> near = near(player, THROW_RANGE);
            target = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
        }
        if (target == null || act >= 5 || age > 130) {
            done(8);
            return;
        }
        face(target.position());
        boolean close = distanceToSqr(target) < Mth.square(1.8D + target.getBbWidth() / 2);
        if (!close && walk(target.position(), 0.75D)) return;
        // 壁などで近づけない敵はあきらめて、次へ行く
        if (!close) {
            target = null;
            act++;
            return;
        }
        // 突き上げの間隔
        if (index > age) return;
        index = age + 11;
        act++;
        pose(act % 2 == 0 ? NORMAL : HIT);
        Vec3 way = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity e : SkillTools.around(player, position().add(way.scale(1.5D)), 2.2D)) {
            damage(player, e, 2.5D);
            shove(e, way, 0.2D, 0.55D);
        }
        SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, position().add(way.scale(1.6D)).add(0, 1, 0), 1, 0.2D, 0.0D);
        SkillTools.sound(player, position(), SoundEvents.ZOGLIN_ATTACK, 1.0F, 0.9F + random.nextFloat() * 0.2F);
        target = null;
    }

    // ヴィンディケーター：斧を振り回しながら、前へ走り抜ける
    private void whirl(ServerPlayer player) {
        int ready = 12, run = 24, beat = age - ready;
        if (beat <= 0) {
            face(SkillTools.aim(player, 20.0D));
            goal = Vec3.directionFromRotation(0, getYRot());
            if (age == 4) SkillTools.sound(player, position(), SoundEvents.VINDICATOR_CELEBRATE, 1.0F, 1.0F);
            if (beat == 0) pose(HIT);
            return;
        }
        boolean moved = walk(position().add(goal.scale(4.0D)), 0.55D);
        if (beat % 4 == 0) {
            for (LivingEntity e : SkillTools.around(player, position().add(goal.scale(0.8D)), 2.5D)) {
                if (hits.merge(e.getUUID(), 1, Integer::sum) > MAX_HITS) continue;
                damage(player, e, 2.5D);
            }
            SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, position().add(goal.yRot(beat % 8 == 0 ? 0.7F : -0.7F).scale(1.6D)).add(0, 1.1D, 0), 1, 0.1D, 0.0D);
            SkillTools.sound(player, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 0.8F + beat * 0.02F);
        }
        if (!moved || beat >= run) done(8);
    }

    // シルバーフィッシュ：敵の足元の地面から、1匹ずつ飛び出す。当たった敵はほとんど動けなくなる
    private void burrow(ServerPlayer player) {
        int start = 6 + index * 6, beat = age - start;
        if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
        if (target == null) {
            discard();
            return;
        }
        if (beat < 0) {
            setPos(target.position().add(0, -1.5D, 0));
            return;
        }
        if (beat == 0) {
            goal = target.position();
            home = new Vec3(random.nextDouble() - 0.5D, 0, random.nextDouble() - 0.5D).scale(1.6D);
            face(goal.add(home));
            dirt(player, goal, 16);
            damage(player, target, 1.2D);
            if (target.isAlive() && !CrowdControl.isBoss(target)) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 5), player);
            SkillTools.sound(player, goal, SoundEvents.SILVERFISH_HURT, 0.8F, 0.9F + index * 0.06F);
            SkillTools.sound(player, goal, SoundEvents.STONE_BREAK, 0.8F, 1.0F);
        }
        double t = Math.min(1.0D, beat / 14.0D);
        setPos(goal.add(home.scale(t)).add(0, Math.sin(t * Math.PI) * 1.8D - 0.4D * t, 0));
        if (beat >= 14) {
            dirt(player, position(), 6);
            discard();
        }
    }

    // エンダーマイト：群れで敵の足元にたかり、かじり続ける。倒したら次の敵へ移る
    private void gnaw(ServerPlayer player) {
        int beat = age - 10;
        if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
        if (target == null || beat >= 60) {
            done(6);
            return;
        }
        // 群れごと、ワープするように敵へ近づく
        setPos(position().lerp(ground(target.position().add(0, 0.5D, 0), target.position()), 0.3D));
        if (age % 3 == 0) SkillTools.burst(player, ParticleTypes.PORTAL, position().add(0, 0.3D, 0), 8, 0.6D, 0.3D);
        if (beat < 0 || beat % 5 != 0 || distanceTo(target) > 3.0F) return;
        for (LivingEntity e : SkillTools.around(player, target.position(), 2.2D)) damage(player, e, 0.6D);
        SkillTools.sound(player, position(), SoundEvents.ENDERMITE_HURT, 0.6F, 0.9F + random.nextFloat() * 0.4F);
    }

    // ヴェックス：壁をすり抜けて飛び、敵を3回ずつ斬る
    private void haunt(ServerPlayer player) {
        int start = 10 + index * 5, pass = 16, beat = age - start;
        if (beat < 0) {
            setPos(home.add(0, 1.0D + age * 0.04D, 0));
            return;
        }
        if (target == null || !target.isAlive()) target = near(player, THROW_RANGE).stream().findFirst().orElse(null);
        if (target == null || act >= 3 && beat % pass == 0) {
            done(1);
            return;
        }
        Vec3 heart = target.getBoundingBox().getCenter();
        if (beat % pass == 0) {
            act++;
            home = position();
            Vec3 way = heart.subtract(home);
            // 敵を通り抜けた先まで飛ぶ
            goal = way.lengthSqr() < 1.0D ? Vec3.directionFromRotation(0, random.nextFloat() * 360.0F).scale(4.0D) : way.normalize().scale(4.0D);
            face(heart);
            SkillTools.sound(player, position(), SoundEvents.VEX_CHARGE, 0.8F, 1.0F + index * 0.1F);
        }
        int t = beat % pass;
        if (t <= 7) setPos(home.lerp(heart.add(0, -0.4D, 0), t / 7.0D));
        else setPos(position().add(goal.scale(1.0D / (pass - 8))).add(0, 0.05D, 0));
        if (t != 7) return;
        damage(player, target, 1.3D);
        SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, heart, 1, 0.2D, 0.0D);
        SkillTools.sound(player, heart, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.4F);
    }

    // エヴォーカー：地面から牙を、一直線に生やす
    private void fangs(ServerPlayer player) {
        int start = 16, beat = age - start;
        if (beat < 0) {
            face(SkillTools.aim(player, 20.0D));
            goal = Vec3.directionFromRotation(0, getYRot());
            if (age == 3) SkillTools.sound(player, position(), SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 1.0F);
            if (age % 2 == 0) SkillTools.burst(player, ParticleTypes.WITCH, position().add(0, 2.2D, 0), 4, 0.4D, 0.02D);
            return;
        }
        if (beat < 12) {
            Vec3 at = home.add(goal.scale(1.6D + beat * 1.25D));
            at = ground(new Vec3(at.x, getY() + 1.5D, at.z), new Vec3(at.x, getY(), at.z));
            SummonEntity fang = shot(FANGS, at, goal, (float) (Mth.atan2(goal.z, goal.x) * Mth.RAD_TO_DEG), 0.0F);
            fang.hits = hits;
        }
        if (beat >= 26) vanish(player);
    }

    // 生えた牙が、かみつく
    private void snap(ServerPlayer player) {
        if (age == 1) dirt(player, position(), 6);
        if (age == 8) {
            for (LivingEntity e : SkillTools.around(player, position(), 1.5D)) {
                // 並んだ牙に当たるのは、1体に3回まで
                if (hits.merge(e.getUUID(), 1, Integer::sum) > MAX_HITS) continue;
                damage(player, e, 3.0D);
            }
            SkillTools.burst(player, ParticleTypes.CRIT, position().add(0, 0.6D, 0), 6, 0.3D, 0.1D);
            SkillTools.sound(player, position(), SoundEvents.EVOKER_FANGS_ATTACK, 0.7F, 0.9F + random.nextFloat() * 0.2F);
        }
        if (age >= 20) discard();
    }

    // ラヴェジャー：雄たけびで敵を吹き飛ばしてから、突進する
    private void roar(ServerPlayer player) {
        int roar = 16, ready = 32, dash = 16;
        if (age <= ready) {
            face(SkillTools.aim(player, 20.0D));
            goal = Vec3.directionFromRotation(0, getYRot());
            if (age == 6) SkillTools.sound(player, position(), SoundEvents.RAVAGER_ROAR, 1.2F, 1.0F);
            if (age == roar) {
                double radius = 6.0D;
                for (LivingEntity e : SkillTools.around(player, position(), radius)) {
                    damage(player, e, 3.0D);
                    shove(e, e.position().subtract(position()).multiply(1, 0, 1).normalize(), 1.1D, 0.4D);
                }
                for (int i = 1; i <= 3; i++) SkillTools.ring(player, ParticleTypes.POOF, position(), radius * i / 3.0D, 0.5D);
                SkillTools.burst(player, ParticleTypes.CLOUD, position().add(0, 1, 0), 40, 1.5D, 0.2D);
            }
            return;
        }
        if (age == ready + 1) pose(HIT);
        boolean moved = walk(position().add(goal.scale(4.0D)), 0.95D);
        dirt(player, position(), 6);
        if (age % 3 == 0) SkillTools.sound(player, position(), SoundEvents.RAVAGER_STEP, 1.0F, 0.9F);
        for (LivingEntity e : WeaponCombat.targets(player, AABB.ofSize(position().add(0, 1.1D, 0), 3.2D, 2.6D, 3.2D))) {
            if (hits.merge(e.getUUID(), 1, Integer::sum) > 1) continue;
            damage(player, e, 9.0D);
            shove(e, goal, 1.4D, 0.5D);
            SkillTools.sound(player, e.position(), SoundEvents.RAVAGER_ATTACK, 1.0F, 1.0F);
        }
        if (!moved || age >= ready + dash) done(8);
    }

    // エルダーガーディアン：まわりの敵全員に呪いをかけてから、太いビームで前をなぎ払う
    private void curse(ServerPlayer player) {
        int start = 30, beat = age - start;
        Vec3 aim = SkillTools.aim(player, 22.0D);
        face(aim);
        if (age == 10) {
            long until = level().getGameTime() + 200;
            for (LivingEntity e : near(player, 14.0D)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3), player);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1), player);
                SkillTools.burst(player, ParticleTypes.NAUTILUS, e.getBoundingBox().getCenter(), 20, 0.5D, 0.4D);
            }
            BImagines.effect(player, kind, until);
            SkillTools.sound(player, position(), SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 1.0F);
        }
        if (beat < 0) return;
        if (beat >= 48) {
            done(4);
            return;
        }
        Vec3 from = position().add(0, 1.4D, 0), way = aim.add(0, 0.8D, 0).subtract(from);
        way = way.length() < 2.0D ? player.getLookAngle() : way.normalize();
        Vec3 to = SkillTools.clip(player, from, from.add(way.scale(20.0D)));
        ParticleOptions light = new DustParticleOptions(new Vector3f(0.75F, 0.55F, 0.95F), 2.2F);
        int steps = (int) Math.ceil(to.distanceTo(from) * 2.0D);
        for (int i = 1; i <= steps; i++) SkillTools.burst(player, i % 3 == 0 ? ParticleTypes.BUBBLE_POP : light, from.lerp(to, (double) i / steps), 2, 0.2D, 0.0D);
        if (beat % 8 != 0) return;
        for (LivingEntity e : onLine(player, from, to, 0.9D)) damage(player, e, 2.0D);
        SkillTools.sound(player, position(), SoundEvents.ELDER_GUARDIAN_HURT, 0.5F, 0.6F);
        SkillTools.sound(player, position(), SoundEvents.GUARDIAN_ATTACK, 0.7F, 0.7F);
    }

    // ウィザー：宙に浮かび、3つの頭からドクロを撃ち続ける
    private void skulls(ServerPlayer player) {
        int start = 20, beat = age - start;
        setPos(home.add(0, 1.6D * Math.min(1.0D, age / 14.0D), 0));
        Vec3 aim = SkillTools.aim(player, 28.0D);
        face(aim);
        if (age == 2) SkillTools.sound(player, position(), SoundEvents.WITHER_AMBIENT, 1.0F, 1.0F);
        if (beat >= 0 && beat % 6 == 0 && act < 12) {
            int head = act++ % 3 - 1;
            Vec3 side = Vec3.directionFromRotation(0, getYRot() + 90.0F).scale(head * 1.1D);
            Vec3 from = position().add(side).add(0, head == 0 ? 2.7D : 2.1D, 0), way = aim.add(0, 0.6D, 0).subtract(from);
            shoot(SKULL, from, way.length() < 2.0D ? player.getLookAngle() : way.normalize(), 1.3D);
            SkillTools.sound(player, position(), SoundEvents.WITHER_SHOOT, 0.6F, 0.9F + random.nextFloat() * 0.3F);
        }
        if (beat >= 84) vanish(player);
    }

    // ウォーデン：力をためて、衝撃波を一直線に放つ。防具も壁も関係ない
    private void boom(ServerPlayer player) {
        int fire = 34;
        if (age < fire) {
            face(SkillTools.aim(player, 20.0D));
            if (age == 2) SkillTools.sound(player, position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.5F, 1.0F);
            return;
        }
        if (age == fire) {
            Vec3 from = position().add(0, 1.6D, 0), way = SkillTools.aim(player, 20.0D).add(0, 0.9D, 0).subtract(from);
            way = way.length() < 2.0D ? player.getLookAngle() : way.normalize();
            Vec3 to = from.add(way.scale(20.0D));
            for (int i = 1; i <= 20; i++) SkillTools.burst(player, ParticleTypes.SONIC_BOOM, from.add(way.scale(i)), 1, 0.0D, 0.0D);
            for (LivingEntity e : onLine(player, from, to, 1.2D)) {
                WeaponCombat.dealThrough(player, e, attack * 18.0F);
                shove(e, way, 1.6D, 0.4D);
            }
            SkillTools.sound(player, position(), SoundEvents.WARDEN_SONIC_BOOM, 1.5F, 1.0F);
        }
        if (age >= 60) vanish(player);
    }

    // エンダードラゴン：うしろから頭上を飛び抜け、通った下の地面に、燃えるブレスを残す
    private void breath(ServerPlayer player) {
        int fly = 44, last = 104;
        if (age == 1) {
            goal = WeaponCombat.flatLook(player);
            home = player.position();
            SkillTools.sound(player, player.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.2F, 1.0F);
        }
        double along = -14.0D + age * 0.9D;
        if (age <= fly) {
            setPos(home.add(goal.scale(along)).add(0, 6.5D, 0));
            face(position().add(goal));
            if (age % 10 == 0) SkillTools.sound(player, position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2F, 0.9F);
        }
        double front = Math.min(along, 20.0D);
        // 頭が通った所から、ブレスが地面に届く
        for (int i = 0; i < 18; i++) {
            double far = 2.0D + random.nextDouble() * 18.0D;
            if (far > front) continue;
            Vec3 at = trail(far).add(new Vec3(-goal.z, 0, goal.x).scale((random.nextDouble() - 0.5D) * 5.0D));
            SkillTools.burst(player, ParticleTypes.DRAGON_BREATH, at.add(0, 0.2D, 0), 2, 0.3D, 0.02D);
        }
        if (age <= fly && along > 2.0D) {
            Vec3 mouth = position().add(goal.scale(2.5D)), down = trail(front);
            for (int i = 0; i < 8; i++) SkillTools.burst(player, ParticleTypes.DRAGON_BREATH, mouth.lerp(down, i / 8.0D), 4, 0.25D, 0.02D);
            for (LivingEntity e : SkillTools.around(player, down, 3.5D)) {
                if (hits.merge(e.getUUID(), 1, Integer::sum) == 1) damage(player, e, 6.0D);
            }
            if (age % 6 == 0) SkillTools.sound(player, down, SoundEvents.ENDER_DRAGON_SHOOT, 0.8F, 1.0F);
        }
        if (age > fly && age % 10 == 0) {
            Set<LivingEntity> burnt = new HashSet<>();
            for (double far = 2.0D; far <= 20.0D; far += 2.0D) burnt.addAll(SkillTools.around(player, trail(far), 3.0D));
            for (LivingEntity e : burnt) damage(player, e, 2.5D);
            SkillTools.sound(player, trail(10.0D), SoundEvents.FIRE_EXTINGUISH, 0.5F, 0.6F);
        }
        if (age >= last) discard();
        else if (age > fly) setPos(position().add(goal.scale(0.9D)).add(0, 0.5D, 0));
    }

    // ブレスが残る線の上の、far ブロック先の地面
    private Vec3 trail(double far) {
        Vec3 at = home.add(goal.scale(far));
        return ground(at.add(0, 2.0D, 0), at);
    }

    // ヤギ：助走をつけて、狙った方向へまっすぐ突進し、当たった敵を遠くへ飛ばす
    private void ram(ServerPlayer player) {
        int ready = 14, dash = 12;
        if (age <= ready) {
            face(SkillTools.aim(player, 20.0D));
            // 少し下がって、勢いをつける
            if (age > 4) setPos(position().add(Vec3.directionFromRotation(0, getYRot()).scale(-0.08D)));
            if (age == 6) SkillTools.sound(player, position(), kind == BKind.HOGLIN ? SoundEvents.HOGLIN_ANGRY : SoundEvents.GOAT_PREPARE_RAM, 1.0F, 1.0F);
            if (age == ready) {
                goal = Vec3.directionFromRotation(0, getYRot());
                pose(HIT);
            }
            return;
        }
        boolean moved = walk(position().add(goal.scale(4.0D)), 0.95D);
        if (age % 2 == 0) dirt(player, position(), 4);
        for (LivingEntity e : WeaponCombat.targets(player, AABB.ofSize(position().add(0, 0.9D, 0), 2.2D, 2.2D, 2.2D))) {
            if (hits.merge(e.getUUID(), 1, Integer::sum) > 1) continue;
            damage(player, e, kind == BKind.HOGLIN ? 7.0D : 6.0D);
            SkillTools.sound(player, e.position(), kind == BKind.HOGLIN ? SoundEvents.HOGLIN_ATTACK : SoundEvents.GOAT_RAM_IMPACT, 1.0F, 1.0F);
            if (!e.isAlive() || CrowdControl.isBoss(e)) continue;
            double weight = 1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            // ヤギは遠くへ、ホグリンは高く飛ばす
            if (kind == BKind.HOGLIN) e.setDeltaMovement(goal.x * 0.4D * weight, 1.1D * weight, goal.z * 0.4D * weight);
            else e.setDeltaMovement(goal.x * 1.7D * weight, 0.45D * weight, goal.z * 1.7D * weight);
            e.hurtMarked = true;
        }
        if (!moved || age >= ready + dash) done(8);
    }

    // ピグリン：金貨をばらまいて踊り、しばらく、倒した敵のドロップを増やす
    private void treasure(ServerPlayer player) {
        face(player.position());
        if (age >= 10 && age <= 40 && age % 3 == 0) {
            SkillTools.burst(player, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.GOLD_NUGGET)), position().add(0, 2.0D, 0), 6, 0.2D, 0.18D);
            if (age % 6 == 0) SkillTools.sound(player, position(), SoundEvents.ARMOR_EQUIP_GOLD, 0.6F, 1.3F + random.nextFloat() * 0.4F);
        }
        if (age == 20) {
            long until = level().getGameTime() + TREASURE_TIME;
            WeaponCombat.mark(player, "b_piglin", until);
            BImagines.effect(player, kind, until);
            blessed(player, SoundEvents.PIGLIN_CELEBRATE, 1.0F);
        }
        if (age >= 54) vanish(player);
    }

    // アイアンゴーレム：まわりの敵を引きつけて、腕で打ち上げる。近くの味方は、受けるダメージが減る
    private void shield(ServerPlayer player) {
        int start = 14, beat = age - start;
        if (age == 4) SkillTools.sound(player, position(), SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 0.7F);
        if (beat < 0) return;
        long now = level().getGameTime();
        if (beat >= 160) {
            vanish(player);
            return;
        }
        if (beat % 5 == 0) {
            for (LivingEntity ally : WeaponCombat.allies(player, position(), SHARE_RADIUS + 6.0D)) {
                boolean inside = ally.position().distanceTo(position()) <= SHARE_RADIUS + ally.getBbWidth() / 2;
                if (inside) WeaponCombat.barrier(ally, now + 8, 0.25F);
                if (inside) WeaponCombat.mark(ally, "b_iron_golem", now + 160 - beat);
                else if (WeaponCombat.marked(ally, "b_iron_golem") > now) WeaponCombat.mark(ally, "b_iron_golem", 0);
            }
        }
        if (beat == 0) SkillTools.area(player, position(), SHARE_RADIUS, SkillTools.BUFF, 160);
        if (beat % 4 == 0) {
            for (LivingEntity e : SkillTools.around(player, position(), 9.0D)) {
                Vec3 way = position().subtract(e.position()).multiply(1, 0, 1);
                // 引っぱる強さは、押されにくさの分だけ弱くなる
                double pull = 0.28D * (1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                if (CrowdControl.isBoss(e) || pull <= 0.0D || way.length() < 2.4D) continue;
                e.setDeltaMovement(way.normalize().scale(pull).add(0, e.getDeltaMovement().y, 0));
                e.hurtMarked = true;
            }
        }
        if (beat % 20 != 10) return;
        List<LivingEntity> near = SkillTools.around(player, position(), 3.5D);
        if (near.isEmpty()) return;
        face(near.get(0).position());
        for (LivingEntity e : near) {
            damage(player, e, 1.5D);
            if (!e.isAlive() || CrowdControl.isBoss(e)) continue;
            e.setDeltaMovement(0.0D, 0.55D * (1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0D);
            e.hurtMarked = true;
        }
        SkillTools.sound(player, position(), SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
    }

    // アジ：群れで主人のまわりを回り、まわりの味方の移動と泳ぎを速くする
    private void school(ServerPlayer player) {
        setPos(player.position());
        if (age % 4 == 0) SkillTools.burst(player, ParticleTypes.SPLASH, player.position().add(0, 1, 0), 8, 1.0D, 0.0D);
        if (age == 20) {
            BImagines.effect(player, kind, level().getGameTime() + shareTime(kind));
            SkillTools.area(player, player.position(), SHARE_RADIUS, SkillTools.BUFF, 16);
            SkillTools.sound(player, player.position(), SoundEvents.DOLPHIN_SPLASH, 0.8F, 1.3F);
            for (LivingEntity ally : WeaponCombat.allies(player, player.position(), SHARE_RADIUS)) {
                if (ally.distanceTo(player) > SHARE_RADIUS + ally.getBbWidth() / 2) continue;
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
                ally.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 400, 0));
                ally.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 400, 0));
            }
        }
        if (age >= 60) vanish(player);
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
        if (kind == BKind.WITCH) {
            splash(player);
            return;
        }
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

    // フェステβ：主人を応援する（音は鳴らさない）
    private void cheer(ServerPlayer player) {
        face(player.position());
        if (age % 7 == 0 && age < 60) {
            SkillTools.burst(player, ParticleTypes.NOTE, position().add(0, 2.2D, 0), 1, 0.4D, 1.0D);
        }
        if (age == 20) {
            long until = level().getGameTime() + CHEER_TIME;
            WeaponCombat.mark(player, "b_feste_b", until);
            BImagines.effect(player, kind, until);
            WeaponCombat.attackUp(player, until, 0.25F, false);
            WeaponCombat.quick(player, until, 0.2F);
            WeaponCombat.armor(player, until);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, CHEER_TIME, 0));
            SkillTools.spiralUp(player, ParticleTypes.HAPPY_VILLAGER, player.position(), 0.8D, 1.8D, 0.0F);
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
        // 敵に付けた封印が切れるまで、クールタイムは始まらない
        if (!struck.isEmpty()) BImagines.effect(player, kind, until);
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
        found.forEach(Entity::discard);
        found.clear();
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
