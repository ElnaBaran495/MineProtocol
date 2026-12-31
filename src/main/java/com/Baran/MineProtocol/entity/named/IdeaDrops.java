package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.function.Supplier;

// 普通のMobも、ごくまれにイデアを落とす（プレイヤーが倒したときだけ）。
// ネコ、NPC、ナッポβのように、決まった手に入れ方しかないものは入れない
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class IdeaDrops {

    // 0.3%
    private static final float CHANCE = 0.003F;

    private static Map<EntityType<?>, Supplier<Item>> ideas;

    private static Map<EntityType<?>, Supplier<Item>> ideas() {
        if (ideas == null) {
            ideas = Map.of(
                    EntityType.ZOMBIE, MineProtocolItems.IDEA_ZOMBIE,
                    EntityType.SKELETON, MineProtocolItems.IDEA_SKELETON,
                    EntityType.SPIDER, MineProtocolItems.IDEA_SPIDER,
                    EntityType.CREEPER, MineProtocolItems.IDEA_CREEPER,
                    EntityType.ENDERMAN, MineProtocolItems.IDEA_ENDERMAN,
                    EntityType.CHICKEN, MineProtocolItems.IDEA_CHICKEN,
                    ModEntities.NAPPO.get(), MineProtocolItems.IDEA_NAPPO,
                    ModEntities.URIBO.get(), MineProtocolItems.IDEA_PINK_URIBO);
        }
        return ideas;
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || dead.isBaby() || !event.isRecentlyHit()) return;
        Supplier<Item> idea = ideas().get(dead.getType());
        if (idea == null || dead.getRandom().nextFloat() >= CHANCE) return;
        event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), new ItemStack(idea.get())));
    }
}
