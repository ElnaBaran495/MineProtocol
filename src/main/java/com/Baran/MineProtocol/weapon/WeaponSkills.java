package com.Baran.MineProtocol.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

// 武器種ごとのスキルへの振り分けと、毎ティックの共通処理（サーバー側）
public class WeaponSkills {

    public static WeaponKind held(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem w ? w.kind() : null;
    }

    // slot はキーの番号（0〜3）。置いてあるスキルの番号に直してから使う
    public static void press(ServerPlayer player, int slot) {
        WeaponKind kind = held(player);
        WeaponStates.State state = WeaponStates.get(player);
        if (kind == null || state.kind != kind) return;
        int skill = SkillGrades.slot(player, kind, slot);
        SkillWait.cast(player, state, skill, () -> press(player, state, kind, skill));
    }

    private static void press(ServerPlayer player, WeaponStates.State state, WeaponKind kind, int skill) {
        if (kind == WeaponKind.SWORD) {
            SwordSkills.press(player, skill);
            return;
        }
        // グラビティドライブの2回目は、クールタイム中でも出せる
        if (kind == WeaponKind.HAMMER && skill == 3 && HammerSkills.smash(player, state)) return;
        // デスペラードαの追撃も、クールタイム中に出せる
        if (kind == WeaponKind.AXE && skill == 3 && AxeSkills.again(player, state)) return;
        // アンカーダイブの飛び込みも、クールタイム中に出せる
        if (kind == WeaponKind.HAMMER && HammerMoreSkills.dive(player, state, skill)) return;
        // ラーヴァインパクトの2回目と3回目も同じ
        if (kind == WeaponKind.AXE && AxeMoreSkills.again(player, state, skill)) return;
        // オーディアグレスの2回目と、演奏中のタイミング押しも同じ
        if (kind == WeaponKind.GUITAR && GuitarSkills.again(player, state, skill)) return;
        // ほかのスキルの途中（ためている間、跳んでいる間）は出せない
        if (!state.ready(kind, skill, SkillTools.now(player)) || state.holding != -1 || state.onLand != null && kind != WeaponKind.SPEAR) return;
        int cost = kind.cost(skill, SkillTools.grade(player, skill), SkillTools.branch(player, skill));
        if (kind == WeaponKind.HAMMER && !HammerSkills.spend(player, state, skill, HammerMoreSkills.cost(player, state, cost))) return;
        if (kind == WeaponKind.STAFF && cost > 0) {
            if (state.ep < cost) {
                player.displayClientMessage(Component.translatable("weapon.mineprotocol.no_ep"), true);
                player.playNotifySound(SoundEvents.DISPENSER_FAIL, player.getSoundSource(), 0.8F, 1.2F);
                return;
            }
            StaffSkills.addEp(player, state, -cost);
        }
        switch (kind) {
            case AXE -> {
                AxeMoreSkills.ignite(player, state, skill);
                if (skill >= WeaponKind.EXTRA) AxeMoreSkills.press(player, state, skill);
                else AxeSkills.press(player, state, skill);
            }
            case BOW -> BowSkills.press(player, state, skill);
            case STAFF -> {
                if (skill >= WeaponKind.EXTRA) StaffMoreSkills.press(player, state, skill);
                else StaffSkills.press(player, state, skill);
                StaffMoreSkills.follow(player, state, skill);
            }
            case HAMMER -> {
                if (skill >= WeaponKind.EXTRA) {
                    player.stopUsingItem();
                    HammerMoreSkills.press(player, state, skill);
                } else HammerSkills.press(player, state, skill);
            }
            case SPEAR -> {
                SpearMoreSkills.begin(player, state, skill);
                if (skill >= WeaponKind.EXTRA) SpearMoreSkills.press(player, state, skill);
                else SpearSkills.press(player, state, skill);
            }
            case GUITAR -> GuitarSkills.press(player, state, skill);
            default -> {
            }
        }
    }

    public static void release(ServerPlayer player, int slot) {
        WeaponKind kind = held(player);
        WeaponStates.State state = WeaponStates.get(player);
        if (kind == null || state.kind != kind) return;
        int skill = SkillGrades.slot(player, kind, slot);
        SkillWait.cast(player, state, skill, () -> release(player, state, kind, skill));
    }

