package com.starfantasy.mirrorboss.registry;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.item.KamiyoEyeItem;
import com.starfantasy.mirrorboss.item.ShiningFinalityBowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class MirrorBossItemRegistry {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, StarFantasyMirrorBossMod.MODID);

    public static final RegistryObject<Item> POWER_CHAIR = ITEMS.register(
            "power_chair",
            () -> new BlockItem(MirrorBossBlockRegistry.POWER_CHAIR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> KAMIYO_EYE = ITEMS.register(
            "kamiyo_eye",
            () -> new KamiyoEyeItem(new Item.Properties())
    );

    public static final RegistryObject<Item> SHINING_FINALITY_BOW = ITEMS.register(
            "shining_finality_bow",
            () -> new ShiningFinalityBowItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );

    public static final RegistryObject<Item> MIRROR_BLADE = ITEMS.register("mirror_blade",
            () -> new com.starfantasy.mirrorboss.item.MirrorBladeItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> HALO_OF_CREATION = ITEMS.register("halo_of_creation",
            com.starfantasy.bosses.item.CreationHaloItem::new);

    private MirrorBossItemRegistry() {
    }
}
