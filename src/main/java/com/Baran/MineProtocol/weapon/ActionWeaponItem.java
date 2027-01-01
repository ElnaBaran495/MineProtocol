package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.client.weapon.WeaponPoses;
import com.google.common.collect.Multimap;
import com.google.common.collect.HashMultimap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;
import java.util.function.Consumer;

// 斧・弓・杖・ハンマー・槍・ギター。右クリックの動きは武器種ごとに分かれる（中身は ○○Skills）
public class ActionWeaponItem extends WeaponItem {

    private static final UUID REACH = UUID.fromString("0b6c1f0e-52f4-4d5a-8f0b-6a1c1b9d7e21");
    private static final int USE_TIME = 72000;

    public ActionWeaponItem(WeaponKind kind, WeaponSeries series) {
        super(kind, series);
    }

    // 槍はリーチが1ブロック長い
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> map = super.getAttributeModifiers(slot, stack);
        if (slot != EquipmentSlot.MAINHAND || kind() != WeaponKind.SPEAR) return map;
        Multimap<Attribute, AttributeModifier> copy = HashMultimap.create(map);
        copy.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Spear reach", 1.0D, AttributeModifier.Operation.ADDITION));
        return copy;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(WeaponPoses.EXTENSIONS);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_TIME;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return switch (kind()) {
            case BOW -> UseAnim.BOW;
            case STAFF, HAMMER -> UseAnim.BLOCK;
            default -> UseAnim.NONE;
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        ServerPlayer server = player instanceof ServerPlayer sp ? sp : null;
        WeaponStates.State state = server == null ? null : WeaponStates.get(server);
        if (server != null && (state.kind != kind() || state.holding != -1)) return InteractionResultHolder.fail(stack);
        switch (kind()) {
            case AXE -> {
                if (server != null) SkillWait.cast(server, state, 4, () -> AxeSkills.right(server, state));
            }
            case BOW -> {
                if (server != null) BowSkills.right(server, state);
            }
            case SPEAR -> {
                if (server != null) SkillWait.cast(server, state, 4, () -> SpearSkills.right(server, state));
            }
            case STAFF -> {
                if (server != null && !StaffSkills.right(server, state)) return InteractionResultHolder.fail(stack);
                player.startUsingItem(hand);
            }
            case HAMMER -> player.startUsingItem(hand);
            case GUITAR -> {
                if (server != null && !state.ready(WeaponKind.GUITAR, 4, SkillTools.now(server))) return InteractionResultHolder.fail(stack);
                player.startUsingItem(hand);
            }
            default -> {
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int left) {
        if (kind() == WeaponKind.HAMMER && entity instanceof ServerPlayer player) {
            HammerSkills.using(player, WeaponStates.get(player), USE_TIME - left);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int left) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (kind() == WeaponKind.BOW) {
            // 右クリックを離したらキュアアロー。スキルで引いているときは、キーを離した合図のほうで放つ
            WeaponStates.State state = WeaponStates.get(player);
            SkillWait.cast(player, state, 4, () -> {
                if (state.skillDraw) BowSkills.release(player, state, 4);
                else BowSkills.shoot(player, USE_TIME - left);
            });
        }
        if (kind() == WeaponKind.HAMMER) HammerSkills.released(player, WeaponStates.get(player), USE_TIME - left);
        if (kind() == WeaponKind.GUITAR && WeaponStates.get(player).kind == WeaponKind.GUITAR) GuitarSkills.place(player, WeaponStates.get(player), USE_TIME - left);
    }
}
