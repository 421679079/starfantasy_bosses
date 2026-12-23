package com.starfantasy.mirrorboss.registry;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.entity.furniture.PowerChairSeatEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MirrorBossFurnitureEntityRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, StarFantasyMirrorBossMod.MODID);

    public static final RegistryObject<EntityType<PowerChairSeatEntity>> POWER_CHAIR_SEAT =
            ENTITY_TYPES.register(
                    "power_chair_seat",
                    () -> EntityType.Builder.<PowerChairSeatEntity>of(PowerChairSeatEntity::new, MobCategory.MISC)
                            .sized(0.0F, 0.0F)
                            .clientTrackingRange(8)
                            .updateInterval(10)
                            .noSummon()
                            .build("power_chair_seat")
            );

    private MirrorBossFurnitureEntityRegistry() {
    }
}
