package com.Baran.MineProtocol.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// ハンマーの追加スキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる（使う弾の数は WeaponKind の cost）
public class HammerMoreSkills {

    // スキルの番号（WeaponKind の extras の順番）
    public static final int THROW = 6;
    private static final int BOOST = 7, ANCHOR = 8, WALL = 9, STRIKE = 10, CURE = 11, SNIPE = 12, OVER = 13, DRAW = 14;

    // 配列は {G1, G2, G3, G4} の値。THROW_POWER・THROW_RADIUS・THROW_BALL は回転の強さ、SNIPE_POWER はためた段階ごと
    private static final int THROW_COOLDOWN = 200, THROW_TICKS = 100, THROW_LONG = 160;
    private static final double[] THROW_POWER = {0.35D, 0.45D, 0.6D}, THROW_RADIUS = {3.0D, 3.6D, 4.2D}, THROW_BALL = {0.8D, 1.0D, 1.4D};
    private static final int[] THROW_UP = {40, 66}, THROW_FAST_UP = {30, 60};
    private static final double THROW_WIDER = 0.8D, THROW_MORE = 1.3D;

    private static final int[] BOOST_COOLDOWN = {220, 220, 220, 160};
    private static final double BOOST_WAVE = 0.4D, BOOST_POWER = 1.4D, BOOST_RADIUS = 3.0D, BOOST_CHASE = 1.3D;

    private static final int ANCHOR_COOLDOWN = 220, ANCHOR_WINDOW = 70, ANCHOR_HITS = 5;
    private static final double ANCHOR_BALL = 0.2D, ANCHOR_WIDE = 4.0D, ANCHOR_MORE = 1.15D;
    private static final double[] ANCHOR_POWER = {1.3D, 1.5D, 1.5D, 1.7D}, ANCHOR_RANGE = {16.0D, 16.0D, 24.0D, 24.0D};

    private static final int WALL_COOLDOWN = 400, WALL_HITS = 10, WALL_LONG = 16;
    private static final int[] WALL_COUNT = {2, 4, 4, 4};
    private static final double WALL_POWER = 0.2D, WALL_STRONG = 0.26D, WALL_SPEED = 0.6D;
    private static final double[] WALL_RADIUS = {1.5D, 1.5D, 1.5D, 2.2D}, WALL_GAP = {2.4D, 2.4D, 2.4D, 3.6D};

    private static final int[] STRIKE_COOLDOWN = {400, 400, 400, 340};
    private static final int STRIKE_FASTER = 60;
    private static final double[] STRIKE_SLAM = {0.6D, 0.75D, 0.75D, 0.75D}, STRIKE_ROCK = {1.0D, 1.25D, 1.25D, 1.25D};
    private static final double STRIKE_RADIUS = 2.6D, STRIKE_ROCK_RADIUS = 4.5D, STRIKE_WIDER = 1.5D;

    private static final int[] CURE_COOLDOWN = {1000, 900, 900, 900};
    private static final int CURE_TICKS = 400;
    private static final double[] CURE_RATE = {0.03D, 0.03D, 0.045D, 0.045D};
    private static final double CURE_AT_ONCE = 0.2D;
    static final float CURE_GUARD = 0.8F;

    private static final int[] SNIPE_COOLDOWN = {480, 480, 480, 380};
    private static final double[] SNIPE_POWER = {1.8D, 2.4D, 3.2D};
    private static final double SNIPE_MORE = 1.2D;
    private static final int SNIPE_STEP = 18, SNIPE_FAST_STEP = 11;

    private static final int OVER_COOLDOWN = 1200, OVER_FAST_COOLDOWN = 800;
    private static final int[] OVER_TICKS = {300, 400, 400, 500};
    private static final double[] OVER_POWER = {1.3D, 1.3D, 1.4D, 1.4D};
    private static final double OVER_STRONG = 0.3D;

    private static final int DRAW_COOLDOWN = 260;
    private static final double DRAW_POWER = 1.3D, DRAW_MORE = 1.65D;
    private static final int[] DRAW_DULL = {100, 200, 200, 200}, DRAW_GUARD_TICKS = {0, 0, 200, 600};
    static final float DRAW_GUARD = 0.9F;

    // ---------- 特殊なカートリッジ（キュアカートリッジとオーバーリロード） ----------

