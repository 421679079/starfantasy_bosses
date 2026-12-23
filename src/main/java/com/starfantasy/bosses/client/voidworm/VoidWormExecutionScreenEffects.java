package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.starfantasy.bosses.network.VoidWormExecutionMessage;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.ScreenBurstOptions;
import com.starfantasy.library.vfx.client.ScreenEffectHandler;
import com.starfantasy.library.vfx.client.ScreenShakeHandler;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import static com.starfantasy.bosses.entity.voidworm.VoidWormFinalExecution.*;

@Mod.EventBusSubscriber(modid="starfantasy_bosses",value=Dist.CLIENT)
public final class VoidWormExecutionScreenEffects {
    private static final Map<UUID,Long> active=new HashMap<>();
    private static final Set<UUID> shattered=new HashSet<>();
    private static ClientLevel owner;
    public static void accept(VoidWormExecutionMessage message) {
        var mc=Minecraft.getInstance();
        if(owner!=mc.level)reset(mc.level);
        if(owner==null||!owner.dimension().location().equals(message.dimension()))return;
        if(message.kind()==VoidWormExecutionMessage.CLEAR||message.kind()==VoidWormExecutionMessage.HOPE_FINISH) {
            active.remove(message.id());shattered.remove(message.id());
            if(message.kind()==VoidWormExecutionMessage.HOPE_FINISH)VoidWormHopeCinematic.finish(message.id());
            else VoidWormHopeCinematic.cancel(message.id());
            ScreenEffectHandler.clearBurst(message.id());ScreenShakeHandler.clear();return;
        }
        if(message.kind()==VoidWormExecutionMessage.STOP_DISTORTION){ScreenShakeHandler.clear();return;}
        if(message.kind()==VoidWormExecutionMessage.HOPE_FADE)return;
        if(message.kind()==VoidWormExecutionMessage.IDEAL_CITY_SHIELD) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(
                    com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.VOID_WORM_END_SHIELD.get(),1,1));return;
        }
        if(message.kind()==VoidWormExecutionMessage.HOPE||message.kind()==VoidWormExecutionMessage.HOPE_MUSIC){VoidWormHopeCinematic.accept(message);return;}
        if(message.kind()==VoidWormExecutionMessage.PROTECT&&mc.player!=null) {
            mc.gameRenderer.displayItemActivation(new ItemStack(StarFantasyBossItemRegistry.DISTANT_IDEAL_CITY_NECKLACE.get()));
            mc.particleEngine.createTrackingEmitter(mc.player,ParticleTypes.TOTEM_OF_UNDYING,30);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.TOTEM_USE,1,1));return;
        }
        if(message.kind()==VoidWormExecutionMessage.TIMELINE&&message.start()<=owner.getGameTime()+100
                &&owner.getGameTime()-message.start()<STAGE_THREE)active.put(message.id(),message.start());
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(owner!=mc.level){reset(mc.level);return;}
        if(owner==null||mc.isPaused())return;
        var it=active.entrySet().iterator();
        while(it.hasNext()) {
            var entry=it.next();long age=owner.getGameTime()-entry.getValue();
            if(age>=STAGE_THREE){shattered.remove(entry.getKey());it.remove();continue;}
            if(age>=SHATTER&&age<END&&shattered.add(entry.getKey())) {
                ScreenEffectHandler.burstSolidColorTimeline(entry.getKey(),new ScreenBurstOptions(0,true,-1),PURPLE,entry.getValue()+SHATTER,END-SHATTER,false);
                mc.getSoundManager().play(SimpleSoundInstance.forUI(StarFantasyLibrarySoundRegistry.IMAGE_SHATTER.get(),1,1));
            }
        }
    }
    public static float flashAlpha(float partial) {
        if(owner==null||owner!=Minecraft.getInstance().level)return 0;
        float alpha=0;
        for(long start:active.values()) {
            float age=owner.getGameTime()-start+partial;
            if(age>=BURST&&age<SHATTER)alpha=Math.max(alpha,Mth.clamp((age-BURST)/20,0,1));
        }
        return alpha;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void render(RenderGuiEvent.Post event) {
        overlay(event.getGuiGraphics(),event.getPartialTick());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void hiddenHud(com.starfantasy.library.vfx.client.WorldScreenEffectEvent event) {
        var mc=Minecraft.getInstance();
        if(!mc.options.hideGui||(!VoidWormHopeCinematic.coversScreen()&&!VoidWormSupportClient.locked()&&flashAlpha(event.partialTick())<=0))return;
        var projection=new Matrix4f(RenderSystem.getProjectionMatrix());var sorting=RenderSystem.getVertexSorting();
        var view=RenderSystem.getModelViewStack();view.pushPose();
        try {
            view.setIdentity();view.translate(0,0,-11000);RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0,mc.getWindow().getGuiScaledWidth(),
                    mc.getWindow().getGuiScaledHeight(),0,1000,21000),VertexSorting.ORTHOGRAPHIC_Z);
            var gui=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());
            if(VoidWormSupportClient.locked())com.starfantasy.bosses.client.BossSubtitleOverlay.renderCinematic(gui,event.partialTick());
            overlay(gui,event.partialTick());
            gui.flush();
        }finally {
            view.popPose();RenderSystem.applyModelViewMatrix();RenderSystem.setProjectionMatrix(projection,sorting);
        }
    }
    public static boolean blackedOut(){return VoidWormHopeCinematic.blackedOut();}
    private static void overlay(net.minecraft.client.gui.GuiGraphics gui,float partial) {
        if(VoidWormHopeCinematic.coversScreen()){VoidWormHopeCinematic.render(gui,partial);return;}
        float alpha=flashAlpha(partial);if(alpha<=0)return;
        gui.flush();gui.pose().pushPose();
        gui.pose().translate(0,0,1000);
        var window=Minecraft.getInstance().getWindow();
        gui.fill(0,0,window.getGuiScaledWidth(),window.getGuiScaledHeight(),(Math.round(alpha*255)<<24)|PURPLE);
        gui.flush();gui.pose().popPose();
    }
    private static void reset(ClientLevel level){active.clear();shattered.clear();VoidWormHopeCinematic.clear();owner=level;}
    private VoidWormExecutionScreenEffects(){}
}
