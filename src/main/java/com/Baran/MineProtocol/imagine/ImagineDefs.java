package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Eイマジンの一覧（Eイマジン設計書から作った）。アイテムの登録、ドロップ、宝箱の中身をここにまとめる
public class ImagineDefs {

    public enum Tier { COMMON, RARE, EPIC, SPECIAL }

    public static final Map<String, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();

    // 敵を倒したときのドロップ（プレイヤーが倒したときだけ）
    public record Drop(String item, float chance) {
    }

    public static final Map<ResourceLocation, Drop> DROPS = new HashMap<>();

    // 宝箱の中身（宝箱を開けたとき、それぞれの確率で1個入る）
    public static final Map<ResourceLocation, List<Drop>> CHESTS = new HashMap<>();

    private static void def(String id, ImagineShape shape, Tier tier, EImagineItem.Colors colors, EImagineItem.Stat... stats) {
        ITEMS.put(id, MineProtocolItems.ITEMS.register(id, () -> new EImagineItem(shape, tier, colors, List.of(stats))));
    }

    private static EImagineItem.Colors egg(String entity) {
        return EImagineItem.Colors.egg(new ResourceLocation(entity));
    }

    private static EImagineItem.Colors colors(int primary, int secondary) {
        return EImagineItem.Colors.fixed(primary, secondary);
    }

    private static void chest(String table, String item, float chance) {
        CHESTS.computeIfAbsent(new ResourceLocation("minecraft", table), k -> new ArrayList<>()).add(new Drop(item, chance));
    }

    public static Item get(String id) {
        RegistryObject<Item> item = ITEMS.get(id);
        return item == null ? null : item.get();
    }

