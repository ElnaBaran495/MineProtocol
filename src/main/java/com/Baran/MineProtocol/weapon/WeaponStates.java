package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.WeaponStatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// プレイヤーごとのゲージとクールタイム（サーバー側）。ログアウトすると消える。時間はすべて getGameTime() の値
public class WeaponStates {

    public static final float MAX_SHIELD = 100.0F;
    public static final int BREAK_TICKS = 160;
    public static final int MAX_CARTRIDGE = 10;
    public static final float MAX_EP = 100.0F;
    private static final int REGEN_WAIT = 40;
    private static final float REGEN = MAX_SHIELD / 160.0F;
    // シールドガードの強化：G2で回復が速くなり、G3で最大値が増える
    public static final float SHIELD_G3 = 130.0F;
    private static final float REGEN_G2 = 1.5F, STEADY = 0.8F;

    public static class State {
        public float shield = MAX_SHIELD;
        public long breakUntil;      // シールドブレイクが終わる時刻（0 なら割れていない）
        public long lastGuard;
        public long counterUntil;    // カウンターを出せる時刻の終わり
        public long crescentUntil;   // クレセントライトの2段目を出せる時刻の終わり
        public long chargeUntil;     // シールドチャージの突進が終わる時刻
        public long rampartUntil;
        public long steadyUntil;     // ブレイクスラッシュG3：ゲージの減りが小さい時間の終わり
        public long glitterUntil;     // 剣の必殺技が終わる時刻
        public boolean glitterShare;  // もう一度押して、味方に効果を配れるか
        public long followUntil;      // シールドチャージα・デスペラードα：続きを出せる時刻の終わり
        public int followStep;
        public int rampartCount;      // ランパートβ：防いだ回数
        public long toughUntil;       // グラビティドライブβ：受けるダメージが減る時間の終わり
        public float epBonus;         // コンセントレイトβ：増えているEPの最大値
        // ---------- 弓と杖の追加スキル ----------
        public long stampedeUntil, hunterUntil, sagittariusUntil;
        public long quickUntil;                     // 炎の魔法：ためるのが速くなる時間の終わり
        public double quickRate = 1.0D;
        public long sphereUntil, sphereNext;        // サンダースフィア
        public Entity sphere;
        public long bulletUntil;                    // フォローバレット
        public final List<Entity> crystals = new ArrayList<>();
        public final List<WeaponShot> mines = new ArrayList<>();
        // ---------- ハンマーと槍の追加スキル ----------
        public long cureUntil, cureGuardUntil, overUntil, drawUntil;
        public LivingEntity anchor;                 // アンカーダイブ：玉を当てた敵
        public long anchorUntil;
        public long zoneUntil, triggerUntil;
        public long countUntil, readyUntil;         // プリペアモード：刻印を数えている時間と、スキルが強くなっている時間の終わり
        public int countMarks;
        public double readyRate = 1.0D;
        public final Set<Integer> readyUsed = new HashSet<>();
        public int spearSkill = -1;                 // 最後に使った槍のスキル
        public boolean spearCut;
        // スキルを使ったときに決まる威力の倍率（オーバーリロードとプリペアモード）
        private final Map<WeaponKind, double[]> boosts = new EnumMap<>(WeaponKind.class);

