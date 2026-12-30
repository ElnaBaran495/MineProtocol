package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.imagine.ImagineLab;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.SkillGradesPacket;
import com.Baran.MineProtocol.quest.PlayerQuestData;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

// スキルの段階（G1〜G4）。武器ではなくプレイヤーに記録するので、武器を作り替えても死んでも消えない
public class SkillGrades {

    public static final int MAX = 4;
    // ベーススキル（左クリックと右クリック）はG3まで。α・βはない
    public static final int BASE_MAX = 3;
    // G2、G3、G4 にするときのローズオーブの数
    private static final int[] COST = {4, 12, 32}, BASE_COST = {2, 8};
    private static final String PREFIX = "SKILL_GRADE|";
    // α・β。G3になったら、BPポイントでどちらかを開ける。開けたほうは、いつでも切り替えられる
    public static final int BRANCH_GRADE = 3, BRANCH_COST = 1;
    // skill のあとに付ける名前。使っているほう（0：なし、1：α、2：β）と、開けたもの（1：α、2：β の合計）
    public static final String ACTIVE = "|branch", OPEN = "|open";
    // 追加スキルを覚えたか。依頼 c_武器種_learn_スキルID を終えると覚える
    public static final String LEARNED = "|learned";
    // どのキーにどのスキルを置いているか。武器種のIDのあとに付ける。記録では、番号に1を足して入れる（0 は最初のまま）
    public static final String SLOT = "|slot";
    private static final String SLOT_PREFIX = "SKILL_SLOT|";

    // 次の段階にするためのローズオーブの数（もう最大なら 0）
    public static int cost(String skill, int grade) {
        return grade < 1 || grade >= max(skill) ? 0 : (isBase(skill) ? BASE_COST : COST)[grade - 1];
    }

    public static boolean isBase(String skill) {
        return skill.endsWith("_left") || skill.endsWith("_right");
    }

    public static int max(String skill) {
        return isBase(skill) ? BASE_MAX : MAX;
    }

    // スキルの名前
    public static Component title(String skill) {
        for (WeaponKind kind : WeaponKind.values()) {
            for (int i = 0; i < 2; i++) if (kind.base(i).equals(skill)) return Component.translatable("skillinfo.mineprotocol." + kind.id + "." + i + ".name");
        }
        return Component.translatable("skill.mineprotocol." + skill);
    }

    private static boolean exists(String skill) {
        for (WeaponKind kind : WeaponKind.values()) {
            if (kind.base(0).equals(skill) || kind.base(1).equals(skill)) return true;
            if (kind.index(skill) >= 0) return true;
        }
        return false;
    }

    private static Map<String, Integer> all(ServerPlayer player) {
        WeaponStates.State state = WeaponStates.get(player);
        if (state.grades == null) {
            PlayerQuestData data = PlayerQuestData.load(player);
            Map<String, Integer> map = new HashMap<>();
            for (WeaponKind kind : WeaponKind.values()) {
                for (int i = 0; i < 2; i++) map.put(kind.base(i), Math.max(1, Math.min(BASE_MAX, data.counter(PREFIX + kind.base(i)))));
                for (int i = 0; i < 4; i++) {
                    int saved = data.counter(SLOT_PREFIX + kind.id + "|" + i) - 1;
                    map.put(kind.id + SLOT + i, kind.has(saved) ? saved : i);
                }
                for (int i = 0; i < WeaponKind.EXTRA + kind.extras.length; i++) {
                    if (!kind.has(i)) continue;
                    String s = kind.skill(i);
                    map.put(s + LEARNED, i < WeaponKind.EXTRA || data.completed.contains(learnQuest(kind, s)) ? 1 : 0);
                    map.put(s, Math.max(1, Math.min(MAX, data.counter(PREFIX + s))));
                    map.put(s + ACTIVE, data.counter(PREFIX + s + ACTIVE));
                    map.put(s + OPEN, data.counter(PREFIX + s + OPEN));
                }
            }
            state.grades = map;
        }
        return state.grades;
    }

    public static int get(ServerPlayer player, String skill) {
        return all(player).getOrDefault(skill, 1);
    }

    private static ResourceLocation learnQuest(WeaponKind kind, String skill) {
        return new ResourceLocation(MineProtocol.MOD_ID, "c_" + kind.id + "_learn_" + skill);
    }

