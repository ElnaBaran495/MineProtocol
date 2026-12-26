package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// マイクラにない効果を、MOD独自の属性として作る（値は割合。0.1 なら 10%）
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ImagineAttributes {

    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(ForgeRegistries.ATTRIBUTES, MineProtocol.MOD_ID);

    public static final RegistryObject<Attribute> HEAL_BONUS = register("heal_bonus", 10.0D);
    public static final RegistryObject<Attribute> FALL_REDUCTION = register("fall_reduction", 1.0D);
    public static final RegistryObject<Attribute> MINING_SPEED = register("mining_speed", 10.0D);
    public static final RegistryObject<Attribute> HUNGER_REDUCTION = register("hunger_reduction", 1.0D);
    public static final RegistryObject<Attribute> XP_BONUS = register("xp_bonus", 10.0D);
    public static final RegistryObject<Attribute> FIRE_REDUCTION = register("fire_reduction", 1.0D);

    private static RegistryObject<Attribute> register(String name, double max) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute.name." + MineProtocol.MOD_ID + "." + name, 0.0D, 0.0D, max).setSyncable(true));
    }

    @SubscribeEvent
    public static void onModifyAttributes(EntityAttributeModificationEvent event) {
        for (RegistryObject<Attribute> attribute : ATTRIBUTES.getEntries()) {
            event.add(EntityType.PLAYER, attribute.get());
        }
    }
}
