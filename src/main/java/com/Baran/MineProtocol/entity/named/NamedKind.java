package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

// ネームドエネミーの種類。base を need 体倒すと、time の時間帯に、herd 体の群れを連れて出る。color：粒と出てくるときの色
public enum NamedKind {
    ZOMBIE(() -> EntityType.ZOMBIE, 10, Time.NIGHT, 5, 0x4FA84F, BossEvent.BossBarColor.GREEN, () -> ModEntities.NAMED_ZOMBIE.get(), () -> MineProtocolItems.IDEA_ZOMBIE.get()),
    SKELETON(() -> EntityType.SKELETON, 10, Time.ANY, 4, 0xD8D8D8, BossEvent.BossBarColor.WHITE, () -> ModEntities.NAMED_SKELETON.get(), () -> MineProtocolItems.IDEA_SKELETON.get()),
    SPIDER(() -> EntityType.SPIDER, 8, Time.DAY, 4, 0xB03030, BossEvent.BossBarColor.RED, () -> ModEntities.NAMED_SPIDER.get(), () -> MineProtocolItems.IDEA_SPIDER.get()),
    CREEPER(() -> EntityType.CREEPER, 5, Time.NIGHT, 3, 0x50B0FF, BossEvent.BossBarColor.BLUE, () -> ModEntities.NAMED_CREEPER.get(), () -> MineProtocolItems.IDEA_CREEPER.get()),
    ENDERMAN(() -> EntityType.ENDERMAN, 4, Time.ANY, 2, 0xB050E0, BossEvent.BossBarColor.PURPLE, () -> ModEntities.NAMED_ENDERMAN.get(), () -> MineProtocolItems.IDEA_ENDERMAN.get()),
    NAPPO(() -> ModEntities.NAPPO.get(), 8, Time.ANY, 4, 0x9A40D0, BossEvent.BossBarColor.PURPLE, () -> ModEntities.NAMED_NAPPO.get(), () -> MineProtocolItems.IDEA_NAPPO.get()),
    // 昼に倒したウリボだけを数え、昼にだけ出る
    PINK_URIBO(() -> ModEntities.URIBO.get(), 5, Time.DAY, 4, 0xF58A96, BossEvent.BossBarColor.PINK, () -> ModEntities.NAMED_PINK_URIBO.get(), () -> MineProtocolItems.IDEA_PINK_URIBO.get()),
    // ネザーのピグリンの仲間と、地上のアイアンゴーレム
    PIGLIN(() -> EntityType.PIGLIN, 6, Time.ANY, 3, 0xFFC83C, BossEvent.BossBarColor.YELLOW, () -> ModEntities.NAMED_PIGLIN.get(), () -> MineProtocolItems.IDEA_PIGLIN.get()),
    ZOMBIFIED_PIGLIN(() -> EntityType.ZOMBIFIED_PIGLIN, 8, Time.ANY, 4, 0x8FB84A, BossEvent.BossBarColor.GREEN, () -> ModEntities.NAMED_ZOMBIFIED_PIGLIN.get(), () -> MineProtocolItems.IDEA_ZOMBIFIED_PIGLIN.get()),
    IRON_GOLEM(() -> EntityType.IRON_GOLEM, 2, Time.ANY, 0, 0xE0D8D0, BossEvent.BossBarColor.WHITE, () -> ModEntities.NAMED_IRON_GOLEM.get(), () -> MineProtocolItems.IDEA_IRON_GOLEM.get()),
    HUSK(() -> EntityType.HUSK, 8, Time.NIGHT, 4, 0xE0C080, BossEvent.BossBarColor.YELLOW, () -> ModEntities.NAMED_HUSK.get(), () -> MineProtocolItems.IDEA_HUSK.get()),
    DROWNED(() -> EntityType.DROWNED, 6, Time.ANY, 3, 0x3FC0B0, BossEvent.BossBarColor.BLUE, () -> ModEntities.NAMED_DROWNED.get(), () -> MineProtocolItems.IDEA_DROWNED.get()),
    STRAY(() -> EntityType.STRAY, 6, Time.ANY, 3, 0xA8DCF0, BossEvent.BossBarColor.WHITE, () -> ModEntities.NAMED_STRAY.get(), () -> MineProtocolItems.IDEA_STRAY.get()),
    CAVE_SPIDER(() -> EntityType.CAVE_SPIDER, 6, Time.ANY, 4, 0x3FB060, BossEvent.BossBarColor.GREEN, () -> ModEntities.NAMED_CAVE_SPIDER.get(), () -> MineProtocolItems.IDEA_CAVE_SPIDER.get()),
    WITCH(() -> EntityType.WITCH, 4, Time.ANY, 1, 0xA040C0, BossEvent.BossBarColor.PURPLE, () -> ModEntities.NAMED_WITCH.get(), () -> MineProtocolItems.IDEA_WITCH.get()),
    PHANTOM(() -> EntityType.PHANTOM, 4, Time.NIGHT, 2, 0x5070D0, BossEvent.BossBarColor.BLUE, () -> ModEntities.NAMED_PHANTOM.get(), () -> MineProtocolItems.IDEA_PHANTOM.get()),
    SLIME(() -> EntityType.SLIME, 8, Time.ANY, 3, 0x70D060, BossEvent.BossBarColor.GREEN, () -> ModEntities.NAMED_SLIME.get(), () -> MineProtocolItems.IDEA_SLIME.get()),
    MAGMA_CUBE(() -> EntityType.MAGMA_CUBE, 6, Time.ANY, 3, 0xFF7020, BossEvent.BossBarColor.RED, () -> ModEntities.NAMED_MAGMA_CUBE.get(), () -> MineProtocolItems.IDEA_MAGMA_CUBE.get()),
    BLAZE(() -> EntityType.BLAZE, 6, Time.ANY, 3, 0xFFA020, BossEvent.BossBarColor.YELLOW, () -> ModEntities.NAMED_BLAZE.get(), () -> MineProtocolItems.IDEA_BLAZE.get()),
    GHAST(() -> EntityType.GHAST, 3, Time.ANY, 1, 0xF0F0F0, BossEvent.BossBarColor.WHITE, () -> ModEntities.NAMED_GHAST.get(), () -> MineProtocolItems.IDEA_GHAST.get()),
    WITHER_SKELETON(() -> EntityType.WITHER_SKELETON, 5, Time.ANY, 3, 0x404040, BossEvent.BossBarColor.PURPLE, () -> ModEntities.NAMED_WITHER_SKELETON.get(), () -> MineProtocolItems.IDEA_WITHER_SKELETON.get()),
    HOGLIN(() -> EntityType.HOGLIN, 5, Time.ANY, 2, 0xC86050, BossEvent.BossBarColor.RED, () -> ModEntities.NAMED_HOGLIN.get(), () -> MineProtocolItems.IDEA_HOGLIN.get()),
    PIGLIN_BRUTE(() -> EntityType.PIGLIN_BRUTE, 2, Time.ANY, 0, 0xFFC030, BossEvent.BossBarColor.YELLOW, () -> ModEntities.NAMED_PIGLIN_BRUTE.get(), () -> MineProtocolItems.IDEA_PIGLIN_BRUTE.get()),
    GUARDIAN(() -> EntityType.GUARDIAN, 6, Time.ANY, 0, 0x40A0A0, BossEvent.BossBarColor.BLUE, () -> ModEntities.NAMED_GUARDIAN.get(), () -> MineProtocolItems.IDEA_GUARDIAN.get()),
    SHULKER(() -> EntityType.SHULKER, 4, Time.ANY, 0, 0xB080D0, BossEvent.BossBarColor.PURPLE, () -> ModEntities.NAMED_SHULKER.get(), () -> MineProtocolItems.IDEA_SHULKER.get()),
    ZOMBIE_VILLAGER(() -> EntityType.ZOMBIE_VILLAGER, 3, Time.ANY, 3, 0x9040B0, BossEvent.BossBarColor.PURPLE, () -> ModEntities.NAMED_ZOMBIE_VILLAGER.get(), () -> MineProtocolItems.IDEA_ZOMBIE_VILLAGER.get()),
    LAND_FOX(() -> ModEntities.LAND_FOX.get(), 8, Time.DAY, 4, 0xD8C060, BossEvent.BossBarColor.YELLOW, () -> ModEntities.NAMED_LAND_FOX.get(), () -> MineProtocolItems.IDEA_LAND_FOX.get()),
    // 銀と金は決まった敵を倒しても出ない。ナッポのネームドが、低い確率でこの2つに変わる。イデアはなく、報酬は同じ色のブロック
    SILVER_NAPPO(() -> null, 0, Time.ANY, 0, 0xB8DCE0, BossEvent.BossBarColor.WHITE, () -> ModEntities.NAMED_SILVER_NAPPO.get(), () -> MineProtocolBlocks.BlockItems.SILVER_NAPPO_BLOCK_ITEM.get()),
    GOLD_NAPPO(() -> null, 0, Time.ANY, 0, 0xFFD830, BossEvent.BossBarColor.YELLOW, () -> ModEntities.NAMED_GOLD_NAPPO.get(), () -> MineProtocolBlocks.BlockItems.GOLD_NAPPO_BLOCK_ITEM.get());

