package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.network.WeaponStatePacket;
import com.Baran.MineProtocol.weapon.SkillGrades;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponRecipe;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import com.Baran.MineProtocol.weapon.WeaponStates;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// サーバーから届いたゲージ・クールタイム・レシピ。残り時間は毎ティック自分で減らす
public class ClientWeaponData {

    private static float gauge;
    private static int broken, counter, root;
    // 弓：スキルで引いている間は、引く動きを速くする
    public static boolean skillDraw;
    private static final int[] cooldowns = new int[5];
    private static final int[] cooldownMax = new int[5];
    private static Map<WeaponSeries, WeaponRecipe> recipes = Map.of();
    private static Map<String, Integer> grades = Map.of();
    private static int[] pity = new int[WeaponSeries.values().length];

    public static void setState(WeaponStatePacket msg) {
        gauge = msg.gauge();
        broken = msg.broken();
        counter = msg.counter();
        root = msg.root();
        for (int i = 0; i < 5; i++) {
            int value = msg.cooldowns()[i];
            // 残りが増えたら新しく使ったということなので、全体の長さとして覚える
            if (value > cooldowns[i] + 5 || cooldowns[i] == 0) cooldownMax[i] = value;
            cooldowns[i] = value;
        }
        WeaponStates.clientBroken = broken > 0;
    }

    public static void setRecipes(List<WeaponRecipe> list) {
        Map<WeaponSeries, WeaponRecipe> map = new EnumMap<>(WeaponSeries.class);
        list.forEach(r -> map.put(r.series(), r));
        recipes = map;
    }

    public static void setGrades(Map<String, Integer> map) {
        grades = map;
    }

    // スキルの段階（1〜4）
    public static int grade(String skill) {
        return grades.getOrDefault(skill, 1);
    }

    // 使っているα・β（0：なし、1：α、2：β）と、開けたもの
    public static int branch(String skill) {
        return grades.getOrDefault(skill + SkillGrades.ACTIVE, 0);
    }

    // slot 番目のキーに置いているスキルの番号
    public static int slot(WeaponKind kind, int slot) {
        return grades.getOrDefault(kind.id + SkillGrades.SLOT + slot, slot);
    }

    // 覚えているか。クリエイティブでは、覚えていなくても使える
    public static boolean learned(WeaponKind kind, int index) {
        return index < WeaponKind.EXTRA || grades.getOrDefault(kind.skill(index) + SkillGrades.LEARNED, 0) == 1
                || Minecraft.getInstance().player != null && Minecraft.getInstance().player.getAbilities().instabuild;
    }

    public static int openBranches(String skill) {
        return grades.getOrDefault(skill + SkillGrades.OPEN, 0);
    }

    public static void openRenseigi(BlockPos pos, int[] values) {
        pity = values;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof RenseigiScreen)) mc.setScreen(new RenseigiScreen(pos));
    }

    public static void tick() {
        if (broken > 0 && --broken == 0) WeaponStates.clientBroken = false;
        if (counter > 0) counter--;
        if (root > 0) root--;
        for (int i = 0; i < 5; i++) if (cooldowns[i] > 0) cooldowns[i]--;
    }

    public static void clear() {
        gauge = 0;
        broken = counter = root = 0;
        for (int i = 0; i < 5; i++) cooldowns[i] = cooldownMax[i] = 0;
        WeaponStates.clientBroken = false;
        recipes = Map.of();
        grades = Map.of();
    }

    // 今持っている武器のゲージ（剣は盾、斧はコンボ、弓は回復、杖はEP、ハンマーはカートリッジ、槍は刻印）
    public static float gauge() {
        return gauge;
    }

    public static int broken() {
        return broken;
    }

    public static boolean counterReady() {
        return counter > 0;
    }

    public static void useCounter() {
        counter = 0;
    }

    // 動けない時間（ランパート）
    public static boolean rooted() {
        return root > 0;
    }

    public static int cooldown(int skill) {
        return cooldowns[skill];
    }

    // 1 が使った直後、0 が使える状態
    public static float cooldownRatio(int skill) {
        return cooldownMax[skill] <= 0 ? 0 : Math.min(1.0F, (float) cooldowns[skill] / cooldownMax[skill]);
    }

    public static WeaponRecipe recipe(WeaponSeries series) {
        return recipes.get(series);
    }

    public static int pity(WeaponSeries series) {
        return series.ordinal() < pity.length ? pity[series.ordinal()] : 0;
    }
}
