package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public final class ThrenodianArmorItem extends ConfiguredArmorItem {
    public ThrenodianArmorItem(Type type) {
        super(new ConfiguredArmorMaterial("threnodian", type, StarsteelSettings::threnodianArmor,
                () -> Ingredient.EMPTY), new Properties(), "Threnodian armor");
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected GeoArmorRenderer<ThrenodianArmorItem> createArmorRenderer() {
        return new GeoArmorRenderer<>(new DefaultedItemGeoModel<ThrenodianArmorItem>(StarFantasyBossesMod.id("armor/threnodian_armor")));
    }
}
