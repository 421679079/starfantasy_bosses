package com.starfantasy.bosses.client.halo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class CreationPowerWheel extends Screen {
 private int hovered=-1;
 public CreationPowerWheel(){super(Component.translatable("key.starfantasy_bosses.creation_halo_peek"));}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void tick(){
  if(minecraft.player==null||!com.starfantasy.bosses.halo.CreationHaloControl.equipped(minecraft.player)){onClose();return;}
  if(!CreationHaloClient.physicalDown(CreationHaloClient.PEEK)){
   if(hovered>=0){CreationHaloClient.send(hovered==3?5:hovered==2?4:hovered);MonitorGraphics.click(minecraft.getSoundManager());}onClose();
  }
 }
 public int radius(){return Math.max(32,Math.min(100,(int)(height*.19F)));}
 private static final int[] SKILLS={1,2,0,3};
 public static double angle(int skill){return Math.toRadians(skill==1?-90:skill==2?0:skill==3?180:90);}
 private static int sector(double dx,double dy){int index=(int)Math.floor(((Math.atan2(dy,dx)+Math.PI/2+Math.PI/4+Math.PI*2)%(Math.PI*2))/(Math.PI/2));return SKILLS[Math.min(3,index)];}
 public static int choice(double dx,double dy,int r){double d=Math.hypot(dx,dy);return d>r*.34&&d<r+10?sector(dx,dy):-1;}
 @Override public void mouseMoved(double x,double y){hovered=choice(x-width/2D,y-height/2D,radius());super.mouseMoved(x,y);}
 @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
  int cx=width/2,cy=height/2,r=radius(),inner=(int)(r*.53),extent=r+5;
  hovered=choice(mouseX-cx,mouseY-cy,r);double time=CreationAnimationClock.seconds();
  CreationPowerArt.halo(g,cx,cy,(int)(r*.94));
  for(int y=-r;y<=r;y++){
   int edge=(int)Math.sqrt(r*r-y*y),hole=Math.abs(y)<inner?(int)Math.sqrt(inner*inner-y*y):0;
   for(int x=-edge;x<edge;){if(x>=-hole&&x<hole){x=hole;continue;}int side=sector(x,y),end=x+1;
    while(end<edge&&!(end>=-hole&&end<hole)&&sector(end,y)==side)end++;
    g.fill(cx+x,cy+y,cx+end,cy+y+1,hovered==side?0x88000000|CreationPowerArt.color():0x66303A49);x=end;}
  }

  MonitorGraphics.circle(g,cx,cy,r,0xAA000000|CreationPowerArt.color());MonitorGraphics.circle(g,cx,cy,inner,0x55000000|CreationPowerArt.color());
  CreationPowerArt.runes(g,cx,cy,r,time);
  for(int i:SKILLS){
   int ix=cx+(int)(Math.cos(angle(i))*r*.78),iy=cy+(int)(Math.sin(angle(i))*r*.78),size=Math.min(16,(int)(r*.40));
   if(hovered==i)MonitorGraphics.circle(g,ix,iy,size/2+3,0xFFE1FAFF);
   CreationPowerArt.icon(g,i,ix-size/2,iy-size/2,size);
   CreationPowerArt.cooldown(g,ix-size/2,iy-size/2,size,CreationHaloClient.cooldown(i,partial));
   if(CreationHaloClient.selected==i)g.fill(ix-5,iy+size/2+5,ix+6,iy+size/2+6,0xFF9CF4E3);
  }
  CreationPowerArt.pointers(g,cx,cy,extent,time);
  g.drawCenteredString(font,title,cx,cy-extent-18,0xEAF6FF);
  if(hovered>=0)description(g,cx,cy,extent);super.render(g,mouseX,mouseY,partial);
 }
 private void description(GuiGraphics g,int cx,int cy,int r){
  String skill=hovered==1?"realm":hovered==2?"life_ray":hovered==3?"seraph_shield":"none";
  Component name=Component.translatable("skill.starfantasy_bosses.creation."+skill);
  var key=com.starfantasy.bosses.halo.CreationRealm.KEY.location();
  Component desc=hovered==1?Component.translatable("skill.starfantasy_bosses.creation.realm.description",Component.translatable("dimension."+key.getNamespace()+"."+key.getPath())):Component.translatable("skill.starfantasy_bosses.creation."+skill+".description");
  int available=width-(cx+r+12)-8,boxW=available>=110?Math.min(132,available):Math.min(160,width-16);
  var lines=font.split(desc,boxW-18);int boxH=32+lines.size()*11;
  int x=available>=110?cx+r+12:Math.max(8,Math.min(width-boxW-8,cx-boxW/2)),y=available>=110?cy-r/2:cy+r+14;
  if(y+boxH>height-6)y=Math.max(6,cy-r-30-boxH);
  g.pose().pushPose();g.pose().translate(x,y,200);CreationPowerArt.tooltip(g,boxW,boxH);
  g.drawString(font,name.copy().withStyle(net.minecraft.ChatFormatting.BOLD),9,8,0xC7F5FF);
  for(int i=0;i<lines.size();i++)g.drawString(font,lines.get(i),9,28+i*11,0xE0EAF0);
  g.pose().popPose();
 }
}