    // 使う弾の数。オーバーリロードG4の間は1つ減る（1より少なくはならない）
    static int cost(ServerPlayer player, WeaponStates.State state, int cost) {
        return cost > 1 && now(player) < state.overUntil && grade(player, OVER) >= 4 ? cost - 1 : cost;
    }

    // 弾を使ったとき（HammerSkills の spend から呼ぶ）。skill は 0〜、右クリックなら 4
    static void spent(ServerPlayer player, WeaponStates.State state, int skill, int count) {
        long now = now(player);
        double[] boost = state.boost(WeaponKind.HAMMER);
        boost[skill] = now < state.overUntil ? at(player, OVER, OVER_POWER) + (beta(player, OVER) ? OVER_STRONG : 0.0D) : 1.0D;
        if (now < state.overUntil) burst(player, ParticleTypes.LAVA, player.position().add(0, 1.2D, 0), 5, 0.4D, 0.0D);
        if (now >= state.cureUntil) return;
        player.heal((float) (player.getMaxHealth() * at(player, CURE, CURE_RATE) * count));
        burst(player, ParticleTypes.HEART, player.position().add(0, 1.8D, 0), 1 + count, 0.4D, 0.0D);
    }

    // リロードすると、特殊なカートリッジは終わる
    static void ended(WeaponStates.State state) {
        state.cureUntil = state.overUntil = 0;
    }

    private static void load(ServerPlayer player, WeaponStates.State state, int extra) {
        int full = (state.cartridge == 0 ? HammerSkills.QUICK_CARTRIDGE : WeaponStates.MAX_CARTRIDGE) + extra;
        state.cartridge = Math.max(state.cartridge, full);
        ended(state);
        state.dirty = true;
        shoot(player);
        sound(player, SoundEvents.CROSSBOW_LOADING_END, 0.8F);
    }

    // ---------- 押す・離す ----------

