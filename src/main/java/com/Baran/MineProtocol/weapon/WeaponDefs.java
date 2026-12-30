package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

// 武器とプラグの登録
public class WeaponDefs {

    public static final Map<WeaponKind, Map<WeaponSeries, RegistryObject<Item>>> WEAPONS = new EnumMap<>(WeaponKind.class);
    public static final Map<PlugType, RegistryObject<Item>> PLUGS = new EnumMap<>(PlugType.class);

    // 左手に出す盾。見た目だけに使い、手に入れることはできない
    public static final RegistryObject<Item> SHIELD = MineProtocolItems.ITEMS.register("weapon_shield",
            () -> new Item(new Item.Properties().stacksTo(1)));

    static {
        for (WeaponKind kind : WeaponKind.values()) {
            Map<WeaponSeries, RegistryObject<Item>> items = new EnumMap<>(WeaponSeries.class);
            for (WeaponSeries series : WeaponSeries.values()) {
                items.put(series, series == WeaponSeries.DRAGON_NAIL ? dragonNail(kind)
                        : MineProtocolItems.ITEMS.register(kind.id + "_" + series.id, () -> create(kind, series)));
            }
            WEAPONS.put(kind, items);
        }
        for (PlugType type : PlugType.values()) {
            PLUGS.put(type, MineProtocolItems.ITEMS.register("plug_" + type.id, () -> new PlugItem(type)));
        }
    }

    // 登録の前にこのクラスを読み込ませるために呼ぶ
    public static void init() {
    }

    public static Item weapon(WeaponKind kind, WeaponSeries series) {
        return WEAPONS.get(kind).get(series).get();
    }

    public static Item create(WeaponKind kind, WeaponSeries series) {
        return kind == WeaponKind.SWORD ? new SwordWeaponItem(series) : new ActionWeaponItem(kind, series);
    }

    // ドラゴンネイルは、今あるワールドの武器が消えないように、前のIDのまま使う
    private static RegistryObject<Item> dragonNail(WeaponKind kind) {
        return switch (kind) {
            case SWORD -> MineProtocolItems.DRAGON_EDGE;
            case AXE -> MineProtocolItems.DRAGON_AXE;
            case BOW -> MineProtocolItems.DRAGON_BOW;
            case STAFF -> MineProtocolItems.DRAGON_PICKAXE;
            case HAMMER -> MineProtocolItems.DRAGON_SHOVEL;
            case SPEAR -> MineProtocolItems.DRAGON_HOE;
            case GUITAR -> MineProtocolItems.DRAGON_GUITAR;
        };
    }
}
