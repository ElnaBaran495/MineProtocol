package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.quest.QuestEvents;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.weapon.SkillTools;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

// ネームドエネミーが出る条件と、倒したときの報酬。
// 数えるのは「同じエリア」（いま倒した場所から200ブロック以内）で倒された敵で、だれが倒しても一緒に数える。
// 数がそろうと「待ち」に入り、時間帯が合い、近くにほかのネームドがいなければ、最後の敵が死んだ場所に群れを連れて現れる
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class NamedSpawns {

    // ネームドが連れてきた敵と、スポナーから出た敵の目印（どちらも数えない）
    public static final String SUMMONED = "MineProtocolSummoned";
    // スポナーから出ても数える敵（スポナーの近くにしか、ほとんど出ないため）
    private static final Set<EntityType<?>> SPAWNER_OK = Set.of(EntityType.BLAZE, EntityType.SILVERFISH, EntityType.CAVE_SPIDER);

    // 倒してから10分は、近くに同じネームドが出ない。数えるのは20分（ゲームの1日）以内に倒した分
    private static final int COOLDOWN = 20 * 60 * 10, WINDOW = 20 * 60 * 20;
    // AREA：倒した数を一緒に数える広さ（半径）。広げたいときは、ここだけ変えればよい
    // NEAR：「近くにほかのネームドがいる」とみなす広さ、RANGE：待っているネームドが、プレイヤーがどこまで近づいたら出るか
    private static final double AREA = 200.0D, NEAR = 96.0D, RANGE = 64.0D;
    // 数がそろってから出るまでと、ほかのネームドが倒されてから次が出るまで
    private static final int DELAY = 40, NEXT_DELAY = 100;

    private record Kill(ResourceKey<Level> level, long time, Vec3 pos) {
    }

    private static final Map<NamedKind, List<Kill>> KILLS = new EnumMap<>(NamedKind.class);

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER && !SPAWNER_OK.contains(event.getEntity().getType())) {
            event.getEntity().getPersistentData().putBoolean(SUMMONED, true);
        }
    }

    // ネームドと、その火の玉は、ブロックを壊したり火を付けたりしない
    @SubscribeEvent
    public static void onGrief(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Projectile shot && shot.getOwner() != null) entity = shot.getOwner();
        if (entity instanceof NamedEnemy) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        if (dead instanceof NamedEnemy named) {
            if (!named.isReal()) return;
            State.of(level).rest(level, named.core().kind.group(), dead.position());
            reward(level, dead, named.core().kind);
            return;
        }
        NamedKind kind = NamedKind.of(dead.getType());
        // スライムは分かれて増えるので、一番小さいものは数えない
        if (dead instanceof Slime slime && slime.isTiny()) return;
        // アイアンゴーレムは、プレイヤーが作ったものだけを数える（村のゴーレムで作るトラップの邪魔をしないため）
        if (dead instanceof IronGolem golem && !golem.isPlayerCreated()) return;
        if (kind == null || dead.getPersistentData().getBoolean(SUMMONED)) return;
        boolean player = event.getSource().getEntity() instanceof ServerPlayer || dead.getKillCredit() instanceof ServerPlayer;
        if (player && kind.counts(level, dead.blockPosition())) count(level, kind, dead.position());
    }

    private static void count(ServerLevel level, NamedKind kind, Vec3 pos) {
        long now = level.getGameTime();
        State state = State.of(level);
        // もう待っているとき、いるとき、倒してすぐのときは数えない
        if (state.blocked(level, kind, pos) || !alive(level, pos, kind).isEmpty()) return;

        List<Kill> kills = KILLS.computeIfAbsent(kind, k -> new ArrayList<>());
        kills.removeIf(kill -> now - kill.time > WINDOW);
        kills.add(new Kill(level.dimension(), now, pos));
        List<Kill> area = kills.stream().filter(kill -> kill.level == level.dimension() && kill.pos.distanceTo(pos) <= AREA).toList();
        if (area.size() < kind.need) {
            // 半分になったときだけ、気配を知らせる
            if (area.size() == (kind.need + 1) / 2) {
                tell(level, pos, Component.translatable("named.mineprotocol.near"));
            }
            return;
        }
        kills.removeAll(area);
        state.waiting.add(new Waiting(kind, level.dimension().location(), pos, now + DELAY));
        state.setDirty();
    }

    // 近くにいるネームド。kind が null なら種類を問わない
    private static List<Mob> alive(ServerLevel level, Vec3 pos, @Nullable NamedKind kind) {
        return level.getEntitiesOfClass(Mob.class, AABB.ofSize(pos, NEAR * 2, 400.0D, NEAR * 2), e -> e.isAlive() && e instanceof NamedEnemy named
                && named.isReal() && (kind == null || named.core().kind.group() == kind));
    }

    private static void tell(ServerLevel level, Vec3 pos, Component text) {
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(pos) <= AREA) player.displayClientMessage(text.copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    // 1秒に1回、待っているネームドが出られるか調べる。先に待ち始めたものから出る
    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.getGameTime() % 20 != 0) return;
        State state = State.of(level);
        if (state.waiting.isEmpty() || level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (Waiting wait : List.copyOf(state.waiting)) {
            if (!wait.level.equals(level.dimension().location()) || level.getGameTime() < wait.from || !wait.kind.time.now(level)) continue;
            // 近くにだれもいなければ、戻ってくるまで待つ
            Player player = level.getNearestPlayer(wait.pos.x, wait.pos.y, wait.pos.z, RANGE, e -> e.isAlive() && !e.isSpectator());
            if (player == null || !level.isLoaded(BlockPos.containing(wait.pos)) || !alive(level, wait.pos, null).isEmpty()) continue;
            if (!spawn((ServerPlayer) player, level, wait.kind, wait.pos)) continue;
            state.waiting.remove(wait);
            state.setDirty();
        }
    }

    private static boolean spawn(ServerPlayer player, ServerLevel level, NamedKind group, Vec3 pos) {
        NamedKind kind = group.roll(level.random);
        // 最後の敵が死んだ場所。せまくて立てなければ、そのまわり
        Vec3 at = pos;
        if (!level.noCollision(kind.type.get().getDimensions().makeBoundingBox(pos.x, pos.y + 0.05D, pos.z))) {
            at = findSpot(level, pos, 0.0D, 8.0D, kind.type.get(), null);
            if (at == null) at = findSpot(level, player.position(), 4.0D, 14.0D, kind.type.get(), player);
        }
        if (at == null) return false;
        Mob mob = kind.type.get().create(level);
        if (mob == null) return false;
        mob.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(mob);
        mob.setTarget(player);

        herd(level, group, at, player);

        if (mob instanceof NamedEnemy named) named.core().burst(named.core().dust, 40, 0.8D);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1.0D, at.z, 20, 0.6D, 0.8D, 0.6D, 0.03D);
        Component message = Component.translatable("named.mineprotocol.appear", mob.getDisplayName())
                .withStyle(kind == NamedKind.GOLD_NAPPO ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
        for (ServerPlayer near : level.players()) {
            if (near.distanceToSqr(mob) > RANGE * RANGE) continue;
            near.displayClientMessage(message, false);
            // 金は、めったに会えないので、特別な音で知らせる
            if (kind == NamedKind.GOLD_NAPPO) near.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.HOSTILE, SkillTools.VOLUME, 1.0F);
            near.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, SkillTools.VOLUME, 0.6F);
            near.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, SkillTools.VOLUME * 0.4F, 1.3F);
        }
        return true;
    }

    // 一緒に現れる、普通の敵の群れ
    private static void herd(ServerLevel level, NamedKind kind, Vec3 center, ServerPlayer player) {
        for (int i = 0; i < kind.herd; i++) {
            Vec3 at = findSpot(level, center, 2.0D, 6.0D, kind.base.get(), null);
            if (at == null || !(kind.base.get().spawn(level, BlockPos.containing(at), MobSpawnType.EVENT) instanceof Mob mob)) continue;
            mob.getPersistentData().putBoolean(SUMMONED, true);
            anger(mob, player);
            level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.8D, at.z, 8, 0.3D, 0.5D, 0.3D, 0.02D);
        }
    }

    // プレイヤーを狙わせる。ピグリンは金の防具を着けていても、ゾンビピグリンはしばらくの間、怒ったままにする
    static void anger(Mob mob, LivingEntity target) {
        mob.setTarget(target);
        if (mob instanceof AbstractPiglin) mob.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, target.getUUID(), 1200L);
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(target.getUUID());
            neutral.startPersistentAngerTimer();
        }
    }

    // center のまわりで、その生き物が立てる場所を探す。viewer がいれば、center から見える場所を先に選ぶ
    @Nullable
    public static Vec3 findSpot(ServerLevel level, Vec3 center, double min, double max, EntityType<?> type, @Nullable Entity viewer) {
        Vec3 hidden = null;
        for (int i = 0; i < 60; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, distance = min + level.random.nextDouble() * (max - min);
            double x = Math.floor(center.x + Math.cos(angle) * distance) + 0.5D, z = Math.floor(center.z + Math.sin(angle) * distance) + 0.5D;
            for (int dy = 5; dy >= -6; dy--) {
                BlockPos pos = BlockPos.containing(x, center.y + dy, z);
                if (!level.isLoaded(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
                AABB box = type.getDimensions().makeBoundingBox(x, pos.getY(), z);
                // ドラウンドとガーディアンは水の中でもよい
                boolean swims = type == EntityType.DROWNED || type == ModEntities.NAMED_DROWNED.get() || type == EntityType.GUARDIAN || type == ModEntities.NAMED_GUARDIAN.get();
                if (!level.noCollision(box) || !swims && level.containsAnyLiquid(box)) continue;
                Vec3 at = new Vec3(x, pos.getY(), z);
                if (viewer == null || level.clip(new ClipContext(center.add(0, 1.5D, 0), at.add(0, 1.5D, 0), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, viewer)).getType() == HitResult.Type.MISS) return at;
                if (hidden == null) hidden = at;
            }
        }
        return hidden;
    }

    // その生き物の真下の地面
    public static Vec3 below(ServerLevel level, Entity entity) {
        return level.clip(new ClipContext(entity.position().add(0, 0.2D, 0), entity.position().add(0, -8.0D, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, entity)).getLocation();
    }

    // 一度でもダメージを与えた人は、全員がイデアを1個もらえる（銀と金のナッポは、イデアの代わりに同じ色のブロック）
    private static void reward(ServerLevel level, LivingEntity dead, NamedKind kind) {
        List<ServerPlayer> players = share(level, dead, kind.reward);
        if (kind == NamedKind.NAPPO) players.forEach(player -> ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(MineProtocolBlocks.BlockItems.NAPPO_BLOCK_ITEM.get())));
    }

    // ダメージを与えた全員に1個ずつ渡して、受け取った人を返す（ボスのイデアにも使う）
    static List<ServerPlayer> share(ServerLevel level, LivingEntity dead, Supplier<? extends ItemLike> item) {
        List<ServerPlayer> players = new ArrayList<>();
        for (Tag tag : dead.getPersistentData().getList(QuestEvents.DAMAGERS, Tag.TAG_INT_ARRAY)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(NbtUtils.loadUUID(tag));
            if (player == null) continue;
            ItemStack reward = new ItemStack(item.get());
            player.displayClientMessage(Component.translatable("named.mineprotocol.reward", dead.getDisplayName(), reward.getHoverName(), reward.getCount())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            ItemHandlerHelper.giveItemToPlayer(player, reward);
            players.add(player);
        }
        return players;
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        KILLS.clear();
    }

    // 数がそろって、出番を待っているネームド。from より前には出ない
    private record Waiting(NamedKind kind, ResourceLocation level, Vec3 pos, long from) {
    }

    // 倒されて、しばらく出ないネームド
    private record Rest(NamedKind kind, ResourceLocation level, Vec3 pos, long until) {
    }

    // 待っているものと休んでいるものは、ワールドに保存する（ゲームを閉じても、次の夜に出てくる）
    private static class State extends SavedData {

        private final List<Waiting> waiting = new ArrayList<>();
        private final List<Rest> resting = new ArrayList<>();

        static State of(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(State::load, State::new, "mineprotocol_named_areas");
        }

        // 同じネームドが、近くで待っているか休んでいるか
        boolean blocked(ServerLevel level, NamedKind kind, Vec3 pos) {
            ResourceLocation id = level.dimension().location();
            resting.removeIf(rest -> rest.until <= level.getGameTime());
            return waiting.stream().anyMatch(w -> w.kind == kind && w.level.equals(id) && w.pos.distanceTo(pos) <= AREA)
                    || resting.stream().anyMatch(r -> r.kind == kind && r.level.equals(id) && r.pos.distanceTo(pos) <= AREA);
        }

        // ネームドが倒された。次に待っているものは、少し間をあけて出す
        void rest(ServerLevel level, NamedKind kind, Vec3 pos) {
            long now = level.getGameTime();
            ResourceLocation id = level.dimension().location();
            resting.add(new Rest(kind, id, pos, now + COOLDOWN));
            waiting.replaceAll(w -> w.level.equals(id) && w.pos.distanceTo(pos) <= NEAR * 2 ? new Waiting(w.kind, w.level, w.pos, Math.max(w.from, now + NEXT_DELAY)) : w);
            setDirty();
        }

        private static CompoundTag write(NamedKind kind, ResourceLocation level, Vec3 pos, long time) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Kind", kind.name());
            tag.putString("Level", level.toString());
            tag.putDouble("X", pos.x);
            tag.putDouble("Y", pos.y);
            tag.putDouble("Z", pos.z);
            tag.putLong("Time", time);
            return tag;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag a = new ListTag(), b = new ListTag();
            waiting.forEach(w -> a.add(write(w.kind, w.level, w.pos, w.from)));
            resting.forEach(r -> b.add(write(r.kind, r.level, r.pos, r.until)));
            tag.put("Waiting", a);
            tag.put("Resting", b);
            return tag;
        }

        private static State load(CompoundTag tag) {
            State state = new State();
            for (String key : new String[]{"Waiting", "Resting"}) {
                for (Tag entry : tag.getList(key, Tag.TAG_COMPOUND)) {
                    CompoundTag t = (CompoundTag) entry;
                    NamedKind kind = Arrays.stream(NamedKind.values()).filter(k -> k.name().equals(t.getString("Kind"))).findFirst().orElse(null);
                    if (kind == null) continue;
                    ResourceLocation level = new ResourceLocation(t.getString("Level"));
                    Vec3 pos = new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
                    if (key.equals("Waiting")) state.waiting.add(new Waiting(kind, level, pos, t.getLong("Time")));
                    else state.resting.add(new Rest(kind, level, pos, t.getLong("Time")));
                }
            }
            return state;
        }
    }
}
