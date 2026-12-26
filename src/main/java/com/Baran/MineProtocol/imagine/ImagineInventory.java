package com.Baran.MineProtocol.imagine;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

// プレイヤーが着けているイマジン。今はEイマジンのソケット5つ（形の順）
public class ImagineInventory extends ItemStackHandler {

    public static final int E_SLOTS = ImagineShape.values().length;

    private Runnable onChange = () -> {
    };

    public ImagineInventory() {
        super(E_SLOTS);
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    // 形が合うEイマジンだけ入る
    public static boolean fits(int slot, ItemStack stack) {
        return stack.getItem() instanceof EImagineItem imagine && imagine.shape().ordinal() == slot;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return fits(slot, stack);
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
