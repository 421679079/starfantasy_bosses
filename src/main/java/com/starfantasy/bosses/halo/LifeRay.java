package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.network.LifeRayMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.network.PacketDistributor;

public final class LifeRay {
    public static final int SKILL=2,FLIGHT_TICKS=20,CAST_TICKS=40;
    public static final double SPEED=5,MAX_DISTANCE=SPEED*FLIGHT_TICKS,VISUAL_MARGIN=256;
    public static final String COOLDOWN="StarFantasyLifeRayReady";
    public static final String COOLDOWN_TOTAL="StarFantasyLifeRayCooldownTotal";
    public static final double EFFECT_RADIUS=35;
    private static final List<Block> FLOWERS=List.of(Blocks.POPPY,Blocks.BLUE_ORCHID,Blocks.AZURE_BLUET,
            Blocks.RED_TULIP,Blocks.ORANGE_TULIP,Blocks.WHITE_TULIP,Blocks.PINK_TULIP,
            Blocks.OXEYE_DAISY,Blocks.CORNFLOWER,Blocks.LILY_OF_THE_VALLEY);
    private static final Map<UUID,Flight> FLIGHTS=new LinkedHashMap<>();
    static final class Flight {
        final UUID id=UUID.randomUUID();final ServerLevel level;final Vec3 origin,direction;
        Vec3 position;int age;ServerPlayer owner;float maxHealth;
        Flight(ServerLevel level,Vec3 origin,Vec3 direction){this.level=level;this.origin=origin;this.position=origin;this.direction=direction.normalize();}
    }
    public static int cooldown(ServerPlayer player){
        return (int)Mth.clamp(player.getPersistentData().getLong(COOLDOWN)-player.server.overworld().getGameTime(),0,Integer.MAX_VALUE);
    }
    public static int cooldownTotal(ServerPlayer p){return p.getPersistentData().getInt(COOLDOWN_TOTAL);}
    static void fire(ServerPlayer player){
        if(cooldown(player)>0)return;
        var flight=new Flight(player.serverLevel(),player.getEyePosition(),player.getLookAngle());
        flight.owner=player;flight.maxHealth=player.getMaxHealth();
        FLIGHTS.put(flight.id,flight);
        int cooldown=ItemConfig.lifeRayCooldownTicks();
        player.getPersistentData().putLong(COOLDOWN,player.server.overworld().getGameTime()+cooldown);
        player.getPersistentData().putInt(COOLDOWN_TOTAL,cooldown);
        send(flight,LifeRayMessage.FIRE);
        flight.level.playSound(null,flight.origin.x,flight.origin.y,flight.origin.z,
                com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.LIFE_RAY_SHOT.get(),net.minecraft.sounds.SoundSource.PLAYERS,2F,1F);
    }
    static void tick(MinecraftServer server){
        for(var flight:List.copyOf(FLIGHTS.values())){
            if(flight.level.getServer()!=server||FLIGHTS.get(flight.id)!=flight)continue;
            if(advance(flight)){FLIGHTS.remove(flight.id);send(flight,LifeRayMessage.IMPACT);impactFeedback(flight);impact(flight);}
        }
    }
    static boolean receivesImpactShake(ServerPlayer player,Flight flight){
        return flight.owner!=null&&player.getUUID().equals(flight.owner.getUUID())
                ||player.serverLevel()==flight.level&&player.position().distanceToSqr(flight.position)<=70*70;
    }
    private static void impactFeedback(Flight flight){
        flight.level.playSound(null,flight.position.x,flight.position.y,flight.position.z,
                com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.LIFE_RAY_BURST.get(),net.minecraft.sounds.SoundSource.PLAYERS,7F,1F);
        for(var player:List.copyOf(flight.level.getServer().getPlayerList().getPlayers()))
            if(receivesImpactShake(player,flight))com.starfantasy.library.network.StarFantasyLibraryNetwork.sendShake(player,40,1F);
    }
    static boolean advance(Flight flight){
        Vec3 end=flight.position.add(flight.direction.scale(SPEED));
        flight.age++;
        for(int i=0;i<=4;i++)if(!flight.level.hasChunkAt(BlockPos.containing(flight.position.lerp(end,i/4D))))return true;
        var hit=flight.level.clip(new ClipContext(flight.position,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,null));
        flight.position=hit.getType()==HitResult.Type.MISS?end:hit.getLocation();
        return hit.getType()!=HitResult.Type.MISS||flight.age>=FLIGHT_TICKS;
    }
    static void impact(Flight flight){
        ServerPlayer owner=flight.owner;ServerLevel level=flight.level;
        if(owner==null||owner.isRemoved()||owner.serverLevel()!=level)return;
        float heal=amount(flight.maxHealth,ItemConfig.lifeRayHealingMultiplier());
        float damage=amount(flight.maxHealth,ItemConfig.lifeRayDamageMultiplier());
        boolean undeadOnly=ItemConfig.lifeRayUndeadOnly(),flowers=ItemConfig.lifeRayFlowersOnKill();
        var targets=level.getEntitiesOfClass(LivingEntity.class,new AABB(flight.position,flight.position).inflate(EFFECT_RADIUS),
                t->t.isAlive()&&!t.isSpectator()&&!(t instanceof ArmorStand)&&withinRadius(t.getBoundingBox(),flight.position));
        for(var target:targets){
            if(owner.isRemoved()||owner.serverLevel()!=level)return;
            if(!target.isAlive()||target.level()!=level)continue;
            if(PlayerAreaTargeting.canTarget(owner,target)){
                if(damage<=0||undeadOnly&&target.getMobType()!=MobType.UNDEAD)continue;
                boolean grounded=target.onGround();BlockPos pos=target.blockPosition();
                boolean hurt=target.hurt(owner.damageSources().indirectMagic(owner,owner),damage);
                if(hurt&&target.isDeadOrDying()&&flowers&&grounded)plantFlower(level,pos);
            }else if(heal>0)target.heal(heal);
        }
    }
    private static float amount(float maxHealth,double multiplier){return (float)Math.min(Float.MAX_VALUE,(double)maxHealth*multiplier);}
    private static boolean withinRadius(AABB box,Vec3 center){
        double x=Mth.clamp(center.x,box.minX,box.maxX)-center.x,y=Mth.clamp(center.y,box.minY,box.maxY)-center.y,z=Mth.clamp(center.z,box.minZ,box.maxZ)-center.z;
        return x*x+y*y+z*z<=EFFECT_RADIUS*EFFECT_RADIUS;
    }
    static void plantFlower(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos)||!level.isEmptyBlock(pos)||CreationRealm.isRealm(level))return;
        var state=FLOWERS.get(level.random.nextInt(FLOWERS.size())).defaultBlockState();
        if(state.canSurvive(level,pos))level.setBlockAndUpdate(pos,state);
    }
    private static void send(Flight flight,int action){
        Vec3 middle=flight.origin.add(flight.direction.scale(MAX_DISTANCE*.5));
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.NEAR.with(()->new PacketDistributor.TargetPoint(
                middle.x,middle.y,middle.z,MAX_DISTANCE*.5+VISUAL_MARGIN,flight.level.dimension())),
                new LifeRayMessage(flight.id,flight.level.dimension().location(),flight.origin,flight.direction,flight.position,flight.age,action));
    }
    static void clear(){FLIGHTS.clear();}
    private LifeRay(){}
}
