package com.starfantasy.bosses.client.halo;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import com.starfantasy.bosses.StarFantasyBossesMod;
public final class CreationPowerArt {
 private static final ResourceLocation[] HALOS=java.util.stream.Stream.of("blue","red","yellow","paradise").map(c->StarFantasyBossesMod.id("textures/item/halo_of_creation_"+c+".png")).toArray(ResourceLocation[]::new);
 private static final int[] COLORS={0x5FC2FF,0xFF7051,0xFFDA68,0xDDE5F0};
 private static int palette(){var level=net.minecraft.client.Minecraft.getInstance().level;return level==null?3:CreationHaloClient.color(level.dimension());}
 public static int color(){return COLORS[palette()];}
 private static ResourceLocation texture(){return HALOS[palette()];}
 private static final int[][] ICONS={pixels(false),pixels(true),rayPixels(),shieldPixels()};
 public static void halo(GuiGraphics g,int cx,int cy,int radius){
  g.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();
  com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();g.setColor(1,1,1,.5F);
  g.pose().pushPose();g.pose().translate(cx,cy,0);float s=radius/54F;g.pose().scale(s,s,1);
  g.blit(texture(),-54,-52,108,104,10,12,108,104,128,128);g.pose().popPose();
  g.setColor(1,1,1,1);com.mojang.blaze3d.systems.RenderSystem.disableBlend();
 }
 public static void pointers(GuiGraphics g,int cx,int cy,float radius,double time){
  float scale=radius<15?.5F:1F;float orbit=radius/scale;
  g.pose().pushPose();g.pose().translate(cx,cy,0);g.pose().scale(scale,scale,1);
  g.pose().pushPose();g.pose().mulPose(Axis.ZP.rotationDegrees((float)(-time*60%360)));
  g.blit(texture(),-5,-(int)orbit-3,11,6,52,0,22,12,128,128);
  g.blit(texture(),-5,(int)orbit-3,11,6,52,116,22,12,128,128);g.pose().popPose();
  g.pose().pushPose();g.pose().mulPose(Axis.ZP.rotationDegrees((float)(time*90%360)));
  g.blit(texture(),-(int)orbit-2,-4,5,9,0,57,10,18,128,128);
  g.blit(texture(),(int)orbit-2,-4,5,9,118,57,10,18,128,128);g.pose().popPose();
  g.pose().popPose();
 }
 private static final int[][] RUNES={
  {0,-4,0,4,0,-4,3,-1,3,-1,0,1},
  {-2,-4,-2,4,-2,-3,3,0,3,0,-2,2},
  {0,-4,0,4,-3,-1,0,-4,0,-4,3,-1},
  {-3,-4,2,0,2,0,-2,0,-2,0,3,4},
  {-2,-4,-2,4,2,-4,2,4,-2,-1,2,1},
  {0,-4,0,4,-3,-3,0,0,0,0,3,-3},
  {0,-4,3,0,3,0,0,4,0,4,-3,0,-3,0,0,-4},
  {-2,-4,-2,4,-2,-4,3,-4,-2,0,2,0}
 };
 public static void runes(GuiGraphics g,int cx,int cy,int radius,double time){
  int alpha=(int)(100+18*Math.sin(time*1.4));int ink=(alpha<<24)|color();
  for(int i=0;i<24;i++){
   if(i%6<2||i%6>4)continue;
   double a=i*Math.PI/12;float scale=Math.min(1F,radius/60F);
   g.pose().pushPose();g.pose().translate(cx+Math.cos(a)*radius*.77,cy+Math.sin(a)*radius*.77,0);
   g.pose().mulPose(Axis.ZP.rotationDegrees(i*15+90));g.pose().scale(scale,scale,1);
   int[] strokes=RUNES[i%RUNES.length];
   for(int n=0;n<strokes.length;n+=4)MonitorGraphics.line(g,strokes[n],strokes[n+1],strokes[n+2],strokes[n+3],ink);
   g.pose().popPose();
  }
 }
 public static void tooltip(GuiGraphics g,int w,int h){
  g.fill(-2,2,w+2,h+2,0x18060914);g.fill(-1,1,w+1,h+1,0x30060914);
  g.fillGradient(1,1,w-1,h-1,0xDA172434,0xE00A101D);
  int edge=0xFFAAC4D4,shine=0xFFE0F5FF;
  g.fill(3,0,w-3,1,edge);g.fill(3,h-1,w-3,h,edge);
  g.fill(0,3,1,h-3,edge);g.fill(w-1,3,w,h-3,edge);
  for(int i=0;i<2;i++)for(int j=0;j<2;j++){

   corner(g,w,h,i,j,2,2,8,3,shine);corner(g,w,h,i,j,2,2,3,8,shine);corner(g,w,h,i,j,5,5,10,6,edge);corner(g,w,h,i,j,5,5,6,10,edge);corner(g,w,h,i,j,3,3,4,4,shine);
  }
  int m=w/2;g.fill(9,23,m-5,24,0xAAABC4D5);g.fill(m+6,23,w-9,24,0xAAABC4D5);
  MonitorGraphics.line(g,m,21,m+3,23,shine);MonitorGraphics.line(g,m+3,23,m,25,shine);
  MonitorGraphics.line(g,m,25,m-3,23,shine);MonitorGraphics.line(g,m-3,23,m,21,shine);
 } private static void corner(GuiGraphics g,int w,int h,int i,int j,int x,int y,int x2,int y2,int c){g.fill(i==0?x:w-x2,j==0?y:h-y2,i==0?x2:w-x,j==0?y2:h-y,c);}
 public static void icon(GuiGraphics g,int skill,int x,int y,int size){
  g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(size/32F,size/32F,1);int[] p=ICONS[Math.max(0,Math.min(3,skill))];
  for(int row=0;row<32;row++)for(int col=0;col<32;){int c=p[row*32+col],end=col+1;while(end<32&&p[row*32+end]==c)end++;if(c!=0)g.fill(col,row,end,row+1,c);col=end;}
  g.pose().popPose();
 }
 public static void cooldown(GuiGraphics g,int x,int y,int size,float remaining){
  if(remaining<=0)return;
  g.pose().pushPose();g.pose().translate(x,y,1);g.pose().scale(size/32F,size/32F,1);
  double revealed=(1-Math.min(1,remaining))*Math.PI*2;
  for(int row=0;row<32;row++){
   int start=-1;
   for(int col=0;col<=32;col++){
    double dx=col-15.5,dy=row-15.5,a=(Math.atan2(dy,dx)+Math.PI/2+Math.PI*2)%(Math.PI*2);
    boolean covered=col<32&&dx*dx+dy*dy<15.5*15.5&&a>=revealed;
    if(covered&&start<0)start=col;
    if(!covered&&start>=0){g.fill(start,row,col,row+1,0xB5091728);start=-1;}
   }
  }
  g.pose().popPose();
 }
 private static int[] shieldPixels(){
  int[] p=pixels(true);
  for(int y=0;y<32;y++)for(int x=0;x<32;x++){
   double dx=x-15.5,dy=y-15.5,r=Math.hypot(dx,dy);if(r>=12.8)continue;
   double a=Math.atan2(dy,dx)+Math.PI/2,edge=9.2+2.6*Math.cos(a*7);
   int c=0xFF10243C;
   if(r<edge)c=r>edge-1.3?0xFF9DEAFF:0xFF2789B9;
   for(double ring:new double[]{3.1,5.8,8.5})if(Math.abs(r-ring)<.42)c=0xFFD5F7FF;
   if(r<1.8)c=0xFFF1FDFF;
   p[y*32+x]=c;
  }return p;
 }
 private static int[] rayPixels(){
  int[] p=pixels(true);
  for(int y=0;y<32;y++)for(int x=0;x<32;x++){
   double dx=x-15.5,dy=y-15.5;if(Math.hypot(dx,dy)>=12.8)continue;
   int c=0xFF0B2137;double line=Math.abs(dx+dy*.85);
   if(line<5)c=0xFF124E79;if(line<2.5)c=0xFF339DCC;if(line<.95)c=0xFFE8FFFF;
   if(Math.abs(Math.hypot(x-22,y-8)-4)<.7)c=0xFF7EEAFF;
   if((Math.abs(x-22)<1&&Math.abs(y-8)<5)||(Math.abs(y-8)<1&&Math.abs(x-22)<5))c=0xFFF0FFFF;
   if((x==8&&y==12)||(x==23&&y==21)||(x==10&&y==24))c=0xFF89DAFF;
   p[y*32+x]=c;
  }return p;
 }
 private static int[] pixels(boolean realm){
  int[] p=new int[1024];
  for(int y=0;y<32;y++)for(int x=0;x<32;x++){
   double dx=x-15.5,dy=y-15.5,r=Math.hypot(dx,dy);int c=0;
   if(r<15.5)c=r>14?0xFF273746:r>12.8?(y<16?0xFFE2F3FA:0xFF7A93A8):0xFF08192E;
   if(r<12.8&&realm){
    c=0xFF10243C;
    if(Math.abs(dx)<6&&y>8&&y<25)c=0xFF164E70;
    if(Math.abs(dx)<3&&y>6&&y<26)c=0xFF36BDEA;
    if(Math.abs(dx)<1&&y>4&&y<27)c=0xFFE5FFFF;
    double ring=dx*dx/81+(y-8)*(y-8)/9.0;
    if(ring>.58&&ring<1.3)c=0xFFB9F6FF;
    double base=dx*dx/64+(y-25)*(y-25)/6.0;
    if(base<1.25)c=base>.65?0xFF78DDF7:0xFF18374C;
    if((x==7&&y==16)||(x==24&&y==19)||(x==22&&y==12)||(x==9&&y==22))c=0xFFD9FAFF;
   }else if(r<12.8&&!realm&&(r>9||Math.abs(dx+dy)<2.3))c=y<16?0xFFFF6976:0xFFD83950;
   p[y*32+x]=c;
  }return p;
 }
 private CreationPowerArt(){}
}
