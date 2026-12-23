package com.starfantasy.bosses.util;

import com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity;
import com.starfantasy.bosses.network.VoidWormDiveWaveMessage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class VoidWormDiveWaveVisuals {
    public record Visual(UUID id,ResourceLocation dimension,Vec3 center,long start,int progress,double receivedAt,float fromAge,boolean complete) {
        public float age(double now) {
            float fraction=(float)Mth.clamp(now-receivedAt,0D,1D);
            return Mth.lerp(fraction,fromAge,progress);
        }
    }
    private final Map<UUID,Visual> active=new HashMap<>();
    private final Map<UUID,Double> retired=new HashMap<>();
    public void accept(VoidWormDiveWaveMessage message,ResourceLocation dimension,double now) {
        if(!message.dimension().equals(dimension)||!Double.isFinite(message.center().lengthSqr())
                ||message.progress()<0||message.progress()>VoidWormDiveWaveEntity.DURATION)return;
        if(message.remove()) {
            if(message.progress()==VoidWormDiveWaveEntity.DURATION&&active.containsKey(message.id())&&!retired.containsKey(message.id()))
                active.put(message.id(),visual(message,now,true,active.get(message.id())));
            else if(!retired.containsKey(message.id()))active.remove(message.id());
            retired.put(message.id(),now+VoidWormDiveWaveEntity.DURATION);return;
        }
        if(retired.containsKey(message.id())||message.progress()>=VoidWormDiveWaveEntity.DURATION)return;
        Visual previous=active.get(message.id());
        if(previous!=null&&(previous.start()!=message.start()||previous.progress()>=message.progress()))return;
        active.put(message.id(),visual(message,now,false,previous));
    }
    private static Visual visual(VoidWormDiveWaveMessage message,double now,boolean complete,Visual previous) {
        float from=previous==null?Math.max(0,message.progress()-1):previous.age(now);
        return new Visual(message.id(),message.dimension(),message.center(),message.start(),message.progress(),now,from,complete);
    }
    public List<Visual> active(ResourceLocation dimension,double now) {
        active.values().removeIf(m->!m.dimension().equals(dimension)
                ||now-m.receivedAt()>=(m.complete()?1:VoidWormDiveWaveEntity.DURATION));
        retired.values().removeIf(expiry->expiry<now);
        return List.copyOf(active.values());
    }
    public void clear(){active.clear();retired.clear();}
}
