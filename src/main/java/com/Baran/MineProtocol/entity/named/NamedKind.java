package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.core.BlockPos;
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

    // この場所で倒した敵を、数に入れるか
    public boolean counts(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return false;
        return switch (this) {
            case ENDERMAN -> onSurface(level, pos);
            case SKELETON -> pos.getY() < 40;
            case PINK_URIBO -> Time.DAY.now(level) && onSurface(level, pos);
            case ZOMBIE, SPIDER, CREEPER, NAPPO -> true;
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
