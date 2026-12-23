package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.denia.DeniaLaserRenderer;
import com.starfantasy.bosses.entity.denia.DeniaLaserEntity;
import com.starfantasy.bosses.entity.voidworm.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class VoidWormCoreStrikeRenderer extends EntityRenderer<VoidWormCoreStrikeEntity> {
    public VoidWormCoreStrikeRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius=0; }
    @Override public void render(VoidWormCoreStrikeEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        float age=e.age(partial)-e.warningTicks();
        if(age>=0 && age<DeniaLaserEntity.DEFAULT_DURATION_TICKS)
            DeniaLaserRenderer.renderBurst(age,e.radius()*2,40,DeniaLaserEntity.DEFAULT_ALPHA,e.getId(),new Vec3(0,1,0),pose,buffers);
    }
    @Override public ResourceLocation getTextureLocation(VoidWormCoreStrikeEntity entity) {
        return new ResourceLocation("starfantasy_bosses","textures/effect/denia_laser_ring.png");
    }
}
