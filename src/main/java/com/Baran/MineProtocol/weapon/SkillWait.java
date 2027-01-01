package com.Baran.MineProtocol.weapon;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

// クールタイムは、スキルの攻撃や効果が全部終わってから数え始める。
// スキルの処理は cast を通して動かし、その間に予約した攻撃（Task）、撃った弾（WeaponShot）、付いた効果の時間に「どのスキルのものか」の印を付ける。
// 印の付いたものが1つも残っていなければ、終わったとみなす
public class SkillWait {

    // どのスキルでもない処理（通常攻撃など）
    public static final int NONE = -1;
    // 印がまだ付いていない弾
    static final int UNSET = -2;
    // クールタイムを待っている間の時刻（いつまでも使えない）
    static final long FAR = Long.MAX_VALUE / 4;
    // 何かの間違いで終わらなかったときのために、長くても3分で数え始める
    static final int LIMIT = 3600;

    // 終わるのを待っているクールタイム。overlay なら、始まったときに手元のアイテムにも白い表示を出す
    static class Wait {
        final WeaponKind kind;
        final int skill;
        final long limit;
        final boolean overlay;
        long ticks;

        Wait(WeaponKind kind, int skill, long ticks, long limit, boolean overlay) {
            this.kind = kind;
            this.skill = skill;
            this.ticks = ticks;
            this.limit = limit;
            this.overlay = overlay;
        }
    }

    static int key(WeaponKind kind, int skill) {
        return kind == null || skill < 0 ? NONE : kind.ordinal() * 100 + skill;
    }

    // スキルの効果や、続きの技を出せる時間の終わり。新しい効果を State に足したら、ここにも足す
    private static long[] effects(WeaponStates.State s) {
        return new long[]{s.chargeUntil, s.crescentUntil, s.rampartUntil, s.glitterUntil, s.followUntil, s.toughUntil, s.stampedeUntil, s.hunterUntil, s.sagittariusUntil,
                s.sphereUntil, s.bulletUntil, s.cureUntil, s.overUntil, s.drawUntil, s.anchor == null ? 0 : s.anchorUntil, s.zoneUntil, s.triggerUntil,
                Math.max(s.countUntil, s.readyUntil), s.audioUntil, s.songUntil, s.bindUntil, s.chargeHeatUntil, s.sunUntil, s.sunFollowUntil, s.tauntUntil, s.fortressUntil,
                s.regenUntil, s.softUntil, s.steadyUntil, s.burnUntil, s.bloodUntil, s.igniteUntil, s.lavaUntil, s.warCryUntil, s.tornadoUntil, s.concentrateUntil, s.rockUntil,
                s.link == null ? 0 : s.linkUntil};
    }

    // skill 番のスキルの処理として run を動かす
    public static void cast(ServerPlayer player, WeaponStates.State state, int skill, Runnable run) {
        int before = state.cast;
        long[] old = skill < 0 ? null : effects(state);
        Runnable land = state.onLand;
        int key = key(state.kind, skill);
        state.cast = skill;
        try {
            run.run();
        } finally {
            if (key != NONE) {
                long[] now = effects(state);
                if (state.effectOwner == null) state.effectOwner = new int[now.length];
                for (int i = 0; i < now.length; i++) if (now[i] != old[i] && now[i] > SkillTools.now(player)) state.effectOwner[i] = key + 1;
            }
            if (state.onLand != null && state.onLand != land) state.landKey = key;
            for (WeaponShot shot : state.shots) if (shot.cast == UNSET) shot.cast = skill;
            state.cast = before;
        }
    }

    // 今動いているスキルの効果が、until まで続く
    public static void busy(ServerPlayer player, long until) {
        WeaponStates.State state = WeaponStates.get(player);
        int key = key(state.kind, state.cast);
        if (key != NONE) state.busyUntil.merge(key, until, Math::max);
    }

    private static boolean busy(WeaponStates.State state, WeaponKind kind, int skill, long now) {
        int key = key(kind, skill);
        if (state.holding == skill && state.kind == kind) return true;
        if (state.onLand != null && state.landKey == key) return true;
        if (state.busyUntil.getOrDefault(key, 0L) > now) return true;
        for (WeaponStates.Task task : state.tasks) if (key(task.kind(), task.cast()) == key) return true;
        for (WeaponShot shot : state.shots) if (key(shot.kind, shot.cast) == key) return true;
        if (state.effectOwner == null) return false;
        long[] effects = effects(state);
        for (int i = 0; i < effects.length; i++) if (state.effectOwner[i] == key + 1 && effects[i] > now) return true;
        return false;
    }

    // 1ティックの最後に、終わったスキルのクールタイムを始める
    public static void settle(ServerPlayer player, WeaponStates.State state) {
        for (WeaponShot shot : state.shots) if (shot.cast == UNSET) shot.cast = NONE;
        if (state.waits.isEmpty()) return;
        long now = SkillTools.now(player);
        for (Wait wait : List.copyOf(state.waits)) {
            if (now < wait.limit && busy(state, wait.kind, wait.skill, now)) continue;
            state.setCooldown(wait.kind, wait.skill, now + wait.ticks);
            WeaponStates.Gear gear = state.gear.get(wait.kind);
            if (!wait.overlay || gear == null) continue;
            ItemStack stack = gear.stack();
            if (!stack.isEmpty()) player.getCooldowns().addCooldown(stack.getItem(), (int) wait.ticks);
        }
        if (now % 200 == 0) state.busyUntil.entrySet().removeIf((Map.Entry<Integer, Long> e) -> e.getValue() <= now);
    }
}
