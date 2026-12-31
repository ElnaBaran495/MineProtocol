package com.Baran.MineProtocol.main;

import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.effect.ModEffects;
import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.imagine.ImagineAttributes;
import com.Baran.MineProtocol.imagine.BImagineDefs;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import com.Baran.MineProtocol.imagine.ModMenus;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import com.Baran.MineProtocol.regi.ModEnchantments;
import com.Baran.MineProtocol.regi.ModLootModifiers;
import com.Baran.MineProtocol.regi.tab.MineProTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("mineprotocol")
public class MineProtocol {

    public static final String MOD_ID = "mineprotocol";

    public MineProtocol(){

        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ImagineDefs.init();
        BImagineDefs.init();
        WeaponDefs.init();
        ModEntities.ENTITY_TYPES.register(bus);
        MineProtocolItems.ITEMS.register(bus);
        MineProtocolBlocks.Blocks.BLOCKS.register(bus);
        MineProtocolBlocks.BlockItems.BLOCK_ITEMS.register(bus);
        MineProTabs.MOD_TABS.register(bus);
        ModEnchantments.ENCHANTMENTS.register(bus);
        MineProtocolBlocks.BlockEntities.BLOCK_ENTITIES.register(bus);
        ModEffects.register();
        ModLootModifiers.LOOT_MODIFIERS.register(bus);
        ModMenus.MENUS.register(bus);
        ImagineAttributes.ATTRIBUTES.register(bus);
        ModNetwork.register();
    }
}
