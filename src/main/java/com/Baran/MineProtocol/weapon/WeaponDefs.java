package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

// 武器とプラグの登録
public class WeaponDefs {

    public static final Map<WeaponSeries, RegistryObject<Item>> SWORDS = new EnumMap<>(WeaponSeries.class);
    public static final Map<PlugType, RegistryObject<Item>> PLUGS = new EnumMap<>(PlugType.class);

    // 左手に出す盾。見た目だけに使い、手に入れることはできない
    public static final RegistryObject<Item> SHIELD = MineProtocolItems.ITEMS.register("weapon_shield",
            () -> new Item(new Item.Properties().stacksTo(1)));

    static {
        for (WeaponSeries series : WeaponSeries.values()) {
            // ドラゴンネイルは今あるワールドの剣が消えないように、前のIDのまま使う
            SWORDS.put(series, series == WeaponSeries.DRAGON_NAIL ? MineProtocolItems.DRAGON_EDGE
                    : MineProtocolItems.ITEMS.register("sword_" + series.id, () -> new SwordWeaponItem(series)));
        }
        for (PlugType type : PlugType.values()) {
            PLUGS.put(type, MineProtocolItems.ITEMS.register("plug_" + type.id, () -> new PlugItem(type)));
        }
    }

    // 登録の前にこのクラスを読み込ませるために呼ぶ
    public static void init() {
    }

    public static Item weapon(WeaponKind kind, WeaponSeries series) {
        return switch (kind) {
            case SWORD -> SWORDS.get(series).get();
        };
    }
}
