package com.starfantasy.bosses.client.halo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.halo.*;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;

public final class DimensionManagerRenderer implements BlockEntityRenderer<DimensionManagerBlockEntity> {
    public DimensionManagerRenderer(BlockEntityRendererProvider.Context c){}
    @Override public void render(DimensionManagerBlockEntity be,float pt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(be.getLevel()==null||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        double time=CreationAnimationClock.seconds();
        boolean gold=be.dimension().equals(CreationRealm.KEY.location());
        var name=be.getDisplayName();int seed=be.dimension().hashCode()&255;
        pose.pushPose();pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(DimensionManagerBlock.FACING).toYRot()));
        StarFantasyTranslucentWorldRenderer.defer(pose,(p,b)->{
            var v=b.getBuffer(CreationRealmMaterials.SOLID);int color=gold?CreationTerminalGeometry.GOLD:CreationTerminalGeometry.CYAN;
            CreationTerminalGeometry.box(p,v,-.32F,.1F,-.32F,.32F,.125F,.32F,color);
            CreationTerminalGeometry.box(p,v,-.035F,.3F,.19F,.035F,.77F,.198F,color);
            CreationTerminalGeometry.box(p,v,-.09F,.85F,.251F,.09F,.88F,.26F,color);
            p.pushPose();p.translate(0,19/16D,0);p.mulPose(Axis.XP.rotationDegrees(-22.5F));
            CreationTerminalGeometry.panel(p,b,time,seed,gold,false,name);p.popPose();
        });pose.popPose();
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+1,be.getBlockPos().getZ()+.5)>24*24)return;
        pose.pushPose();pose.translate(.5,1.85,.5);pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float scale=Math.min(.016F,1.8F/Math.max(1,mc.font.width(name)));pose.scale(-scale,-scale,scale);
        mc.font.drawInBatch(name,-mc.font.width(name)/2F,0,gold?0xFFE2A0:0xB7F7FF,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0x88071320,0xF000F0);
        pose.popPose();
    }
}
