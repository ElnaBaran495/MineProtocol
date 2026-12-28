package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.imagine.ImagineLab;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.SkillGradesPacket;
import com.Baran.MineProtocol.quest.PlayerQuestData;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

// スキルの段階（G1〜G4）。武器ではなくプレイヤーに記録するので、武器を作り替えても死んでも消えない
public class SkillGrades {

    public static final int MAX = 4;
    // G2、G3、G4 にするときのローズオーブの数
    private static final int[] COST = {4, 12, 32};
    private static final String PREFIX = "SKILL_GRADE|";

    // 次の段階にするためのローズオーブの数（もう最大なら 0）
    public static int cost(int grade) {
        return grade >= 1 && grade < MAX ? COST[grade - 1] : 0;
    }

    private static boolean exists(String skill) {
        for (WeaponKind kind : WeaponKind.values()) for (String s : kind.skills) if (s.equals(skill)) return true;
        return false;
    }

    private static Map<String, Integer> all(ServerPlayer player) {
        WeaponStates.State state = WeaponStates.get(player);
        if (state.grades == null) {
            PlayerQuestData data = PlayerQuestData.load(player);
            Map<String, Integer> map = new HashMap<>();
            for (WeaponKind kind : WeaponKind.values()) {
                for (String s : kind.skills) map.put(s, Math.max(1, Math.min(MAX, data.counter(PREFIX + s))));
            }
            state.grades = map;
        }
        return state.grades;
    }

    public static int get(ServerPlayer player, String skill) {
        return all(player).getOrDefault(skill, 1);
    }

    public static void upgrade(ServerPlayer player, String skill) {
        if (!exists(skill)) return;
        int grade = get(player, skill), cost = cost(grade);
        if (cost == 0) return;
        ItemStack need = new ItemStack(MineProtocolItems.ROSE.get());
        // クリエイティブでは無料（動きを確かめやすくするため）
        if (!player.getAbilities().instabuild) {
            if (ImagineLab.count(player, need) < cost) {
                player.displayClientMessage(Component.translatable("skillgrade.mineprotocol.not_enough"), true);
                player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
                return;
            }
            player.getInventory().clearOrCountMatchingItems(s -> s.is(need.getItem()), cost, player.inventoryMenu.getCraftSlots());
        }
        PlayerQuestData data = PlayerQuestData.load(player);
        data.counters.put(PREFIX + skill, grade + 1);
        data.save(player);
        WeaponStates.get(player).grades = null;
        send(player);
        player.playNotifySound(grade + 1 == MAX ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("skillgrade.mineprotocol.done", Component.translatable("skill.mineprotocol." + skill), grade + 1)
                .withStyle(ChatFormatting.GOLD), false);
    }

    public static void send(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SkillGradesPacket(Map.copyOf(all(player))));
    }
}