        public double[] boost(WeaponKind kind) {
            return boosts.computeIfAbsent(kind, k -> {
                double[] all = new double[WeaponKind.EXTRA + 9];
                java.util.Arrays.fill(all, 1.0D);
                return all;
            });
        }
        // ---------- ギター ----------
        public Entity amp;                          // 置いてあるアンプ
        public Vec3 ampPos = Vec3.ZERO;
        public long ampUntil;
        public float heat;                          // ヒートゲージ（0〜100）
        public long heatAt;
        public long spiritUntil;                    // ハイスピリットが終わる時刻（0 なら使っていない）
        public int spiritLength = 1;
        public long audioUntil;                     // オーディアグレス：もう一度押せる時刻の終わり
        public int songSkill = -1, songHits, songBonus;   // 演奏しているスキルと、うまく押せた回数
        public long songStart, songUntil;
        public Runnable songPress = () -> {
        };
        public long musicUntil;                     // 演奏や必殺技の曲が終わる時刻（その間の左クリックは、曲を鳴らさない）
        public int songBar = -1;                    // 左クリックの曲の、何小節目か
        public int bindShots;                       // バインドロック：続けて撃った回数と、続きを撃てる時刻の終わり
        public long bindUntil;
        public long chargeHeatUntil;                // スピリットチャージ：ゲージがたまりやすい時間の終わり
        // ---------- 剣と斧の追加スキル ----------
        public long sunUntil, sunFollowUntil;       // サンライズチャージ：突進が終わる時刻と、続きを出せる時刻の終わり
        public int sunStep;
        public boolean sunWave;                     // この突進で、もう衝撃波を出したか
        public long tauntUntil, tauntEnd;           // タウント：構えている時間の終わりと、当てた時刻
        public long fortressUntil, fortressBlast;
        public long regenUntil;
        public long softUntil;                      // 受けるダメージが減る時間の終わり（リジェネレーションG4、ヘイトコレクトG4）
        public float softRate = 1.0F;
        public long burnUntil;                      // バーニングラッシュ：与えるダメージが上がる時間の終わり
        public int burnStacks;
        public float burnRate;
        public long bloodUntil;
        public long igniteUntil;
        public int igniteSkill = -1;                // イグニッションで強くなっているスキル
        public double igniteMult = 1.0D;
        public long lavaUntil;                      // ラーヴァインパクト：続きを出せる時刻の終わり
        public int lavaStep;
        public long guardPowerUntil;  // ランパートG4：防いだあと、与えるダメージが上がる時間の終わり
        public long lastRampartBlock; // ランパートで防いだ回数を、0.5秒に1回だけ数えるため
        public final Set<Integer> chargeHit = new HashSet<>();
        public boolean dirty = true;
        public Map<String, Integer> grades;   // スキルの段階（SkillGrades が読み書きする。null ならまだ読んでいない）

        // ---------- どの武器でも使うもの ----------
        public WeaponKind kind;            // 最後に持った武器種（武器でない物に持ち替えても残る。残っている効果は、使ったときの武器種に戻して動かす）
        public WeaponKind inHand;          // 今、本当に手に持っている武器種
        public final Map<WeaponKind, Gear> gear = new EnumMap<>(WeaponKind.class);
        public final List<Task> tasks = new ArrayList<>();
        public final List<WeaponShot> shots = new ArrayList<>();
        public final List<Entity> fx = new ArrayList<>();   // 置いてある見た目だけの物（持ち替えたら消す）
        public Vec3 lastPos = Vec3.ZERO, move = Vec3.ZERO;   // 1ティック前からの動き（左右・後ろに動いているかを見る）
        public long rootUntil;             // この時刻まで動けない
        public int holding = -1;           // ためている（押し続けている）スキル
        public long holdStart;
        public int chain;                  // 左クリックの連続攻撃が何段目か
        public long chainAt;
        public float meleeMult = 1.0F;
        public Runnable onLand;            // 跳んだあと、着地したときにすること
        public long leapStart;
        public int diveAt;
        public long noFallUntil;
        public long armorUntil;            // スーパーアーマー（ノックバックを受けない）
        public long combatAt = -1000;
        public long primaryReady;
        public boolean primaryQueued;      // 次の弾を撃つ予約（早く押しすぎたとき）
        public boolean leftSwing;          // 斧：次は左の斧を振る
        public boolean skillDraw;          // 弓：スキルで引いている（離しても普通の矢は出ない）
        public long lastUse;

