package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public final class ThreeRealmsHaloLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    public ThreeRealmsHaloLayer(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent){super(parent);}
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,
                                 float swing,float amount,float partial,float age,float headYaw,float headPitch){
        if(!player.isAlive()||player.isInvisible()||player.isSpectator()
                ||!player.hasEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get()))return;
        CreationHaloRenderer.renderAttached(pose,buffers,2,player.level().getGameTime()+(double)partial,1F);
    }
}
