package com.Baran.MineProtocol.regi.tab;

import com.Baran.MineProtocol.weapon.PlugItem;
import com.Baran.MineProtocol.weapon.PlugType;
import com.Baran.MineProtocol.weapon.WeaponData;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import com.Baran.MineProtocol.imagine.BImagineDefs;
import com.Baran.MineProtocol.imagine.EImagineItem;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class MineProTabs {

    public static final DeferredRegister<CreativeModeTab> MOD_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MineProtocol.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MinePro_Main = MOD_TABS.register("minepro_main",
            ()-> {return CreativeModeTab.builder()
                    .icon(()->new ItemStack(MineProtocolItems.TOKOYO.get()))
                    .title(Component.translatable("itemGroup.minepro_main"))
                    .displayItems((param,output)->{
                        for(Item item:MineProMain.items){
                            output.accept(item);
                        }
                        // 武器はソケット4個のものを、プラグは G1〜G4 を並べる
                        for (WeaponKind kind : WeaponKind.values()) {
                            for (WeaponSeries series : WeaponSeries.values()) {
                                output.accept(WeaponData.withSockets(new ItemStack(WeaponDefs.weapon(kind, series)), WeaponData.MAX_SOCKETS));
                            }
                        }
                        for (PlugType plug : PlugType.values()) {
                            for (int grade = 1; grade <= plug.maxGrade; grade++) output.accept(PlugItem.create(plug, grade));
                        }
                        for (RegistryObject<Item> imagine : BImagineDefs.ITEMS.values()) output.accept(imagine.get());
                        // Eイマジンは★1〜3を並べる
                        for (RegistryObject<Item> imagine : ImagineDefs.ITEMS.values()) {
                            for (int star = 1; star <= EImagineItem.MAX_STAR; star++) {
                                output.accept(EImagineItem.withStar(new ItemStack(imagine.get()), star));
                            }
                        }
                    })
                    .build();
    });

}
