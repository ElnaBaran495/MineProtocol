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
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class WeaponEvents {

    private static final float PLUNGE_HEIGHT = 3.0F;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        WeaponStates.State state = WeaponStates.get(player);
        SwordSkills.wardTick(player, player.level().getGameTime());
        boolean sword = player.isAlive() && player.getMainHandItem().getItem() instanceof SwordWeaponItem;
        if (sword) {
            SwordSkills.tick(player, state);
        } else if (state.rampartUntil != 0 || state.chargeUntil != 0) {
            state.rampartUntil = 0;
            state.chargeUntil = 0;
            state.rampartCount = 0;
            state.followUntil = 0;
            state.dirty = true;
        }
        WeaponStates.tick(player, state);
        WeaponSkills.tick(player, state);
        SkillWait.settle(player, state);
        WeaponBuffs.tick(player, state);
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

    // このMODの武器（魚の剣も含む）か
    private static boolean isModWeapon(ItemStack stack) {
        return MineProtocol.MOD_ID.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()).getNamespace());
    }

    // PVPがオンでも、このMODの武器ではほかのプレイヤーにダメージを与えられない
    private static boolean blocksPvp(Entity attacker, Entity target) {
        return attacker instanceof Player player && target instanceof Player && attacker != target && isModWeapon(player.getMainHandItem());
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (blocksPvp(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
            return;
        }
        WeaponItem weapon = weapon(event.getEntity());
        if (weapon == null) return;
        // 弓と杖は殴れない（左クリックは撃つ操作になる）
        if (weapon.kind().ranged() || WeaponCombat.isProtected(event.getTarget())) {
            event.setCanceled(true);
        } else if (event.getEntity() instanceof ServerPlayer player) {
            WeaponSkills.melee(player, WeaponStates.get(player), weapon.kind(), event.getTarget());
        }
    }

    // 強襲攻撃：3ブロック以上落ちながら当てると2倍。剣は3秒拘束、斧は回復、ハンマーは10秒遅くする、槍は刻印を1つ多く付ける
    @SubscribeEvent
    public static void onCritical(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (weapon(player) == null || player.fallDistance < PLUNGE_HEIGHT || player.onGround() || player.isInWater()) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        event.setResult(Event.Result.ALLOW);
        event.setDamageModifier(2.0F);
        if (!(player instanceof ServerPlayer server)) return;
        switch (weapon(player).kind()) {
            case SWORD -> CrowdControl.apply(target, CrowdControl.Type.BIND, 60);
            case AXE -> player.heal(WeaponCombat.attack(player, 2.0D) * 0.1F);
            case HAMMER -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            case SPEAR -> SpearSkills.addMark(server, target);
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        // 火や毒や、雷の追加効果では目を覚まさない
        if (source.getEntity() != null && !WeaponCombat.isChaining() && !WeaponCombat.quiet) CrowdControl.wake(target);
        event.setAmount(WeaponCombat.sheltered(source, target, WeaponCombat.buffs(source.getEntity(), target, event.getAmount())));
        // B-ラクダの背中に隠れている間は、飛び道具のダメージが半分になる
        if (source.is(DamageTypeTags.IS_PROJECTILE) && WeaponCombat.marked(target, "b_camel") > target.level().getGameTime()) event.setAmount(event.getAmount() * 0.5F);
        if (!source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof ServerPlayer player)) return;
        // 武器をしまったあとに続いているエリアなら、使ったときの武器で考える
        WeaponItem weapon = WeaponCombat.skill && SkillTools.gear(player).getItem() instanceof WeaponItem w ? w : weapon(player);
        if (weapon == null) return;
        WeaponStates.State state = WeaponStates.get(player);
        long now = player.level().getGameTime();
        boolean normal = !WeaponCombat.skill;
        state.combatAt = now;
        if (normal) event.setAmount(event.getAmount() * state.meleeMult);
        if (weapon.kind() == WeaponKind.AXE) event.setAmount(event.getAmount() * AxeSkills.comboMult(player, state) * (now < state.fierceUntil ? AxeSkills.FIERCE : 1.0F) * AxeMoreSkills.damage(player, state, now));
        if (weapon.kind() == WeaponKind.BOW && now < state.stampedeUntil) event.setAmount(event.getAmount() * BowMoreSkills.STAMPEDE_UP);
        if (weapon.kind() == WeaponKind.SWORD && normal) SwordSkills.normalHit(player, state, now);
        if (weapon.kind() == WeaponKind.SWORD && now < state.guardPowerUntil) event.setAmount(event.getAmount() * 1.2F);
        float amount = event.getAmount();
        event.setAmount(WeaponCombat.onHit(player, weapon.series(), target, amount));
        // 雷の追加効果で当たった分は、コンボや刻印に数えない
        if (WeaponCombat.isChaining()) return;
        switch (weapon.kind()) {
            case SWORD -> SwordMoreSkills.onHit(player, state, target, now);
            case AXE -> {
                AxeMoreSkills.onHit(player, state, target, event.getAmount(), now);
            }
            case BOW -> BowSkills.addHeal(player, state, amount, now);
            case SPEAR -> {
                if (normal) SpearSkills.normalHit(player, target);
            }
            default -> {
            }
        }
    }

    // ランパートで防いだとき
    private static void countRampart(ServerPlayer player, WeaponStates.State state, long now) {
        WeaponStates.openCounter(state, now);
        SwordSkills.rampartBlocked(player, state, now);
        // 触れ続ける敵で数が増えすぎないように、0.5秒に1回だけ数える
        if (now - state.lastRampartBlock < 10) return;
        state.lastRampartBlock = now;
        if (SkillTools.beta(player, 2)) state.rampartCount++;
        SwordMoreSkills.guarded(player, state, now);
        QuestLogic.onWeapon(player, "rampart", 1);
    }

    // プレイヤーが受けるダメージ。バフの効果は、食べ物などに持ち替えている間も続く
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || WeaponStates.get(player).kind == null) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        WeaponStates.State state = WeaponStates.get(player);
        long now = player.level().getGameTime();
        state.combatAt = now;
        if (state.kind == WeaponKind.AXE) {
            // コンボで受けるダメージが増えるのは、斧を持っている間だけ
            event.setAmount(event.getAmount() * (weapon(player) == null ? 1.0F : AxeSkills.comboMult(player, state)) * (now < state.warCryUntil ? AxeSkills.cryGuard(player) : 1.0F) * (now < state.tornadoUntil ? AxeSkills.TORNADO_GUARD : 1.0F));
        }
        if (now < state.softUntil) event.setAmount(event.getAmount() * state.softRate);
        if (now < state.cureGuardUntil && now < state.cureUntil) event.setAmount(event.getAmount() * HammerMoreSkills.CURE_GUARD);
        if (now < state.drawUntil) event.setAmount(event.getAmount() * HammerMoreSkills.DRAW_GUARD);
        if (now < state.toughUntil) event.setAmount(event.getAmount() * HammerSkills.TOUGH_GUARD);
        if (now < state.glitterUntil) event.setAmount(event.getAmount() * UltSkills.GLITTER_GUARD);
        if (state.kind == WeaponKind.HAMMER && HammerSkills.rockBlock(player, state, event.getAmount())) event.setCanceled(true);
    }

    // メディカルコード：受ける回復が増える
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!event.getEntity().level().isClientSide) event.setAmount(event.getAmount() * WeaponCombat.healRate(event.getEntity()));
    }

    // ハルシオンノートβ：与えたダメージの一部を回復する
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != event.getEntity() && !attacker.level().isClientSide && WeaponCombat.drains(attacker)) {
            attacker.heal(Math.min(event.getAmount(), event.getEntity().getHealth()) * GuitarMoreSkills.DRAIN);
        }
    }

    // 何回も当てるスキルでは敵を押さない。スーパーアーマーの間は自分が押されない
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (WeaponCombat.noKnockback || WeaponCombat.armored(event.getEntity())) event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player && player.level().getGameTime() < WeaponStates.get(player).armorUntil) event.setCanceled(true);
    }

    // ウォークライG4：効果中は、悪いポーション効果を受けない
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        // B-ウシのミルク：しばらく、悪い効果を受けない
        if (event.getEffectInstance().getEffect().getCategory() == MobEffectCategory.HARMFUL && WeaponCombat.marked(event.getEntity(), "b_cow") > event.getEntity().level().getGameTime()) {
            event.setResult(Event.Result.DENY);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getEffectInstance().getEffect().getCategory() != MobEffectCategory.HARMFUL) return;
        if (AxeSkills.immune(player, WeaponStates.get(player))) event.setResult(Event.Result.DENY);
    }

    // スキルで自分に付いた良い効果（移動速度など）が切れるまで、そのスキルのクールタイムは始まらない
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getEffectInstance().getEffect().getCategory() == MobEffectCategory.HARMFUL) return;
        SkillWait.busy(player, player.level().getGameTime() + event.getEffectInstance().getDuration());
    }

    // B-ヤマネコ：気配を消して、敵に気づかれる距離を短くする
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (WeaponCombat.marked(event.getEntity(), "b_ocelot") > event.getEntity().level().getGameTime()) event.modifyVisibility(0.2D);
    }

    // B-ピグリンの金貨：倒した敵のドロップが増える（ドロップ増加3つ分）
    @SubscribeEvent
    public static void onLooting(LootingLevelEvent event) {
        if (event.getDamageSource() == null || !(event.getDamageSource().getEntity() instanceof ServerPlayer player)) return;
        if (WeaponCombat.marked(player, "b_piglin") > player.level().getGameTime()) event.setLootingLevel(event.getLootingLevel() + 3);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().getGameTime() <= WeaponStates.get(player).noFallUntil) event.setCanceled(true);
    }

    // 弓の矢が当たったとき。ダメージはこちらで計算し、矢は消す
    @SubscribeEvent
    public static void onArrowImpact(ProjectileImpactEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow) || arrow.level().isClientSide || !arrow.getPersistentData().contains(BowSkills.DAMAGE)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) {
            if (event.getRayTraceResult().getType() == HitResult.Type.BLOCK) {
                if (arrow.getOwner() instanceof ServerPlayer player) BowSkills.fourthLand(player, arrow, event.getRayTraceResult().getLocation(), null);
                arrow.level().playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(), SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 0.5F, 1.2F);
                event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            }
            return;
        }
        Entity entity = hit.getEntity() instanceof PartEntity<?> part ? part.getParent() : hit.getEntity();
        if (!(entity instanceof LivingEntity target)) return;
        // 見た目だけの矢と、当ててはいけない相手は通り抜ける
        if (!(arrow.getOwner() instanceof ServerPlayer player) || arrow.getPersistentData().getFloat(BowSkills.DAMAGE) <= 0
                || !(arrow.getPersistentData().getBoolean(BowSkills.STRIKE) ? WeaponCombat.canHit(player, target) : WeaponCombat.canStrike(player, target))) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            return;
        }
        BowSkills.onArrowHit(player, arrow, target);
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
    }

    // ---------- 守る側 ----------

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        // なぎ払いなどで巻き込んだとき
        if (source.is(DamageTypes.PLAYER_ATTACK) && blocksPvp(source.getEntity(), event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (CrowdControl.isStunned(source.getEntity())) {
            event.setCanceled(true);
            return;
        }
        // B-イカの墨で目がくらんだ敵の攻撃は、6割が外れる
        if (source.getEntity() instanceof LivingEntity blind && WeaponCombat.marked(blind, "b_squid") > blind.level().getGameTime() && blind.getRandom().nextFloat() < 0.6F) {
            event.setCanceled(true);
            return;
        }
        // ランパートα：置いた盾の中にいるプレイヤーやペットは、敵の攻撃を受けない
        if (source.getEntity() != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && WeaponCombat.isProtected(event.getEntity()) && SwordSkills.warded(event.getEntity())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer p && p.getMainHandItem().getItem() instanceof SwordWeaponItem) countRampart(p, WeaponStates.get(p), p.level().getGameTime());
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.getMainHandItem().getItem() instanceof SwordWeaponItem)) return;
        if (source.getEntity() == null || event.getAmount() <= 0 || source.is(DamageTypeTags.BYPASSES_SHIELD)) return;
        WeaponStates.State state = WeaponStates.get(player);
        long now = player.level().getGameTime();
        boolean rampart = now < state.rampartUntil, charge = now < state.chargeUntil, dash = SwordMoreSkills.dashing(state, now);
        if (!rampart && !charge && !dash) return;
        event.setCanceled(true);
        if (rampart) {
            countRampart(player, state, now);
        }
        else if (dash ? !SwordMoreSkills.freeDash(player, state) : !SkillTools.beta(player, 0)) WeaponStates.onGuard(player, event.getAmount(), 1.5F);   // シールドチャージβはゲージが減らない
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, SkillTools.VOLUME, 0.8F);
    }

    // 右クリックで構えた盾で防いだとき
    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.getUseItem().getItem() instanceof SwordWeaponItem)) return;
        event.setShieldTakesDamage(false);
        WeaponStates.onGuard(player, event.getBlockedDamage(), 1.0F);
        QuestLogic.onWeapon(player, "sword_guard", 1);
    }

    // 剣と斧を持っている間は、左手の物を使えない（盾や2本目の斧で隠れているため）
    private static boolean hidesOffhand(Player player) {
        return weapon(player) != null && (weapon(player).kind() == WeaponKind.SWORD || weapon(player).kind() == WeaponKind.AXE);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.OFF_HAND && hidesOffhand(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.OFF_HAND && hidesOffhand(event.getEntity())) event.setCanceled(true);
    }

    // ---------- スタンと拘束 ----------

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().level().isClientSide) return;
        CrowdControl.tick(event.getEntity());
        SpearSkills.tickMarks(event.getEntity());
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        // スキルの見た目だけの物が、ゲームを閉じたときに残っていたら消す
        if (!event.getLevel().isClientSide && event.loadedFromDisk() && event.getEntity().getTags().contains(SkillTools.FX_TAG)) {
            event.setCanceled(true);
            return;
        }
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Projectile projectile
                && CrowdControl.isStunned(projectile.getOwner())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        CrowdControl.forget(event.getEntity());
        SpearSkills.forget(event.getEntity());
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
        if (event.getEntity() instanceof ServerPlayer player) SkillGrades.send(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WeaponSkills.reset(WeaponStates.get(event.getEntity()));
        WeaponStates.remove(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) SwordSkills.forgetWards(player);
    }
}
