package com.Baran.MineProtocol.imagine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

// イマジンの画面の中身。上にEイマジンのソケット5つ、その下にBイマジンの2つ、いちばん下に自分のインベントリ
public class ImagineMenu extends AbstractContainerMenu {

    public static final int SOCKET_Y = 32;
    // Bイマジンの段
    public static final int BATTLE_Y = 66;
    public static final int INVENTORY_Y = 150;
    private static final int SOCKETS = ImagineInventory.E_SLOTS + ImagineInventory.B_SLOTS;

    public static int socketX(int index) {
        return 15 + index * 32;
    }

    // クライアント側（中身はサーバーから送られてくる）
    public ImagineMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new ImagineInventory());
    }

    public ImagineMenu(int id, Inventory playerInventory, ItemStackHandler imagines) {
        super(ModMenus.IMAGINE.get(), id);
        for (int i = 0; i < SOCKETS; i++) {
            int index = i;
            boolean battle = i >= ImagineInventory.E_SLOTS;
            addSlot(new SlotItemHandler(imagines, i, socketX(battle ? i - ImagineInventory.E_SLOTS : i), battle ? BATTLE_Y : SOCKET_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return imagines.isItemValid(index, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
    }

    // Shift+クリック：ソケット → インベントリ、インベントリ → 形の合うソケット
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int sockets = SOCKETS;

        if (index < sockets) {
            if (!moveItemStackTo(stack, sockets, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof EImagineItem imagine) {
            int target = imagine.shape().ordinal();
            if (!moveItemStackTo(stack, target, target + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BImagineItem) {
            if (!moveItemStackTo(stack, ImagineInventory.E_SLOTS, SOCKETS, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
