package com.starfantasy.mirrorboss.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class MirrorBladeItem extends Item {
    public MirrorBladeItem(Properties properties) { super(properties); }
    public static boolean isBlade(ItemStack stack) { return stack.getItem() instanceof MirrorBladeItem; }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new com.starfantasy.mirrorboss.client.blade.MirrorBladeItemRenderer();
                return renderer;
            }
        });
    }
}
