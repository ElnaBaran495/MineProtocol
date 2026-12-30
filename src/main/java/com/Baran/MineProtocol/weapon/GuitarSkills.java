package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// ギターのスキル（サーバー側）。攻撃や回復は、置いたアンプからも出る。数値の調整はこのファイルの上のほうだけでできる
public class GuitarSkills {

    public static final float MAX_HEAT = 100.0F;
    private static final int HEAT_KEEP = 2400;            // この時間（120秒）ゲージが増えないと、0に戻る
    // ハイスピリット：威力と回復が上がり、アンプの範囲も広がる
    private static final int SPIRIT_TICKS = 1200, SPIRIT_TICKS_G3 = 1600;
    private static final double SPIRIT_POWER = 1.3D, SPIRIT_WIDER = 1.0D;

    // 左クリック：ソウルコンボ。3段目までは近くの敵、4段目は遠くまで届く音の弾
    private static final double[] COMBO_POWER = {0.3D, 0.3D, 0.4D, 0.8D}, COMBO_AMP = {0.4D, 0.4D, 0.5D, 0.7D};
    private static final int[] COMBO_GAP = {8, 8, 9, 13};
    private static final int COMBO_RESET = 40, SMASH_TICKS = 10;   // 殴ったあと、構えに戻るまでの時間
    private static final double SHOT_RANGE = 18.0D;
    // 長押し：まわりへの音の波
    private static final double STRUM_POWER = 0.6D, STRUM_AMP = 0.7D, STRUM_RADIUS = 3.0D;
    public static final int STRUM_GAP = 22;
    // 右クリック：アンプ。長押しすると、置く場所をねらえる
    public static final int AIM_TICKS = 8;
    public static final double AMP_RANGE = 16.0D, AMP_RADIUS = 3.0D, AMP_RADIUS_G2 = 4.0D;
    private static final int AMP_TICKS = 600, AMP_TICKS_G3 = 1200, AMP_COOLDOWN = 20;
    private static final double AMP_DROP_POWER = 0.8D;    // G2：置いたときのダメージ
    private static final float AMP_SIZE = 0.7F;    // アンプの高さ（ブロック）
    // アンプの効果が当たったときに、たまるゲージ
    static final float HEAT_COMBO = 1.2F, HEAT_STRUM = 1.6F, HEAT_SKILL = 6.0F, HEAT_BEAT = 1.5F;

    // 配列は {G1, G2, G3, G4} の値
    private static final int BREAKDOWN = 0, AUDIO = 1, REVERB = 2, BRAVE = 3;
    private static final double[] BREAK_FIRST = {0.9D, 1.1D, 1.1D, 1.1D}, BREAK_SECOND = {1.4D, 1.7D, 1.7D, 1.7D};
    private static final int[] BREAK_COOLDOWN = {300, 300, 300, 260};
    private static final double BREAK_AMP = 0.7D, BREAK_CHARGED = 2.5D, BREAK_CHARGED_MORE = 3.2D;
    private static final int BREAK_WAIT = 9, BREAK_CHARGE = 20;
    private static final float BREAK_HEAT = 10.0F;
    private static final double[] AUDIO_POWER = {1.5D, 1.5D, 1.8D, 1.8D}, AUDIO_ZONE = {0.35D, 0.35D, 0.45D, 0.45D}, AUDIO_RADIUS = {5.0D, 5.0D, 5.0D, 6.5D};
    private static final int[] AUDIO_COOLDOWN = {300, 240, 240, 240}, AUDIO_ZONE_COOLDOWN = {500, 440, 440, 440};
    private static final int AUDIO_AGAIN = 160, AUDIO_SECONDS = 10;
    private static final int[] REVERB_COOLDOWN = {340, 340, 280, 280};
    private static final int REVERB_FASTER = 60;
    private static final int[] REVERB_CHARGE = {12, 28};
    private static final float REVERB_WAVE = 4.0F, REVERB_ZONE = 2.0F;
    private static final float[] REVERB_LEVEL = {1.0F, 1.35F, 1.7F};
    private static final double REVERB_RANGE = 18.0D, REVERB_RADIUS = 4.0D, REVERB_WIDER = 2.0D, REVERB_NARROW = 1.5D;
    private static final int[] BRAVE_COOLDOWN = {560, 500, 500, 500};
    private static final float[] BRAVE_RATE = {0.10F, 0.10F, 0.15F, 0.15F};
    private static final double[] BRAVE_RADIUS = {5.0D, 5.0D, 5.0D, 7.0D};
    private static final int BRAVE_TICKS = 300, BRAVE_LONGER = 100;
    private static final double BRAVE_HIT = 0.3D;
    // 演奏：4回鳴らす。1回につき1度だけ、キーを押すと効果が1秒のびる
    static final int BEATS = 4, BEAT_GAP = 12, BEAT_BONUS = 20;

