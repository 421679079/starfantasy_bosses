package com.starfantasy.bosses.client.halo;

import com.starfantasy.bosses.client.BossClientConnection;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.DimensionMonitor;
import com.starfantasy.bosses.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class DimensionMonitorClient {
    private static boolean active,armed;private static int session,releaseTicks;
    private static DimensionMonitorScreen observer;
    public static boolean active(){return active;}
    public static int releaseTicks(){return releaseTicks;}
    public static boolean nightVision(){var mc=Minecraft.getInstance();return active&&observer!=null&&observer.nightVision()&&mc.player!=null&&mc.player.isSpectator();}
    public static void prepareObservation(DimensionMonitorScreen screen){if(observer!=null&&observer!=screen)observer.dispose();observer=screen;}
    public static Component dimensionName(ResourceLocation id){return Component.translatable("dimension."+id.getNamespace()+"."+id.getPath().replace('/','.'));}
    public static void send(DimensionMonitorActionMessage m){BossClientConnection.send(m);}
    public static void accept(DimensionMonitorStateMessage m){
        var mc=Minecraft.getInstance();
        if(m.action()==DimensionMonitor.OPEN){if(mc.player!=null)mc.setScreen(new DimensionMonitorScreen(m));return;}
        if(m.action()==DimensionMonitor.ACTIVE){
            if(observer==null||observer.session()!=m.session()||!observer.dimension().equals(m.dimension())){
                if(observer!=null)observer.dispose();
                observer=mc.screen instanceof DimensionMonitorScreen s&&s.session()==m.session()&&s.dimension().equals(m.dimension())?s:new DimensionMonitorScreen(m);
            }
            session=m.session();active=true;armed=false;releaseTicks=0;
            observer.beginObservation();observer.init(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            if(mc.screen instanceof DimensionMonitorScreen)mc.setScreen(null);
            return;
        }
        if(m.action()==DimensionMonitor.ENDED&&m.session()==session){clear();return;}
        if(active&&observer!=null&&m.session()==session){observer.accept(m);return;}
        if(mc.screen instanceof DimensionMonitorScreen s&&s.session()==m.session()){if(m.action()==DimensionMonitor.CLOSED)s.closeFromServer();else s.accept(m);}
    }
    private static void clear(){
        var mc=Minecraft.getInstance();active=armed=false;session=releaseTicks=0;
        if(observer!=null){if(mc.screen==observer)mc.setScreen(null);observer.dispose();observer=null;}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!active)return;var mc=Minecraft.getInstance();
        if(mc.player==null||!mc.player.isAlive()||!mc.player.isSpectator()){clear();return;}
        if(observer!=null&&mc.screen!=observer)observer.tick();
        boolean right=CreationHaloClient.physicalDown(mc.options.keyUse);
        if(mc.screen!=null||!inputFocused()){armed=false;releaseTicks=0;return;}
        if(!armed){if(!right)armed=true;return;}
        if(!right){releaseTicks=0;return;}
        if(++releaseTicks>=20){releaseTicks=0;armed=false;mc.setScreen(observer);}
    }
    private static boolean inputFocused(){return Minecraft.getInstance().isWindowActive();}
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Pre e){if(active&&Minecraft.getInstance().screen==null&&(e.getButton()==0||e.getButton()==1||e.getButton()==2))e.setCanceled(true);}
    @SubscribeEvent public static void interaction(InputEvent.InteractionKeyMappingTriggered e){if(active){e.setCanceled(true);e.setSwingHand(false);}}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();}
    @SubscribeEvent public static void overlay(RenderGuiOverlayEvent.Pre e){if(active)e.setCanceled(true);}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void hud(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();if(!active||observer==null||mc.player==null||mc.level==null||mc.options.hideGui||(mc.screen!=null&&!(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)))return;
        int width=e.getGuiGraphics().guiWidth(),height=e.getGuiGraphics().guiHeight();
        if(observer.width!=width||observer.height!=height)observer.resize(mc,width,height);
        observer.render(e.getGuiGraphics(),-1,-1,e.getPartialTick());
    }
    public static void renderChat(net.minecraft.client.gui.GuiGraphics g,float partialTick){
        var mc=Minecraft.getInstance();if(!active||mc.options.hideGui||!(mc.gui instanceof net.minecraftforge.client.gui.overlay.ForgeGui gui))return;
        g.flush();g.pose().pushPose();g.pose().translate(0,0,400);
        net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.type().overlay().render(gui,g,partialTick,g.guiWidth(),g.guiHeight());
        g.flush();g.pose().popPose();
    }
    private DimensionMonitorClient(){}
}
