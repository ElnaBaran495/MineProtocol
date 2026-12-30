package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.ModKeyBindings;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.WeaponActionPacket;
import com.Baran.MineProtocol.weapon.BowMoreSkills;
import com.Baran.MineProtocol.weapon.GuitarSkills;
import com.Baran.MineProtocol.weapon.SwordWeaponItem;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

// スキルのキー入力と、カウンター・弓・杖の左クリック
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class WeaponClientEvents {

    private static final boolean[] held = new boolean[4];
    // 左クリックで弓を引いている間は true
    private static boolean drawing;
    // 弓を引いているスキルと、引き始めてからの時間
    private static final int RIGHT = 4;
    private static int drawSkill = -1, drawTicks;
    // ハンマーを次に振れるまでの時間
    private static int hammerWait;
    // ギター：左クリックを押し続けている時間
    private static final int STRUM_WAIT = 10;
    private static int strumTicks;
    // 振った音と、斧の左右の振り
    private static int swingDelay;
    private static boolean swung, leftSwing;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (event.phase == TickEvent.Phase.START) {
            // 盾を構えている間の左クリックはバニラが捨ててしまうので、その前に拾う
            if (mc.screen == null && ClientWeaponData.counterReady() && mc.player.getMainHandItem().getItem() instanceof SwordWeaponItem) {
                boolean clicked = false;
                while (mc.options.keyAttack.consumeClick()) clicked = true;
                if (clicked) {
                    ClientWeaponData.useCounter();
                    send(WeaponActionPacket.Action.COUNTER, 0);
                }
            }
            ranged(mc);
            return;
        }
        if (!mc.isPaused()) ClientWeaponData.tick();
        if (swingDelay > 0) swingDelay--;
        if (hammerWait > 0) hammerWait--;
        if (swung) {
            swung = false;
            send(WeaponActionPacket.Action.SWING, 0);
            // 斧は右と左を交互に振る。攻撃のあとに振らないと、威力が落ちてしまう
            if (kind(mc.player) == WeaponKind.AXE) {
                mc.player.swing(leftSwing ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                leftSwing = !leftSwing;
            }
        }
        boolean usable = mc.screen == null && !mc.player.isSpectator() && mc.player.getMainHandItem().getItem() instanceof WeaponItem;
        boolean ult = false;
        while (ModKeyBindings.ULT.consumeClick()) ult = true;
        if (ult && usable) send(WeaponActionPacket.Action.ULT, 0);
        for (int i = 0; i < 4; i++) {
            boolean pressed = false;
            while (ModKeyBindings.SKILLS[i].consumeClick()) pressed = true;
            if (pressed && usable && !held[i]) {
                held[i] = true;
                send(WeaponActionPacket.Action.PRESS, i);
                if (kind(mc.player) == WeaponKind.BOW && ClientWeaponData.cooldown(i) == 0 && drawSkill < 0
                        && !BowMoreSkills.instant(ClientWeaponData.slot(WeaponKind.BOW, i))) startSkillDraw(mc, i);
            }
            if (held[i] && (!usable || !ModKeyBindings.SKILLS[i].isDown())) {
                held[i] = false;
                send(WeaponActionPacket.Action.RELEASE, i);
            }
        }
    }

    private static WeaponKind kind(Player player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem w ? w.kind() : null;
    }

    // 弓：左クリックを押している間は引き、離すと撃つ。バニラは右クリックを離すと矢を放つので、その間だけ右クリックを押していることにする
    // 杖とギター：左クリック1回で1発。ギターは、長押しの合図も送る
    private static void ranged(Minecraft mc) {
        WeaponKind kind = kind(mc.player);
        boolean usable = mc.screen == null && !mc.player.isSpectator();
        strumTicks = usable && kind == WeaponKind.GUITAR && mc.options.keyAttack.isDown() && !mc.player.isUsingItem() ? strumTicks + 1 : 0;
        if (strumTicks >= STRUM_WAIT && (strumTicks - STRUM_WAIT) % GuitarSkills.STRUM_GAP == 0) send(WeaponActionPacket.Action.HOLD, 0);
        if (drawSkill >= 0) {
            drawTicks++;
            boolean pressed = drawSkill == RIGHT ? physical(mc, mc.options.keyUse) : held[drawSkill];
            // エリアのスキルは、すぐに離しても少しは引く
            if (usable && kind == WeaponKind.BOW && mc.player.isUsingItem() && (pressed || drawnSkill() > 0 && drawTicks < 10)) {
                mc.options.keyUse.setDown(true);
            } else {
                mc.options.keyUse.setDown(false);
                drawSkill = -1;
                ClientWeaponData.skillDraw = false;
            }
            return;
        }
        boolean down = usable && mc.options.keyAttack.isDown();
        if (drawing) {
            if (down && kind == WeaponKind.BOW && mc.player.isUsingItem()) {
                mc.options.keyUse.setDown(true);
            } else {
                mc.options.keyUse.setDown(false);
                drawing = false;
            }
        } else if (down && kind == WeaponKind.BOW && !mc.player.isUsingItem()) {
            send(WeaponActionPacket.Action.PRIMARY, 0);
            mc.player.startUsingItem(InteractionHand.MAIN_HAND);
            mc.options.keyUse.setDown(true);
            drawing = true;
        } else if (usable && (kind == WeaponKind.STAFF || kind == WeaponKind.GUITAR) && !mc.player.isUsingItem()) {
            while (mc.options.keyAttack.consumeClick()) send(WeaponActionPacket.Action.PRIMARY, 0);
        }
    }

    // スキルを使うときにも、弓を引く動きを出す。押している間は引き続ける
    private static void startSkillDraw(Minecraft mc, int skill) {
        drawing = false;
        drawSkill = skill;
        drawTicks = 0;
        ClientWeaponData.skillDraw = true;
        mc.player.stopUsingItem();
        mc.player.startUsingItem(InteractionHand.MAIN_HAND);
        mc.options.keyUse.setDown(true);
    }

    // 弓を引くために右クリックを押していることにするので、本当に押しているかは直接調べる
    private static boolean physical(Minecraft mc, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        long window = mc.getWindow().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE) return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        return key.getValue() != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(window, key.getValue());
    }

    // 弓を引いているスキルの番号（右クリックは4、引いていなければ -1）
    public static int drawnSkill() {
        return drawSkill < 0 || drawSkill == RIGHT ? drawSkill : ClientWeaponData.slot(WeaponKind.BOW, drawSkill);
    }

    // 弓を引き始めてからの時間
    public static int drawnTicks() {
        return drawTicks;
    }

    // その番号のスキルを置いたキーを、押し続けているか
    public static boolean isHeld(WeaponKind kind, int skill) {
        for (int i = 0; i < 4; i++) if (held[i] && ClientWeaponData.slot(kind, i) == skill) return true;
        return false;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        WeaponKind kind = kind(mc.player);
        if (kind == null) return;
        if (event.isUseItem()) {
            boolean block = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK && !mc.player.isShiftKeyDown()
                    && mc.level.getBlockState(((BlockHitResult) mc.hitResult).getBlockPos()).hasBlockEntity();
            if (kind == WeaponKind.BOW && event.getHand() == InteractionHand.MAIN_HAND && drawSkill < 0 && !block
                    && !mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem().getItem())) {
                // 右クリックの処理が終わってから引き始める
                mc.tell(() -> {
                    if (mc.player != null && kind(mc.player) == WeaponKind.BOW && drawSkill < 0) startSkillDraw(mc, RIGHT);
                });
            }
            return;
        }
        if (!event.isAttack()) return;
        if (kind.ranged()) {
            // 弓・杖・ギターでは、バニラの殴る動きを出さない
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        if (kind == WeaponKind.AXE) event.setSwingHand(false);
        if (kind == WeaponKind.HAMMER) {
            // 振り終わるまで次は出ない。早く押しても、待ち時間は延びない
            if (hammerWait > 0) {
                event.setCanceled(true);
                event.setSwingHand(false);
                return;
            }
            hammerWait = (int) mc.player.getCurrentItemAttackStrengthDelay();
        }
        // ブロックを狙って押し続けると毎ティック呼ばれるので、間をあける
        if (swingDelay > 0) return;
        swingDelay = (int) Math.max(4.0F, Math.min(10.0F, mc.player.getCurrentItemAttackStrengthDelay() * 0.6F));
        swung = true;
    }

    private static void send(WeaponActionPacket.Action action, int skill) {
        ModNetwork.CHANNEL.sendToServer(new WeaponActionPacket(action, skill));
    }

    // ランパートとエングラムチャージの間は動けない
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        boolean charging = event.getEntity().isUsingItem() && kind(event.getEntity()) == WeaponKind.STAFF;
        if (!ClientWeaponData.rooted() && !charging) return;
        event.getInput().forwardImpulse = 0;
        event.getInput().leftImpulse = 0;
        event.getInput().jumping = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientWeaponData.clear();
    }
}
