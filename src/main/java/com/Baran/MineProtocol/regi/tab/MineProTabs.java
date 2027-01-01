package com.Baran.MineProtocol.regi.tab;

import com.Baran.MineProtocol.imagine.BImagineDefs;
import com.Baran.MineProtocol.imagine.BKind;
import com.Baran.MineProtocol.imagine.EImagineItem;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import com.Baran.MineProtocol.weapon.PlugItem;
import com.Baran.MineProtocol.weapon.PlugType;
import com.Baran.MineProtocol.weapon.WeaponData;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

// クリエイティブのタブ：アイテム、武器、Eイマジン、Bイマジン、Mイマジン。並べる順番は MineProMain
public class MineProTabs {

    public static final DeferredRegister<CreativeModeTab> MOD_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MineProtocol.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MinePro_Main = tab("minepro_main", null, () -> new ItemStack(MineProtocolItems.TOKOYO.get()),
            (param, output) -> {
                for (Item item : MineProMain.ITEMS) output.accept(item);
            });

    public static final RegistryObject<CreativeModeTab> WEAPONS = tab("minepro_weapons", MinePro_Main, () -> new ItemStack(WeaponDefs.weapon(WeaponKind.SWORD, WeaponSeries.DRAGON_NAIL)),
            (param, output) -> {
                for (Item item : MineProMain.CRAFT) output.accept(item);
                // 武器はソケット4個のものを、プラグは G1〜G4 を並べる
                for (WeaponKind kind : WeaponKind.values()) {
                    for (WeaponSeries series : WeaponSeries.values()) {
                        output.accept(WeaponData.withSockets(new ItemStack(WeaponDefs.weapon(kind, series)), WeaponData.MAX_SOCKETS));
                    }
                }
                for (PlugType plug : PlugType.values()) {
                    for (int grade = 1; grade <= plug.maxGrade; grade++) output.accept(PlugItem.create(plug, grade));
                }
                for (Item item : MineProMain.GEAR) output.accept(item);
            });

    public static final RegistryObject<CreativeModeTab> E_IMAGINES = tab("minepro_e_imagines", WEAPONS, () -> new ItemStack(ImagineDefs.get("e_uribo")),
            (param, output) -> {
                // ソケットの形ごとに、手に入りやすいものから。★1〜3を並べるので、1行に3種類入る
                List<EImagineItem> list = ImagineDefs.ITEMS.values().stream().map(item -> (EImagineItem) item.get())
                        .sorted(Comparator.comparing(EImagineItem::shape).thenComparing(EImagineItem::tier)).toList();
                for (EImagineItem imagine : list) {
                    for (int star = 1; star <= EImagineItem.MAX_STAR; star++) output.accept(EImagineItem.withStar(new ItemStack(imagine), star));
                }
            });

    public static final RegistryObject<CreativeModeTab> B_IMAGINES = tab("minepro_b_imagines", E_IMAGINES, () -> new ItemStack(BImagineDefs.ITEMS.get(BKind.PINK_URIBO).get()),
            (param, output) -> {
                Set<BKind> kinds = new LinkedHashSet<>(Arrays.asList(MineProMain.IMAGINES));
                kinds.addAll(Arrays.asList(BKind.values()));
                for (BKind kind : kinds) output.accept(BImagineDefs.ITEMS.get(kind).get());
                // イデアも、同じ順番で並べる
                for (BKind kind : kinds) {
                    Item idea = idea(kind);
                    if (idea != null) output.accept(idea);
                }
            });

    // まだ中身がないので、ゲームには出てこない。Mイマジンを足すと、自動で出てくる
    public static final RegistryObject<CreativeModeTab> M_IMAGINES = tab("minepro_m_imagines", B_IMAGINES, () -> new ItemStack(Items.SADDLE),
            (param, output) -> {
            });

    private static RegistryObject<CreativeModeTab> tab(String id, @Nullable RegistryObject<CreativeModeTab> before, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator items) {
        return MOD_TABS.register(id, () -> {
            CreativeModeTab.Builder builder = CreativeModeTab.builder().icon(icon).title(Component.translatable("itemGroup." + id)).displayItems(items);
            return (before == null ? builder : builder.withTabsBefore(before.getId())).build();
        });
    }

    // そのBイマジンの材料になるイデア。NPCのように、ないものもある
    @Nullable
    private static Item idea(BKind kind) {
        String id = kind == BKind.NAPPO_A ? "idea_nappo" : "idea_" + kind.id.substring(2);
        ResourceLocation name = new ResourceLocation(MineProtocol.MOD_ID, id);
        return ForgeRegistries.ITEMS.containsKey(name) ? ForgeRegistries.ITEMS.getValue(name) : null;
    }
}