    // MineProtocol のコンストラクタから呼ぶ（アイテムの登録に間に合わせるため）
    public static void init() {
        def("e_zombie", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:zombie"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false));
        def("e_husk", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:husk"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false));
        def("e_cow", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:cow"),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_pig", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:pig"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false));
        def("e_sheep", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:sheep"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false));
        def("e_chicken", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:chicken"),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_villager", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:villager"),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 2.0}, false));
        def("e_zombie_villager", ImagineShape.CLOVER, Tier.COMMON, egg("minecraft:zombie_villager"),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_mooshroom", ImagineShape.CLOVER, Tier.RARE, egg("minecraft:mooshroom"),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.2, 0.3}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_panda", ImagineShape.CLOVER, Tier.RARE, egg("minecraft:panda"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{3.0, 4.0, 6.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_turtle", ImagineShape.CLOVER, Tier.RARE, egg("minecraft:turtle"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{3.0, 4.0, 6.0}, false),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_axolotl", ImagineShape.CLOVER, Tier.RARE, egg("minecraft:axolotl"),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.2, 0.3}, true),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.0, 0.03, 0.05}, true));
        def("e_sniffer", ImagineShape.CLOVER, Tier.RARE, egg("minecraft:sniffer"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{3.0, 4.0, 6.0}, false),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_hoglin", ImagineShape.CLOVER, Tier.RARE, egg("minecraft:hoglin"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{3.0, 4.0, 6.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_wither", ImagineShape.CLOVER, Tier.EPIC, egg("minecraft:wither"),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{4.0, 6.0, 8.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.5, 1.0, 1.5}, false));
        def("e_iron_golem", ImagineShape.MOUNTAIN, Tier.RARE, egg("minecraft:iron_golem"),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_shulker", ImagineShape.MOUNTAIN, Tier.RARE, egg("minecraft:shulker"),
                new EImagineItem.Stat(() -> Attributes.ARMOR_TOUGHNESS, AttributeModifier.Operation.ADDITION, new double[]{1.5, 2.0, 3.0}, false),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{0.0, 2.0, 2.0}, false));
        def("e_ravager", ImagineShape.MOUNTAIN, Tier.RARE, egg("minecraft:ravager"),
                new EImagineItem.Stat(() -> Attributes.KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_guardian", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:guardian"),
                new EImagineItem.Stat(() -> Attributes.ARMOR_TOUGHNESS, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 1.5}, false));
        def("e_stray", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:stray"),
                new EImagineItem.Stat(() -> Attributes.ARMOR_TOUGHNESS, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_snow_golem", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:snow_golem"),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{1.0, 2.0, 3.0}, false));
        def("e_polar_bear", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:polar_bear"),
                new EImagineItem.Stat(() -> Attributes.KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION, new double[]{0.05, 0.1, 0.15}, true));
        def("e_llama", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:llama"),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{1.0, 2.0, 3.0}, false));
        def("e_wither_skeleton", ImagineShape.MOUNTAIN, Tier.RARE, egg("minecraft:wither_skeleton"),
                new EImagineItem.Stat(() -> Attributes.ARMOR_TOUGHNESS, AttributeModifier.Operation.ADDITION, new double[]{1.5, 2.0, 3.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_piglin_brute", ImagineShape.MOUNTAIN, Tier.RARE, egg("minecraft:piglin_brute"),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_zoglin", ImagineShape.MOUNTAIN, Tier.RARE, egg("minecraft:zoglin"),
                new EImagineItem.Stat(() -> Attributes.KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_cat", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:cat"),
                new EImagineItem.Stat(ImagineAttributes.FALL_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.25, 0.35}, true),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.0, 0.0, 0.05}, true));
        def("e_goat", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:goat"),
                new EImagineItem.Stat(() -> Attributes.KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION, new double[]{0.05, 0.1, 0.15}, true));
        def("e_phantom", ImagineShape.MOUNTAIN, Tier.COMMON, egg("minecraft:phantom"),
                new EImagineItem.Stat(ImagineAttributes.FALL_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.25, 0.35}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 1.5}, false));
        def("e_elder_guardian", ImagineShape.MOUNTAIN, Tier.EPIC, egg("minecraft:elder_guardian"),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{3.0, 4.0, 6.0}, false),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{1.0, 2.0, 2.0}, false));
        def("e_skeleton", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:skeleton"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_pillager", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:pillager"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.05, 0.08, 0.1}, true));
        def("e_piglin", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:piglin"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.05, 0.08, 0.1}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 2.0}, false));
        def("e_zombified_piglin", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:zombified_piglin"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 2.0}, false));
        def("e_wolf", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:wolf"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_fox", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:fox"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.05, 0.08, 0.1}, true));
        def("e_bee", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:bee"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.05, 0.08, 0.1}, true));
        def("e_creeper", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:creeper"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_cave_spider", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:cave_spider"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.05, 0.08, 0.1}, true),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.0, 0.0, 0.05}, true));
        def("e_drowned", ImagineShape.ARROW, Tier.COMMON, egg("minecraft:drowned"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_vindicator", ImagineShape.ARROW, Tier.RARE, egg("minecraft:vindicator"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{1.5, 2.0, 3.0}, false),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_vex", ImagineShape.ARROW, Tier.RARE, egg("minecraft:vex"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.08, 0.1, 0.15}, true),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.0, 0.03, 0.05}, true));
        def("e_blaze", ImagineShape.ARROW, Tier.RARE, egg("minecraft:blaze"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{2.0, 3.0, 4.0}, false),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_warden", ImagineShape.ARROW, Tier.EPIC, egg("minecraft:warden"),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{3.0, 4.0, 5.0}, false),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.0, 2.0}, false));
        def("e_spider", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:spider"),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.04, 0.06, 0.08}, true));
        def("e_horse", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:horse"),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.04, 0.06, 0.08}, true));
        def("e_camel", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:camel"),
                new EImagineItem.Stat(ForgeMod.ENTITY_REACH, AttributeModifier.Operation.ADDITION, new double[]{0.5, 0.75, 1.0}, false),
                new EImagineItem.Stat(ForgeMod.BLOCK_REACH, AttributeModifier.Operation.ADDITION, new double[]{0.5, 0.75, 1.0}, false));
        def("e_silverfish", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:silverfish"),
                new EImagineItem.Stat(ImagineAttributes.MINING_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 2.0}, false));
        def("e_endermite", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:endermite"),
                new EImagineItem.Stat(ForgeMod.ENTITY_REACH, AttributeModifier.Operation.ADDITION, new double[]{0.5, 0.75, 1.0}, false),
                new EImagineItem.Stat(ForgeMod.BLOCK_REACH, AttributeModifier.Operation.ADDITION, new double[]{0.5, 0.75, 1.0}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 1.5}, false));
        def("e_squid", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:squid"),
                new EImagineItem.Stat(ForgeMod.SWIM_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.2, 0.3}, true));
        def("e_cod", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:cod"),
                new EImagineItem.Stat(ForgeMod.SWIM_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.2, 0.3}, true));
        def("e_rabbit", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:rabbit"),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.04, 0.06, 0.08}, true));
        def("e_mule", ImagineShape.WINDMILL, Tier.COMMON, egg("minecraft:mule"),
                new EImagineItem.Stat(ImagineAttributes.MINING_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_enderman", ImagineShape.WINDMILL, Tier.RARE, egg("minecraft:enderman"),
                new EImagineItem.Stat(ForgeMod.ENTITY_REACH, AttributeModifier.Operation.ADDITION, new double[]{0.75, 1.0, 1.5}, false),
                new EImagineItem.Stat(ForgeMod.BLOCK_REACH, AttributeModifier.Operation.ADDITION, new double[]{0.75, 1.0, 1.5}, false),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_dolphin", ImagineShape.WINDMILL, Tier.RARE, egg("minecraft:dolphin"),
                new EImagineItem.Stat(ForgeMod.SWIM_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.2, 0.3, 0.4}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_strider", ImagineShape.WINDMILL, Tier.RARE, egg("minecraft:strider"),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.06, 0.08, 0.1}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_zombie_horse", ImagineShape.WINDMILL, Tier.RARE, egg("minecraft:zombie_horse"),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.06, 0.08, 0.1}, true),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{0.0, 2.0, 2.0}, false));
        def("e_skeleton_horse", ImagineShape.WINDMILL, Tier.RARE, egg("minecraft:skeleton_horse"),
                new EImagineItem.Stat(ForgeMod.SWIM_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.2, 0.3, 0.4}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_glow_squid", ImagineShape.WINDMILL, Tier.RARE, egg("minecraft:glow_squid"),
                new EImagineItem.Stat(ImagineAttributes.MINING_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.2, 0.3}, true),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{0.0, 2.0, 2.0}, false));
        def("e_ender_dragon", ImagineShape.WINDMILL, Tier.EPIC, egg("minecraft:ender_dragon"),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.08, 0.1, 0.15}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.5, 1.0, 1.5}, false));
        def("e_witch", ImagineShape.JAR, Tier.COMMON, egg("minecraft:witch"),
                new EImagineItem.Stat(ImagineAttributes.FIRE_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.25, 0.35}, true));
        def("e_slime", ImagineShape.JAR, Tier.COMMON, egg("minecraft:slime"),
                new EImagineItem.Stat(ImagineAttributes.HUNGER_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_magma_cube", ImagineShape.JAR, Tier.COMMON, egg("minecraft:magma_cube"),
                new EImagineItem.Stat(ImagineAttributes.FIRE_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.25, 0.35}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 0.0, 2.0}, false));
        def("e_tropical_fish", ImagineShape.JAR, Tier.COMMON, egg("minecraft:tropical_fish"),
                new EImagineItem.Stat(() -> Attributes.LUCK, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_pufferfish", ImagineShape.JAR, Tier.COMMON, egg("minecraft:pufferfish"),
                new EImagineItem.Stat(ImagineAttributes.HUNGER_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_ocelot", ImagineShape.JAR, Tier.COMMON, egg("minecraft:ocelot"),
                new EImagineItem.Stat(() -> Attributes.LUCK, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_frog", ImagineShape.JAR, Tier.COMMON, egg("minecraft:frog"),
                new EImagineItem.Stat(ImagineAttributes.HUNGER_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_tadpole", ImagineShape.JAR, Tier.COMMON, egg("minecraft:tadpole"),
                new EImagineItem.Stat(ImagineAttributes.XP_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_bat", ImagineShape.JAR, Tier.COMMON, egg("minecraft:bat"),
                new EImagineItem.Stat(ImagineAttributes.XP_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_salmon", ImagineShape.JAR, Tier.COMMON, egg("minecraft:salmon"),
                new EImagineItem.Stat(ImagineAttributes.HUNGER_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.15, 0.2}, true));
        def("e_trader_llama", ImagineShape.JAR, Tier.COMMON, egg("minecraft:trader_llama"),
                new EImagineItem.Stat(() -> Attributes.LUCK, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_parrot", ImagineShape.JAR, Tier.COMMON, egg("minecraft:parrot"),
                new EImagineItem.Stat(() -> Attributes.LUCK, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.5, 2.0}, false));
        def("e_ghast", ImagineShape.JAR, Tier.RARE, egg("minecraft:ghast"),
                new EImagineItem.Stat(ImagineAttributes.FIRE_REDUCTION, AttributeModifier.Operation.ADDITION, new double[]{0.25, 0.35, 0.5}, true),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 1.5}, false));
        def("e_wandering_trader", ImagineShape.JAR, Tier.RARE, egg("minecraft:wandering_trader"),
                new EImagineItem.Stat(() -> Attributes.LUCK, AttributeModifier.Operation.ADDITION, new double[]{1.5, 2.0, 3.0}, false),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{0.0, 1.0, 2.0}, false));
        def("e_allay", ImagineShape.JAR, Tier.RARE, egg("minecraft:allay"),
                new EImagineItem.Stat(ImagineAttributes.XP_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.15, 0.2, 0.3}, true),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.0, 0.03, 0.05}, true));
        def("e_evoker", ImagineShape.JAR, Tier.EPIC, egg("minecraft:evoker"),
                new EImagineItem.Stat(ImagineAttributes.XP_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.2, 0.3, 0.5}, true),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.0, 2.0}, false));
        def("e_uribo", ImagineShape.CLOVER, Tier.SPECIAL, colors(0xE8C547, 0x8A5A2B),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{2.0, 2.0, 2.0}, false));
        def("e_shintaku_no_miko", ImagineShape.CLOVER, Tier.SPECIAL, colors(0x2FBF71, 0xD8F5E3),
                new EImagineItem.Stat(() -> Attributes.MAX_HEALTH, AttributeModifier.Operation.ADDITION, new double[]{3.0, 3.0, 3.0}, false));
        def("e_jake_no_tegami", ImagineShape.CLOVER, Tier.SPECIAL, colors(0xF1E3C0, 0x9C6B3A),
                new EImagineItem.Stat(ImagineAttributes.HEAL_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.1, 0.1}, true));
        def("e_tooku_ni_nozomu_asterleeds", ImagineShape.MOUNTAIN, Tier.SPECIAL, colors(0x6FA8DC, 0xF4E1A1),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{1.0, 1.0, 1.0}, false));
        def("e_kamigami_ni_mamorareshi_tochi", ImagineShape.MOUNTAIN, Tier.SPECIAL, colors(0x7DAA5B, 0xE6D3A3),
                new EImagineItem.Stat(() -> Attributes.ARMOR, AttributeModifier.Operation.ADDITION, new double[]{2.0, 2.0, 2.0}, false));
        def("e_soto_no_sekai", ImagineShape.ARROW, Tier.SPECIAL, colors(0x4B7BB5, 0xD9E8F5),
                new EImagineItem.Stat(() -> Attributes.ATTACK_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.05, 0.05, 0.05}, true));
        def("e_hanabi_wa_yoru", ImagineShape.ARROW, Tier.SPECIAL, colors(0x2B2D5C, 0xF2C14E),
                new EImagineItem.Stat(() -> Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION, new double[]{2.0, 2.0, 2.0}, false));
        def("e_feste_no_koto", ImagineShape.WINDMILL, Tier.SPECIAL, colors(0xE07A5F, 0xF4F1DE),
                new EImagineItem.Stat(ImagineAttributes.MINING_SPEED, AttributeModifier.Operation.ADDITION, new double[]{0.1, 0.1, 0.1}, true));
        def("e_geboku_ni_meromero", ImagineShape.WINDMILL, Tier.SPECIAL, colors(0xE88FC0, 0x8E3B6E),
                new EImagineItem.Stat(() -> Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL, new double[]{0.03, 0.03, 0.03}, true));
        def("e_muuku_no_nawabari", ImagineShape.JAR, Tier.SPECIAL, colors(0xA8835B, 0x5B4636),
                new EImagineItem.Stat(ImagineAttributes.XP_BONUS, AttributeModifier.Operation.ADDITION, new double[]{0.05, 0.05, 0.05}, true));
        def("e_aoi_umi_no_memory", ImagineShape.JAR, Tier.SPECIAL, colors(0x2E86C1, 0xAED6F1),
                new EImagineItem.Stat(() -> Attributes.LUCK, AttributeModifier.Operation.ADDITION, new double[]{0.5, 0.5, 0.5}, false));

        DROPS.put(new ResourceLocation("minecraft", "entities/zombie"), new Drop("e_zombie", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/husk"), new Drop("e_husk", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/zombie_villager"), new Drop("e_zombie_villager", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/hoglin"), new Drop("e_hoglin", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/wither"), new Drop("e_wither", 1.0F));
        DROPS.put(new ResourceLocation("minecraft", "entities/shulker"), new Drop("e_shulker", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/ravager"), new Drop("e_ravager", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/guardian"), new Drop("e_guardian", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/stray"), new Drop("e_stray", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/wither_skeleton"), new Drop("e_wither_skeleton", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/piglin_brute"), new Drop("e_piglin_brute", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/zoglin"), new Drop("e_zoglin", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/phantom"), new Drop("e_phantom", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/elder_guardian"), new Drop("e_elder_guardian", 1.0F));
        DROPS.put(new ResourceLocation("minecraft", "entities/skeleton"), new Drop("e_skeleton", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/pillager"), new Drop("e_pillager", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/piglin"), new Drop("e_piglin", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/zombified_piglin"), new Drop("e_zombified_piglin", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/creeper"), new Drop("e_creeper", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/cave_spider"), new Drop("e_cave_spider", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/drowned"), new Drop("e_drowned", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/vindicator"), new Drop("e_vindicator", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/vex"), new Drop("e_vex", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/blaze"), new Drop("e_blaze", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/warden"), new Drop("e_warden", 1.0F));
        DROPS.put(new ResourceLocation("minecraft", "entities/spider"), new Drop("e_spider", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/silverfish"), new Drop("e_silverfish", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/endermite"), new Drop("e_endermite", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/enderman"), new Drop("e_enderman", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/skeleton_horse"), new Drop("e_skeleton_horse", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/ender_dragon"), new Drop("e_ender_dragon", 1.0F));
        DROPS.put(new ResourceLocation("minecraft", "entities/witch"), new Drop("e_witch", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/slime"), new Drop("e_slime", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/magma_cube"), new Drop("e_magma_cube", 0.005F));
        DROPS.put(new ResourceLocation("minecraft", "entities/ghast"), new Drop("e_ghast", 0.002F));
        DROPS.put(new ResourceLocation("minecraft", "entities/evoker"), new Drop("e_evoker", 0.02F));

        chest("chests/simple_dungeon", "e_zombie", 0.15F);
        chest("chests/simple_dungeon", "e_skeleton", 0.15F);
        chest("chests/simple_dungeon", "e_spider", 0.15F);
        chest("chests/desert_pyramid", "e_husk", 0.15F);
        chest("chests/underwater_ruin_big", "e_turtle", 0.15F);
        chest("chests/bastion_other", "e_hoglin", 0.15F);
        chest("chests/bastion_other", "e_piglin_brute", 0.15F);
        chest("chests/bastion_other", "e_piglin", 0.15F);
        chest("chests/end_city_treasure", "e_shulker", 0.15F);
        chest("chests/end_city_treasure", "e_enderman", 0.15F);
        chest("chests/igloo_chest", "e_stray", 0.15F);
        chest("chests/nether_bridge", "e_wither_skeleton", 0.15F);
        chest("chests/nether_bridge", "e_blaze", 0.15F);
        chest("chests/pillager_outpost", "e_pillager", 0.15F);
        chest("chests/pillager_outpost", "e_allay", 0.15F);
        chest("chests/abandoned_mineshaft", "e_cave_spider", 0.15F);
        chest("chests/abandoned_mineshaft", "e_bat", 0.15F);
        chest("chests/shipwreck_supply", "e_drowned", 0.15F);
        chest("chests/shipwreck_supply", "e_dolphin", 0.15F);
        chest("chests/woodland_mansion", "e_vindicator", 0.15F);
        chest("chests/woodland_mansion", "e_vex", 0.15F);
        chest("chests/woodland_mansion", "e_evoker", 0.03F);
        chest("chests/ancient_city", "e_warden", 0.03F);
        chest("chests/stronghold_corridor", "e_silverfish", 0.15F);
        chest("chests/stronghold_corridor", "e_endermite", 0.15F);
        chest("chests/jungle_temple", "e_ocelot", 0.15F);
    }
}
