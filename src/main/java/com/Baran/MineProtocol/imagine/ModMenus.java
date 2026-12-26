package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MineProtocol.MOD_ID);

    public static final RegistryObject<MenuType<ImagineMenu>> IMAGINE = MENUS.register("imagine",
            () -> IForgeMenuType.create((id, inventory, buf) -> new ImagineMenu(id, inventory)));
}
