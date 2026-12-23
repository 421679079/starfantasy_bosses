package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.entity.voidworm.VoidWormRitualEntity;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class VoidWormRitualRenderer extends EntityRenderer<VoidWormRitualEntity> {
    private final ItemRenderer items;
    public VoidWormRitualRenderer(EntityRendererProvider.Context context) { super(context); items = context.getItemRenderer(); }
    @Override public void render(VoidWormRitualEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (entity.age() >= com.starfantasy.bosses.entity.voidworm.VoidWormTuning.ITEM_RISE_TICKS) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((entity.age() + partial) * 2));
        pose.scale(1.5F, 1.5F, 1.5F);
        items.renderStatic(new ItemStack(StarFantasyBossItemRegistry.VOID_MATTER_FRAGMENT.get()), ItemDisplayContext.FIXED,
                0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
    }
    @Override public ResourceLocation getTextureLocation(VoidWormRitualEntity entity) { return InventoryMenu.BLOCK_ATLAS; }
}
