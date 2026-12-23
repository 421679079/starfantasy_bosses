package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.voidworm.VoidWormWormholeSwordEntity;
import com.starfantasy.library.vfx.client.blade.PhantomSwordGeometry;
import com.starfantasy.library.vfx.client.blade.PhantomSwordMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class VoidWormWormholeSwordRenderer extends EntityRenderer<VoidWormWormholeSwordEntity> {
    private final PhantomSwordMeshRenderer mesh=new PhantomSwordMeshRenderer();
    public VoidWormWormholeSwordRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(VoidWormWormholeSwordEntity sword,float yaw,float partial,PoseStack stack,MultiBufferSource buffers,int light) {
        stack.pushPose();
        float grow=Mth.clamp((sword.tickCount+partial)/5F,0,1);
        PhantomSwordGeometry.applyTransform(stack.last().pose(),sword.renderYaw(partial),
                sword.renderPitch(partial),-90,VoidWormWormholeSwordEntity.SCALE*grow);
        boolean near=sword.getPosition(partial).distanceToSqr(entityRenderDispatcher.camera.getPosition())<32*32;
        mesh.render(buffers.getBuffer(SwordEffectRenderTypes.phantomSwordMesh(PhantomSwordMeshRenderer.TEXTURE)),
                stack.last().pose(),sword.color(),1,near,sword.fired()?1:0,sword.tickCount+partial);
        stack.popPose();super.render(sword,yaw,partial,stack,buffers,light);
    }
    @Override public ResourceLocation getTextureLocation(VoidWormWormholeSwordEntity sword){return PhantomSwordMeshRenderer.TEXTURE;}
}