    // 必殺技：カデンツァ
    private static final double[] CADENZA_POWER = {1.0D, 1.3D, 2.2D}, CADENZA_AMP = {1.0D, 1.3D, 2.2D}, CADENZA_RADIUS = {5.0D, 6.0D, 8.0D};
    private static final float[] CADENZA_HEAL = {0.0F, 0.15F, 0.25F};
    private static final int[] CADENZA_AT = GuitarMusic.CADENZA_HITS;
    private static final int CADENZA_TICKS = 600;
    private static final float CADENZA_UP = 0.15F, CADENZA_GUARD = 0.10F;

    // ---------- アンプ ----------

    // used は右クリックを押していた時間。短ければ足元のすぐ前に置く
    public static void place(ServerPlayer player, WeaponStates.State state, int used) {
        if (!startRight(player, AMP_COOLDOWN)) return;
        Vec3 pos;
        if (used >= AIM_TICKS) {
            pos = aim(player, AMP_RANGE);
        } else {
            Vec3 front = clip(player, player.getEyePosition(), player.getEyePosition().add(WeaponCombat.flatLook(player).scale(1.6D)));
            pos = clip(player, front, front.add(0, -6.0D, 0));
        }
        placeAt(player, state, pos);
        if (base(player, 1) >= 2) ampHit(player, state, AMP_DROP_POWER, HEAT_COMBO, null);
        strum(player);
    }

    // ねらった場所にアンプを置く（右クリックと、アンプを置くスキル）
    static void placeAt(ServerPlayer player, WeaponStates.State state, Vec3 pos) {
        removeAmp(state);
        state.ampPos = pos;
        state.ampUntil = now(player) + (base(player, 1) >= 3 ? AMP_TICKS_G3 : AMP_TICKS);
        state.amp = display(player, new ItemStack(MineProtocolItems.GUITAR_AMP.get()), pos.add(0, AMP_SIZE / 2.0D, 0), AMP_SIZE, AMP_SIZE, player.getYRot());
        state.fx.add(state.amp);
        burst(player, ParticleTypes.CLOUD, pos.add(0, 0.2D, 0), 12, 0.4D, 0.05D);
        notes(player, pos.add(0, 0.9D, 0), 5, 0.4D);
        sound(player, pos, SoundEvents.WOOD_PLACE, 1.0F, 0.7F);
        chord(player, pos, SoundEvents.NOTE_BLOCK_BIT.value(), 0.5F, 0, 12);
    }

    static void removeAmp(WeaponStates.State state) {
        if (state.amp != null) {
            state.amp.discard();
            state.fx.remove(state.amp);
        }
        state.amp = null;
        state.ampUntil = 0;
    }

    static boolean spirit(ServerPlayer player, WeaponStates.State state) {
        return now(player) < state.spiritUntil;
    }

    // ハイスピリットの間の、威力と回復の倍率
    static double boost(ServerPlayer player, WeaponStates.State state) {
        return spirit(player, state) ? SPIRIT_POWER : 1.0D;
    }

    private static double ampRadius(ServerPlayer player, WeaponStates.State state) {
        return (base(player, 0) >= 2 ? AMP_RADIUS_G2 : AMP_RADIUS) + (spirit(player, state) ? SPIRIT_WIDER : 0.0D);
    }

    // アンプのまわりの敵に当てる
    static void ampHit(ServerPlayer player, WeaponStates.State state, double power, float heat, String quest) {
        if (state.amp == null) return;
        double radius = ampRadius(player, state);
        List<LivingEntity> targets = around(player, state.ampPos, radius);
        hitAll(player, targets, power * boost(player, state), quest);
        if (!targets.isEmpty()) addHeat(player, state, heat);
        wave(player, state.ampPos, radius);
    }

