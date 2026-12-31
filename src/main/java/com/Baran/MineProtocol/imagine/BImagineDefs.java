package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

// Bイマジンのアイテムの登録
public class BImagineDefs {

    public static final Map<BKind, RegistryObject<Item>> ITEMS = new EnumMap<>(BKind.class);

    // MineProtocol のコンストラクタから呼ぶ（アイテムの登録に間に合わせるため）
    public static void init() {
        for (BKind kind : BKind.values()) ITEMS.put(kind, MineProtocolItems.ITEMS.register(kind.id, () -> new BImagineItem(kind)));
    }
}
