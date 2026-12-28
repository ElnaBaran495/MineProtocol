package com.Baran.MineProtocol.item;

import com.Baran.MineProtocol.client.YadotyouBook;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;


@Mod.EventBusSubscriber
public class ItemYadotyou extends Item {

    // 1ページ目に出す名前
    private static final String OWNER = "Owner";

    public ItemYadotyou() {
        super(new Properties().stacksTo(1));
    }

    public static String owner(ItemStack stack) {
        return stack.getTag() == null ? "" : stack.getTag().getString(OWNER);
    }

    // 右クリックで、本のように開く
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> YadotyouBook.open(stack));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();

        if (player instanceof FakePlayer) return;

        CompoundTag persistentData = player.getPersistentData();
        CompoundTag forgeData = persistentData.getCompound(Player.PERSISTED_NBT_TAG);

        if (!forgeData.getBoolean("hasReceivedBook")) {
            giveBookToPlayer(player);
            forgeData.putBoolean("hasReceivedBook", true);
            persistentData.put(Player.PERSISTED_NBT_TAG, forgeData);
        }
    }

    private static void giveBookToPlayer(Player player) {
        ItemStack book = new ItemStack(MineProtocolItems.YADOTYOU.get());
        book.getOrCreateTag().putString(OWNER, player.getName().getString());

        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level p_41422_, List<Component> list, TooltipFlag flag){
        list.add(Component.translatable(this.getDescriptionId() + ".text1").withStyle(ChatFormatting.AQUA));
    }
}