    static void addHeat(ServerPlayer player, WeaponStates.State state, float amount) {
        // ハイスピリットの間は増えない
        if (spirit(player, state)) return;
        boolean full = state.heat >= MAX_HEAT;
        // スピリットチャージの間は、たまるのが速い
        state.heat = Math.min(MAX_HEAT, state.heat + amount * (now(player) < state.chargeHeatUntil ? GuitarMoreSkills.CHARGE_RATE : 1.0F));
        state.heatAt = now(player);
        state.gaugeDirty = true;
        if (!full && state.heat >= MAX_HEAT) {
            chord(player, player.position(), SoundEvents.NOTE_BLOCK_PLING.value(), 0.8F, 12, 19, 24);
            notes(player, player.position().add(0, 2.2D, 0), 8, 0.4D);
        }
    }

    // 毎ティック。ほかの武器に持ち替えても、アンプとハイスピリットは続く
    public static void floating(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.amp != null) {
            if (now >= state.ampUntil || state.amp.isRemoved() || state.amp.level() != player.level()) {
                if (state.amp.level() == player.level()) burst(player, ParticleTypes.CLOUD, state.ampPos.add(0, 0.6D, 0), 10, 0.3D, 0.03D);
                removeAmp(state);
            } else if (now % 30 == 0) notes(player, state.ampPos.add(0, 0.9D, 0), 1, 0.3D);
        }
        if (now < state.spiritUntil) {
            if (now % 5 == 0) burst(player, ParticleTypes.FLAME, player.position().add(0, 0.8D, 0), 2, 0.35D, 0.01D);
            if (now % 15 == 0) notes(player, player.position().add(0, 2.1D, 0), 1, 0.4D);
            state.gaugeDirty = true;
        } else if (state.spiritUntil != 0) {
            state.spiritUntil = 0;
            state.heat = 0;
            state.dirty = true;
            sound(player, SoundEvents.FIRE_EXTINGUISH, 1.4F);
        }
        if (state.heat > 0 && state.spiritUntil == 0 && now - state.heatAt > HEAT_KEEP) {
            state.heat = 0;
            state.dirty = true;
        }
    }

    // ---------- 左クリック ----------

    public static void primary(ServerPlayer player, WeaponStates.State state) {
        long now = now(player);
        if (player.isUsingItem() || state.holding != -1) return;
        if (now < state.primaryReady) {
            // 少し早く押しても、次の1回として予約しておく
            if (state.primaryQueued) return;
            state.primaryQueued = true;
            later(player, (int) (state.primaryReady - now), () -> {
                state.primaryQueued = false;
                primary(player, state);
            });
            return;
        }
        int step = now - state.chainAt > COMBO_RESET ? 0 : state.chain;
        // 間があいたら、曲も最初の小節から
        if (now - state.chainAt > COMBO_RESET) state.songBar = -1;
        state.chain = (step + 1) % 4;
        state.chainAt = now;
        state.primaryReady = now + COMBO_GAP[step];
        if (step < 3) SkillTools.smash(player, SMASH_TICKS);
        else strum(player);
        double power = COMBO_POWER[step] * boost(player, state);
        if (step < 3) {
            List<LivingEntity> targets = close(player);
            targets.forEach(e -> WeaponCombat.hit(player, e, power));
            if (!targets.isEmpty()) sound(player, targets.get(0).position(), SoundEvents.PLAYER_ATTACK_STRONG, 0.7F, 0.9F);
            burst(player, ParticleTypes.SWEEP_ATTACK, player.position().add(0, 1.1D, 0).add(WeaponCombat.flatLook(player).scale(1.6D)), 1, 0.0D, 0.0D);
        } else {
            Vec3 look = player.getLookAngle();
            state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.3D, 0).add(look.scale(0.6D)), look.scale(1.5D), SHOT_RANGE).radius(0.6D).normalAttack().particle(ParticleTypes.ENCHANTED_HIT)
                    .onHit(e -> WeaponCombat.hit(player, e, power)).onEnd(p -> {
                        notes(player, p, 6, 0.4D);
                        burst(player, ParticleTypes.CRIT, p, 14, 0.3D, 0.2D);
                        sound(player, p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.0F, 1.2F);
                    }));
        }
        // 続けて殴ると、4小節の曲になる
        if (step == 0) state.songBar = (state.songBar + 1) % GuitarMusic.COMBO.length;
        if (now >= state.musicUntil) GuitarMusic.play(player, GuitarMusic.COMBO[state.songBar][step]);
        ampHit(player, state, COMBO_AMP[step] * GuitarMoreSkills.comboUp(player, state, now), HEAT_COMBO, null);
    }

    // 正面の近くの敵と、ねらっている相手（牛などは、ねらったときだけ当たる）
    private static List<LivingEntity> close(ServerPlayer player) {
        List<LivingEntity> targets = new ArrayList<>(WeaponCombat.targetsInFront(player, 3.2D, 0.5D));
        Vec3 from = player.getEyePosition(), to = clip(player, from, from.add(player.getLookAngle().scale(3.5D)));
        LivingEntity best = null;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0D), e -> WeaponCombat.canStrike(player, e))) {
            AABB box = e.getBoundingBox().inflate(0.2D);
            if (!box.contains(from) && box.clip(from, to).isEmpty()) continue;
            if (best == null || e.distanceToSqr(player) < best.distanceToSqr(player)) best = e;
        }
        if (best != null && !targets.contains(best)) targets.add(best);
        return targets;
    }

    // 左クリックの長押し。ゲージが満タンならハイスピリット、そうでなければまわりを攻撃する
    public static void hold(ServerPlayer player, WeaponStates.State state) {
        long now = now(player);
        if (player.isUsingItem() || state.holding != -1) return;
        if (state.heat >= MAX_HEAT && !spirit(player, state)) {
            state.spiritLength = base(player, 0) >= 3 ? SPIRIT_TICKS_G3 : SPIRIT_TICKS;
            state.spiritUntil = now + state.spiritLength;
            state.primaryReady = now + STRUM_GAP;
            state.dirty = true;
            strum(player);
            burst(player, ParticleTypes.FLASH, player.position().add(0, 1, 0), 1, 0.0D, 0.0D);
            burst(player, ParticleTypes.FLAME, player.position().add(0, 1, 0), 50, 0.4D, 0.12D);
            for (int i = 0; i < 8; i++) {
                int n = i;
                lasting(player, i * 2, () -> spiralUp(player, ParticleTypes.FLAME, player.position(), 1.2D, 2.6D, n * 30.0F));
            }
            notes(player, player.position().add(0, 2.0D, 0), 14, 0.8D);
            GuitarMusic.play(player, GuitarMusic.SPIRIT);
            state.musicUntil = now + GuitarMusic.SPIRIT.length();
            sound(player, SoundEvents.FIRECHARGE_USE, 0.8F);
            return;
        }
        if (now < state.primaryReady) return;
        state.primaryReady = now + STRUM_GAP - 2;
        state.chain = 0;
        strum(player);
        hitAll(player, around(player, player.position(), STRUM_RADIUS), STRUM_POWER * boost(player, state), null);
        wave(player, player.position(), STRUM_RADIUS);
        state.songBar = now - state.chainAt > COMBO_RESET ? 0 : (state.songBar + 1) % GuitarMusic.STRUM.length;
        state.chainAt = now;
        if (now >= state.musicUntil) GuitarMusic.play(player, GuitarMusic.STRUM[state.songBar]);
        ampHit(player, state, STRUM_AMP, HEAT_STRUM, null);
    }

    // ---------- スキル ----------

    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        switch (skill) {
            case BREAKDOWN -> breakdown(player, state);
            case AUDIO -> audio(player, state);
            case REVERB -> {
                if (grade(player, REVERB) < 2) reverb(player, state, 0);
                else charge(player, state, REVERB);
            }
            case BRAVE -> brave(player, state);
            default -> GuitarMoreSkills.press(player, state, skill);
        }
    }

    // クールタイム中でも、もう一度押したときに出るもの
    public static boolean again(ServerPlayer player, WeaponStates.State state, int skill) {
        long now = now(player);
        if (skill == AUDIO && now < state.audioUntil && state.amp != null && state.holding == -1) {
            state.audioUntil = 0;
            audioZone(player, state);
            return true;
        }
        if (GuitarMoreSkills.again(player, state, skill, now)) return true;
        if (skill == state.songSkill && now < state.songUntil) {
            int beat = 1 << (int) ((now - state.songStart) / BEAT_GAP);
            if ((state.songHits & beat) == 0) {
                state.songHits |= beat;
                state.songBonus++;
                addHeat(player, state, HEAT_BEAT);
                state.songPress.run();
                notes(player, player.position().add(0, 2.1D, 0), 4, 0.5D);
                // うまく押せるたびに、1つ高い音が重なる
                chord(player, player.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8F, new int[]{0, 7, 12}[Math.min(2, state.songBonus - 1)]);
            }
            return true;
        }
        return false;
    }

    static void charge(ServerPlayer player, WeaponStates.State state, int skill) {
        state.holding = skill;
        state.holdStart = now(player);
    }

    public static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (state.holding != skill) return;
        int held = (int) (now(player) - state.holdStart);
        if (skill == BREAKDOWN) {
            state.holding = -1;
            // 1段目のすぐあとに離したときは、少し待ってから2段目を出す
            if (held < BREAK_WAIT) later(player, BREAK_WAIT - held, () -> breakSecond(player, state, false));
            else breakSecond(player, state, held >= BREAK_CHARGE);
        } else if (skill == REVERB) {
            state.holding = -1;
            reverb(player, state, held >= REVERB_CHARGE[1] && grade(player, REVERB) >= 4 ? 2 : held >= REVERB_CHARGE[0] ? 1 : 0);
        } else {
            state.holding = -1;
            GuitarMoreSkills.release(player, state, skill, held);
        }
    }

    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == -1) return;
        int held = (int) (now - state.holdStart);
        boolean reverb = state.holding != BREAKDOWN;   // 回復や補助のスキルをためている
        if (held % 4 == 0) ring(player, reverb ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CRIT, player.position(), 1.1D, 0.3D + held % 20 * 0.08D);
        if (held == (reverb ? REVERB_CHARGE[0] : BREAK_CHARGE) || state.holding == REVERB && held == REVERB_CHARGE[1] && grade(player, REVERB) >= 4) {
            chord(player, player.position(), SoundEvents.NOTE_BLOCK_PLING.value(), 0.8F, held > REVERB_CHARGE[0] ? 24 : 19);
            burst(player, ParticleTypes.END_ROD, player.position().add(0, 1.2D, 0), 10, 0.3D, 0.08D);
        }
        // 押したままでも、いつかは出る
        if (held >= (reverb ? 80 : BREAK_CHARGE + 15)) release(player, state, state.holding);
    }

    // ブレイクダウン：ギターで2回殴る。G3からは、押し続けると2段目をためられる
    private static void breakdown(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, BREAKDOWN, at(player, BREAKDOWN, BREAK_COOLDOWN));
        // ためている間は、ネックを握ったままにする
        SkillTools.smash(player, grade(player, BREAKDOWN) >= 3 ? BREAK_CHARGE + 16 : BREAK_WAIT + 2);
        slam(player, state, power(player, BREAKDOWN, at(player, BREAKDOWN, BREAK_FIRST)), 3.4D, false);
        GuitarMusic.play(player, GuitarMusic.BREAK_FIRST);
        if (grade(player, BREAKDOWN) >= 3) charge(player, state, BREAKDOWN);
        else later(player, BREAK_WAIT, () -> breakSecond(player, state, false));
    }

    private static void breakSecond(ServerPlayer player, WeaponStates.State state, boolean charged) {
        double power = !charged ? at(player, BREAKDOWN, BREAK_SECOND) : beta(player, BREAKDOWN) ? BREAK_CHARGED_MORE : BREAK_CHARGED;
        SkillTools.smash(player, SMASH_TICKS);
        boolean hit = slam(player, state, power(player, BREAKDOWN, power), 3.8D, charged);
        if (hit && alpha(player, BREAKDOWN)) addHeat(player, state, BREAK_HEAT);
        Vec3 front = player.position().add(WeaponCombat.flatLook(player).scale(2.0D));
        burst(player, ParticleTypes.EXPLOSION, front.add(0, 0.6D, 0), charged ? 4 : 1, 0.6D, 0.0D);
        ring(player, ParticleTypes.CRIT, front, charged ? 2.6D : 1.8D, 0.2D);
        GuitarMusic.play(player, GuitarMusic.BREAK_SECOND);
        sound(player, player.position(), charged ? SoundEvents.GENERIC_EXPLODE : SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8F, charged ? 1.3F : 0.8F);
    }

    private static boolean slam(ServerPlayer player, WeaponStates.State state, double power, double range, boolean stagger) {
        List<LivingEntity> targets = WeaponCombat.targetsInFront(player, range, 0.2D);
        hitAll(player, targets, power * boost(player, state), "breakdown");
        if (stagger) targets.forEach(CrowdControl::stagger);
        burst(player, ParticleTypes.SWEEP_ATTACK, player.position().add(0, 1.0D, 0).add(WeaponCombat.flatLook(player).scale(1.8D)), 2, 0.4D, 0.0D);
        ampHit(player, state, power(player, BREAKDOWN, BREAK_AMP), HEAT_SKILL / 2, null);
        return !targets.isEmpty();
    }

    // オーディアグレス：アンプから大きな音の波。もう一度押すと、その場所に音の波が10秒続く
    private static void audio(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, AUDIO, at(player, AUDIO, AUDIO_COOLDOWN));
        // アンプがなければ、ねらった場所に置く
        if (state.amp == null) placeAt(player, state, aim(player, AMP_RANGE));
        Vec3 center = state.ampPos;
        state.audioUntil = now(player) + AUDIO_AGAIN;
        strum(player);
        audioHit(player, state, center, at(player, AUDIO, AUDIO_POWER), HEAT_SKILL);
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.8D, 0), 3, 0.8D, 0.0D);
        GuitarMusic.play(player, center, GuitarMusic.AUDIO);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.7F);
    }

    private static void audioHit(ServerPlayer player, WeaponStates.State state, Vec3 center, double power, float heat) {
        double radius = at(player, AUDIO, AUDIO_RADIUS) + (spirit(player, state) ? SPIRIT_WIDER : 0.0D);
        List<LivingEntity> targets = around(player, center, radius);
        hitAll(player, targets, power(player, AUDIO, power) * boost(player, state), "audio_aggress");
        if (alpha(player, AUDIO)) targets.forEach(CrowdControl::stagger);
        if (beta(player, AUDIO)) targets.forEach(e -> pull(e, center, 0.9D));
        if (!targets.isEmpty() && heat > 0) addHeat(player, state, heat);
        wave(player, center, radius);
    }

    private static void audioZone(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, AUDIO, at(player, AUDIO, AUDIO_ZONE_COOLDOWN));
        // 途中でアンプを置き直しても、場所は変わらない
        Vec3 center = state.ampPos;
        strum(player);
        for (int i = 0; i < AUDIO_SECONDS; i++) {
            int n = i;
            lasting(player, 2 + i * 20, () -> {
                audioHit(player, state, center, at(player, AUDIO, AUDIO_ZONE), HEAT_BEAT);
                GuitarMusic.play(player, center, GuitarMusic.AUDIO_ZONE[n % 4]);
            });
        }
    }

    // リバーブヒール：まっすぐ飛ぶ癒やしの音。アンプに当たると、そこに回復エリアができる
    private static void reverb(ServerPlayer player, WeaponStates.State state, int level) {
        boolean wide = alpha(player, REVERB), narrow = beta(player, REVERB);
        cooldown(player, REVERB, at(player, REVERB, REVERB_COOLDOWN) - (narrow ? REVERB_FASTER : 0));
        float rate = (float) (REVERB_LEVEL[level] * boost(player, state));
        Vec3 from = player.getEyePosition().add(0, -0.3D, 0), look = player.getLookAngle(), to = clip(player, from, from.add(look.scale(REVERB_RANGE)));
        double length = from.distanceTo(to);
        int count = heal(player, player, REVERB_WAVE * rate);
        for (LivingEntity e : WeaponCombat.allies(player, from.lerp(to, 0.5D), length / 2 + 1.0D)) {
            AABB box = e.getBoundingBox().inflate(1.0D);
            if (e != player && (box.contains(from) || box.clip(from, to).isPresent())) count += heal(player, e, REVERB_WAVE * rate);
        }
        for (int i = 0; i * 1.6D < length; i++) {
            Vec3 p = from.add(look.scale(i * 1.6D));
            lasting(player, i, () -> {
                notes(player, p, 1, 0.2D);
                burst(player, ParticleTypes.HAPPY_VILLAGER, p, 6, 0.45D, 0.0D);
            });
        }
        strum(player);
        GuitarMusic.play(player, GuitarMusic.REVERB);
        if (state.amp != null && touches(state.ampPos.add(0, 0.4D, 0), from, to)) {
            Vec3 center = state.ampPos;
            double radius = REVERB_RADIUS + (wide ? REVERB_WIDER : narrow ? -REVERB_NARROW : 0.0D) + (spirit(player, state) ? SPIRIT_WIDER : 0.0D);
            float amount = REVERB_ZONE * rate * (narrow ? 1.5F : 1.0F);
            int wait = (int) (center.distanceTo(from) / 1.6D);
            addHeat(player, state, HEAT_SKILL);
            area(player, center, radius, HEAL, wait + 48);
            for (int i = 0; i < 4; i++) {
                int n = i;
                lasting(player, wait + i * 14, () -> {
                    int healed = 0;
                    for (LivingEntity e : inside(player, center, radius)) healed += heal(player, e, amount);
                    QuestLogic.onWeapon(player, "reverb_heal", healed);
                    ring(player, ParticleTypes.HAPPY_VILLAGER, center, radius, 0.2D);
                    notes(player, center.add(0, 1.0D, 0), 4, 0.8D);
                    GuitarMusic.play(player, center, GuitarMusic.REVERB_ZONE[n]);
                });
            }
        }
        QuestLogic.onWeapon(player, "reverb_heal", count);
    }

    // 点 p が、線のすぐ近くか
    static boolean touches(Vec3 p, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        double t = Math.max(0.0D, Math.min(1.0D, p.subtract(from).dot(line) / Math.max(0.01D, line.lengthSqr())));
        return from.add(line.scale(t)).distanceToSqr(p) < 2.6D;
    }

    static int heal(ServerPlayer player, LivingEntity target, float amount) {
        if (target.getHealth() >= target.getMaxHealth()) return 0;
        target.heal(amount);
        burst(player, ParticleTypes.HEART, target.position().add(0, target.getBbHeight(), 0), 3, 0.3D, 0.0D);
        return 1;
    }

    // 円の中の味方（自分も入る）
    static List<LivingEntity> inside(ServerPlayer player, Vec3 center, double radius) {
        return WeaponCombat.allies(player, center, radius).stream().filter(e -> e.position().subtract(center).horizontalDistance() <= radius + 0.5D).toList();
    }

    // 自分のまわりと、アンプのまわりの味方
    static Set<LivingEntity> audience(ServerPlayer player, WeaponStates.State state, double radius) {
        Set<LivingEntity> all = new LinkedHashSet<>(inside(player, player.position(), radius));
        if (state.amp != null) all.addAll(inside(player, state.ampPos, radius));
        return all;
    }

    // ブレイブノート：4回鳴らして、味方の与えるダメージを上げる
    private static void brave(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, BRAVE, at(player, BRAVE, BRAVE_COOLDOWN));
        double radius = at(player, BRAVE, BRAVE_RADIUS);
        area(player, player.position(), radius, BUFF, BEATS * BEAT_GAP);
        if (state.amp != null) area(player, state.ampPos, radius, BUFF, BEATS * BEAT_GAP);
        song(player, state, BRAVE, GuitarMusic.BRAVE, n -> {
            if (n == 0) QuestLogic.onWeapon(player, "brave_note", 1);
            if (braveApply(player, state) && state.amp != null) addHeat(player, state, HEAT_BEAT);
            if (beta(player, BRAVE)) {
                Set<LivingEntity> targets = new LinkedHashSet<>(around(player, player.position(), radius));
                if (state.amp != null) targets.addAll(around(player, state.ampPos, radius));
                hitAll(player, List.copyOf(targets), power(player, BRAVE, BRAVE_HIT) * boost(player, state), null);
            }
        }, () -> braveApply(player, state));
    }

    // 演奏スキル：曲を弾きながら、12ティックごとに4回 beat を呼ぶ。その間にキーを押すと、1回の拍につき1度だけ press を呼ぶ
    static void song(ServerPlayer player, WeaponStates.State state, int skill, GuitarMusic.Song music, IntConsumer beat, Runnable press) {
        state.songSkill = skill;
        state.songStart = now(player);
        state.songUntil = state.songStart + BEATS * BEAT_GAP;
        state.songHits = 1;    // 使うために押した分は数えない
        state.songBonus = 0;
        state.songPress = press;
        GuitarMusic.play(player, music);
        state.musicUntil = state.songStart + music.length();
        for (int i = 0; i < BEATS; i++) {
            int n = i;
            later(player, i * BEAT_GAP, () -> {
                strum(player);
                beat.accept(n);
                notes(player, player.position().add(0, 2.0D, 0), 5, 0.8D);
                if (state.amp != null) notes(player, state.ampPos.add(0, 1.0D, 0), 5, 0.6D);
            });
        }
    }

    // 味方に効果を付ける。演奏中にキーを押した回数だけ長くなる
    private static boolean braveApply(ServerPlayer player, WeaponStates.State state) {
        long until = now(player) + BRAVE_TICKS + (alpha(player, BRAVE) ? BRAVE_LONGER : 0) + state.songBonus * BEAT_BONUS;
        float rate = (float) (BRAVE_RATE[grade(player, BRAVE) - 1] * boost(player, state));
        Set<LivingEntity> all = audience(player, state, at(player, BRAVE, BRAVE_RADIUS));
        for (LivingEntity e : all) {
            WeaponCombat.attackUp(e, until, rate, true);
            burst(player, ParticleTypes.WAX_ON, e.position().add(0, 1, 0), 6, 0.4D, 0.05D);
        }
        return !all.isEmpty();
    }

    // ---------- 必殺技 ----------

    static void cadenza(ServerPlayer player, WeaponStates.State state, long now) {
        state.armorUntil = Math.max(state.armorUntil, now + CADENZA_AT[2] + 10);
        GuitarMusic.play(player, GuitarMusic.CADENZA);
        state.musicUntil = now + GuitarMusic.CADENZA.length();
        // 弾いている間、ずっと音符と光を出す
        for (int i = 1; i < GuitarMusic.CADENZA.length() / 4; i++) {
            int n = i;
            later(player, i * 4, () -> {
                strum(player);
                notes(player, player.position().add(0, 1.6D, 0), 3, 1.0D);
                spiralUp(player, n * 4 < CADENZA_AT[2] ? ParticleTypes.END_ROD : ParticleTypes.FLAME, player.position(), 1.6D, 2.4D, n * 35.0F);
                if (state.amp != null) notes(player, state.ampPos.add(0, 0.9D, 0), 3, 0.8D);
            });
        }
        for (int i = 0; i < 3; i++) {
            int n = i;
            later(player, CADENZA_AT[i], () -> {
                double radius = CADENZA_RADIUS[n];
                strum(player);
                cadenzaHit(player, state, player.position(), radius, CADENZA_POWER[n], n);
                if (state.amp != null) cadenzaHit(player, state, state.ampPos, radius, CADENZA_AMP[n], n);
                Set<LivingEntity> all = audience(player, state, radius);
                if (n > 0) all.forEach(e -> heal(player, e, (float) (e.getMaxHealth() * CADENZA_HEAL[n] * boost(player, state))));
                if (n == 2) {
                    area(player, player.position(), radius, BUFF, 16);
                    for (LivingEntity e : all) {
                        WeaponCombat.attackUp(e, now(player) + CADENZA_TICKS, CADENZA_UP, true);
                        WeaponCombat.guard(e, now(player) + CADENZA_TICKS, CADENZA_GUARD);
                        burst(player, ParticleTypes.TOTEM_OF_UNDYING, e.position().add(0, 1, 0), 15, 0.4D, 0.2D);
                    }
                }
                sound(player, player.position(), SoundEvents.GENERIC_EXPLODE, 0.5F, 1.6F - n * 0.4F);
            });
        }
    }

    private static void cadenzaHit(ServerPlayer player, WeaponStates.State state, Vec3 center, double radius, double power, int n) {
        hitAll(player, around(player, center, radius), power * boost(player, state), null);
        for (int k = 1; k <= 3; k++) {
            double r = radius * k / 3.0D;
            lasting(player, k * 2, () -> ring(player, n == 2 ? ParticleTypes.FLAME : ParticleTypes.END_ROD, center, r, 0.3D));
        }
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.8D, 0), 2 + n * 2, 1.2D, 0.0D);
        notes(player, center.add(0, 1.6D, 0), 10, 1.6D);
    }

    // ---------- 見た目と音 ----------

    // 色とりどりの音符
    static void notes(ServerPlayer player, Vec3 pos, int count, double spread) {
        var random = player.getRandom();
        for (int i = 0; i < count; i++) {
            // 数を0にすると、次の値が音符の色になる
            player.serverLevel().sendParticles(ParticleTypes.NOTE, pos.x + (random.nextDouble() - 0.5D) * 2 * spread, pos.y + random.nextDouble() * spread,
                    pos.z + (random.nextDouble() - 0.5D) * 2 * spread, 0, random.nextInt(25) / 24.0D, 0.0D, 0.0D, 1.0D);
        }
    }

    // 外へ広がる音の波
    static void wave(ServerPlayer player, Vec3 center, double radius) {
        ring(player, ParticleTypes.ENCHANTED_HIT, center, radius * 0.5D, 0.4D);
        lasting(player, 2, () -> ring(player, ParticleTypes.ENCHANTED_HIT, center, radius, 0.3D));
        notes(player, center.add(0, 0.9D, 0), 2, 0.5D);
    }

    // 和音。数字は音符ブロックの高さ（0〜24）
    private static void chord(ServerPlayer player, Vec3 pos, SoundEvent event, float volume, int... keys) {
        for (int key : keys) sound(player, pos, event, volume, (float) Math.pow(2.0D, (key - 12) / 12.0D));
    }
}
