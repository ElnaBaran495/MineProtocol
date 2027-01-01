package com.Baran.MineProtocol.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraft.world.effect.MobEffect;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.Baran.MineProtocol.main.MineProtocol.MOD_ID;

public class ModEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MOD_ID);

    // ドロドロ
    public static final RegistryObject<MobEffect> DOUBLE_DROPS =
            EFFECTS.register("double_drops", () -> new DoubleDropEffect());

    //耐雷
    public static final RegistryObject<MobEffect> THUNDER_IMMUNITY =
            EFFECTS.register("thunder_immunity", ThunderImmunityEffect::new);

    //耐氷
    public static final RegistryObject<MobEffect> NO_SLIP =
            EFFECTS.register("no_slip", NoSlipEffect::new);

    //耐土
    public static final RegistryObject<MobEffect> NO_SUFFOCATION =
            EFFECTS.register("no_suffocation", NoSuffocationEffect::new);

    //耐闇
    public static final RegistryObject<MobEffect> DRAGON_BREATH_IMMUNITY =
            EFFECTS.register("dragon_breath_immunity", DragonBreathImmunityEffect::new);

    // 武器のバフの残り時間を見せるもの。キーはスキルのID
    public static final Map<String, RegistryObject<MobEffect>> WEAPON_BUFFS = new LinkedHashMap<>();

    static {
        for (String skill : new String[]{"rampart", "glitter_mode", "war_cry", "concentrate", "rock_body", "twin_flash",
                "regeneration", "taunt", "fortress", "hate_collect", "burning_rush", "blood_axe", "ignition",
                "hunter_spirit", "sagittarius", "thunder_sphere", "follow_bullet",
                "cure_cartridge", "over_reload", "fast_draw", "hunting_zone", "mark_trigger", "prepare_mode",
                "brave_note", "guitar_amp", "high_spirit",
                "medical_chord", "routers_song", "halcyon_note", "solid_gain", "spirit_charge",
                "b_nappo_a", "b_cat", "b_chicken", "b_feste_b", "b_einrain_a",
                "b_cow", "b_piglin", "b_iron_golem",
                "b_ocelot", "b_parrot", "b_turtle", "b_camel", "b_strider", "b_wolf", "b_panda"}) {
            WEAPON_BUFFS.put(skill, EFFECTS.register("buff_" + skill, () -> new WeaponBuffEffect(skill)));
        }
    }

    public static void register() {
        EFFECTS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
