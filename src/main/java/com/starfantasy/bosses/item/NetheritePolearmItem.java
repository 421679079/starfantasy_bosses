package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.StarsteelSettings;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class NetheritePolearmItem extends ConfiguredPolearmItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String texture;

    public NetheritePolearmItem(Supplier<StarsteelSettings.Polearm> settings) {
        this(settings, "weapon/netherite_polearm");
    }

    public NetheritePolearmItem(Supplier<StarsteelSettings.Polearm> settings, String texture) {
        super(new Properties().durability(Tiers.NETHERITE.getUses()).fireResistant(), settings);
        this.texture = texture;
    }

    @Override public int getEnchantmentValue() { return Tiers.NETHERITE.getEnchantmentValue(); }

    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return Tiers.NETHERITE.getRepairIngredient().test(ingredient) || super.isValidRepairItem(stack, ingredient);
    }

    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return super.canApplyAtEnchantingTable(stack, enchantment)
                || (enchantment.category == EnchantmentCategory.WEAPON && enchantment != Enchantments.SWEEPING_EDGE);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GeoItemRenderer<NetheritePolearmItem> renderer;

            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    var id = BuiltInRegistries.ITEM.getKey(NetheritePolearmItem.this);
                    renderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<NetheritePolearmItem>(id)
                            .withAltTexture(StarFantasyBossesMod.id(texture)));
                }
                return renderer;
            }
        });
    }
}
