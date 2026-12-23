package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormHopeControl {
    private static final Map<UUID,Lock> locks=new HashMap<>();
    static final class Lock {
        final UUID owner,head;final ResourceKey<Level> dimension;final Vec3 anchor;
        final boolean gravity;final long start;final float yaw,pitch;
        long expires;boolean released;
        Lock(ServerPlayer player,VoidWormEntity head,UUID owner,long start,Vec3 anchor) {
            this.owner=owner;this.head=head.getUUID();dimension=player.level().dimension();this.anchor=anchor;
            gravity=player.isNoGravity();this.start=start;
            Vec3 aim=head.position().subtract(anchor.add(0,player.getEyeHeight(),0));
            yaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));pitch=(float)-Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));
        }
    }
    static Lock hold(ServerPlayer player,VoidWormEntity head,UUID owner,long start,Vec3 anchor) {
        var state=locks.get(player.getUUID());
        if(state==null||!state.owner.equals(owner)) {
            remove(player);state=new Lock(player,head,owner,start,anchor);locks.put(player.getUUID(),state);
            player.stopRiding();player.stopUsingItem();player.closeContainer();player.connection.teleport(anchor.x,anchor.y,anchor.z,state.yaw,state.pitch);
        }
        state.expires=player.level().getGameTime()+40;
        if(!state.released){player.setNoGravity(true);player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;}
        return state;
    }
    static Vec3 anchor(ServerPlayer player,UUID owner){var state=locks.get(player.getUUID());return state!=null&&state.owner.equals(owner)?state.anchor:null;}
    public static boolean locked(ServerPlayer player) {
        if(VoidWormSupportControl.locked(player))return true;
        var state=locks.get(player.getUUID());return state!=null&&!state.released&&valid(player,state);
    }
    private static boolean valid(ServerPlayer player,Lock state) {
        return player.isAlive()&&!player.isSpectator()&&player.level().dimension().equals(state.dimension)
                &&player.level().getGameTime()<state.expires&&player.level().getGameTime()-state.start<VoidWormHopeTimeline.STAGE_END
                &&player.serverLevel().getEntity(state.head) instanceof VoidWormEntity head&&head.isAlive()&&!head.isRemoved()&&head.finalCinematicStage()==3;
    }
    public static void finish(ServerPlayer player,UUID owner) {
        var state=locks.get(player.getUUID());
        if(state!=null&&!state.released&&state.owner.equals(owner)&&valid(player,state)&&player.level().getGameTime()-state.start>=VoidWormHopeTimeline.CONTROL_RELEASE) {
            state.released=true;player.setNoGravity(state.gravity);player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;
            com.starfantasy.bosses.effect.OppressionMobEffect.clearAfterCinematic(player);
        }
    }
    public static void clear(net.minecraft.server.MinecraftServer server,UUID owner) {
        var it=locks.entrySet().iterator();
        while(it.hasNext()) {
            var entry=it.next();if(!entry.getValue().owner.equals(owner))continue;
            var player=server.getPlayerList().getPlayer(entry.getKey());if(player!=null)restore(player,entry.getValue());it.remove();
        }
    }
    private static void restore(ServerPlayer player,Lock state){if(!state.released){player.setNoGravity(state.gravity);player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;}}
    private static void remove(ServerPlayer player){var state=locks.remove(player.getUUID());if(state!=null)restore(player,state);}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer player))return;
        var state=locks.get(player.getUUID());if(state==null)return;
        if(!valid(player,state)){remove(player);return;}
        if(player.level().getGameTime()-state.start>=VoidWormHopeTimeline.CONTROL_RELEASE)finish(player,state.owner);
        if(state.released)return;
        player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;player.setSprinting(false);
        if(player.position().distanceToSqr(state.anchor)>.0025)
            player.connection.teleport(state.anchor.x,state.anchor.y,state.anchor.z,state.yaw,state.pitch);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){if(event.getEntity() instanceof ServerPlayer player)remove(player);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event){if(event.getEntity() instanceof ServerPlayer player)remove(player);}
    @SubscribeEvent public static void damage(LivingAttackEvent event){if(event.getEntity() instanceof ServerPlayer player&&locked(player))event.setCanceled(true);}
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){locks.clear();}
    private VoidWormHopeControl(){}
}
