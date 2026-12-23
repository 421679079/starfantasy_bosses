package com.starfantasy.bosses.client.halo;

import com.starfantasy.bosses.client.BossClientConnection;
import com.starfantasy.bosses.halo.*;
import com.starfantasy.bosses.network.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class CreationConsoleScreen extends Screen {
    private static final int H=264,CYAN=0xFF74DCE6,GOLD=0xFFFFD477;
    private static final int[] PRESETS={0x18DCEA,0xFFD477,0x4084FF,0xAC42E8,0x5CE76A,0xFF963C,0xF14A57,0xFFFFFF};
    private final int session;
    private int sky,ground,color,lastSent,age;
    private float scale,left,top;
    private int panelWidth,skyWidth,presetWidth,rightColumn,sliderWidth;
    private EditBox hex;
    private final ChannelSlider[] sliders=new ChannelSlider[3];
    private boolean editingHex,closed;
    public CreationConsoleScreen(int session,int sky,int ground,int color){super(tr("title"));this.session=session;this.sky=sky;this.ground=ground;this.color=color;lastSent=color;}
    public int session(){return session;}
    public int beamColor(){return color;}
    private static Component tr(String key){return Component.translatable("gui.starfantasy_bosses.console."+key);}
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){
        panelWidth=Math.max(300,Math.min(360,width-12));
        scale=Math.min(1F,Math.min((width-12F)/panelWidth,(height-8F)/H));
        left=Math.round((width-panelWidth*scale)/2);top=Math.round((height-H*scale)/2);
        skyWidth=(panelWidth-32)/3;rightColumn=panelWidth/2+6;
        presetWidth=(panelWidth/2-36)/4;sliderWidth=panelWidth-rightColumn-48;
        String hexText=hex==null?String.format("#%06X",color):hex.getValue();
        addRenderableWidget(new TechButton(panelWidth-30,8,22,18,Component.literal("×"),0xFFFF5D64,()->false,this::onClose));
        for(int i=0;i<CreationRealmData.SKIES.size();i++){
            final int choice=i==0?CreationRealmData.WANDERERS_END:i-1;
            addRenderableWidget(new TechButton(12+i%3*(skyWidth+4),44+i/3*20,skyWidth,18,Component.translatable(CreationRealmData.skyTranslation(choice)),GOLD,()->sky==choice,()->selectSky(choice)));
        }
        for(int i=0;i<CreationRealmData.GROUNDS.size();i++){
            final int choice=i;
            addRenderableWidget(new TechButton(12+i*(skyWidth+4),124,skyWidth,18,Component.translatable(CreationRealmData.groundTranslation(choice)),GOLD,()->ground==choice,()->selectGround(choice)));
        }
        hex=addRenderableWidget(new EditBox(font,panelWidth-91,151,76,12,tr("color")));
        hex.setMaxLength(7);hex.setBordered(false);hex.setTextColor(0xE5F5FC);hex.setValue(hexText);
        hex.setFilter(s->s.matches("#?[0-9a-fA-F]{0,6}"));
        hex.setResponder(s->{if(editingHex)return;String digits=s.startsWith("#")?s.substring(1):s;if(digits.length()==6)setColor(Integer.parseInt(digits,16),true);});
        for(int i=0;i<PRESETS.length;i++){
            int preset=PRESETS[i];
            addRenderableWidget(new TechButton(12+i%4*(presetWidth+4),185+i/4*22,presetWidth,18,Component.empty(),0xFF000000|preset,()->color==preset,()->setColor(preset,false),true));
        }
        for(int i=0;i<3;i++){sliders[i]=addRenderableWidget(new ChannelSlider(i,rightColumn+12,180+i*18,sliderWidth,16));}
        addRenderableWidget(new TechButton(12,239,86,18,tr("reset"),CYAN,()->false,()->setColor(CreationRealmData.DEFAULT_BEAM,false)));
        addRenderableWidget(new TechButton(panelWidth-124,239,112,18,tr("leave"),GOLD,()->false,()->{
            flushColor();send(CreationRealmConsole.LEAVE,0);closed=true;minecraft.setScreen(null);
        }));
    }
    private void selectGround(int choice){ground=choice;CreationConsoleClient.ground=choice;send(CreationRealmConsole.GROUND,choice);}
    private void selectSky(int choice){sky=choice;CreationConsoleClient.sky=choice;send(CreationRealmConsole.SKY,choice);}
    private void setColor(int rgb,boolean fromHex){
        color=rgb;CreationConsoleClient.beam=rgb;
        for(var slider:sliders)if(slider!=null)slider.refresh();
        if(!fromHex&&hex!=null){editingHex=true;hex.setValue(String.format("#%06X",rgb));editingHex=false;}
    }
    private void send(int action,int value){BossClientConnection.send(new CreationConsoleActionMessage(session,action,value));}
    private void flushColor(){if(lastSent!=color){send(CreationRealmConsole.COLOR,color);lastSent=color;}}
    @Override public void tick(){
        if(minecraft.player==null||!minecraft.player.isAlive()||!CreationRealm.isRealm(minecraft.level)||!CreationHaloControl.equipped(minecraft.player)){onClose();return;}
        hex.tick();if(++age%4==0)flushColor();
    }
    @Override public void onClose(){if(!closed){flushColor();send(CreationRealmConsole.CLOSE,0);closed=true;}minecraft.setScreen(null);}
    @Override public void removed(){if(!closed){flushColor();send(CreationRealmConsole.CLOSE,0);closed=true;}}
    public void closeFromServer(){closed=true;minecraft.setScreen(null);}
    public double screenX(double x){return left+x*scale;}
    public double screenY(double y){return top+y*scale;}
    private double localX(double x){return (x-left)/scale;}
    private double localY(double y){return (y-top)/scale;}
    @Override public boolean mouseClicked(double x,double y,int b){return super.mouseClicked(localX(x),localY(y),b);}
    @Override public boolean mouseReleased(double x,double y,int b){boolean result=super.mouseReleased(localX(x),localY(y),b);flushColor();return result;}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged(localX(x),localY(y),b,dx/scale,dy/scale);}
    @Override public boolean mouseScrolled(double x,double y,double delta){return super.mouseScrolled(localX(x),localY(y),delta);}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float pt){
        g.fill(0,0,width,height,0x33030A14);
        g.pose().pushPose();g.pose().translate(left,top,0);g.pose().scale(scale,scale,1);
        int W=panelWidth;
        g.fill(8,0,W-8,8,0xBD14202B);g.fill(0,8,W,H-8,0xBD14202B);g.fill(8,H-8,W-8,H,0xBD14202B);
        line(g,8,0,W-8,0,CYAN);line(g,8,H-1,W-8,H-1,CYAN);line(g,0,8,0,H-8,CYAN);line(g,W-1,8,W-1,H-8,CYAN);
        line(g,0,8,8,0,CYAN);line(g,W-9,0,W-1,8,CYAN);line(g,0,H-9,8,H-1,CYAN);line(g,W-9,H-1,W-1,H-9,CYAN);
        line(g,12,28,W-12,28,0xAA74DCE6);line(g,12,105,W-12,105,0x8874DCE6);line(g,12,145,W-12,145,0x8874DCE6);line(g,12,234,W-12,234,0xAA74DCE6);
        g.drawString(font,title,12,12,0xF1FAFF,false);
        heading(g,12,32,tr("sky"));heading(g,12,112,tr("ground"));heading(g,12,152,tr("color"));
        g.fill(W-118,149,W-100,167,0xFF000000|color);g.renderOutline(W-118,149,18,18,0xFFC2D7DB);
        g.renderOutline(W-95,148,83,19,0xAA74DCE6);
        g.drawString(font,tr("presets"),12,172,0xE3F0F4,false);
        for(int i=0;i<3;i++){
            g.drawString(font,new String[]{"R","G","B"}[i],rightColumn,184+i*18,0xE3F0F4,false);
            String value=Integer.toString((color>>(16-i*8))&255);g.drawString(font,value,W-12-font.width(value),184+i*18,0xE3F0F4,false);
        }
        super.render(g,(int)localX(mouseX),(int)localY(mouseY),pt);g.pose().popPose();
    }
    private void heading(GuiGraphics g,int x,int y,Component text){g.fill(x,y-1,x+2,y+12,GOLD);g.drawString(font,text,x+9,y,0xF1FAFF,false);}
    private static void line(GuiGraphics g,int x0,int y0,int x1,int y1,int color){
        int n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0));if(n==0)return;
        for(int i=0;i<=n;i++){int x=x0+(x1-x0)*i/n,y=y0+(y1-y0)*i/n;g.fill(x,y,x+1,y+1,color);}
    }
    private final class TechButton extends AbstractButton {
        private final int accent;private final BooleanSupplier selected;private final Runnable action;private final boolean swatch;
        TechButton(int x,int y,int w,int h,Component text,int accent,BooleanSupplier selected,Runnable action){this(x,y,w,h,text,accent,selected,action,false);}
        TechButton(int x,int y,int w,int h,Component text,int accent,BooleanSupplier selected,Runnable action,boolean swatch){super(x,y,w,h,text);this.accent=accent;this.selected=selected;this.action=action;this.swatch=swatch;}
        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager sounds){MonitorGraphics.click(sounds);}
        @Override public void onPress(){action.run();}
        @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out){defaultButtonNarrationText(out);}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float pt){
            boolean active=selected.getAsBoolean(),hover=isHoveredOrFocused();
            int fill=swatch?accent:getMessage().getString().equals("×")?(hover?0xEFBD2634:0xD7981D29):active?0x664D4530:hover?0xAA2F4858:0x66233140;
            g.fill(getX(),getY(),getX()+width,getY()+height,fill);
            g.renderOutline(getX(),getY(),width,height,active||hover?accent:0xAA6FA9BA);
            if(swatch){if(active){g.renderOutline(getX()+2,getY()+2,width-4,height-4,0xFF14202B);g.drawCenteredString(font,"✓",getX()+width/2,getY()+height/2-4,0x14202B);}return;}
            g.drawCenteredString(font,font.substrByWidth(getMessage(),width-8).getString(),getX()+width/2,getY()+(height-8)/2,active?0xFFE4A1:0xEEF6FA);
        }
    }
    private final class ChannelSlider extends AbstractSliderButton {
        final int channel;
        ChannelSlider(int channel,int x,int y,int w,int h){super(x,y,w,h,Component.literal(new String[]{"R","G","B"}[channel]),((color>>(16-channel*8))&255)/255D);this.channel=channel;}
        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager sounds){MonitorGraphics.click(sounds);}
        void refresh(){value=((color>>(16-channel*8))&255)/255D;}
        @Override protected void updateMessage(){}
        @Override protected void applyValue(){int shift=16-channel*8;setColor((color&~(255<<shift))|(Mth.clamp((int)Math.round(value*255),0,255)<<shift),false);}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float pt){
            int x=getX()+4,y=getY()+7,w=width-8,tip=x+(int)Math.round(value*w);
            g.fill(x,y,x+w,y+3,0xFF506574);g.fill(x,y,tip,y+3,new int[]{0xFFF45160,0xFF65DF7B,0xFF5795FF}[channel]);
            g.fill(tip-3,getY()+2,tip+3,getY()+height-2,isHoveredOrFocused()?0xFFFFFFFF:0xFFE0EAF0);
        }
    }
}
