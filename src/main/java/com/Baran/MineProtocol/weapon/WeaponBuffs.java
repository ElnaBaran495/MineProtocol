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
        show(player, "twin_flash", player.getPersistentData().getLong(WeaponCombat.ATTACK_UP));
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
