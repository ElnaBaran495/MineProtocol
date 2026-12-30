package com.Baran.MineProtocol.weapon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// 武器に記録するデータ（ソケットの数、着けたプラグ）の読み書き。NBT を触るのはこのクラスだけにして、別バージョンへ移しやすくする
public class WeaponData {

    public static final int MAX_SOCKETS = 4;
    private static final String SOCKETS = "Sockets";
    private static final String PLUGS = "Plugs";

    public record Plug(PlugType type, int grade) {
    }

    // 記録がない武器（前からある剣）は1個
    public static int sockets(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(SOCKETS) ? 1 : Math.max(1, Math.min(tag.getInt(SOCKETS), MAX_SOCKETS));
    }

    public static ItemStack withSockets(ItemStack stack, int sockets) {
        stack.getOrCreateTag().putInt(SOCKETS, sockets);
        return stack;
    }

    // 1個40%、2個35%、3個20%、4個5%
    public static int randomSockets(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 40 ? 1 : roll < 75 ? 2 : roll < 95 ? 3 : 4;
    }

    public static List<Plug> plugs(ItemStack stack) {
        List<Plug> list = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        if (tag == null) return list;
        for (Tag t : tag.getList(PLUGS, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            PlugType type = PlugType.byId(c.getString("Id"));
            if (type != null) list.add(new Plug(type, c.getInt("G")));
        }
        return list;
    }

    private static void setPlugs(ItemStack stack, List<Plug> plugs) {
        ListTag list = new ListTag();
        for (Plug plug : plugs) {
            CompoundTag c = new CompoundTag();
            c.putString("Id", plug.type().id);
            c.putInt("G", plug.grade());
            list.add(c);
        }
        stack.getOrCreateTag().put(PLUGS, list);
    }

    public static int usedSockets(ItemStack stack) {
        return plugs(stack).stream().mapToInt(p -> p.type().cost(p.grade())).sum();
    }

    // スキル系のプラグの値（強撃なら威力、短縮ならクールタイムの割合）
    public static double skillBonus(ItemStack stack, int skill, boolean power) {
        // 全部に効くプラグ：強撃は攻撃スキル全部、短縮は補助スキル全部
        boolean all = power || stack.getItem() instanceof WeaponItem w && w.kind().support(skill);
        return plugs(stack).stream().filter(p -> p.type().power == power && (p.type().skill == skill || all && p.type().skill == PlugType.ALL))
                .mapToDouble(p -> p.type().skillValue(p.grade())).sum();
    }

    // 空きが足りて、名前もGも同じプラグが着いていなければ着けられる（勇猛G1と勇猛G2は一緒に着けられる）。スキル系は決まった武器種だけ
    public static boolean canAttach(ItemStack weapon, PlugType type, int grade) {
        if (type.kind != null && !(weapon.getItem() instanceof WeaponItem w && w.kind() == type.kind)) return false;
        return usedSockets(weapon) + type.cost(grade) <= sockets(weapon) && plugs(weapon).stream().noneMatch(p -> p.type() == type && p.grade() == grade);
    }

    public static void attach(ItemStack weapon, PlugType type, int grade) {
        List<Plug> plugs = plugs(weapon);
        plugs.add(new Plug(type, grade));
        setPlugs(weapon, plugs);
    }

    public static Plug detach(ItemStack weapon, int index) {
        List<Plug> plugs = plugs(weapon);
        if (index < 0 || index >= plugs.size()) return null;
        Plug removed = plugs.remove(index);
        setPlugs(weapon, plugs);
        return removed;
    }
}