    // クリエイティブでは、覚えていなくても使える
    public static boolean learned(ServerPlayer player, String skill) {
        return isBase(skill) || player.getAbilities().instabuild || all(player).getOrDefault(skill + LEARNED, 0) == 1;
    }

    // slot 番目（0〜3）のキーに置いているスキルの番号
    public static int slot(ServerPlayer player, WeaponKind kind, int slot) {
        return all(player).getOrDefault(kind.id + SLOT + slot, slot);
    }

    // スキルをキーに置く。もう別のキーに置いてあるスキルなら、場所を入れ替える
    public static void equip(ServerPlayer player, String skill, int slot) {
        WeaponKind kind = null;
        for (WeaponKind k : WeaponKind.values()) if (k.index(skill) >= 0) kind = k;
        if (kind == null || slot < 0 || slot > 3 || !learned(player, skill)) return;
        int index = kind.index(skill), old = slot(player, kind, slot);
        if (index == old) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        for (int i = 0; i < 4; i++) if (slot(player, kind, i) == index) data.counters.put(SLOT_PREFIX + kind.id + "|" + i, old + 1);
        data.counters.put(SLOT_PREFIX + kind.id + "|" + slot, index + 1);
        data.save(player);
        refresh(player);
        WeaponStates.get(player).dirty = true;
        player.playNotifySound(SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    // 記録が変わったときに読み直して、クライアントにも送る
    public static void refresh(ServerPlayer player) {
        WeaponStates.get(player).grades = null;
        send(player);
    }

    // 使っているほう（0：なし、1：α、2：β）
    public static int branch(ServerPlayer player, String skill) {
        return all(player).getOrDefault(skill + ACTIVE, 0);
    }

    private static boolean pay(ServerPlayer player, Item item, int cost, String message) {
        // クリエイティブでは無料（動きを確かめやすくするため）
        if (player.getAbilities().instabuild) return true;
        if (ImagineLab.count(player, new ItemStack(item)) < cost) {
            player.displayClientMessage(Component.translatable(message), true);
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
            return false;
        }
        player.getInventory().clearOrCountMatchingItems(s -> s.is(item), cost, player.inventoryMenu.getCraftSlots());
        return true;
    }

    // α（1）かβ（2）を選ぶ。まだ開けていなければBPポイントを使って開け、使っているほうをもう一度選ぶと元に戻す
    public static void choose(ServerPlayer player, String skill, int branch) {
        if (!exists(skill) || isBase(skill) || !learned(player, skill) || branch < 1 || branch > 2 || get(player, skill) < BRANCH_GRADE) return;
        int open = all(player).getOrDefault(skill + OPEN, 0);
        boolean unlock = (open & branch) == 0;
        if (unlock && !pay(player, MineProtocolItems.BPP.get(), BRANCH_COST, "skillbranch.mineprotocol.not_enough")) return;
        int next = !unlock && branch(player, skill) == branch ? 0 : branch;
        PlayerQuestData data = PlayerQuestData.load(player);
        data.counters.put(PREFIX + skill + OPEN, open | branch);
        data.counters.put(PREFIX + skill + ACTIVE, next);
        data.save(player);
        WeaponStates.get(player).grades = null;
        send(player);
        player.playNotifySound(unlock ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6F, 1.2F);
        if (unlock) player.displayClientMessage(Component.translatable("skillbranch.mineprotocol.done", Component.translatable("skill.mineprotocol." + skill), branch == 1 ? "α" : "β")
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    public static void upgrade(ServerPlayer player, String skill) {
        if (!exists(skill) || !learned(player, skill)) return;
        int grade = get(player, skill), cost = cost(skill, grade);
        if (cost == 0) return;
        if (!pay(player, MineProtocolItems.ROSE.get(), cost, "skillgrade.mineprotocol.not_enough")) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        data.counters.put(PREFIX + skill, grade + 1);
        data.save(player);
        WeaponStates.get(player).grades = null;
        send(player);
        player.playNotifySound(grade + 1 == max(skill) ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("skillgrade.mineprotocol.done", title(skill), grade + 1)
                .withStyle(ChatFormatting.GOLD), false);
    }

    public static void send(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SkillGradesPacket(Map.copyOf(all(player))));
    }
}