    // ナッポのネームドが出るときに、銀や金に変わる確率（%）
    private static final int SILVER_CHANCE = 10, GOLD_CHANCE = 2;

    public final Supplier<EntityType<?>> base;
    public final int need, herd;
    public final Time time;
    public final int color;
    public final BossEvent.BossBarColor bar;
    public final Supplier<EntityType<? extends Mob>> type;
    public final Supplier<Item> reward;

    NamedKind(Supplier<EntityType<?>> base, int need, Time time, int herd, int color, BossEvent.BossBarColor bar, Supplier<EntityType<? extends Mob>> type, Supplier<Item> reward) {
        this.base = base;
        this.need = need;
        this.time = time;
        this.herd = herd;
        this.color = color;
        this.bar = bar;
        this.type = type;
        this.reward = reward;
    }

    @Nullable
    public static NamedKind of(EntityType<?> base) {
        for (NamedKind kind : values()) if (kind.base.get() == base) return kind;
        return null;
    }

    // 10分の待ち時間は、銀と金もナッポと一緒に数える
    public NamedKind group() {
        return this == SILVER_NAPPO || this == GOLD_NAPPO ? NAPPO : this;
    }

    // 実際に出てくる種類
    public NamedKind roll(RandomSource random) {
        if (this != NAPPO) return this;
        int roll = random.nextInt(100);
        return roll < GOLD_CHANCE ? GOLD_NAPPO : roll < GOLD_CHANCE + SILVER_CHANCE ? SILVER_NAPPO : NAPPO;
    }

