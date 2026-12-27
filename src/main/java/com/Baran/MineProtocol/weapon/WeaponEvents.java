package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.WeaponRecipesPacket;
import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class WeaponEvents {

    private static final float PLUNGE_HEIGHT = 3.0F;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        WeaponStates.State state = WeaponStates.get(player);
        boolean sword = player.isAlive() && player.getMainHandItem().getItem() instanceof SwordWeaponItem;
        if (sword) {
            SwordSkills.tick(player, state);
        } else if (state.rampartUntil != 0 || state.chargeUntil != 0) {
            state.rampartUntil = 0;
            state.chargeUntil = 0;
            state.dirty = true;
        }
        WeaponStates.tick(player, state);
        WeaponStates.syncIfDirty(player, state);

        if (player.tickCount % 5 == 0) limitHotbar(player);
        // 最大HPが上がるプラグの武器をしまったとき、はみ出したHPを切る
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    // ホットバーと左手に持てる武器は1本だけ。2本目からはインベントリに戻す
    private static void limitHotbar(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        Inventory inventory = player.getInventory();
        int keep = inventory.getSelected().getItem() instanceof WeaponItem ? inventory.selected : -1;
        for (int i = 0; i <= Inventory.getSelectionSize(); i++) {
            int slot = i < Inventory.getSelectionSize() ? i : Inventory.SLOT_OFFHAND;
            ItemStack stack = inventory.getItem(slot);
            if (!(stack.getItem() instanceof WeaponItem) || slot == keep) continue;
            if (keep == -1 && slot != Inventory.SLOT_OFFHAND) {
                keep = slot;
                continue;
            }
            int free = -1;
            for (int s = Inventory.getSelectionSize(); s < inventory.items.size() && free == -1; s++) {
                if (inventory.items.get(s).isEmpty()) free = s;
            }
            if (free == -1) {
                player.displayClientMessage(Component.translatable("weapon.mineprotocol.hotbar_full"), true);
                return;
            }
            inventory.setItem(free, stack.copy());
            inventory.setItem(slot, ItemStack.EMPTY);
            player.displayClientMessage(Component.translatable("weapon.mineprotocol.hotbar_limit"), true);
        }
    }

    // ---------- 攻撃する側 ----------

    private static WeaponItem weapon(Player player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem w ? w : null;
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (weapon(event.getEntity()) != null && WeaponCombat.isProtected(event.getTarget())) event.setCanceled(true);
    }

    // 強襲攻撃：3ブロック以上落ちながら当てると2倍。剣は3秒拘束する
    @SubscribeEvent
    public static void onCritical(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (weapon(player) == null || player.fallDistance < PLUNGE_HEIGHT || player.onGround() || player.isInWater()) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        event.setResult(Event.Result.ALLOW);
        event.setDamageModifier(2.0F);
        if (player instanceof ServerPlayer && weapon(player).kind() == WeaponKind.SWORD) {
            CrowdControl.apply(target, CrowdControl.Type.BIND, 60);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof ServerPlayer player)) return;
        WeaponItem weapon = weapon(player);
        if (weapon != null) event.setAmount(WeaponCombat.onHit(player, weapon.series(), event.getEntity(), event.getAmount()));
    }

    // ---------- 守る側 ----------

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        if (CrowdControl.isStunned(source.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.getMainHandItem().getItem() instanceof SwordWeaponItem)) return;
        if (source.getEntity() == null || event.getAmount() <= 0 || source.is(DamageTypeTags.BYPASSES_SHIELD)) return;
        WeaponStates.State state = WeaponStates.get(player);
        long now = player.level().getGameTime();
        boolean rampart = now < state.rampartUntil, charge = now < state.chargeUntil;
        if (!rampart && !charge) return;
        event.setCanceled(true);
        if (rampart) {
            WeaponStates.openCounter(state, now);
            // 触れ続ける敵で数が増えすぎないように、0.5秒に1回だけ数える
            if (now - state.lastRampartBlock >= 10) {
                state.lastRampartBlock = now;
                QuestLogic.onWeapon(player, "rampart", 1);
            }
        }
        else WeaponStates.onGuard(player, event.getAmount(), 1.5F);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    // 右クリックで構えた盾で防いだとき
    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.getUseItem().getItem() instanceof SwordWeaponItem)) return;
        event.setShieldTakesDamage(false);
        WeaponStates.onGuard(player, event.getBlockedDamage(), 1.0F);
        QuestLogic.onWeapon(player, "sword_guard", 1);
    }

    // 剣を持っている間は、左手の物を使えない（盾で隠れているため）
    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.OFF_HAND && event.getEntity().getMainHandItem().getItem() instanceof SwordWeaponItem) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.OFF_HAND && event.getEntity().getMainHandItem().getItem() instanceof SwordWeaponItem) event.setCanceled(true);
    }

    // ---------- スタンと拘束 ----------

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!event.getEntity().level().isClientSide) CrowdControl.tick(event.getEntity());
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Projectile projectile
                && CrowdControl.isStunned(projectile.getOwner())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide) CrowdControl.forget(event.getEntity());
    }

    // ---------- 読み込みと同期 ----------

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(new WeaponRecipeManager());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            sendRecipes(event.getPlayer());
        } else {
            event.getPlayerList().getPlayers().forEach(WeaponEvents::sendRecipes);
        }
    }

    private static void sendRecipes(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WeaponRecipesPacket(WeaponRecipeManager.all()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        WeaponStates.get(event.getEntity()).dirty = true;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WeaponStates.remove(event.getEntity());
    }
}
