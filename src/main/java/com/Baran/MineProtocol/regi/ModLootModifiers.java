package com.Baran.MineProtocol.regi;

import com.Baran.MineProtocol.loot.AddItemModifier;
import com.Baran.MineProtocol.loot.ImagineLootModifier;
import com.Baran.MineProtocol.loot.QuestLootTracker;
import com.Baran.MineProtocol.loot.ReplaceLootTableModifier;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.PlugLootModifier;
import com.mojang.serialization.Codec;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModLootModifiers {

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MineProtocol.MOD_ID);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> ADD_ITEM =
            LOOT_MODIFIERS.register("add_item", AddItemModifier.CODEC);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> REPLACE_LOOT_TABLE =
            LOOT_MODIFIERS.register("replace_loot_table", ReplaceLootTableModifier.CODEC);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> QUEST_LOOT_TRACKER =
            LOOT_MODIFIERS.register("quest_loot_tracker", QuestLootTracker.CODEC);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> IMAGINE_LOOT =
            LOOT_MODIFIERS.register("imagine_loot", ImagineLootModifier.CODEC);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> PLUG_LOOT =
            LOOT_MODIFIERS.register("plug_loot", PlugLootModifier.CODEC);
}
