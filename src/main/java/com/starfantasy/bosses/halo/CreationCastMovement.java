package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.network.CreationCastMessage;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class CreationCastMovement {
    private static final Map<Player,State> SERVER=new IdentityHashMap<>(),CLIENT=new WeakHashMap<>();
    private static final Map<Player, State> GUARD_SERVER = new WeakHashMap<>(), GUARD_CLIENT = new WeakHashMap<>();
    private static final class State {
        final double limit;long tick=Long.MIN_VALUE,expires=Long.MAX_VALUE,token,packetTick=Long.MIN_VALUE;double used,allowance;net.minecraft.resources.ResourceLocation dimension;
        State(double limit){this.limit=limit;allowance=limit*3;}
    }
    public static void begin(ServerPlayer p,double limit){SERVER.put(p,new State(limit));apply(p);}
    public static void apply(ServerPlayer p) {
        var cast = SERVER.get(p);
        if (cast != null) p.setDeltaMovement(clamp(p.getDeltaMovement(), cast.limit));
        var guard = guardState(p);
        if (guard != null) p.setDeltaMovement(clamp(p.getDeltaMovement(), guard.limit));
    }
    public static void beginGuard(ServerPlayer player, double limit, long end) {
        State state = new State(limit);
        state.expires = end;
        GUARD_SERVER.put(player, state);
        apply(player);
    }
    public static void endGuard(ServerPlayer player) { GUARD_SERVER.remove(player); }
    private static State guardState(ServerPlayer player) {
        State state = GUARD_SERVER.get(player);
        return state != null && player.server.overworld().getGameTime() < state.expires ? state : null;
    }
    public static void setClientGuard(Player player, double limit, long remainingTicks) {
        if (remainingTicks <= 0) {
            GUARD_CLIENT.remove(player);
            return;
        }
        State state = new State(limit);
        state.dimension = player.level().dimension().location();
        state.expires = player.tickCount + remainingTicks;
        GUARD_CLIENT.put(player, state);
    }
    public static void clear(ServerPlayer p){SERVER.remove(p);}
    public static void clearAll(){SERVER.clear();GUARD_SERVER.clear();}
    public static void clearClient(Player p){CLIENT.remove(p);}
    public static boolean limited(ServerPlayer p){return SERVER.containsKey(p);}
    public static Vec3 clamp(Vec3 movement,double limit){
        double horizontal=Math.hypot(movement.x,movement.z);
        if(horizontal<=limit||horizontal==0)return movement;
        double factor=limit/horizontal;return new Vec3(movement.x*factor,movement.y,movement.z*factor);
    }
    private static Vec3 budget(State state,long tick,Vec3 movement){
        if(state.tick!=tick){state.tick=tick;state.used=0;}
        Vec3 safe=clamp(movement,Math.max(0,state.limit-state.used));state.used+=Math.hypot(safe.x,safe.z);return safe;
    }
    public static Vec3 packetPosition(ServerPlayer p,Vec3 desired){
        var cast = SERVER.get(p);
        if (cast != null && CreationRealm.casting(p)) desired = limitPacket(p, desired, cast);
        var guard = guardState(p);
        return guard == null ? desired : limitPacket(p, desired, guard);
    }
    private static Vec3 limitPacket(ServerPlayer p, Vec3 desired, State state) {
        long tick=p.server.getTickCount();
        if(state.packetTick!=Long.MIN_VALUE)state.allowance=Math.min(state.limit*3,state.allowance+Math.max(0,tick-state.packetTick)*state.limit);
        state.packetTick=tick;
        Vec3 safe=clamp(desired.subtract(p.position()),state.allowance);
        state.allowance=Math.max(0,state.allowance-safe.horizontalDistance());
        return p.position().add(safe);
    }
    public static Vec3 movement(Entity entity,Vec3 movement){
        if(!(entity instanceof Player p)||!p.level().isClientSide)return movement;
        movement = limitClient(p, movement, CLIENT);
        return limitClient(p, movement, GUARD_CLIENT);
    }
    private static Vec3 limitClient(Player p, Vec3 movement, Map<Player, State> states) {
        var state = states.get(p);
        if (state == null) return movement;
        if (!p.isAlive() || p.isSpectator() || p.tickCount >= state.expires || !p.level().dimension().location().equals(state.dimension)) {
            states.remove(p);
            return movement;
        }
        p.setDeltaMovement(clamp(p.getDeltaMovement(),state.limit));
        return budget(state,p.tickCount,movement);
    }
    public static void receiveClient(Player p,CreationCastMessage message){
        if(p==null||!p.getUUID().equals(message.player())||!p.level().dimension().location().equals(message.dimension()))return;
        var previous=CLIENT.get(p);
        if(message.action()==CreationCastMessage.START){
            boolean unlimited=message.skill()==SeraphShield.SKILL&&message.duration()==0;
            if(!unlimited&&(message.duration()<1||message.elapsed()>=message.duration())||message.elapsed()<0||!Double.isFinite(message.horizontalLimit())||message.horizontalLimit()<0)return;
            if(previous!=null&&previous.token>=message.token())return;
            var state=new State(message.horizontalLimit());state.token=message.token();state.dimension=message.dimension();state.expires=unlimited?Long.MAX_VALUE:(long)p.tickCount+message.duration()-message.elapsed();CLIENT.put(p,state);
        }else if(previous!=null&&previous.token==message.token())CLIENT.remove(p);
    }
    private CreationCastMovement(){}
}
