package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 杖のスキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class StaffSkills {

    private static final double[] SHOT_POWER = {0.6D, 0.6D, 1.2D};
    private static final int SHOT_GAP = 7, SHOT_RESET = 40;
    private static final double BLAST_POWER = 0.6D, BLAST_RADIUS = 2.6D;
    private static final float CHARGE_FIRST = 10.0F, CHARGE_TICK = 2.5F;
    // ベーススキルの強化。左クリックは、G2で2発目の威力、G3で3発目を撃つとEPが少しずつ回復。右クリックは、G2で長押しの速さ、G3で1回の量
    private static final double SECOND_POWER = 0.9D;
    private static final int EP_REGEN_TICKS = 100;
    private static final float EP_REGEN = 0.15F, CHARGE_TICK_G2 = 3.5F, CHARGE_FIRST_G3 = 15.0F;
    // 配列は {G1, G2, G3, G4} の値
    private static final double[] LIGHTNING_POWER = {0.75D, 0.85D, 0.85D, 0.85D};
    private static final float LIGHTNING_ANGLE = 12.0F;
    private static final int EP_SKILL_GAP = 10;
    private static final int[] LIGHTNING_RAYS = {7, 7, 9, 9}, LIGHTNING_SAME = {2, 2, 2, 3};
    private static final int[] CONCENTRATE_SECONDS = {15, 15, 20, 20}, CONCENTRATE_COOLDOWN = {1200, 1000, 1000, 1000};
    private static final double[] CONCENTRATE_RATE = {0.18D, 0.18D, 0.18D, 0.25D};
    private static final double ICICLE_POWER = 2.0D, ICICLE_NEXT_POWER = 1.0D;   // 2つ目からは威力が半分
    private static final int[] ICICLE_COUNT = {1, 2, 3, 3}, ICICLE_SLOW = {40, 40, 40, 80};
    private static final double[] ICICLE_RADIUS = {2.8D, 2.8D, 2.8D, 3.6D};
    private static final double[] BLIZZARD_POWER = {0.35D, 0.35D, 0.35D, 0.45D}, BLIZZARD_RADIUS = {4.0D, 5.0D, 5.0D, 5.0D};
    private static final int BLIZZARD_COOLDOWN = 500, BLIZZARD_GAP = 14;
    private static final int[] BLIZZARD_HITS = {14, 14, 20, 20};
    // α・β（ライトニングαの消費EPは WeaponKind の cost）
    private static final double BOLT_WIDTH = 0.9D, BOLT_THICK = 1.7D;
    private static final double CONCENTRATE_FASTER = 0.07D, ICICLE_MORE_POWER = 1.35D, ICICLE_WIDER = 1.4D, BLIZZARD_WIDER = 2.0D;
    private static final float CONCENTRATE_BONUS = 50.0F;
    private static final int BLIZZARD_LONGER = 8;

    public static void addEp(ServerPlayer player, WeaponStates.State state, float amount) {
        float before = state.ep;
        state.ep = Math.max(0.0F, Math.min(state.maxEp(now(player)), state.ep + amount));
        if (before != state.ep) state.gaugeDirty = true;
    }

    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        switch (skill) {
            case 0 -> {
                state.setCooldown(WeaponKind.STAFF, 0, now(player) + EP_SKILL_GAP);
                lightning(player);
            }
            case 1 -> {
                cooldown(player, 1, at(player, 1, CONCENTRATE_COOLDOWN));
                int seconds = at(player, 1, CONCENTRATE_SECONDS);
                float ep = (float) (WeaponStates.MAX_EP * (at(player, 1, CONCENTRATE_RATE) + (alpha(player, 1) ? CONCENTRATE_FASTER : 0.0D)));
                state.epBonus = beta(player, 1) ? CONCENTRATE_BONUS : 0.0F;
                state.concentrateUntil = now(player) + seconds * 20;
                for (int i = 1; i <= seconds; i++) {
                    lasting(player, i * 20, () -> {
                        addEp(player, state, ep);
                        ring(player, ParticleTypes.ENCHANT, player.position(), 1.0D, 1.6D);
                    });
                }
                ring(player, ParticleTypes.END_ROD, player.position(), 1.2D, 0.3D);
                motion(player, Motions.STAFF_PRAY, 16);
                sound(player, SoundEvents.BEACON_POWER_SELECT, 1.4F);
                QuestLogic.onWeapon(player, "concentrate", 1);
            }
            case 2 -> {
                state.setCooldown(WeaponKind.STAFF, 2, now(player) + EP_SKILL_GAP);
                icicle(player, aim(player, 24.0D));
            }
            case 3 -> {
                cooldown(player, 3, BLIZZARD_COOLDOWN);
                blizzard(player, aim(player, 24.0D));
            }
        }
    }

    // EPが回復するのは、右クリックを押している間とコンセントレイトの間、トリニティショットG3の3発目のあとだけ
    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.ep < 0) {
            state.ep = WeaponStates.MAX_EP;
            state.dirty = true;
        }
        // コンセントレイトβが終わったら、増えていたぶんは消える
        if (state.ep > state.maxEp(now)) {
            state.ep = state.maxEp(now);
            state.dirty = true;
        }
        if (now < state.epRegenUntil) {
            addEp(player, state, EP_REGEN);
            if (now % 10 == 0) burst(player, ParticleTypes.ENCHANT, player.position().add(0, 1.4D, 0), 5, 0.3D, 0.2D);
        }
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof WeaponItem) {
            addEp(player, state, base(player, 1) >= 2 ? CHARGE_TICK_G2 : CHARGE_TICK);
            if (now % 4 == 0) ring(player, ParticleTypes.ENCHANT, player.position(), 1.2D, 1.0D);
            if (now % 10 == 0) sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + 0.8F * state.ep / WeaponStates.MAX_EP);
        }
    }

    // 左クリック：トリニティショット。1回押すごとに1発。3発目は大きな弾で、当たった場所で爆発する
    public static void primary(ServerPlayer player, WeaponStates.State state) {
        long now = now(player);
        if (player.isUsingItem() || state.holding != -1) return;
        if (now < state.primaryReady) {
            // 少し早く押しても、次の1発として予約しておく
            if (state.primaryQueued) return;
            state.primaryQueued = true;
            later(player, (int) (state.primaryReady - now), () -> {
                state.primaryQueued = false;
                primary(player, state);
            });
            return;
        }
        int step = now - state.chainAt > SHOT_RESET ? 0 : state.chain;
        boolean last = step == 2;
        state.chain = (step + 1) % 3;
        state.chainAt = now;
        int grade = base(player, 0);
        double power = step == 1 && grade >= 2 ? SECOND_POWER : SHOT_POWER[step];
        if (last && grade >= 3) state.epRegenUntil = now + EP_REGEN_TICKS;
        state.primaryReady = now + (last ? SHOT_GAP * 2 : SHOT_GAP);

        Vec3 look = player.getLookAngle();
        state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.25D, 0).add(look.scale(0.6D)), look.scale(last ? 1.2D : 1.6D), 24.0D)
                .radius(last ? 0.6D : 0.3D).normalAttack().particle(last ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD)
                .onHit(e -> WeaponCombat.hit(player, e, power))
                .onEnd(p -> {
                    if (!last) {
                        burst(player, ParticleTypes.ENCHANTED_HIT, p, 10, 0.2D, 0.2D);
                        sound(player, p, SoundEvents.AMETHYST_BLOCK_HIT, 0.8F, 1.6F);
                        return;
                    }
                    hitAll(player, around(player, p, BLAST_RADIUS), BLAST_POWER, null);
                    burst(player, ParticleTypes.EXPLOSION, p, 2, 0.4D, 0.0D);
                    burst(player, ParticleTypes.SOUL_FIRE_FLAME, p, 40, 0.5D, 0.12D);
                    ring(player, ParticleTypes.END_ROD, p, BLAST_RADIUS, 0.0D);
                    sound(player, p, SoundEvents.GENERIC_EXPLODE, 0.7F, 1.6F);
                }));
        // 1発目は右、2発目は左の輪、3発目は続けて両方。つなげると、杖の頭が「∞」を描く
        motion(player, last ? Motions.STAFF_LOOP : step == 0 ? Motions.STAFF_LOOP_RIGHT : Motions.STAFF_LOOP_LEFT, last ? SHOT_GAP * 2 : SHOT_GAP);
        sound(player, last ? SoundEvents.EVOKER_CAST_SPELL : SoundEvents.ILLUSIONER_CAST_SPELL, last ? 1.3F : 1.6F + step * 0.2F);
        sound(player, SoundEvents.FIRECHARGE_USE, last ? 1.0F : 1.8F);
        StaffMoreSkills.follow(player, state, -1);
    }

    // 右クリック：エングラムチャージ。押し続けている間の回復は tick で行う
    public static boolean right(ServerPlayer player, WeaponStates.State state) {
        if (!startRight(player, 20)) return false;
        addEp(player, state, base(player, 1) >= 3 ? CHARGE_FIRST_G3 : CHARGE_FIRST);
        burst(player, ParticleTypes.ENCHANT, player.position().add(0, 1.2D, 0), 20, 0.5D, 0.5D);
        sound(player, SoundEvents.ENCHANTMENT_TABLE_USE, 1.4F);
        return true;
    }

    // 横に大きく広がる雷。同じ敵には2本（G4は3本）まで当たる
    private static void lightning(ServerPlayer player) {
        Vec3 from = player.getEyePosition().add(0, -0.25D, 0);
        double power = power(player, 0, at(player, 0, LIGHTNING_POWER));
        int rays = at(player, 0, LIGHTNING_RAYS), same = at(player, 0, LIGHTNING_SAME);
        boolean thick = beta(player, 0);
        double width = thick ? BOLT_THICK : BOLT_WIDTH;
        Map<Integer, Integer> count = new HashMap<>();
        int hits = 0;
        for (int i = 0; i < rays; i++) {
            Vec3 look = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + (i - rays / 2) * LIGHTNING_ANGLE);
            Vec3 to = clip(player, from, from.add(look.scale(16.0D)));
            for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, to).inflate(width + 0.6D))) {
                var box = e.getBoundingBox().inflate(width);
                if (!box.contains(from) && box.clip(from, to).isEmpty()) continue;
                if (count.merge(e.getId(), 1, Integer::sum) > same) continue;
                if (WeaponCombat.hit(player, e, power) >= 0) hits++;
                burst(player, ParticleTypes.ELECTRIC_SPARK, e.position().add(0, e.getBbHeight() / 2, 0), 15, 0.3D, 0.4D);
            }
            bolt(player, from, to);
            // β：同じ道にもう2本描いて、太く見せる
            if (thick) for (int k = 0; k < 2; k++) bolt(player, from, to);
        }
        QuestLogic.onWeapon(player, "lightning", hits);
        burst(player, ParticleTypes.FLASH, from.add(player.getLookAngle()), 1, 0.0D, 0.0D);
        swing(player);
        // 「ビリビリビリッ」と細かく鳴らす
        sound(player, player.position(), SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.5F, 1.8F);
        for (int i = 0; i < 5; i++) {
            float pitch = 1.6F + i % 2 * 0.35F;
            later(player, i * 2, () -> sound(player, player.position(), SoundEvents.REDSTONE_TORCH_BURNOUT, 0.35F, pitch));
        }
    }

    // ぎざぎざに折れ曲がる電撃を描く
    static void bolt(ServerPlayer player, Vec3 from, Vec3 to) {
        double length = from.distanceTo(to);
        Vec3 last = from;
        var random = player.getRandom();
        for (double d = 1.5D; d < length + 1.5D; d += 1.5D) {
            double t = Math.min(1.0D, d / length);
            Vec3 next = from.lerp(to, t).add((random.nextDouble() - 0.5D) * 1.1D, (random.nextDouble() - 0.5D) * 0.7D, (random.nextDouble() - 0.5D) * 1.1D);
            for (int k = 0; k < 6; k++) {
                Vec3 p = last.lerp(next, k / 6.0D);
                player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            last = next;
        }
    }

    private static void icicle(ServerPlayer player, Vec3 center) {
        motion(player, Motions.STAFF_DROP, 12);
        for (int i = 0; i < at(player, 2, ICICLE_COUNT); i++) {
            double power = power(player, 2, (i == 0 ? ICICLE_POWER : ICICLE_NEXT_POWER) * (alpha(player, 2) ? ICICLE_MORE_POWER : 1.0D));
            lasting(player, i * 7, () -> iceDrop(player, center, power));
        }
    }

    private static void iceDrop(ServerPlayer player, Vec3 center, double power) {
        double radius = at(player, 2, ICICLE_RADIUS) + (beta(player, 2) ? ICICLE_WIDER : 0.0D);
        int slow = at(player, 2, ICICLE_SLOW);
        sound(player, center, SoundEvents.GLASS_PLACE, 1.0F, 0.6F);
        ring(player, ParticleTypes.SNOWFLAKE, center, radius - 0.4D, 0.2D);
        // 天井が低いところでは、天井から落とす
        Vec3 start = clip(player, center.add(0, 0.5D, 0), center.add(0, 8.0D, 0));
        Entity ice = display(player, new ItemStack(Items.PACKED_ICE), start, 1.6F, 4.0F);
        WeaponStates.get(player).shots.add(new WeaponShot(start, new Vec3(0, -0.9D, 0), 8.0D).ghost().display(ice).onEnd(p -> {
            List<LivingEntity> targets = around(player, center, radius);
            hitAll(player, targets, power, "icicle");
            targets.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 1)));
            burst(player, ParticleTypes.SNOWFLAKE, center.add(0, 0.6D, 0), 50, 1.4D, 0.15D);
            burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.5D, 0), 2, 0.6D, 0.0D);
            sound(player, center, SoundEvents.GLASS_BREAK, 1.4F, 0.7F);
        }));
    }

    private static void blizzard(ServerPlayer player, Vec3 center) {
        motion(player, Motions.STAFF_DROP, 14);
        sound(player, center, SoundEvents.POWDER_SNOW_BREAK, 1.5F, 0.6F);
        double power = power(player, 3, at(player, 3, BLIZZARD_POWER)), radius = at(player, 3, BLIZZARD_RADIUS) + (alpha(player, 3) ? BLIZZARD_WIDER : 0.0D);
        int count = at(player, 3, BLIZZARD_HITS) + (beta(player, 3) ? BLIZZARD_LONGER : 0);
        for (int i = 0; i < count; i++) {
            int n = i;
            lasting(player, 4 + i * BLIZZARD_GAP, () -> {
                List<LivingEntity> targets = around(player, center, radius);
                hitAll(player, targets, power, "blizzard");
                targets.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3)));
                if (n % 2 == 0) sound(player, center, SoundEvents.SNOW_GOLEM_AMBIENT, 0.8F, 0.6F);
            });
        }
        for (int i = 0; i < count * BLIZZARD_GAP; i += 4) {
            int turn = i * 9;
            lasting(player, 4 + i, () -> {
                burst(player, ParticleTypes.SNOWFLAKE, center.add(0, 1.4D, 0), 12, radius * 0.6D, 0.05D);
                for (int k = 0; k < 3; k++) {
                    Vec3 p = center.add(Vec3.directionFromRotation(0, turn + k * 120).scale(radius - 0.2D)).add(0, 0.4D + k * 0.8D, 0);
                    player.serverLevel().sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.0);
                }
            });
        }
    }
}
