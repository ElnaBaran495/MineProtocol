package com.Baran.MineProtocol.item.fish;

import com.Baran.MineProtocol.client.weapon.FishRender;
import com.Baran.MineProtocol.weapon.SkillTools;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

// 釣れる魚。生では食べられない。右クリックを押している間、片手でつるして見せる（捕ったどー）。見た目は client/weapon/FishRender
public class FishItem extends Item {

    private static final String SHOWN = "MineProtocolFishShown";
    // 音は、続けて鳴らない
    private static final int SOUND_GAP = 60;

    // つるしたときの長さ（ブロック）
    public final float length;

    public FishItem(Properties properties, float length) {
        super(properties.stacksTo(64));
        this.length = length;
    }

    // 魚を見せているところか
    public static boolean showing(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof FishItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (level instanceof ServerLevel server) splash(server, player);
        return InteractionResultHolder.consume(stack);
    }

    private static void splash(ServerLevel level, Player player) {
        long now = level.getGameTime(), last = player.getPersistentData().getLong(SHOWN);
        if (now >= last && now - last < SOUND_GAP) return;
        player.getPersistentData().putLong(SHOWN, now);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, SkillTools.VOLUME, 1.2F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, SkillTools.VOLUME, 1.4F);
        level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 1.6D, player.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.1D);
    }

    // 暴れる魚から、しずくが飛ぶ
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int left) {
        if (!level.isClientSide || left % 4 != 0) return;
        double turn = Math.toRadians(entity.yBodyRot), x = entity.getX() - Math.sin(turn) * 0.5D - Math.cos(turn) * 0.5D, z = entity.getZ() + Math.cos(turn) * 0.5D - Math.sin(turn) * 0.5D;
        level.addParticle(ParticleTypes.FALLING_WATER, x + (level.random.nextDouble() - 0.5D) * 0.4D, entity.getY() + 0.7D + level.random.nextDouble() * 0.8D, z + (level.random.nextDouble() - 0.5D) * 0.4D, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable(getDescriptionId() + ".text1").withStyle(ChatFormatting.AQUA));
        list.add(Component.translatable("fish.mineprotocol.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(FishRender.EXTENSIONS);
    }
}
