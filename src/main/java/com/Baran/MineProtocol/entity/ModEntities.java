package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MineProtocol.MOD_ID);

    // 大きさ・分類はバニラのタラと同じ（WATER_AMBIENT＝水中の環境生物の枠でスポーンする）
    public static final RegistryObject<EntityType<KoaziEntity>> KOAZI = ENTITY_TYPES.register("koazi",
            () -> EntityType.Builder.of(KoaziEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5F, 0.3F)
                    .clientTrackingRange(4)
                    .build("koazi"));
}
