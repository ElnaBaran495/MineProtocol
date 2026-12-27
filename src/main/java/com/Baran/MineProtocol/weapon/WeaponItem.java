package com.Baran.MineProtocol.weapon;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

// すべての武器の土台。耐久なし、エンチャント不可、ブロックは壊せない。プラグの効果は手に持っている間だけ付く
public abstract class WeaponItem extends Item {

    private final WeaponKind kind;
    private final WeaponSeries series;

    protected WeaponItem(WeaponKind kind, WeaponSeries series) {
        super(new Item.Properties().stacksTo(1).fireResistant().rarity(
                series.ordinal() < 3 ? Rarity.COMMON : series.ordinal() < 6 ? Rarity.UNCOMMON : Rarity.RARE));
        this.kind = kind;
        this.series = series;
    }

    public WeaponKind kind() {
        return kind;
    }

    public WeaponSeries series() {
        return series;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> map = HashMultimap.create();
        if (slot != EquipmentSlot.MAINHAND) return map;
        // プレイヤーの素の値（攻撃力1、攻撃速度4）との差を入れる
        map.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon", kind.attack(series) - 1.0D, AttributeModifier.Operation.ADDITION));
        map.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon", kind.speed - 4.0D, AttributeModifier.Operation.ADDITION));
        for (WeaponData.Plug plug : WeaponData.plugs(stack)) {
            for (PlugType.Stat stat : plug.type().stats) {
                Attribute attribute = stat.attribute().get();
                String key = "mineprotocol:plug/" + plug.type().id + "/" + plug.grade() + "/" + attribute.getDescriptionId();
                map.put(attribute, new AttributeModifier(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)), "Plug",
                        stat.value(plug.grade()), PlugType.operation()));
            }
        }
        return map;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    // プラグを付け外ししたときに、持ち替えの動きを出さない
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    // 前からある剣に付いていたエンチャントと耐久の記録を消す
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || stack.getTag() == null) return;
        if (stack.isEnchanted()) stack.removeTagKey("Enchantments");
        if (stack.getTag() != null && stack.getTag().contains("Damage")) stack.removeTagKey("Damage");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("weapon.mineprotocol.tooltip.element", series.element.displayName()).withStyle(ChatFormatting.GRAY));
        int sockets = WeaponData.sockets(stack), used = WeaponData.usedSockets(stack);
        MutableComponent line = Component.literal("◆".repeat(used)).withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal("◇".repeat(Math.max(0, sockets - used))).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("weapon.mineprotocol.tooltip.sockets", line).withStyle(ChatFormatting.GRAY));
        for (WeaponData.Plug plug : WeaponData.plugs(stack)) {
            tooltip.add(Component.literal(" ").append(PlugItem.shortName(plug.type(), plug.grade())).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("weapon.mineprotocol.tooltip." + kind.id).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("weapon.mineprotocol.tooltip.skill_info", Component.keybind("key.mineprotocol.skill_info")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
