package com.starfantasy.bosses.client.halo;
import net.minecraft.client.gui.GuiGraphics;

public final class MonitorGraphics {
    public static final int CYAN=0xFF75DFFF,GOLD=0xFFFFD477;
    public static void line(GuiGraphics g,double x0,double y0,double x1,double y1,int color){int n=(int)Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0)));for(int i=0;i<=n;i++){double t=n==0?0:i/(double)n;int x=(int)Math.round(x0+(x1-x0)*t),y=(int)Math.round(y0+(y1-y0)*t);g.fill(x,y,x+1,y+1,color);}}
    public static void circle(GuiGraphics g,int x,int y,int r,int color){for(int i=0;i<72;i++){double a=i*Math.PI/36,b=(i+1)*Math.PI/36;line(g,x+Math.cos(a)*r,y+Math.sin(a)*r,x+Math.cos(b)*r,y+Math.sin(b)*r,color);}}
    public static void panel(GuiGraphics g,int w,int h){
        g.fill(7,0,w,7,0xDB081B2B);g.fill(0,7,w,h-7,0xDB081B2B);g.fill(0,h-7,w-7,h,0xDB081B2B);
        line(g,7,0,w-1,0,0xFF397891);line(g,0,7,7,0,CYAN);line(g,0,7,0,h-1,0xFF397891);line(g,0,h-1,w-8,h-1,0xFF397891);line(g,w-8,h-1,w-1,h-8,CYAN);line(g,w-1,0,w-1,h-8,0xFF397891);
        g.fill(12,0,62,2,CYAN);g.fill(67,0,79,2,0xFF488BA6);g.fill(84,0,90,2,0xFF285A72);
    }
    public static void flowingBorder(GuiGraphics g,int w,int h,double time){
        int perimeter=2*(w+h-2);double head=(time*40)%perimeter;
        for(int stream=0;stream<2;stream++)for(int i=0;i<75;i++){
            int d=(int)((head+stream*perimeter/2-i+perimeter)%perimeter);int x,y;
            if(d<w){x=d;y=0;}else if((d-=w)<h-1){x=w-1;y=d+1;}else if((d-=h-1)<w-1){x=w-2-d;y=h-1;}else{x=0;y=h-2-(d-(w-1));}
            int alpha=(int)(255*Math.pow(1-i/75D,1.5));g.fill(x,y,x+1,y+1,(alpha<<24)|0x9CEAFF);
        }
    }
    public static void radar(GuiGraphics g,int cx,int cy,int r,double time){
        for(int i=-r-8;i<=r+8;i+=12){line(g,cx-r-8,cy+i,cx+r+8,cy+i,0x152A92BB);line(g,cx+i,cy-r-8,cx+i,cy+r+8,0x152A92BB);}
        for(int ring=1;ring<=3;ring++)circle(g,cx,cy,r*ring/3,0x884689A6);
        line(g,cx-r,cy,cx+r,cy,0x663C8FAC);line(g,cx,cy-r,cx,cy+r,0x663C8FAC);
        for(int a=0;a<360;a+=15){double angle=Math.toRadians(a);line(g,cx+Math.cos(angle)*(r+3),cy+Math.sin(angle)*(r+3),cx+Math.cos(angle)*(r+5),cy+Math.sin(angle)*(r+5),0xAA68BBD7);}
        double head=time*Math.PI*2/5-Math.PI/2;
        for(int i=75;i>=0;i--){double a=head-Math.toRadians(i);line(g,cx,cy,cx+Math.cos(a)*(r-1),cy+Math.sin(a)*(r-1),((int)(85*(1-i/76D))<<24)|0x4BCCFF);}
        line(g,cx,cy,cx+Math.cos(head)*(r-1),cy+Math.sin(head)*(r-1),0xEAA3EDFF);g.fill(cx-1,cy-1,cx+2,cy+2,0xFFD3F7FF);
        for(int y=cy-r-7;y<=cy+r+7;y+=3)g.fill(cx-r-7,y,cx+r+8,y+1,0x1500101C);
    }
    public static void click(net.minecraft.client.sounds.SoundManager sounds){sounds.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1F));}
    private MonitorGraphics(){}
}