    private static void release(ServerPlayer player, WeaponStates.State state, WeaponKind kind, int skill) {
        switch (kind) {
            case SWORD -> SwordSkills.release(player, skill);
            case AXE -> {
                AxeSkills.release(player, state, skill);
                AxeMoreSkills.release(player, state, skill);
            }
            case BOW -> BowSkills.release(player, state, skill);
            case STAFF -> StaffMoreSkills.release(player, state, skill);
            case HAMMER -> {
                HammerSkills.release(player, state, skill);
                HammerMoreSkills.release(player, state, skill);
            }
            case SPEAR -> SpearMoreSkills.release(player, state, skill);
            case GUITAR -> GuitarSkills.release(player, state, skill);
            default -> {
            }
        }
    }

    // 弓・杖・ギターの左クリック
    public static void primary(ServerPlayer player) {
        WeaponStates.State state = WeaponStates.get(player);
        WeaponKind kind = held(player);
        SkillWait.cast(player, state, SkillWait.NONE, () -> {
            if (kind == WeaponKind.STAFF) StaffSkills.primary(player, state);
            if (kind == WeaponKind.GUITAR) GuitarSkills.primary(player, state);
        });
        if (kind == WeaponKind.BOW && state.holding == -1 && !player.isUsingItem()) player.startUsingItem(InteractionHand.MAIN_HAND);
    }

    // ギターの左クリックの長押し
    public static void hold(ServerPlayer player) {
        if (held(player) == WeaponKind.GUITAR) GuitarSkills.hold(player, WeaponStates.get(player));
    }

    // 左クリックで武器を振った音（当たらなくても出る）
    public static void swingSound(ServerPlayer player) {
        WeaponKind kind = held(player);
        if (kind == null || kind.ranged()) return;
        if (kind == WeaponKind.AXE) AxeSkills.airSwing(player, WeaponStates.get(player));
        if (kind == WeaponKind.HAMMER) HammerSkills.airSwing(player, WeaponStates.get(player));
        float r = player.getRandom().nextFloat() * 0.15F;
        switch (kind) {
            case SWORD -> SkillTools.sound(player, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.15F + r);
            case AXE -> SkillTools.sound(player, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.5F + r);
            case HAMMER -> {
                SkillTools.sound(player, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.5F + r);
                SkillTools.sound(player, player.position(), SoundEvents.RAVAGER_STEP, 0.7F, 0.7F + r);
            }
            case SPEAR -> SkillTools.sound(player, player.position(), SoundEvents.TRIDENT_THROW, 0.5F, 1.4F + r);
            default -> {
            }
        }
    }

    // 左クリックで当たった音
    private static void hitSound(ServerPlayer player, WeaponKind kind, Entity target) {
        switch (kind) {
            case SWORD -> SkillTools.sound(player, target.position(), SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.2F);
            case AXE -> SkillTools.sound(player, target.position(), SoundEvents.AXE_STRIP, 0.8F, 1.2F);
            case SPEAR -> SkillTools.sound(player, target.position(), SoundEvents.TRIDENT_HIT, 0.7F, 1.4F);
            default -> {
            }
        }
    }

    // ---------- 左クリックの連続攻撃 ----------

    // 次が何段目か。間があくと1段目に戻る
    static int nextStep(ServerPlayer player, WeaponStates.State state) {
        long now = SkillTools.now(player);
        int step = now - state.chainAt > 30 + player.getCurrentItemAttackStrengthDelay() ? 0 : state.chain;
        state.chainAt = now;
        return step;
    }

