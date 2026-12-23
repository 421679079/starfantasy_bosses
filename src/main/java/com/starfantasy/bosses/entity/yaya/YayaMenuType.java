package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class YayaMenuType {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, StarFantasyBossesMod.MODID);
    public static final RegistryObject<MenuType<YayaMenu>> MENU =
            MENUS.register("yaya", () -> IForgeMenuType.create(YayaMenu::new));

    private YayaMenuType() {}
}