    // 出てくる時間帯
    public enum Time {
        ANY, DAY, NIGHT;

        public boolean now(ServerLevel level) {
            long time = level.getDayTime() % 24000L;
            boolean night = time >= 13000L && time < 23000L;
            return this == ANY || (this == NIGHT) == night;
        }
    }

    // 倒した数を数える世界
    private ResourceKey<Level> home() {
        return switch (this) {
            case PIGLIN, ZOMBIFIED_PIGLIN, MAGMA_CUBE, BLAZE, GHAST, WITHER_SKELETON, HOGLIN, PIGLIN_BRUTE -> Level.NETHER;
            case SHULKER -> Level.END;
            default -> Level.OVERWORLD;
        };
    }

    // この場所で倒した敵を、数に入れるか
    public boolean counts(ServerLevel level, BlockPos pos) {
        if (level.dimension() != home()) return false;
        return switch (this) {
            case ENDERMAN -> onSurface(level, pos);
            case SKELETON -> pos.getY() < 40;
            case PINK_URIBO -> Time.DAY.now(level) && onSurface(level, pos);
            case ZOMBIE, SPIDER, CREEPER, NAPPO, PIGLIN, ZOMBIFIED_PIGLIN, IRON_GOLEM, HUSK, DROWNED, STRAY, CAVE_SPIDER, WITCH, PHANTOM, SLIME, MAGMA_CUBE,
                 BLAZE, GHAST, WITHER_SKELETON, HOGLIN, PIGLIN_BRUTE, GUARDIAN, SHULKER, ZOMBIE_VILLAGER, LAND_FOX -> true;
            case SILVER_NAPPO, GOLD_NAPPO -> false;
        };
    }

    // 木の下や軒先でも、上のほうに空が見えれば地上とみなす
    private static boolean onSurface(ServerLevel level, BlockPos pos) {
        for (int x = -4; x <= 4; x += 4) {
            for (int z = -4; z <= 4; z += 4) if (level.canSeeSky(pos.offset(x, 2, z))) return true;
        }
        return false;
    }
}
