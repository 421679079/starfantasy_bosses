package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.voidworm.ThreeRealmsAttackEntity;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.library.vfx.client.blade.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ThreeRealmsAttackRenderer extends EntityRenderer<ThreeRealmsAttackEntity> {
    private static final float[][] CUTS={
        {0,0,0,0},{180,0,65,0},{90,20,-65,1},{270,-20,90,1},
        {60,30,35,4},{240,-30,-35,4},{150,10,80,5},{330,-10,-80,5},
        {30,35,-25,8},{210,-35,25,8},{120,15,75,9},{300,-15,-75,9}
    };
    private final SlashRibbonMeshRenderer slash=new SlashRibbonMeshRenderer();
    private final DriveRibbonMeshRenderer drive=new DriveRibbonMeshRenderer();
    public ThreeRealmsAttackRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(ThreeRealmsAttackEntity entity,float yaw,float partial,PoseStack poses,MultiBufferSource buffers,int light){
        boolean near=entity.distanceToSqr(entityRenderDispatcher.camera.getPosition())<=1024;
        if(entity.mode()==4){
            double age=entity.age(partial)-ThreeRealmsAttackEntity.HIT_TICKS;
            if(age<0||age>=10)return;
            int color=ThreeRealmsAttackEntity.COLOR,tick=(int)Math.floor(age);
            float scale=3*Mth.clamp((float)Math.min(age,10-age)/5,0,1)*2.7F*.65F*10;
            StarFantasyStarArrowVisualRenderer.renderCenterStar(entity.getId(),tick,Vec3.ZERO,(float)(age-tick),
                    entityRenderDispatcher.camera,poses,buffers,(color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,scale,9F);
            for(var cut:CUTS){
                float progress=(float)(age*2-cut[3])/10;
                if(progress<0||progress>=1)continue;
                poses.pushPose();poses.scale(7.5F,7.5F,7.5F);
                poses.last().pose().rotateY((float)Math.toRadians(-cut[0])).rotateX((float)Math.toRadians(-cut[1]))
                        .rotateZ((float)Math.toRadians(cut[2])).rotateY((float)Math.toRadians(112.5-135*progress));
                slash.render(buffers.getBuffer(SwordEffectRenderTypes.slashRibbon(SlashRibbonMeshRenderer.TEXTURE)),
                        poses.last().pose(),color,near,progress);poses.popPose();
            }
        }else if(entity.mode()==9){
            float age=(float)entity.age(partial)-ThreeRealmsAttackEntity.BURST_TICK;
            if(age<0||age>=20)return;
            Vec3 center=entity.burstCenter().subtract(entity.position());
            double radius=(1-Math.pow(.99,age))/.01;
            for(int i=0;i<18;i++){
                float angle=i*20F;
                Vec3 direction=Vec3.directionFromRotation(0,angle),at=center.add(direction.scale(radius));
                poses.pushPose();poses.translate(at.x,at.y,at.z);
                DriveRibbonGeometry.applyTransform(poses.last().pose(),-angle,0,90,6);
                drive.renderWithProvidedMaterial(buffers.getBuffer(ThreeRealmsMaterials.CRESCENT),poses.last().pose(),
                        0xFFFF00,near,age,20,((entity.getId()+i)*.618034F)%1,.45F,.4F,age);
                poses.popPose();
            }
        }
    }
    @Override public ResourceLocation getTextureLocation(ThreeRealmsAttackEntity entity){return SlashRibbonMeshRenderer.TEXTURE;}
}