    public static void melee(ServerPlayer player, WeaponStates.State state, WeaponKind kind, Entity target) {
        state.meleeMult = 1.0F;
        if (kind.ranged()) return;
        if (kind == WeaponKind.HAMMER) {
            if (!HammerSkills.startSwing(player, state)) return;
        } else if (player.getAttackStrengthScale(0.5F) < 0.8F) return;
        hitSound(player, kind, target);
        if (kind == WeaponKind.SWORD) {
            SwordSkills.normal(player, state, target);
            return;
        }
        // 速い武器でも、前の攻撃の無敵時間に消されないようにする
        target.invulnerableTime = 0;
        int step = nextStep(player, state);
        switch (kind) {
            case AXE -> state.meleeMult = AxeSkills.normal(player, state, target, step);
            case HAMMER -> {
                state.chain = (step + 1) % HammerSkills.SWING_POWER.length;
                // 持ち替えた直後でも1発目から全力で当たるように、バニラが減らしたぶんを戻す
                float scale = player.getAttackStrengthScale(0.5F);
                state.meleeMult = (float) HammerSkills.SWING_POWER[step] / (0.2F + scale * scale * 0.8F);
                HammerSkills.smashAround(player, target, step);
            }
            case SPEAR -> {
                state.chain = (step + 1) % 4;
                state.meleeMult = (float) SpearSkills.CHAIN_POWER[step];
                // 2段目は2回斬る
                if (step == 1 && target instanceof LivingEntity living) {
                    SkillTools.later(player, 4, () -> {
                        if (living.isAlive() && living.distanceToSqr(player) < 49.0D) WeaponCombat.hit(player, living, SpearSkills.CHAIN_POWER[1]);
                        SkillTools.motion(player, Motions.SPEAR_SWEEP, 8);
                    });
                }
            }
            default -> {
            }
        }
    }

    // ---------- 毎ティック ----------

    public static void tick(ServerPlayer player, WeaponStates.State state) {
        long now = SkillTools.now(player);
        state.move = player.position().subtract(state.lastPos);
        state.lastPos = player.position();
        if (!player.isAlive() || player.isSpectator()) {
            if (state.kind == null) return;
            reset(state);
            state.kind = state.inHand = null;
            state.dirty = true;
            HammerSkills.balls(player, state);
            SkillTools.clearAreas(player);
            return;
        }
        WeaponKind held = held(player);
        if (held != state.inHand) {
            interrupt(state);
            // 別の武器種に持ち替えたときだけ、ロックボディは解ける（ハンマーの中で時間切れを調べているため）
            if (held != null && held != state.kind) {
                state.rockUntil = 0;
                state.kind = held;
            }
            state.inHand = held;
            state.dirty = true;
        }
        if (held != null) state.gear.put(held, new WeaponStates.Gear(player.getMainHandItem(), player.getAttributeValue(Attributes.ATTACK_DAMAGE)));
        WeaponKind kind = state.kind;
        if (kind == null) return;

        if (!state.tasks.isEmpty()) {
            List<WeaponStates.Task> due = new ArrayList<>();
            state.tasks.removeIf(t -> t.at() <= now && due.add(t));
            due.forEach(t -> as(state, t.kind(), () -> SkillWait.cast(player, state, t.cast(), t.run())));
        }
        if (!state.shots.isEmpty()) {
            for (WeaponShot shot : List.copyOf(state.shots)) as(state, shot.kind == null ? kind : shot.kind, () -> SkillWait.cast(player, state, Math.max(SkillWait.NONE, shot.cast), () -> {
                if (shot.tick(player)) state.shots.remove(shot);
            }));
        }
        // 杖のまわりに浮いている物は、ほかの武器に持ち替えても動かす
        if (kind != WeaponKind.STAFF) as(state, WeaponKind.STAFF, () -> StaffMoreSkills.floating(player, state, now));
        HammerSkills.balls(player, state);
        // 置いてあるアンプも同じ
        as(state, WeaponKind.GUITAR, () -> GuitarSkills.floating(player, state, now));
        if (state.onLand != null) SkillWait.cast(player, state, state.landKey < 0 ? SkillWait.NONE : state.landKey % 100, () -> landing(player, state, now));
        UltSkills.tick(player, state, now);
        // 押し続けているスキルの処理は、ここで動く
        SkillWait.cast(player, state, state.holding, () -> tick(player, state, kind, now));
    }

    private static void tick(ServerPlayer player, WeaponStates.State state, WeaponKind kind, long now) {
        switch (kind) {
            case AXE -> {
                AxeSkills.tick(player, state, now);
                AxeMoreSkills.tick(player, state, now);
            }
            case BOW -> BowSkills.tick(player, state, now);
            case STAFF -> {
                StaffSkills.tick(player, state, now);
                StaffMoreSkills.tick(player, state, now);
            }
            case HAMMER -> {
                HammerSkills.tick(player, state, now);
                HammerMoreSkills.tick(player, state, now);
            }
            case SPEAR -> {
                SpearSkills.tick(player, state, now);
                SpearMoreSkills.tick(player, state, now);
            }
            case GUITAR -> GuitarSkills.tick(player, state, now);
            default -> {
            }
        }
    }

