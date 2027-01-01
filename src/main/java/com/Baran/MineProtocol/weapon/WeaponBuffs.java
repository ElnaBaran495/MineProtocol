package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.effect.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

// バフ系スキルの残り時間を、ポーション効果として見せる（サーバー側）。表示だけなので、牛乳を飲んでもバフは消えない
public class WeaponBuffs {

    public static void tick(ServerPlayer player, WeaponStates.State state) {
        show(player, "rampart", Math.max(state.rampartUntil, state.guardPowerUntil));
        show(player, "glitter_mode", state.glitterUntil);
        show(player, "war_cry", state.warCryUntil);
        show(player, "concentrate", state.concentrateUntil);
        show(player, "rock_body", state.rockUntil);
        show(player, "regeneration", state.regenUntil);
        show(player, "taunt", state.tauntUntil);
        show(player, "fortress", state.fortressUntil);
        show(player, "hate_collect", Math.max(state.softUntil, state.steadyUntil - 100));
        show(player, "burning_rush", state.burnUntil);
        show(player, "blood_axe", state.bloodUntil);
        show(player, "ignition", state.igniteUntil);
        show(player, "hunter_spirit", state.hunterUntil);
        show(player, "sagittarius", state.sagittariusUntil);
        show(player, "thunder_sphere", state.sphereUntil);
        show(player, "follow_bullet", state.bulletUntil);
        show(player, "cure_cartridge", state.cureUntil);
        show(player, "over_reload", state.overUntil);
        show(player, "fast_draw", state.drawUntil);
        show(player, "hunting_zone", state.zoneUntil);
        show(player, "mark_trigger", state.triggerUntil);
        show(player, "prepare_mode", Math.max(state.countUntil, state.readyUntil));
        // 与ダメージアップは1つだけ効く。ギターの演奏で付いたものは、名前を分けて見せる
        long up = player.getPersistentData().getLong(WeaponCombat.ATTACK_UP);
        boolean song = up == player.getPersistentData().getLong(WeaponCombat.SONG);
        // Bイマジンで付いたものは、Bイマジンのアイコンで見せる（フェステβは、下でほかの効果と一緒に見せる）
        boolean dance = up == WeaponCombat.marked(player, "b_nappo_a"), cheer = up == WeaponCombat.marked(player, "b_feste_b"), howl = up == WeaponCombat.marked(player, "b_wolf");
        show(player, "b_nappo_a", dance ? up : 0);
        show(player, "b_wolf", howl && !dance ? up : 0);
        show(player, "twin_flash", song || dance || cheer || howl ? 0 : up);
        // ルーターズソングには、専用のアイコンがある
        show(player, "brave_note", song && up != WeaponCombat.marked(player, "routers_song") ? up : 0);
        show(player, "guitar_amp", state.ampUntil);
        show(player, "high_spirit", state.spiritUntil);
        show(player, "spirit_charge", state.chargeHeatUntil);
        for (String skill : new String[]{"medical_chord", "routers_song", "halcyon_note", "solid_gain", "b_cat", "b_chicken", "b_feste_b", "b_einrain_a", "b_cow", "b_piglin", "b_iron_golem",
                "b_ocelot", "b_parrot", "b_turtle", "b_camel", "b_strider", "b_panda"}) show(player, skill, WeaponCombat.marked(player, skill));
    }

    private static void show(ServerPlayer player, String skill, long until) {
        MobEffect effect = ModEffects.WEAPON_BUFFS.get(skill).get();
        MobEffectInstance shown = player.getEffect(effect);
        int left = (int) Math.max(0, until - player.level().getGameTime());
        if (left == 0 || !player.isAlive()) {
            if (shown != null) player.removeEffect(effect);
        } else if (shown == null || Math.abs(shown.getDuration() - left) > 5) {
            if (shown != null) player.removeEffect(effect);
            player.addEffect(new MobEffectInstance(effect, left, 0, false, false, true));
        }
    }
}
