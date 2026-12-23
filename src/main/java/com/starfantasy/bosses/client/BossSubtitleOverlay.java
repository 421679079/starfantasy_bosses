package com.starfantasy.bosses.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.BossSubtitleMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class BossSubtitleOverlay {
    private static ClientLevel owner;
    private static BossSubtitleMessage current;
    private static long newestStart=Long.MIN_VALUE;
    private static String[] text=new String[0],speaker=new String[0];
    private static final int[] COLORS={0x79BFE7,0xB2E5FF,0xF0FCFF};
    private static final int[] GOLD={0xE7AC39,0xFFE589,0xFFFFE8};
    private static final int[] PINK={0xE65AAE,0xFFA6DA,0xFFF0FA},RED={0xDB303A,0xFF8580,0xFFE6D4};
    private static final float TEXT_SCALE=1.5625F,NAME_SCALE=.75F;
    private static final int REVEAL_TICKS=10;
    public static void accept(BossSubtitleMessage message) {
        var level=Minecraft.getInstance().level;
        if(owner!=level)reset(level);
        if(level==null||!message.dimension().equals(level.dimension().location()))return;
        if(message.holdTicks()==0){if(current!=null&&current.id().equals(message.id()))current=null;return;}
        long age=level.getGameTime()-message.start();
        if(message.holdTicks()<0||message.holdTicks()>1200||age<0||age>=message.holdTicks()+BossSubtitleMessage.FADE_TICKS
                ||message.start()<newestStart)return;
        if(message.equals(current))return;
        current=message;newestStart=message.start();text=glyphs(message.text().getString());speaker=glyphs(message.speaker().getString());
    }
    private static String[] glyphs(String text){return text.codePoints().mapToObj(code->new String(Character.toChars(code))).toArray(String[]::new);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var level=Minecraft.getInstance().level;
        if(owner!=level){reset(level);return;}
        if(current!=null&&level!=null&&level.getGameTime()-current.start()>=current.holdTicks()+BossSubtitleMessage.FADE_TICKS)current=null;
    }
    public static float alpha(float partial) {
        if(current==null||owner==null||owner!=Minecraft.getInstance().level)return 0;
        float age=owner.getGameTime()-current.start()+partial;
        return 1-Mth.clamp((age-current.holdTicks())/BossSubtitleMessage.FADE_TICKS,0,1);
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post event) {
        if(com.starfantasy.bosses.client.voidworm.VoidWormHopeCinematic.coversScreen())return;
        if(Minecraft.getInstance().options.hideGui)return;
        renderText(event.getGuiGraphics(),event.getPartialTick(),com.starfantasy.bosses.client.voidworm.VoidWormHopeSceneClient.locked());
    }
    public static void renderCinematic(GuiGraphics gui,float partial){renderText(gui,partial,true);}
    private static void renderText(GuiGraphics g,float partial,boolean cinematic) {
        var mc=Minecraft.getInstance();
        partial=mc.isPaused()?0:partial;float alpha=alpha(partial);
        if(current==null||alpha<4/255F)return;
        var font=mc.font;
        int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();
        float textWidth=font.width(current.text().getString()),nameWidth=font.width(current.speaker().getString())*NAME_SCALE;
        float scale=Math.min(TEXT_SCALE,(width-24F)/Math.max(1,Math.max(textWidth,nameWidth)));
        float x=(width-textWidth*scale)/2F,y=cinematic?height/2F+Math.min(height,width*9F/16)*.38F:height-96;
        float reveal=Mth.clamp((owner.getGameTime()-current.start()+partial)/REVEAL_TICKS,0,1);
        if(reveal<=0)return;
        if(reveal<1)g.enableScissor(Mth.floor(x-2*scale),Mth.floor(y-16*scale),
                Mth.ceil(x-2*scale+(Math.max(textWidth,nameWidth)+4)*scale*reveal),Mth.ceil(y+12*scale));
        g.pose().pushPose();g.pose().translate(x,y,cinematic?1200:400);g.pose().scale(scale,scale,1);
        double ticks=owner.getGameTime()+partial;
        line(g,text,ticks,alpha);
        g.pose().pushPose();g.pose().translate(0,-14,0);g.pose().scale(NAME_SCALE,NAME_SCALE,1);line(g,speaker,ticks,alpha);g.pose().popPose();
        g.pose().popPose();
        if(reveal<1)g.disableScissor();
    }
    private static void line(GuiGraphics g,String[] glyphs,double ticks,float alpha) {
        var font=Minecraft.getInstance().font;float pen=0;int opacity=Math.max(4,Math.round(alpha*255));
        int tint=current.text().getStyle().getColor()==null?0:current.text().getStyle().getColor().getValue();
        int[] colors=tint==0xFFFF55?GOLD:tint==0xFF77CE?PINK:tint==0xFF5555?RED:COLORS;
        double trembleTicks=ticks*.125;
        for(int i=0;i<glyphs.length;i++) {
            String glyph=glyphs[i];int width=font.width(glyph);
            double p=(1+Math.cos((pen+width*.5)*.13-ticks/20*2.7))*.5;p=p*p*(3-2*p);
            int side=p<.5?0:1,color=0;double blend=p<.5?p*2:p*2-1;
            for(int shift=0;shift<=16;shift+=8)color|=(int)Math.round(Mth.lerp(blend,(colors[side]>>shift)&255,(colors[side+1]>>shift)&255))<<shift;
            g.pose().pushPose();g.pose().translate(pen+Math.sin(trembleTicks*1.7+i*2.4)*.18,Math.sin(trembleTicks*2.1+i*1.9)*.35,0);
            g.drawString(font,glyph,0,0,(opacity<<24)|color,true);g.pose().popPose();pen+=width;
        }
    }
    private static void reset(ClientLevel level){owner=level;current=null;newestStart=Long.MIN_VALUE;text=new String[0];speaker=new String[0];}
    private BossSubtitleOverlay(){}
}
