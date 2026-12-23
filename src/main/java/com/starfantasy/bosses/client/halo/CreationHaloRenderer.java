package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class CreationHaloRenderer implements ICurioRenderer {
    private static final ResourceLocation[] TEXTURES = java.util.stream.Stream.of("blue", "red", "yellow", "paradise")
            .map(color -> StarFantasyBossesMod.id("textures/item/halo_of_creation_" + color + ".png"))
            .toArray(ResourceLocation[]::new);
    private static final CreationHaloRenderer YSM_RENDERER = new CreationHaloRenderer();
    private static final ResourceLocation GLOW = StarFantasyBossesMod.id("textures/effect/creation_halo/glow.png");
    private static final float PIXEL = .8F / 32F;
    private static final int[] COLORS={0x5FC2FF,0xFF7051,0xFFDA68,0xDDE5F0};

    @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext context,
            PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!context.visible() || context.entity().isInvisible() || context.entity().isSpectator() || CreationTransferEffect.hideAttachments(context.entity())
                || context.entity().hasEffect(com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get())
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        renderAttached(pose, buffer, CreationHaloClient.color(context.entity().level().dimension()),
                context.entity().level().getGameTime() + (double)partialTick, 1F);
    }

    public static void renderAttached(PoseStack pose, MultiBufferSource buffer, int color, double ticks, float opacity) {
        if (opacity <= .01F || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        pose.pushPose();
        pose.translate(0, -2 / 16D, 12 / 16D);
        if(Math.abs(RenderSystem.getProjectionMatrix().m33())<.5F&&StarFantasyTranslucentWorldRenderer.shouldDefer())
            StarFantasyTranslucentWorldRenderer.defer(pose,(restored,deferred)->drawLayers(restored,fade(deferred,opacity),color,ticks));
        else drawLayers(pose,fade(buffer,opacity),color,ticks);
        pose.popPose();
    }

    private static MultiBufferSource fade(MultiBufferSource buffer, float opacity) {
        return opacity >= .995F ? buffer : new TintedMultiBufferSource(buffer, 1, 1, 1, opacity);
    }

    public static void applyYsmMount(PoseStack pose, LivingEntity entity, float partialTick) {
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
        if (entity.isCrouching() && !entity.isPassenger()) pose.translate(0, .125, 0);
        pose.translate(0, 20 / 16D, -5 / 16D);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
    }

    private static void drawLayers(PoseStack pose,MultiBufferSource buffer,int color,double ticks){
        draw(pose,buffer.getBuffer(CreationHaloMaterials.body(TEXTURES[color])),ticks,color,false);
        draw(pose,buffer.getBuffer(SwordEffectRenderTypes.slashRibbon(GLOW)),ticks,color,true);
    }

    private static void draw(PoseStack pose, VertexConsumer out, double ticks, int color, boolean glow) {
        float alpha=glow?glowAlpha(ticks):1F;
        part(pose,out,-30.5F,-27.5F,62,53,10,12,108,104,0,0,color,glow,alpha);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees((float)(-(ticks % 120) * 3)));
        part(pose,out,-6.5F,-34,13,6,52,0,22,12,80,0,color,glow,alpha);
        part(pose,out,-6.5F,28,13,6,52,116,22,12,80,24,color,glow,alpha);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees((float)((ticks % 60) * 6)));
        part(pose,out,-43,-4.5F,6,9,0,57,10,18,80,48,color,glow,alpha);
        part(pose,out,37,-4.5F,6,9,118,57,10,18,104,48,color,glow,alpha);
        pose.popPose();
    }
    private static float glowAlpha(double ticks){
        return .35F+.65F*(float)(.5-.5*Math.cos((ticks%80)*Math.PI*2/80));
    }
    private static void part(PoseStack pose,VertexConsumer out,float x,float y,float w,float h,
                             float u,float v,float uw,float vh,float glowU,float glowV,int color,boolean glow,float alpha){
        if(glow){x-=8;y-=8;w+=16;h+=16;u=glowU;v=glowV;uw=w;vh=h;}
        int rgb=glow&&color==3?0x80858B:COLORS[color];
        vertex(pose,out,x,y,u/128,v/128,rgb,alpha);
        vertex(pose,out,x,y+h,u/128,(v+vh)/128,rgb,alpha);
        vertex(pose,out,x+w,y+h,(u+uw)/128,(v+vh)/128,rgb,alpha);
        vertex(pose,out,x+w,y,(u+uw)/128,v/128,rgb,alpha);
    }
    private static void vertex(PoseStack pose,VertexConsumer out,float x,float y,float u,float v,int rgb,float alpha){
        out.vertex(pose.last().pose(),x*PIXEL,y*PIXEL,0)
                .color((rgb>>16&255)/255F,(rgb>>8&255)/255F,(rgb&255)/255F,alpha)
                .uv(u,v).uv2(0xF000F0).endVertex();
    }

    @SubscribeEvent public static void ysm(RenderLivingEvent.Post<?, ?> event) {
        if(CreationTransferEffect.hideAttachments(event.getEntity()))return;
        if (!(event.getRenderer() instanceof PlayerRenderer) && event.getEntity() instanceof AbstractClientPlayer blessed && blessed.isAlive() && !blessed.isInvisible()
                && !blessed.isSpectator() && blessed.hasEffect(com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get())) {
            var pose=event.getPoseStack();pose.pushPose();
            try {
                applyYsmMount(pose,blessed,event.getPartialTick());
                renderAttached(pose,event.getMultiBufferSource(),2,blessed.level().getGameTime()+(double)event.getPartialTick(),1F);
            } finally {pose.popPose();}
            return;
        }
        if (!ModList.get().isLoaded("yes_steve_model") || event.getRenderer() instanceof PlayerRenderer
                || !(event.getEntity() instanceof AbstractClientPlayer player) || player.isSpectator() || player.isInvisible()) return;
        var equipped = CuriosApi.getCuriosInventory(player).resolve();
        if (equipped.isEmpty()) return;
        var result = equipped.get().findFirstCurio(MirrorBossItemRegistry.HALO_OF_CREATION.get());
        if (result.isEmpty() || !result.get().slotContext().visible()) return;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap().get(player.getModelName());
        if (!(renderer instanceof PlayerRenderer vanilla)) return;
        float partial = event.getPartialTick();
        float bodyYaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        float headYaw = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) - bodyYaw;
        float pitch = Mth.lerp(partial, player.xRotO, player.getXRot());
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            applyYsmMount(pose, player, partial);
            YSM_RENDERER.render(result.get().stack(), result.get().slotContext(), pose, vanilla,
                    event.getMultiBufferSource(), event.getPackedLight(), 0, 0, partial, player.tickCount + partial, headYaw, pitch);
        } finally { pose.popPose(); }
    }
}