        // ---------- 武器ごとのゲージ ----------
        public float combo;                // 斧：0〜100
        public long comboAt;
        public float comboGain = 5.0F;
        public long warCryUntil;
        public long fierceUntil;           // ビーストスイングG3：与えるダメージが上がる時間の終わり
        public long tornadoUntil;          // アクストルネードG2：受けるダメージが減る時間の終わり
        public float heal;                 // 弓：0〜100
        public long healAt;
        public long concentrateUntil;      // 杖：コンセントレイトが終わる時刻
        public long epRegenUntil;          // トリニティショットG3：EPが少しずつ回復する時間の終わり
        public float ep = -1.0F;           // 杖（-1 は、まだ持ったことがない）
        public int cartridge = MAX_CARTRIDGE;   // ハンマー
        public boolean reloaded;
        public final List<Entity> balls = new ArrayList<>();   // 飛んでいるハンマーの頭
        public boolean headOut;            // 手元のハンマーに頭がないことを、クライアントに伝えてあるか
        public boolean ballOut;            // 右クリックの玉がまだ残っている（消えるまで次を撃てない）
        public long swingReady;            // ハンマー：次に全力で振れる時刻
        public long rockUntil;
        public float rockLeft;
        public LivingEntity link;          // グラビティドライブやリープショットで、続きを当てる相手
        public long linkUntil;
        public boolean thrown;             // 今の空中で、もう槍を投げたか
        public int marks;                  // 槍：最後に当てた敵の刻印
        public long marksUntil;
        public boolean gaugeDirty;

        private final Map<WeaponKind, long[]> cooldowns = new EnumMap<>(WeaponKind.class);

        public long[] cooldowns(WeaponKind kind) {
            return cooldowns.computeIfAbsent(kind, k -> new long[WeaponKind.EXTRA + 9]);
        }

        public boolean ready(WeaponKind kind, int skill, long now) {
            return now >= cooldowns(kind)[skill];
        }

        // すぐにクールタイムを始める（0 なら、すぐ使える）
        public void setCooldown(WeaponKind kind, int skill, long until) {
            waits.removeIf(w -> w.kind == kind && w.skill == skill);
            cooldowns(kind)[skill] = until;
            dirty = true;
        }

        // 攻撃や効果が終わってから、ticks のクールタイムを始める。それまでは使えない
        public void holdCooldown(WeaponKind kind, int skill, long ticks, long now, boolean overlay) {
            setCooldown(kind, skill, SkillWait.FAR);
            waits.add(new SkillWait.Wait(kind, skill, ticks, now + SkillWait.LIMIT, overlay));
        }

        // 残りのクールタイムを減らす。まだ始まっていなければ、始まる長さを減らす
        public void cutCooldown(WeaponKind kind, int skill, double rate, long now) {
            for (SkillWait.Wait wait : waits) {
                if (wait.kind != kind || wait.skill != skill) continue;
                wait.ticks = Math.round(wait.ticks * (1.0D - rate));
                return;
            }
            long left = cooldowns(kind)[skill] - now;
            if (left > 0) setCooldown(kind, skill, now + Math.round(left * (1.0D - rate)));
        }

        // ---------- クールタイムを、終わってから始めるための記録（SkillWait） ----------
        int cast = SkillWait.NONE;              // 今動いている処理が、どのスキルのものか
        int landKey = SkillWait.NONE;           // 着地したときにすることが、どのスキルのものか
        int[] effectOwner;                      // それぞれの効果を、最後に付けたスキル
        final Map<Integer, Long> busyUntil = new HashMap<>();
        final List<SkillWait.Wait> waits = new ArrayList<>();

        public float maxEp(long now) {
            return MAX_EP + (now < concentrateUntil ? epBonus : 0.0F);
        }

        // 今の武器のゲージの値
        public float gauge(WeaponKind kind, long now) {
            return switch (kind) {
                case SWORD -> shield;
                case AXE -> combo;
                case BOW -> heal;
                case STAFF -> Math.max(0, ep);
                case HAMMER -> cartridge;
                case SPEAR -> now < marksUntil ? marks : 0;
                // ハイスピリットの間は、100に残り時間の割合を足して送る
                case GUITAR -> now < spiritUntil ? 100.0F + 100.0F * (spiritUntil - now) / spiritLength : heat;
            };
        }

