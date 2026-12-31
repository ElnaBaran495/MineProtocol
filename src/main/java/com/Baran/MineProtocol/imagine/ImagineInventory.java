package com.Baran.MineProtocol.imagine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

// プレイヤーが着けているイマジン。Eイマジンのソケット5つ（形の順）のうしろに、Bイマジンの2つ
public class ImagineInventory extends ItemStackHandler {

    public static final int E_SLOTS = ImagineShape.values().length;

    public static final int B_SLOTS = 2;

    private Runnable onChange = () -> {
    };

    public ImagineInventory() {
        super(E_SLOTS + B_SLOTS);
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    // 0〜4には形が合うEイマジン、5と6にはBイマジンだけ入る
    public static boolean fits(int slot, ItemStack stack) {
        if (slot >= E_SLOTS) return stack.getItem() instanceof BImagineItem;
        return stack.getItem() instanceof EImagineItem imagine && imagine.shape().ordinal() == slot;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (!fits(slot, stack)) return false;
        // 同じBイマジンは2つ着けられない
        for (int other = E_SLOTS; slot >= E_SLOTS && other < getSlots(); other++) {
            if (other != slot && getStackInSlot(other).is(stack.getItem())) return false;
        }
        return true;
    }

    // 前のワールドのデータはソケットが5つなので、数は今のものを使う
    @Override
    public void deserializeNBT(CompoundTag tag) {
        CompoundTag copy = tag.copy();
        copy.remove("Size");
        setSize(E_SLOTS + B_SLOTS);
        super.deserializeNBT(copy);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.run();
    }
}
