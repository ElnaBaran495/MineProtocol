package com.Baran.MineProtocol.regi;

import com.Baran.MineProtocol.enchant.*;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEnchantments {

    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, MineProtocol.MOD_ID);

    // ヤギの角笛に付くエンチャント。武器と盾のものは、武器のスキルに置き換えた
    public static final RegistryObject<Enchantment> BRAVE_NOTE =
            ENCHANTMENTS.register("brave_note", BraveNoteEnchantment::new);

    public static final RegistryObject<Enchantment> HALCYON_NOTE =
            ENCHANTMENTS.register("halcyon_note", HalcyonNoteEnchantment::new);

    public static final RegistryObject<Enchantment> BREAKING_BEAT =
            ENCHANTMENTS.register("breaking_beat", BreakingBeatEnchantment::new);

    public static final RegistryObject<Enchantment> SOLID_GAIN =
            ENCHANTMENTS.register("solid_gain", SolidGainEnchantment::new);
}