    static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        long now = now(player);
        switch (skill) {
            case THROW, SNIPE -> {
                if (skill == THROW) cooldown(player, THROW, THROW_COOLDOWN);
                state.holding = skill;
                state.holdStart = now;
                sound(player, SoundEvents.CHAIN_PLACE, skill == THROW ? 0.6F : 1.2F);
            }
            case BOOST -> boost(player, state, now);
            case ANCHOR -> anchor(player, state);
            case WALL -> wall(player);
            case STRIKE -> strike(player, state);
            case CURE -> {
                cooldown(player, CURE, at(player, CURE, CURE_COOLDOWN));
                load(player, state, alpha(player, CURE) ? 1 : 0);
                state.cureUntil = now + CURE_TICKS;
                state.cureGuardUntil = grade(player, CURE) >= 4 ? state.cureUntil : 0;
                if (beta(player, CURE)) player.heal((float) (player.getMaxHealth() * CURE_AT_ONCE));
                for (int i = 0; i < 3; i++) ring(player, ParticleTypes.HAPPY_VILLAGER, player.position(), 1.0D, 0.3D + i * 0.7D);
                sound(player, SoundEvents.BEACON_POWER_SELECT, 1.6F);
            }
            case OVER -> {
                boolean longer = alpha(player, OVER), strong = beta(player, OVER);
                cooldown(player, OVER, longer ? OVER_FAST_COOLDOWN : OVER_COOLDOWN);
                load(player, state, 0);
                state.overUntil = now + at(player, OVER, OVER_TICKS) + (longer ? 100 : strong ? -100 : 0);
                for (int i = 0; i < 3; i++) ring(player, ParticleTypes.FLAME, player.position(), 1.0D, 0.3D + i * 0.7D);
                sound(player, SoundEvents.FIRECHARGE_USE, 0.8F);
            }
            case DRAW -> draw(player, state, now);
        }
    }

    static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill < WeaponKind.EXTRA || state.holding != skill) return;
        long held = now(player) - state.holdStart;
        state.holding = -1;
        if (skill == THROW) {
            // 離すと、玉を投げる
            double power = power(player, THROW, THROW_BALL[spinLevel(player, held)] * (beta(player, THROW) ? THROW_MORE : 1.0D));
            state.shots.add(HammerSkills.ball(player, 1.5D, 16.0D).onHit(e -> {
                hitAll(player, List.of(e), power, null);
                burst(player, ParticleTypes.EXPLOSION, e.position().add(0, e.getBbHeight() / 2, 0), 1, 0.0D, 0.0D);
                sound(player, e.position(), SoundEvents.ANVIL_LAND, 0.6F, 1.0F);
            }));
        } else if (skill == SNIPE) {
            snipe(player, state, AxeSkills.chargeLevel(held, snipeLevels(player), snipeStep(player)));
        }
    }

    static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == THROW) spin(player, state, now - state.holdStart);
        if (state.holding == SNIPE) {
            int max = snipeLevels(player), step = snipeStep(player);
            long held = now - state.holdStart;
            AxeSkills.charging(player, held, max, step);
            if (held % 4 == 0) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 1, false, false));
            if (grade(player, SNIPE) >= 4) state.armorUntil = Math.max(state.armorUntil, now + 5);
            if (held >= step * max + 100) release(player, state, SNIPE);
        }
        if (now < state.cureUntil && now % 8 == 0) burst(player, ParticleTypes.HAPPY_VILLAGER, player.position().add(0, 1, 0), 2, 0.4D, 0.0D);
        if (now < state.overUntil && now % 6 == 0) burst(player, ParticleTypes.SMALL_FLAME, player.position().add(0, 1, 0), 3, 0.4D, 0.02D);
        if (state.anchor != null && (now >= state.anchorUntil || !state.anchor.isAlive())) state.anchor = null;
    }

    // ---------- ハンマースロー：回るほど強くなる。離すと玉を投げる ----------

    private static int spinLevel(ServerPlayer player, long held) {
        int grade = grade(player, THROW);
        int[] up = grade >= 4 ? THROW_FAST_UP : THROW_UP;
        return grade >= 3 && held >= up[1] ? 2 : grade >= 2 && held >= up[0] ? 1 : 0;
    }

    private static void spin(ServerPlayer player, WeaponStates.State state, long held) {
        boolean wide = alpha(player, THROW), fast = beta(player, THROW);
        if (held >= (wide ? THROW_LONG : THROW_TICKS)) {
            // 回りすぎると、玉は投げられない
            state.holding = -1;
            burst(player, ParticleTypes.CLOUD, player.position().add(0, 1, 0), 10, 0.5D, 0.05D);
            return;
        }
        int level = spinLevel(player, held);
        double radius = THROW_RADIUS[level] + (wide ? THROW_WIDER : 0.0D);
        if (held % 4 == 0) player.addEffect(new MobEffectInstance(fast ? MobEffects.MOVEMENT_SPEED : MobEffects.MOVEMENT_SLOWDOWN, 8, fast ? 1 : 0, false, false));
        if (held > 0 && spinLevel(player, held - 1) != level) {
            ring(player, ParticleTypes.CRIT, player.position(), radius, 0.9D);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.7F + level * 0.2F);
        }
        for (int i = 0; i < 2; i++) {
            Vec3 p = player.position().add(spinSide(player, held * (36 + level * 8) + i * 180).scale(radius - 0.6D)).add(0, 0.9D, 0);
            burst(player, level == 2 ? ParticleTypes.FLAME : ParticleTypes.CRIT, p, 3, 0.15D, 0.02D);
            if (i == 0) burst(player, ParticleTypes.SWEEP_ATTACK, p, 1, 0.0D, 0.0D);
        }
        keepSpin(player, held, 36.0F + level * 8);
        if (held % 5 == 0) sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F + level * 0.15F);
        if (held % 10 != 0) return;
        hitAll(player, around(player, player.position(), radius), power(player, THROW, THROW_POWER[level]), null);
    }

    // ---------- 跳ぶスキル ----------

    // ブーストスマッシュ：後ろに衝撃波を出した勢いで跳び、叩きつける
    private static void boost(ServerPlayer player, WeaponStates.State state, long now) {
        int grade = grade(player, BOOST);
        cooldown(player, BOOST, at(player, BOOST, BOOST_COOLDOWN));
        Vec3 look = WeaponCombat.flatLook(player), back = player.position().subtract(look.scale(1.6D));
        List<LivingEntity> behind = around(player, back, 2.6D);
        hitAll(player, behind, power(player, BOOST, BOOST_WAVE), null);
        if (beta(player, BOOST)) behind.forEach(e -> CrowdControl.apply(e, CrowdControl.Type.STUN, 30));
        else if (grade >= 2) behind.forEach(CrowdControl::stagger);
        burst(player, ParticleTypes.EXPLOSION, back.add(0, 0.6D, 0), 3, 0.7D, 0.0D);
        burst(player, ParticleTypes.CLOUD, back.add(0, 0.4D, 0), 20, 0.8D, 0.1D);
        state.armorUntil = Math.max(state.armorUntil, now + 40);
        leap(player, look.scale(grade >= 3 ? 1.5D : 1.05D).add(0, 0.9D, 0), 13, () -> {
            Vec3 center = player.position().add(WeaponCombat.flatLook(player));
            List<LivingEntity> targets = around(player, center, BOOST_RADIUS);
            double power = power(player, BOOST, BOOST_POWER);
            // α：止まっている敵や遅くなっている敵には、もっと強く当たる
            for (LivingEntity e : targets) hitAll(player, List.of(e), alpha(player, BOOST) && HammerSkills.slowed(e) ? power * BOOST_CHASE : power, null);
            if (grade(player, BOOST) >= 4) targets.forEach(CrowdControl::stagger);
            slamFx(player, center, BOOST_RADIUS);
        });
        hammerLeap(player, 13);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.3F);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.6F);
    }

    private static void slamFx(ServerPlayer player, Vec3 center, double radius) {
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.4D, 0), 4, radius * 0.35D, 0.0D);
        ring(player, ParticleTypes.CLOUD, center, radius - 0.4D, 0.2D);
        hammerLand(player);
        sound(player, SoundEvents.GENERIC_EXPLODE, 0.9F);
        sound(player, SoundEvents.ANVIL_LAND, 0.6F);
    }

    // グランドストライク：跳んで叩きつけ、まわりの地面を盛り上げる
    private static void strike(ServerPlayer player, WeaponStates.State state) {
        boolean wide = alpha(player, STRIKE), fast = beta(player, STRIKE);
        cooldown(player, STRIKE, at(player, STRIKE, STRIKE_COOLDOWN) - (fast ? STRIKE_FASTER : 0));
        leap(player, WeaponCombat.flatLook(player).scale(0.2D).add(0, 0.8D, 0), 9, () -> {
            Vec3 center = player.position();
            int grade = grade(player, STRIKE);
            hitAll(player, around(player, center, STRIKE_RADIUS), power(player, STRIKE, at(player, STRIKE, STRIKE_SLAM)), null);
            slamFx(player, center, STRIKE_RADIUS);
            double radius = STRIKE_ROCK_RADIUS + (wide ? STRIKE_WIDER : 0.0D);
            lasting(player, 4, () -> {
                List<LivingEntity> targets = around(player, center, radius);
                hitAll(player, targets, power(player, STRIKE, at(player, STRIKE, STRIKE_ROCK)), null);
                for (LivingEntity e : targets) {
                    if (grade >= 2) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, grade >= 4 ? 2 : 0));
                    if (grade >= 3) CrowdControl.stagger(e);
                    if (fast) WeaponCombat.expose(e, 200);
                }
                rocks(player, state, center, radius);
            });
        });
        hammerLeap(player, 9);
        burst(player, ParticleTypes.CLOUD, player.position(), 12, 0.4D, 0.1D);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.6F);
    }

    // 地面から突き出した岩（見た目だけ。1.5秒で消える）
    private static void rocks(ServerPlayer player, WeaponStates.State state, Vec3 center, double radius) {
        BlockState ground = player.level().getBlockState(BlockPos.containing(center.add(0, -0.5D, 0)));
        Item block = ground.getBlock().asItem() == Items.AIR ? Items.COBBLED_DEEPSLATE : ground.getBlock().asItem();
        List<Entity> rocks = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Vec3 p = center.add(Vec3.directionFromRotation(0, i * 30).scale(radius * (i % 2 == 0 ? 0.85D : 0.55D)));
            rocks.add(display(player, new ItemStack(block), p.add(0, 0.3D, 0), 0.8F, 1.1F + i % 3 * 0.4F));
            burst(player, new BlockParticleOption(ParticleTypes.BLOCK, ground), p.add(0, 0.4D, 0), 10, 0.3D, 0.2D);
        }
        state.fx.addAll(rocks);
        sound(player, center, SoundEvents.STONE_BREAK, 1.0F, 0.5F);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 0.7F);
        lasting(player, 30, () -> {
            rocks.forEach(Entity::discard);
            state.fx.removeAll(rocks);
        });
    }

    // ---------- アンカーダイブ：玉を当てた敵のところへ飛び込み、振り回す ----------

    private static void anchor(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, ANCHOR, ANCHOR_COOLDOWN);
        state.anchor = null;
        state.shots.add(HammerSkills.ball(player, 1.6D, at(player, ANCHOR, ANCHOR_RANGE)).onHit(e -> {
            state.anchor = e;
            state.anchorUntil = now(player) + ANCHOR_WINDOW;
            for (int i = 0; i < ANCHOR_HITS; i++) {
                later(player, i * 3, () -> {
                    if (!e.isAlive()) return;
                    hitAll(player, List.of(e), power(player, ANCHOR, ANCHOR_BALL), null);
                    burst(player, ParticleTypes.CRIT, e.position().add(0, e.getBbHeight() / 2, 0), 6, 0.3D, 0.2D);
                    sound(player, e.position(), SoundEvents.ANVIL_PLACE, 0.35F, 1.6F);
                });
            }
            sound(player, e.position(), SoundEvents.CHAIN_PLACE, 1.0F, 0.7F);
        }));
    }

    // もう一度押したとき。クールタイム中でも出せる
    static boolean dive(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill != ANCHOR || state.anchor == null || state.holding != -1 || state.onLand != null) return false;
        LivingEntity target = state.anchor;
        state.anchor = null;
        state.armorUntil = Math.max(state.armorUntil, now(player) + 15);
        state.noFallUntil = Math.max(state.noFallUntil, now(player) + 60);
        for (int i = 0; i < 6; i++) later(player, i, () -> {
            Vec3 to = target.position().subtract(player.position());
            double far = to.length();
            push(player, far < 2.4D ? Vec3.ZERO : to.normalize().scale(Math.min(3.0D, far * 0.4D)));
            burst(player, ParticleTypes.CLOUD, player.position().add(0, 0.8D, 0), 3, 0.2D, 0.02D);
        });
        later(player, 7, () -> {
            boolean wide = alpha(player, ANCHOR);
            double radius = wide ? ANCHOR_WIDE : 2.8D;
            push(player, Vec3.ZERO);
            hitAll(player, around(player, player.position(), radius), power(player, ANCHOR, at(player, ANCHOR, ANCHOR_POWER) * (wide ? ANCHOR_MORE : 1.0D)), null);
            for (int a = 0; a < 6; a++) burst(player, ParticleTypes.SWEEP_ATTACK, player.position().add(Vec3.directionFromRotation(0, a * 60).scale(radius * 0.7D)).add(0, 1, 0), 1, 0.0D, 0.0D);
            turn(player, 2, 14);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.6F);
            sound(player, SoundEvents.ANVIL_LAND, 0.8F);
        });
        sound(player, SoundEvents.CHAIN_BREAK, 0.8F);
        return true;
    }

    // ---------- 遠くに届くスキル ----------

    // ストームウォール：ゆっくり前に進む竜巻
    private static void wall(ServerPlayer player) {
        cooldown(player, WALL, WALL_COOLDOWN);
        int count = at(player, WALL, WALL_COUNT), hits = alpha(player, WALL) ? WALL_LONG : WALL_HITS;
        boolean strong = beta(player, WALL);
        double radius = at(player, WALL, WALL_RADIUS), gap = at(player, WALL, WALL_GAP);
        Vec3 look = WeaponCombat.flatLook(player), side = new Vec3(-look.z, 0, look.x);
        Set<Integer> stopped = new HashSet<>();
        for (int k = 0; k < count; k++) {
            Vec3 from = player.position().add(look.scale(2.5D)).add(side.scale((k - (count - 1) / 2.0D) * gap));
            for (int i = 0; i < hits; i++) {
                Vec3 at = from.add(look.scale(i * WALL_SPEED));
                lasting(player, 4 + i * 10, () -> {
                    Vec3 pos = ground(player, at);
                    List<LivingEntity> targets = around(player, pos, radius);
                    hitAll(player, targets, power(player, WALL, strong ? WALL_STRONG : WALL_POWER), null);
                    // 最初に当たったときだけ、ひるむ（ずっと動けなくならないように）
                    if (!strong) for (LivingEntity e : targets) {
                        if (!stopped.add(e.getId())) continue;
                        if (grade(player, WALL) >= 3) CrowdControl.apply(e, CrowdControl.Type.STUN, 20);
                        else CrowdControl.stagger(e);
                    }
                });
                for (int t = 0; t < 10; t += 2) {
                    int n = i * 10 + t;
                    Vec3 step = from.add(look.scale(n * WALL_SPEED / 10.0D));
                    lasting(player, 4 + n, () -> whirl(player, ground(player, step), radius, n));
                }
            }
        }
        swing(player);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 0.7F);
    }

    // 坂や段差に合わせて、地面の高さに直す
    private static Vec3 ground(ServerPlayer player, Vec3 pos) {
        return clip(player, pos.add(0, 1.6D, 0), pos.add(0, -4.0D, 0));
    }

    // 砂をまき上げる竜巻。上にいくほど広がる
    private static void whirl(ServerPlayer player, Vec3 pos, double radius, int n) {
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (int i = 0; i < 7; i++) {
            Vec3 p = pos.add(Vec3.directionFromRotation(0, n * 32 + i * 75).scale(radius * (0.35D + i * 0.1D))).add(0, i * 0.45D, 0);
            burst(player, ParticleTypes.CLOUD, p, 1, 0.05D, 0.0D);
            burst(player, sand, p, 2, 0.1D, 0.05D);
        }
    }

    private static int snipeLevels(ServerPlayer player) {
        return Math.min(2, grade(player, SNIPE) - 1);
    }

    private static int snipeStep(ServerPlayer player) {
        return alpha(player, SNIPE) ? SNIPE_FAST_STEP : SNIPE_STEP;
    }

    // ヘヴィスナイプ：とても強い玉を、1体に当てる
    private static void snipe(ServerPlayer player, WeaponStates.State state, int level) {
        cooldown(player, SNIPE, at(player, SNIPE, SNIPE_COOLDOWN));
        double power = power(player, SNIPE, SNIPE_POWER[level] * (beta(player, SNIPE) ? SNIPE_MORE : 1.0D));
        state.shots.add(HammerSkills.ball(player, 2.6D, 34.0D).onHit(e -> {
            hitAll(player, List.of(e), power, null);
            if (level == 2) CrowdControl.stagger(e);
        }).onEnd(p -> {
            burst(player, ParticleTypes.EXPLOSION, p, 2 + level * 2, 0.5D, 0.0D);
            burst(player, ParticleTypes.CRIT, p, 25, 0.4D, 0.5D);
            sound(player, p, SoundEvents.GENERIC_EXPLODE, 1.2F, 0.8F);
            sound(player, p, SoundEvents.ANVIL_LAND, 0.8F, 0.5F);
        }));
        push(player, player.getDeltaMovement().add(WeaponCombat.flatLook(player).scale(-0.35D)));
        burst(player, ParticleTypes.CLOUD, player.getEyePosition().add(player.getLookAngle()), 14, 0.2D, 0.1D);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.5F - level * 0.2F);
    }

    // ファストドロウ：すぐに玉を撃ち、当てた敵を挑発する
    private static void draw(ServerPlayer player, WeaponStates.State state, long now) {
        boolean longer = beta(player, DRAW);
        cooldown(player, DRAW, DRAW_COOLDOWN);
        if (grade(player, DRAW) >= 3) state.drawUntil = now + at(player, DRAW, DRAW_GUARD_TICKS);
        double power = power(player, DRAW, longer ? DRAW_MORE : DRAW_POWER);
        state.shots.add(HammerSkills.ball(player, 2.4D, 24.0D).onHit(e -> {
            hitAll(player, List.of(e), power, null);
            CrowdControl.taunt(player, e, longer ? 160 : 100);
            CrowdControl.stagger(e);
            WeaponCombat.dull(e, at(player, DRAW, DRAW_DULL));
            burst(player, ParticleTypes.EXPLOSION, e.position().add(0, e.getBbHeight() / 2, 0), 1, 0.0D, 0.0D);
            sound(player, e.position(), SoundEvents.ANVIL_LAND, 0.6F, 1.2F);
        }));
    }
}
