package com.starfantasy.bosses.client.halo;

import com.starfantasy.bosses.halo.*;
import com.starfantasy.bosses.network.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public final class DimensionMonitorScreen extends Screen {
    private static final int DROP_ROWS=5,DROP_Y=74,DROP_W=128;
    private final int session;private final ResourceLocation dimension;
    private final EditBox[] coords=new EditBox[3];private final String[] initial;
    private List<DimensionMonitorStateMessage.Entry> players=List.of();
    private UUID target;private int cooldown,scroll;private boolean dropdown,closed,submitting,observing;
    private double[] trackedCoords;
    private float scale,left,top;private TechButton refresh,select,start,copy,keepToggle,visionToggle;
    private int panelWidth,panelHeight,rightColumn,dropX;
    private final MonitorStaticTexture noise=new MonitorStaticTexture();
    private final MonitorTrackingView signal=new MonitorTrackingView();
    public DimensionMonitorScreen(DimensionMonitorStateMessage m){super(tr("subtitle"));session=m.session();dimension=m.dimension();initial=MonitorCoordinateMemory.read(dimension,new String[]{format(m.x()),format(m.y()),format(m.z())});cooldown=m.value();players=m.players();}
    public int session(){return session;}
    public ResourceLocation dimension(){return dimension;}
    public boolean observing(){return observing;}
    public boolean nightVision(){return MonitorPreferences.get("nightVision");}
    public boolean keepTracking(){return MonitorPreferences.get("keepTracking");}
    public void beginObservation(){observing=true;submitting=false;dropdown=false;signal.clear();setFocused(null);for(var c:coords)if(c!=null)c.setFocused(false);noise.close();}
    public void dispose(){remember();noise.close();}
    public static Component tr(String s){return Component.translatable("gui.starfantasy_bosses.monitor."+s);}
    static String format(double d){return d==Math.rint(d)?Long.toString((long)d):String.format(Locale.ROOT,"%.2f",d);}
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){
        panelWidth=Math.max(320,width);panelHeight=Math.max(240,height);rightColumn=panelWidth-82;dropX=panelWidth-136;
        scale=Math.min(1F,Math.min(width/(float)panelWidth,height/(float)panelHeight));left=Math.round((width-panelWidth*scale)/2);top=Math.round((height-panelHeight*scale)/2);
        if(!observing)addRenderableWidget(new TechButton(panelWidth-28,8,20,18,Component.literal("×"),0xFFFF6C7A,this::onClose));
        for(int i=0;i<3;i++){String value=coords[i]==null?initial[i]:coords[i].getValue();coords[i]=addRenderableWidget(new EditBox(font,24,69+i*36,56,12,Component.literal("XYZ".substring(i,i+1))));coords[i].setBordered(false);coords[i].setMaxLength(24);coords[i].setFilter(s->s.matches("-?\\d*(\\.\\d*)?"));coords[i].setValue(value);coords[i].setTextColor(0xDDF3FF);}
        select=addRenderableWidget(new TechButton(rightColumn,52,74,20,Component.empty(),MonitorGraphics.CYAN,()->dropdown=!dropdown));
        refresh=addRenderableWidget(new TechButton(rightColumn,80,74,20,tr("refresh"),MonitorGraphics.CYAN,()->{cooldown=60;if(signal.error())signal.clear();send(DimensionMonitor.REFRESH);updateControls();}));
        keepToggle=addRenderableWidget(new TechButton(rightColumn,108,74,20,Component.empty(),MonitorGraphics.CYAN,()->{MonitorPreferences.set("keepTracking",!keepTracking());updateControls();}));
        visionToggle=observing?addRenderableWidget(new TechButton(rightColumn,136,74,20,Component.empty(),MonitorGraphics.CYAN,()->{MonitorPreferences.set("nightVision",!nightVision());updateControls();})):null;
        copy=addRenderableWidget(new TechButton(20,178,64,18,tr("copy_coords"),MonitorGraphics.CYAN,()->{if(target!=null&&trackedCoords!=null){for(int i=0;i<3;i++)coords[i].setValue(format(trackedCoords[i]));clamp();}}));
        start=addRenderableWidget(new TechButton(panelWidth-(observing?202:104),panelHeight-26,observing?60:96,18,tr(observing?"locate":"start"),MonitorGraphics.GOLD,()->submit(DimensionMonitor.START)));
        if(observing){
            addRenderableWidget(new TechButton(panelWidth-136,panelHeight-26,60,18,tr("descend"),MonitorGraphics.CYAN,()->submit(DimensionMonitor.DESCEND)));
            addRenderableWidget(new TechButton(panelWidth-70,panelHeight-26,60,18,tr("exit"),0xFFFF6C7A,()->submit(DimensionMonitor.RETURN)));
        }
        updateControls();
    }
    private void submit(int action){if(submitting)return;clamp();submitting=true;signal.clear();dropdown=false;if(action==DimensionMonitor.START&&!observing)DimensionMonitorClient.prepareObservation(this);send(action);updateControls();}
    private double value(int i){try{double d=Double.parseDouble(coords[i].getValue());return Double.isFinite(d)?d:0;}catch(NumberFormatException ex){return 0;}}
    private void clamp(){var p=DimensionMonitor.clamp(value(0),value(1),value(2));double[] v={p.x,p.y,p.z};for(int i=0;i<3;i++)coords[i].setValue(format(v[i]));}
    private void remember(){for(var c:coords)if(c==null)return;clamp();MonitorCoordinateMemory.save(dimension,Arrays.stream(coords).map(EditBox::getValue).toArray(String[]::new));}
    private void send(int action){DimensionMonitorClient.send(new DimensionMonitorActionMessage(session,action,value(0),value(1),value(2),target));}
    private boolean interactive(){return !observing||minecraft.screen==this;}
    private void updateControls(){
        if(refresh==null)return;boolean enabled=interactive()&&!submitting;
        for(var child:children())if(child instanceof TechButton button)button.active=enabled;
        refresh.active=enabled&&cooldown==0;refresh.setMessage(cooldown==0?tr("refresh"):Component.literal(tr("cooldown").getString()+" "+(cooldown+19)/20+"s"));
        select.setMessage(target==null?tr("none"):Component.literal(players.stream().filter(p->p.id().equals(target)).map(DimensionMonitorStateMessage.Entry::name).findFirst().orElse("—")));
        copy.visible=target!=null&&trackedCoords!=null;copy.active=enabled&&copy.visible;
        keepToggle.setMessage(tr("keep_tracking").copy().append(": ").append(tr(keepTracking()?"on":"off")));
        if(visionToggle!=null)visionToggle.setMessage(tr("night_vision").copy().append(": ").append(tr(nightVision()?"on":"off")));
        for(var c:coords)c.setEditable(enabled);
    }
    public void accept(DimensionMonitorStateMessage m){
        if(m.action()==DimensionMonitor.LIST){players=m.players();cooldown=m.value();scroll=0;}
        if(m.action()==DimensionMonitor.COORDS&&target!=null){trackedCoords=new double[]{m.x(),m.y(),m.z()};if(keepTracking()&&!submitting){for(int i=0;i<3;i++)coords[i].setValue(format(trackedCoords[i]));clamp();}if(!submitting)signal.confirmed();}
        if(m.action()==DimensionMonitor.FAILED){target=null;trackedCoords=null;submitting=false;signal.fail();dropdown=false;}
        updateControls();
    }
    @Override public void tick(){
        if(!observing&&(minecraft.player==null||!minecraft.player.isAlive()||!CreationRealm.isRealm(minecraft.level)||!CreationHaloControl.equipped(minecraft.player))){onClose();return;}
        if(cooldown>0)cooldown--;for(var c:coords)c.tick();updateControls();
    }
    public void closeFromServer(){closed=true;minecraft.setScreen(null);}
    @Override public void onClose(){if(!observing&&!closed){send(DimensionMonitor.CLOSE);closed=true;}dropdown=false;setFocused(null);for(var c:coords)c.setFocused(false);minecraft.setScreen(null);}
    @Override public void removed(){remember();noise.close();if(!observing&&!closed){send(DimensionMonitor.CLOSE);closed=true;}}
    public double screenX(double x){return left+x*scale;}public double screenY(double y){return top+y*scale;}
    private double lx(double x){return (x-left)/scale;}private double ly(double y){return (y-top)/scale;}
    private void choose(int index){MonitorGraphics.click(minecraft.getSoundManager());target=index==0?null:players.get(index-1).id();trackedCoords=null;signal.clear();dropdown=false;send(DimensionMonitor.TRACK);updateControls();}
    @Override public boolean mouseClicked(double x,double y,int b){
        double a=lx(x),c=ly(y);
        if(dropdown){if(b==0&&a>=dropX&&a<dropX+DROP_W&&c>=DROP_Y&&c<DROP_Y+visible()*17){choose(scroll+(int)((c-DROP_Y)/17));return true;}dropdown=false;return true;}
        if(observing&&b==0&&a>=94&&a<panelWidth-94&&c>=34&&c<panelHeight-34){onClose();return true;}
        clamp();return super.mouseClicked(a,c,b);
    }
    private int visible(){return Math.min(DROP_ROWS,players.size()+1-scroll);}
    @Override public boolean mouseReleased(double x,double y,int b){return super.mouseReleased(lx(x),ly(y),b);}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged(lx(x),ly(y),b,dx/scale,dy/scale);}
    @Override public boolean mouseScrolled(double x,double y,double d){if(dropdown){scroll=Math.max(0,Math.min(Math.max(0,players.size()+1-DROP_ROWS),scroll-(int)Math.signum(d)));return true;}return super.mouseScrolled(lx(x),ly(y),d);}
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(dropdown){if(key==GLFW.GLFW_KEY_ESCAPE){dropdown=false;return true;}if(key==GLFW.GLFW_KEY_DOWN||key==GLFW.GLFW_KEY_UP){scroll=Math.max(0,Math.min(players.size(),scroll+(key==GLFW.GLFW_KEY_DOWN?1:-1)));return true;}if(key==GLFW.GLFW_KEY_ENTER){choose(scroll);return true;}}
        if(key==GLFW.GLFW_KEY_TAB)clamp();return super.keyPressed(key,scan,mods);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        updateControls();g.pose().pushPose();g.pose().translate(left,top,0);g.pose().scale(scale,scale,1);
        int sx=94,sy=34,sw=panelWidth-188,sh=panelHeight-68;
        g.drawManaged(()->{
            g.fill(0,0,panelWidth,sy,0xFF07151E);g.fill(0,sy,sx,panelHeight-34,0xFF07151E);
            g.fill(panelWidth-94,sy,panelWidth,panelHeight-34,0xFF07151E);g.fill(0,panelHeight-34,panelWidth,panelHeight,0xFF07151E);
            g.drawString(font,title,10,12,0xEDF9FF,false);g.drawString(font,tr("select_coords"),8,42,0xA5CCE0,false);g.drawString(font,tr("track"),rightColumn,42,0xA5CCE0,false);
            for(int i=0;i<3;i++){int y=64+i*36;g.fill(20,y,84,y+22,0xFF102633);g.renderOutline(20,y,64,22,coords[i].isFocused()&&interactive()?MonitorGraphics.CYAN:0xFF2E617C);g.drawString(font,"XYZ".substring(i,i+1),8,y+7,0x75DFFF,false);}
        });
        signal.render(g,noise,sx,sy,sw,sh,observing,submitting,select.getMessage().getString(),trackedCoords);
        MonitorObservatoryView.render(g,sx,sy,sw,sh,dimension,observing,interactive(),DimensionMonitorClient.releaseTicks(),!observing&&target!=null?MonitorTrackingView.coordinateWidth(trackedCoords):0);
        super.render(g,(int)lx(mx),(int)ly(my),pt);
        if(dropdown){
            g.pose().pushPose();g.pose().translate(0,0,100);int n=visible();g.fill(dropX,DROP_Y,dropX+DROP_W,DROP_Y+n*17,0xFF061521);g.renderOutline(dropX,DROP_Y,DROP_W,n*17,0xFF5EB9D7);
            for(int i=0;i<n;i++){int index=scroll+i,y=DROP_Y+i*17;boolean hover=lx(mx)>=dropX&&lx(mx)<dropX+DROP_W&&ly(my)>=y&&ly(my)<y+17;if(hover)g.fill(dropX+1,y+1,dropX+DROP_W-1,y+16,0xFF1C465F);Component name=index==0?tr("none"):Component.literal(players.get(index-1).name());g.drawString(font,font.substrByWidth(name,DROP_W-12).getString(),dropX+6,y+5,0xD6F2FF,false);}
            g.pose().popPose();
        }
        g.pose().popPose();
        if(observing)DimensionMonitorClient.renderChat(g,pt);
    }
    private final class TechButton extends AbstractButton {
        final int accent;final Runnable action;
        TechButton(int x,int y,int w,int h,Component text,int accent,Runnable action){super(x,y,w,h,text);this.accent=accent;this.action=action;}
        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager sounds){MonitorGraphics.click(sounds);}
        @Override public void onPress(){action.run();}
        @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out){defaultButtonNarrationText(out);}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float pt){
            boolean toggle=this==keepToggle||this==visionToggle,on=this==keepToggle?keepTracking():nightVision();
            int fill=toggle&&on?0xFF1B4B59:accent==MonitorGraphics.GOLD?0xFF3B3120:accent==0xFFFF6C7A?0xFF3A1E28:0xFF102D41;
            g.fill(getX(),getY(),getX()+width,getY()+height,fill);g.renderOutline(getX(),getY(),width,height,active&&isHoveredOrFocused()?0xFFDDF4FF:accent);
            int ty=getY()+(height-8)/2,color=active?0xDDF4FF:0x8AA7B5;
            if(toggle){
                Component state=tr(on?"on":"off");int stateWidth=font.width(state);
                g.drawString(font,font.substrByWidth(tr(this==keepToggle?"keep_tracking":"night_vision"),width-stateWidth-15).getString(),getX()+5,ty,color,true);
                g.drawString(font,state,getX()+width-stateWidth-5,ty,on?0x8EF4CC:0x8AA7B5,true);
            }else g.drawCenteredString(font,font.substrByWidth(getMessage(),width-(this==select?20:8)).getString(),getX()+width/2-(this==select?4:0),ty,color);
            if(this==select){MonitorGraphics.line(g,getX()+width-12,getY()+9,getX()+width-9,getY()+12,0xFF91D6EB);MonitorGraphics.line(g,getX()+width-9,getY()+12,getX()+width-6,getY()+9,0xFF91D6EB);}
        }
    }
}
