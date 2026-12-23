package com.starfantasy.bosses.item;

import com.starfantasy.bosses.client.corruptedhero.StarsteelArmorRenderer;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public final class StarsteelArmorItem extends ConfiguredArmorItem {
    public StarsteelArmorItem(Type type) {
        super(new ConfiguredArmorMaterial("starsteel", type, StarsteelSettings::armor,
                () -> Ingredient.of(StarFantasyBossItemRegistry.STARSTEEL_INGOT.get())), new Properties().fireResistant(), "Starsteel armor");
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected StarsteelArmorRenderer createArmorRenderer() { return new StarsteelArmorRenderer(); }
}
