package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public final class ExostriderArmorItem extends ConfiguredArmorItem {
    public ExostriderArmorItem(Type type) {
        super(new ConfiguredArmorMaterial("exostrider", type, StarsteelSettings::exostriderArmor,
                () -> Ingredient.EMPTY), new Properties(), "Exostrider armor");
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected GeoArmorRenderer<ExostriderArmorItem> createArmorRenderer() {
        return new GeoArmorRenderer<>(new DefaultedItemGeoModel<ExostriderArmorItem>(StarFantasyBossesMod.id("armor/exostrider_armor")));
    }
}