    // スキルの段階やプラグは state.kind で調べるので、使ったときの武器種に戻してから実行する
    private static void as(WeaponStates.State state, WeaponKind kind, Runnable run) {
        WeaponKind now = state.kind;
        state.kind = kind;
        try {
            run.run();
        } finally {
            for (WeaponShot shot : state.shots) if (shot.kind == null) shot.kind = kind;
            state.kind = now;
        }
    }

    private static void landing(ServerPlayer player, WeaponStates.State state, long now) {
        long t = now - state.leapStart;
        player.fallDistance = 0;
        if (state.diveAt > 0 && t == state.diveAt) SkillTools.push(player, new Vec3(player.getDeltaMovement().x * 0.5D, -1.7D, player.getDeltaMovement().z * 0.5D));
        if (t <= 3 || !player.onGround() && !player.isInWater() && t < 60) return;
        Runnable land = state.onLand;
        state.onLand = null;
        state.noFallUntil = now + 10;
        land.run();
    }

    // 持ち替えたとき：ためている途中や連続攻撃の途中の技だけを止める。バフとエリアは残す
    private static void interrupt(WeaponStates.State state) {
        state.tasks.removeIf(t -> !t.lasting());
        state.holding = -1;
        state.onLand = null;
        state.rootUntil = 0;
        state.link = null;
        state.anchor = null;
        state.chain = 0;
        state.meleeMult = 1.0F;
        state.sunUntil = state.sunFollowUntil = 0;
        state.lavaUntil = 0;
        state.followUntil = 0;
        state.songUntil = 0;
        state.musicUntil = 0;
        state.bindUntil = 0;
        state.thrown = false;
        state.skillDraw = false;
        state.primaryQueued = false;
    }

    // 倒れたとき：バフもエリアも全部止める（クールタイムとゲージは残る）
    public static void reset(WeaponStates.State state) {
        state.tasks.clear();
        state.busyUntil.clear();
        state.shots.forEach(WeaponShot::remove);
        state.shots.clear();
        state.fx.forEach(Entity::discard);
        state.fx.clear();
        state.holding = -1;
        state.onLand = null;
        state.rootUntil = 0;
        state.link = null;
        state.chain = 0;
        state.meleeMult = 1.0F;
        state.armorUntil = 0;
        state.warCryUntil = 0;
        state.stampedeUntil = state.hunterUntil = state.sagittariusUntil = 0;
        state.quickUntil = 0;
        state.sphereUntil = state.bulletUntil = 0;
        state.cureUntil = state.cureGuardUntil = state.overUntil = state.drawUntil = 0;
        state.anchor = null;
        state.zoneUntil = state.triggerUntil = state.countUntil = state.readyUntil = 0;
        state.sphere = null;
        // アンプは上で消えている。倒れるとヒートゲージもなくなる
        state.amp = null;
        state.ampUntil = 0;
        state.heat = 0;
        state.spiritUntil = 0;
        state.audioUntil = state.songUntil = 0;
        state.bindUntil = state.chargeHeatUntil = 0;
        state.crystals.clear();
        state.mines.clear();
        state.sunUntil = state.sunFollowUntil = 0;
        state.tauntUntil = state.tauntEnd = 0;
        state.fortressUntil = 0;
        state.regenUntil = 0;
        state.softUntil = 0;
        state.burnUntil = state.bloodUntil = 0;
        state.igniteUntil = 0;
        state.igniteSkill = -1;
        state.lavaUntil = 0;
        state.fierceUntil = 0;
        state.tornadoUntil = 0;
        state.steadyUntil = 0;
        state.epRegenUntil = 0;
        state.guardPowerUntil = 0;
        state.followUntil = 0;
        state.toughUntil = 0;
        state.rampartCount = 0;
        state.glitterUntil = 0;
        state.glitterShare = false;
        state.concentrateUntil = 0;
        state.rockUntil = 0;
        state.thrown = false;
        state.ballOut = false;
        state.skillDraw = false;
        state.primaryQueued = false;
    }
}