        public boolean broken() {
            return breakUntil != 0;
        }
    }

    // 決まった時刻にすること
    // kind は使ったときの武器種、cast は使ったスキル。lasting なら、武器を持ち替えても続ける
    public record Task(long at, Runnable run, WeaponKind kind, boolean lasting, int cast) {
    }

    // 最後に持っていた武器と、そのときの攻撃力
    public record Gear(ItemStack stack, double attack) {
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    // クライアント側で、自分の盾が割れているか（WeaponStatePacket が書き込む）
    public static boolean clientBroken;

    public static State get(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    public static void remove(Player player) {
        STATES.remove(player.getUUID());
    }

    public static boolean shieldBroken(Player player) {
        return player.level().isClientSide ? clientBroken : get(player).broken();
    }

    public static float maxShield(ServerPlayer player) {
        return SkillGrades.get(player, "sword_right") >= 3 ? SHIELD_G3 : MAX_SHIELD;
    }

    // 盾で防いだとき。受けるはずだったダメージ1につき5減らし、0になったらシールドブレイク
    public static void onGuard(ServerPlayer player, float damage, float multiplier) {
        State state = get(player);
        long now = player.level().getGameTime();
        state.lastGuard = now;
        state.shield -= damage * 5.0F * multiplier * (now < state.steadyUntil ? STEADY : 1.0F) * SwordMoreSkills.guardCost(player, state, now);
        state.dirty = true;
        if (state.shield <= 0) {
            state.shield = 0;
            state.breakUntil = now + BREAK_TICKS;
            state.counterUntil = 0;
            state.chargeUntil = 0;
            state.sunUntil = 0;
            player.stopUsingItem();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, SkillTools.VOLUME, 0.8F);
        } else {
            openCounter(state, now);
            SwordMoreSkills.guarded(player, state, now);
        }
    }

    public static void openCounter(State state, long now) {
        state.counterUntil = now + SwordSkills.COUNTER_WINDOW;
        state.dirty = true;
    }

    public static void tick(ServerPlayer player, State state) {
        long now = player.level().getGameTime();
        if (state.broken()) {
            if (now >= state.breakUntil) {
                state.breakUntil = 0;
                state.shield = maxShield(player);
                state.dirty = true;
            }
        } else {
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof SwordWeaponItem) state.lastGuard = now;
            float max = maxShield(player);
            if (state.shield < max && now - state.lastGuard >= REGEN_WAIT) {
                state.shield = Math.min(max, state.shield + REGEN * (SkillGrades.get(player, "sword_right") >= 2 ? REGEN_G2 : 1.0F));
                state.gaugeDirty = true;
            }
        }
    }

    public static void syncIfDirty(ServerPlayer player, State state) {
        // 少しずつ変わるゲージは、4ティックに1回だけ送る
        if (!state.dirty && !(state.gaugeDirty && player.tickCount % 4 == 0)) return;
        state.dirty = false;
        state.gaugeDirty = false;
        long now = player.level().getGameTime();
        WeaponKind kind = player.getMainHandItem().getItem() instanceof WeaponItem w ? w.kind() : WeaponKind.SWORD;
        int[] cooldowns = new int[5];
        for (int i = 0; i < 4; i++) cooldowns[i] = remain(state.cooldowns(kind)[SkillGrades.slot(player, kind, i)], now);
        cooldowns[4] = remain(state.cooldowns(kind)[UltSkills.SLOT], now);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WeaponStatePacket(state.gauge(kind, now), remain(state.breakUntil, now),
                remain(state.counterUntil, now), remain(Math.max(state.rampartUntil, state.rootUntil), now), cooldowns));
    }

    // 攻撃や効果が終わるのを待っている間は -1
    private static int remain(long until, long now) {
        if (until == SkillWait.FAR) return -1;
        return (int) Math.max(0, until - now);
    }
}
