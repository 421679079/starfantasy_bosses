package com.starfantasy.bosses.client.voidworm;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormHopeTiming;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VoidWormHopeResources implements PreparableReloadListener {
    private static final ResourceLocation SETTINGS=StarFantasyBossesMod.id("cinematics/void_worm_hope.json");
    static final ResourceLocation[] PLATES={texture("overworld"),texture("nether"),texture("end")};
    static final ResourceLocation GLOW=texture("glow"),HAZE=texture("haze");
    private static Settings settings=new Settings(VoidWormHopeTiming.DEFAULT,new double[]{16.0/9,16.0/9,16.0/9});
    private static final Map<ResourceLocation,ResidentTexture> resident=new LinkedHashMap<>();
    private static volatile long epoch;
    private static volatile boolean reloading;
    private static CompletableFuture<Void> recovery;
    private static long nextRecovery;
    private static boolean requested;
    record Settings(VoidWormHopeTiming timing,double[] aspect){}
    record Prepared(Settings settings,Map<ResourceLocation,NativeImage> images) implements AutoCloseable {
        @Override public void close(){images.values().forEach(NativeImage::close);images.clear();}
    }
    private static ResourceLocation texture(String name){return StarFantasyBossesMod.id("textures/cinematic/void_worm_hope/"+name+".png");}
    static Settings settings(){return settings;}
    static double aspect(int index){return settings.aspect()[index];}
    @SubscribeEvent public static void register(RegisterClientReloadListenersEvent event){event.registerReloadListener(new VoidWormHopeResources());}

    @Override public CompletableFuture<Void> reload(PreparationBarrier barrier,ResourceManager resources,
            ProfilerFiller preparationProfiler,ProfilerFiller reloadProfiler,Executor background,Executor game) {
        long token=++epoch;reloading=true;
        var prepared=new AtomicReference<Prepared>();
        return CompletableFuture.supplyAsync(()->{var result=prepare(resources,false);prepared.set(result);return result;},background)
                .thenCompose(barrier::wait).thenAcceptAsync(result->{if(token==epoch){release();apply(result);}},game)
                .whenComplete((ignored,error)->{
                    var result=prepared.get();if(result!=null)result.close();
                    if(token==epoch)reloading=false;
                });
    }
    static boolean ready() {
        if(resident.size()!=5)return false;
        var manager=Minecraft.getInstance().getTextureManager();
        for(var entry:resident.entrySet())if(!entry.getValue().valid()||manager.getTexture(entry.getKey(),null)!=entry.getValue())return false;
        return true;
    }
    static void tick(boolean active) {
        requested=active;
        if(!active){if(!resident.isEmpty())release();return;}
        var mc=Minecraft.getInstance();
        if(reloading||mc.getOverlay()!=null||recovery!=null&&!recovery.isDone()||ready()||Util.getMillis()<nextRecovery)return;
        long token=epoch;var resources=mc.getResourceManager();
        recovery=CompletableFuture.supplyAsync(()->prepare(resources,true),Util.backgroundExecutor()).handleAsync((prepared,error)->{
            try {
                if(error!=null)LogUtils.getLogger().warn("Unable to recover hope cinematic textures",error);
                else if(token==epoch&&!reloading&&requested)apply(prepared);
            }finally{if(prepared!=null)prepared.close();nextRecovery=Util.getMillis()+1000;}
            return null;
        },mc);
    }
    private static void release() {
        var manager=Minecraft.getInstance().getTextureManager();
        for(var entry:resident.entrySet()) {
            if(manager.getTexture(entry.getKey(),null)==entry.getValue())manager.release(entry.getKey());
            else entry.getValue().close();
        }
        resident.clear();
    }
    private static Prepared prepare(ResourceManager resources,boolean includeImages) {
        long before=System.nanoTime();
        var timing=VoidWormHopeTiming.DEFAULT;
        try(var reader=resources.openAsReader(SETTINGS)) {
            var json=JsonParser.parseReader(reader).getAsJsonObject();
            timing=new VoidWormHopeTiming(number(json,"movieStartSeconds",VoidWormHopeTiming.DEFAULT.movieStartSeconds(),0,120),
                    number(json,"overworldSeconds",5,.1,120),number(json,"netherSeconds",2,.1,120),
                    number(json,"endSeconds",2,.1,120),number(json,"bloomSeconds",3,.1,120));
        }catch(Exception e){LogUtils.getLogger().warn("Unable to load hope cinematic timing; using start9s / 5s / 2s / 2s / 3s",e);}
        var images=new LinkedHashMap<ResourceLocation,NativeImage>();
        if(!includeImages)return new Prepared(new Settings(timing,new double[]{16.0/9,16.0/9,16.0/9}),images);
        double[] aspect=new double[PLATES.length];
        try {
            for(int i=0;i<PLATES.length;i++) {
                NativeImage image;
                try(var stream=resources.open(PLATES[i])){image=NativeImage.read(stream);}
                catch(Exception e) {
                    LogUtils.getLogger().warn("Unable to read cinematic plate {}; using black",PLATES[i],e);
                    image=new NativeImage(1,1,false);image.setPixelRGBA(0,0,0xFF000000);
                }
                images.put(PLATES[i],image);aspect[i]=image.getWidth()/(double)image.getHeight();
            }
            bakeLight(images);
            LogUtils.getLogger().info("Prepared hope cinematic resources in {} ms on {}",(System.nanoTime()-before)/1_000_000.0,Thread.currentThread().getName());
            return new Prepared(new Settings(timing,aspect),images);
        }catch(Throwable failure){images.values().forEach(NativeImage::close);throw failure;}
    }
    private static void apply(Prepared prepared) {
        var manager=Minecraft.getInstance().getTextureManager();
        try {
            var entries=prepared.images().entrySet().iterator();
            while(entries.hasNext()) {
                var entry=entries.next();entries.remove();
                var texture=new ResidentTexture(entry.getValue());
                try{
                    manager.register(entry.getKey(),texture);
                    var previous=resident.put(entry.getKey(),texture);
                    if(previous!=null)previous.close();
                }
                catch(Throwable failure){texture.close();throw failure;}
            }
            settings=prepared.settings();
        }finally{prepared.close();}
    }
    private static final class ResidentTexture extends AbstractTexture {
        ResidentTexture(NativeImage image) {
            try {
                TextureUtil.prepareImage(getId(),image.getWidth(),image.getHeight());
                image.upload(0,0,0,false);setFilter(true,false);
            }catch(Throwable failure){releaseId();throw failure;}
            finally{image.close();}
        }
        boolean valid(){return id!=NOT_ASSIGNED;}
        @Override public void load(ResourceManager resources){}
        @Override public void close(){releaseId();}
    }
    private static double number(com.google.gson.JsonObject json,String key,double fallback,double min,double max) {
        if(!json.has(key))return fallback;double value=json.get(key).getAsDouble();
        return Double.isFinite(value)?Math.max(min,Math.min(max,value)):fallback;
    }
    private static void bakeLight(Map<ResourceLocation,NativeImage> images) {
        var glow=new NativeImage(256,256,false);images.put(GLOW,glow);
        var haze=new NativeImage(512,512,false);images.put(HAZE,haze);
        for(int y=0;y<256;y++)for(int x=0;x<256;x++) {
            double r=Math.hypot((x-127.5)/127.5,(y-127.5)/127.5),a;
            if(r<.13)a=mix(.95,.68,r/.13);else if(r<.4)a=mix(.68,.2,(r-.13)/.27);else a=mix(.2,0,clamp((r-.4)/.6));
            double p=clamp(r/.4);int green=(int)mix(254,174,p),blue=(int)mix(221,52,p);
            glow.setPixelRGBA(x,y,((int)(a*255)<<24)|(blue<<16)|(green<<8)|255);
        }
        for(int y=0;y<512;y++)for(int x=0;x<512;x++) {
            double px=(x-255.5)*1.5,py=(y-255.5)*1.5;
            double intensity=ellipse(px,py,235,210)*.24+ellipse(px+18,py+8,145,123)*.45
                    +ellipse(px-14,py-9,96,83)*.7+ellipse(px,py,53,63)*.95;
            double wisps=0;
            for(int i=0;i<13;i++) {
                double a=i*2.399+random(i+2700)*.2,rx=px*Math.cos(a)+py*Math.sin(a),ry=-px*Math.sin(a)+py*Math.cos(a);
                double len=180+random(i+2800)*145,width=15+random(i+2900)*31,p=rx/len;
                if(p>-.15&&p<1.15)wisps+=Math.exp(-Math.pow((ry-Math.sin(p*Math.PI)*width*.2)/(width*.55+11),2)*2)
                        *smooth(-.15,.05,p)*(1-smooth(.15,1.05,p))*.23;
            }
            int red=(int)(clamp(intensity+wisps)*255),green=(int)(clamp(intensity*.94+wisps*.8)*255),blue=(int)(clamp(intensity*.7+wisps*.4)*255);
            haze.setPixelRGBA(x,y,0xFF000000|(blue<<16)|(green<<8)|red);
        }
    }
    private static double ellipse(double x,double y,double rx,double ry){double p=Math.sqrt(x*x/(rx*rx)+y*y/(ry*ry));return p>=1?0:Math.pow(1-p,2);}
    private static double clamp(double v){return Math.max(0,Math.min(1,v));}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}
    private static double smooth(double a,double b,double t){double p=clamp((t-a)/(b-a));return p*p*(3-2*p);}
    private static double random(double n){double value=Math.sin(n*127.1+311.7)*43758.5453;return value-Math.floor(value);}
    private VoidWormHopeResources(){}
}
