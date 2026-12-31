package com.Baran.MineProtocol.imagine;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// プレイヤーにイマジンの持ち物を持たせる仕組み（ワールドのデータに保存される）
public class ImagineCapability {

    public static final Capability<ImagineInventory> IMAGINES = CapabilityManager.get(new CapabilityToken<>() {
    });

    public static ImagineInventory get(Player player) {
        return player.getCapability(IMAGINES).orElseGet(ImagineInventory::new);
    }

    public static class Provider implements ICapabilitySerializable<CompoundTag> {

        private final ImagineInventory inventory = new ImagineInventory();
        private final LazyOptional<ImagineInventory> optional = LazyOptional.of(() -> inventory);

        public Provider(Player player) {
            inventory.setOnChange(() -> {
                if (player.level().isClientSide) return;
                ImagineStats.apply(player);
                if (player instanceof ServerPlayer server) BImagines.sync(server);
            });
        }

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return cap == IMAGINES ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return inventory.serializeNBT();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            inventory.deserializeNBT(tag);
        }
    }
}
