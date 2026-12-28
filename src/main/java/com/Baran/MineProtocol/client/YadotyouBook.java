package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.item.ItemYadotyou;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;

// 宿帳を、バニラの本と同じ画面で開く。文は ja_jp.json の item.mineprotocol.yadotyou.page2〜4
public class YadotyouBook implements BookViewScreen.BookAccess {

    private static final int PAGES = 4;
    private final String owner;

    private YadotyouBook(String owner) {
        this.owner = owner;
    }

    public static void open(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String owner = ItemYadotyou.owner(stack);
        // だれの物でもない宿帳（クリエイティブで出した物）は、開いた人の名前になる
        mc.setScreen(new BookViewScreen(new YadotyouBook(owner.isEmpty() ? mc.player.getName().getString() : owner)));
    }

    @Override
    public int getPageCount() {
        return PAGES;
    }

    // 1ページ目は宿泊客の名前
    @Override
    public FormattedText getPageRaw(int page) {
        return page == 0 ? Component.literal("\n\n\n\n\n\n" + owner) : Component.translatable("item.mineprotocol.yadotyou.page" + (page + 1));
    }
}
