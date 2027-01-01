package com.Baran.MineProtocol.shop;

import com.Baran.MineProtocol.regi.ModEnchantments;
import com.Baran.MineProtocol.weapon.PlugItem;
import com.Baran.MineProtocol.weapon.PlugType;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import com.Baran.MineProtocol.imagine.BImagineDefs;
import com.Baran.MineProtocol.imagine.BKind;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import com.Baran.MineProtocol.regi.MineProtocolBlocks.BlockItems;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public class ShopCatalog {

    private static List<ShopEntry> buyList;
    private static List<ShopEntry> sellList;

    public static List<ShopEntry> buy() {
        if (buyList == null) buyList = buildBuy();
        return buyList;
    }

    public static List<ShopEntry> sell() {
        if (sellList == null) sellList = buildSell();
        return sellList;
    }

    private static List<ShopEntry> buildBuy() {
        List<ShopEntry> list = new ArrayList<>();
        Item gc = MineProtocolItems.GC.get();
        Item rose = MineProtocolItems.ROSE.get();
        Item bpp = MineProtocolItems.BPP.get();

        String c = "exchange";
        add(list, c, MineProtocolItems.ROSE, 1, gc, 64);
        add(list, c, MineProtocolItems.BPP, 1, rose, 64);

        c = "material";
        add(list, c, MineProtocolItems.TOKOYO, 8, gc, 4);
        add(list, c, MineProtocolItems.SAZANAMI, 8, gc, 3);
        add(list, c, MineProtocolItems.BASECLAY, 8, gc, 3);
        add(list, c, MineProtocolItems.KANJYOUSEKI, 8, gc, 3);
        add(list, c, MineProtocolItems.SEWAYAKU_G1, 4, gc, 8);
        add(list, c, MineProtocolItems.YAKUZAI_G1, 4, gc, 8);

        c = "consumable";
        add(list, c, MineProtocolItems.KAIHUKU_G1, 1, gc, 30);
        add(list, c, MineProtocolItems.KAIHUKU_G2, 1, gc, 40);
        add(list, c, MineProtocolItems.KAIHUKU_G3, 1, gc, 100);
        add(list, c, MineProtocolItems.KAIHUKU_G4, 1, gc, 120);
        add(list, c, MineProtocolItems.AROMA_G1, 1, gc, 30);
        add(list, c, MineProtocolItems.AROMA_G2, 1, gc, 40);
        add(list, c, MineProtocolItems.AROMA_G3, 1, gc, 100);
        add(list, c, MineProtocolItems.AROMA_G4, 1, gc, 120);
        add(list, c, MineProtocolItems.KOUGEKI_SEIYU, 1, gc, 8);
        add(list, c, MineProtocolItems.MAMORI_SEIYU, 1, gc, 8);
        add(list, c, MineProtocolItems.ASTERIA_CHOCOLATE, 1, gc, 6);
        add(list, c, MineProtocolItems.ASTERIA_CHOCOLATE_B, 1, gc, 12);
        add(list, c, MineProtocolItems.ASTERIA_CHOCOLATE_ULT, 1, gc, 30);
        add(list, c, MineProtocolItems.DORODORO_G1, 1, gc, 30);
        add(list, c, MineProtocolItems.DORODORO_G2, 1, gc, 90);
        add(list, c, MineProtocolItems.TAIKA, 1, gc, 10);
        add(list, c, MineProtocolItems.TAIDO, 1, gc, 10);
        add(list, c, MineProtocolItems.TAIHYOU, 1, gc, 10);
        add(list, c, MineProtocolItems.TAIRAI, 1, gc, 60);
        add(list, c, MineProtocolItems.TAIAN, 1, gc, 10);
        add(list, c, MineProtocolItems.MAGUNIA, 1, rose, 1);

        c = "gear";
        add(list, c, MineProtocolItems.UNION_PASTE, 4, gc, 8);
        add(list, c, MineProtocolItems.ASTERIA_FISHING_ROD, 1, gc, 30);
        add(list, c, MineProtocolItems.FISH_STICK, 1, rose, 1);
        add(list, c, MineProtocolItems.TORANOMAKI_G1, 1, rose, 2);
        add(list, c, MineProtocolItems.TORANOMAKI_G3, 1, rose, 24);
        // 単体ステータス系のプラグ。値段は G1〜G4 の順
        int[] plugPrices = {2, 5, 16, 48};
        for (PlugType plug : PlugType.of(PlugType.Group.SINGLE)) {
            for (int grade = 1; grade <= plug.maxGrade; grade++) list.add(new ShopEntry(c, PlugItem.create(plug, grade), rose, plugPrices[grade - 1]));
        }
        // スキル全部に効くプラグ
        int[] allPrices = {4, 10, 32};
        for (PlugType plug : List.of(PlugType.ALL_POWER, PlugType.ALL_SUPPORT)) {
            for (int grade = 1; grade <= plug.maxGrade; grade++) list.add(new ShopEntry(c, PlugItem.create(plug, grade), rose, allPrices[grade - 1]));
        }
        // ヤギの角笛のエンチャント（虎の巻から出なくなったので、ここで売る）
        for (RegistryObject<Enchantment> horn : List.of(ModEnchantments.BRAVE_NOTE, ModEnchantments.HALCYON_NOTE,
                ModEnchantments.SOLID_GAIN, ModEnchantments.BREAKING_BEAT)) {
            list.add(new ShopEntry(c, EnchantedBookItem.createForEnchantment(new EnchantmentInstance(horn.get(), 1)), rose, 4));
        }

        c = "decor";
        add(list, c, BlockItems.ITYAN_BLOCK_ITEM, 1, gc, 20);
        add(list, c, BlockItems.GOBU_BLOCK_ITEM, 4, gc, 16);
        add(list, c, BlockItems.NAPPO_BLOCK_ITEM, 4, gc, 16);
        add(list, c, BlockItems.GREEN_NAPPO_BLOCK_ITEM, 4, gc, 16);
        add(list, c, BlockItems.YELLOW_GOBU_BLOCK_ITEM, 4, rose, 1);
        add(list, c, BlockItems.RED_GOBU_BLOCK_ITEM, 4, rose, 1);
        add(list, c, BlockItems.RED_NAPPO_BLOCK_ITEM, 4, rose, 1);
        add(list, c, BlockItems.SILVER_NAPPO_BLOCK_ITEM, 1, rose, 8);

        // 作れない特別なイマジン（★1）。マスターが追加した分は序盤向けの値段
        c = "imagine";
        add(list, c, ImagineDefs.ITEMS.get("e_shintaku_no_miko"), 1, gc, 24);
        add(list, c, ImagineDefs.ITEMS.get("e_kamigami_ni_mamorareshi_tochi"), 1, gc, 24);
        add(list, c, ImagineDefs.ITEMS.get("e_hanabi_wa_yoru"), 1, gc, 32);
        add(list, c, ImagineDefs.ITEMS.get("e_geboku_ni_meromero"), 1, gc, 16);
        add(list, c, ImagineDefs.ITEMS.get("e_muuku_no_nawabari"), 1, gc, 16);
        add(list, c, ImagineDefs.ITEMS.get("e_zombie_horse"), 1, rose, 2);

        // NPCのBイマジン。αはローズオーブ、βはBPポイント
        c = "battle";
        add(list, c, BImagineDefs.ITEMS.get(BKind.FESTE_A), 1, rose, 1);
        add(list, c, BImagineDefs.ITEMS.get(BKind.EINRAIN_A), 1, rose, 1);
        add(list, c, BImagineDefs.ITEMS.get(BKind.FESTE_B), 1, bpp, 1);
        add(list, c, BImagineDefs.ITEMS.get(BKind.EINRAIN_B), 1, bpp, 1);

        // 魚のイデアは、本物の魚と交換する
        add(list, c, MineProtocolItems.IDEA_AJI, 1, MineProtocolItems.KOAZI.get(), 1);
        add(list, c, MineProtocolItems.IDEA_AJI, 3, MineProtocolItems.MAAZI.get(), 1);
        add(list, c, MineProtocolItems.IDEA_SUZUME, 1, MineProtocolItems.SUZUME.get(), 1);
        add(list, c, MineProtocolItems.IDEA_SUZUME, 3, MineProtocolItems.OOSUZUME.get(), 1);
        add(list, c, MineProtocolItems.IDEA_KUJYAKU, 1, MineProtocolItems.KUJYAKU.get(), 1);
        add(list, c, MineProtocolItems.IDEA_KUJYAKU, 3, MineProtocolItems.OOKUJYAKU.get(), 1);
        add(list, c, MineProtocolItems.IDEA_HUGU, 1, MineProtocolItems.HUGU.get(), 1);
        add(list, c, MineProtocolItems.IDEA_HUGU, 3, MineProtocolItems.OOHUGU.get(), 1);
        add(list, c, MineProtocolItems.IDEA_ANKOU, 1, MineProtocolItems.ANKOU.get(), 1);
        add(list, c, MineProtocolItems.IDEA_ANKOU, 3, MineProtocolItems.OOANKOU.get(), 1);
        add(list, c, MineProtocolItems.IDEA_KATUO, 3, MineProtocolItems.KATUO.get(), 1);
        add(list, c, MineProtocolItems.IDEA_KATUO, 3, MineProtocolItems.OOKATUO.get(), 1);
        add(list, c, MineProtocolItems.IDEA_TUNA, 3, MineProtocolItems.TUNA.get(), 1);
        add(list, c, MineProtocolItems.IDEA_TUNA, 3, MineProtocolItems.OOTUNA.get(), 1);
        return List.copyOf(list);
    }

    private static List<ShopEntry> buildSell() {
        List<ShopEntry> list = new ArrayList<>();
        Item gc = MineProtocolItems.GC.get();
        Item rose = MineProtocolItems.ROSE.get();
        Item bpp = MineProtocolItems.BPP.get();

        String c = "exchange";
        add(list, c, MineProtocolItems.ROSE, 1, gc, 64);
        add(list, c, MineProtocolItems.BPP, 1, rose, 64);

        c = "fish";
        add(list, c, MineProtocolItems.KOAZI, 1, gc, 1);
        add(list, c, MineProtocolItems.MAAZI, 1, gc, 2);
        add(list, c, MineProtocolItems.SUZUME, 1, gc, 2);
        add(list, c, MineProtocolItems.OOSUZUME, 1, gc, 5);
        add(list, c, MineProtocolItems.KUJYAKU, 1, gc, 2);
        add(list, c, MineProtocolItems.OOKUJYAKU, 1, gc, 5);
        add(list, c, MineProtocolItems.HUGU, 1, gc, 6);
        add(list, c, MineProtocolItems.OOHUGU, 1, gc, 15);
        add(list, c, MineProtocolItems.ANKOU, 1, gc, 10);
        add(list, c, MineProtocolItems.OOANKOU, 1, gc, 40);
        add(list, c, MineProtocolItems.KATUO, 1, bpp, 1);
        add(list, c, MineProtocolItems.OOKATUO, 1, bpp, 3);
        add(list, c, MineProtocolItems.TUNA, 1, bpp, 16);
        add(list, c, MineProtocolItems.OOTUNA, 1, bpp, 64);
        add(list, c, Items.COD, 1, gc, 1);
        add(list, c, Items.SALMON, 1, gc, 1);
        add(list, c, Items.TROPICAL_FISH, 1, gc, 3);
        add(list, c, Items.PUFFERFISH, 1, gc, 3);

        c = "loot";
        add(list, c, MineProtocolItems.DOUTEKI_KAKERA, 1, gc, 2);
        add(list, c, MineProtocolItems.DOUTEKI_KESSYOU, 1, gc, 6);
        add(list, c, MineProtocolItems.ASTERIAINGOT, 1, gc, 4);
        add(list, c, MineProtocolItems.KAIHUKUINGOT, 1, gc, 1);
        add(list, c, BlockItems.GOLD_NAPPO_BLOCK_ITEM, 1, bpp, 1);

        c = "treasure";
        add(list, c, Items.COPPER_INGOT, 8, gc, 1);
        add(list, c, Items.LAPIS_LAZULI, 4, gc, 1);
        add(list, c, Items.AMETHYST_SHARD, 2, gc, 1);
        add(list, c, Items.EMERALD, 1, gc, 2);
        add(list, c, Items.GOLD_INGOT, 1, gc, 4);
        add(list, c, Items.DIAMOND, 1, gc, 16);
        add(list, c, Items.HEART_OF_THE_SEA, 1, rose, 1);
        add(list, c, Items.WITHER_SKELETON_SKULL, 1, rose, 2);
        add(list, c, Items.NETHERITE_INGOT, 1, rose, 3);
        add(list, c, Items.ENCHANTED_GOLDEN_APPLE, 1, rose, 3);
        add(list, c, Items.NETHER_STAR, 1, rose, 8);
        add(list, c, Items.DRAGON_HEAD, 1, rose, 8);
        add(list, c, Items.DRAGON_EGG, 1, bpp, 1);
        return List.copyOf(list);
    }

    private static void add(List<ShopEntry> list, String category, RegistryObject<? extends Item> goods, int count, Item currency, int price) {
        list.add(new ShopEntry(category, new ItemStack(goods.get(), count), currency, price));
    }

    private static void add(List<ShopEntry> list, String category, ItemLike goods, int count, Item currency, int price) {
        list.add(new ShopEntry(category, new ItemStack(goods, count), currency, price));
    }
}
