package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.network.SeraphShieldMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.combat.ExecutionDeathGuard;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.posture.PerfectGuardEvent;
import java.util.*;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class SeraphShield {
    public static final int SKILL=3,UNFOLD_TICKS=10;
    public static final String COOLDOWN="StarFantasySeraphReady",COOLDOWN_TOTAL="StarFantasySeraphCooldownTotal";
    private static final Map<UUID,State> ACTIVE=new HashMap<>();
    private static final Set<UUID> COUNTERED_THIS_TICK=new HashSet<>();
    private static int counterTick=Integer.MIN_VALUE;
    private static final class State {
        final long token;final Level level;final int layers,duration,interval,cooldown;
        int age,remaining,lastConsumed=-1;
        State(ServerPlayer p,long token,int duration){this.token=token;level=p.level();this.duration=duration;
            layers=remaining=ItemConfig.seraphShieldLayers();interval=ItemConfig.seraphShieldInterval();cooldown=ItemConfig.seraphShieldCooldown();}
    }
    static void begin(ServerPlayer p,long token,int duration){
        var s=new State(p,token,duration);ACTIVE.put(p.getUUID(),s);send(p,s,SeraphShieldMessage.START);
    }
    static void tick(ServerPlayer p,int elapsed){var s=ACTIVE.get(p.getUUID());if(s!=null)s.age=elapsed;}
    public static int remaining(ServerPlayer p){var s=ACTIVE.get(p.getUUID());return s==null?0:s.remaining;}
    public static int cooldown(ServerPlayer p){return (int)Mth.clamp(p.getPersistentData().getLong(COOLDOWN)-p.server.overworld().getGameTime(),0,Integer.MAX_VALUE);}
    public static int cooldownTotal(ServerPlayer p){return p.getPersistentData().getInt(COOLDOWN_TOTAL);}
    static void end(ServerPlayer p){
        var s=ACTIVE.remove(p.getUUID());if(s==null)return;
        if(s.age>=UNFOLD_TICKS){
            p.getPersistentData().putLong(COOLDOWN,p.server.overworld().getGameTime()+s.cooldown);
            p.getPersistentData().putInt(COOLDOWN_TOTAL,s.cooldown);
        }
        send(p,s,SeraphShieldMessage.END);
    }
    static void clear(){ACTIVE.clear();COUNTERED_THIS_TICK.clear();counterTick=Integer.MIN_VALUE;}
    private static boolean eligible(ServerPlayer p,State s,DamageSource source){
        if(s==null||s.age<UNFOLD_TICKS||s.duration>0&&s.age>=s.duration||s.remaining<=0||!p.isAlive()||p.isSpectator()
                ||p.level()!=s.level||CreationRealm.selected(p)!=SKILL||!CreationHaloControl.equipped(p))return false;
        return source!=null&&(!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)||source.is(DamageTypes.FELL_OUT_OF_WORLD))
                &&!ExecutionDeathGuard.isExecutionHit(p,source);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void attacked(LivingAttackEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.getAmount()<=0||!Float.isFinite(e.getAmount()))return;
        var s=ACTIVE.get(p.getUUID());if(!eligible(p,s,e.getSource()))return;
        e.setCanceled(true);
        boolean sourced=e.getSource().getEntity()!=null||e.getSource().getDirectEntity()!=null;
        if(sourced&&(s.lastConsumed<0||s.age-s.lastConsumed>=s.interval)){
            s.lastConsumed=s.age;s.remaining--;send(p,s,SeraphShieldMessage.BLOCK);
            if(s.remaining==0)CreationRealm.endShield(p);
            sound(p,StarFantasyBossSoundRegistry.SHIELD_DEATH.get());
        }
        sound(p,SoundEvents.SHIELD_BLOCK,.9F+p.getRandom().nextFloat()*.2F);
        StarFantasyLibraryNetwork.sendShake(p,10,1F);
        repel(p,e.getSource(),e.getAmount());
        MinecraftForge.EVENT_BUS.post(new PerfectGuardEvent(p,e.getSource()));
    }
    private static void sound(ServerPlayer p,SoundEvent sound){
        sound(p,sound,1F);
    }
    private static void sound(ServerPlayer p,SoundEvent sound,float pitch){
        p.level().playSound(null,p.getX(),p.getY(),p.getZ(),sound,SoundSource.PLAYERS,1F,pitch);
    }
    private static void repel(ServerPlayer p,DamageSource source,float damage){
        if(!(source.getEntity() instanceof LivingEntity attacker)||attacker==p||!attacker.isAlive()
                ||attacker.level()!=p.level()||attacker.distanceToSqr(p)>25)return;
        Vec3 away=attacker.position().subtract(p.position()).multiply(1,0,1);
        if(away.lengthSqr()<1E-8)away=new Vec3(-Mth.sin(p.getYRot()*Mth.DEG_TO_RAD),0,Mth.cos(p.getYRot()*Mth.DEG_TO_RAD));
        away=away.normalize();
        if(attacker.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)>=1){
            attacker.setDeltaMovement(away.x*2,attacker.getDeltaMovement().y,away.z*2);
            attacker.hasImpulse=true;
        }else attacker.knockback(1,-away.x,-away.z);
        Vec3 impulse=attacker.getDeltaMovement();
        counter(p,attacker,damage);
        attacker.setDeltaMovement(impulse);
        attacker.hurtMarked=true;
        if(attacker instanceof ServerPlayer target)target.connection.send(new ClientboundSetEntityMotionPacket(target));
    }
    private static void counter(ServerPlayer p,LivingEntity target,float damage){
        double amount=damage*ItemConfig.seraphShieldCounterMultiplier();
        if(!(amount>0))return;
        int tick=p.server.getTickCount();
        if(counterTick!=tick){counterTick=tick;COUNTERED_THIS_TICK.clear();}
        if(!COUNTERED_THIS_TICK.add(target.getUUID()))return;
        target.hurt(p.damageSources().playerAttack(p),(float)Math.min(Float.MAX_VALUE,amount));
    }
    private static SeraphShieldMessage message(ServerPlayer p,State s,int action){
        return new SeraphShieldMessage(p.getUUID(),s.token,s.level.dimension().location(),p.position(),p.getYRot(),
                s.age,s.duration,s.layers,s.remaining,action);
    }
    private static void send(ServerPlayer p,State s,int action){
        var m=message(p,s,action);
        if(p.level()==s.level)StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),m);
        else StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.DIMENSION.with(()->s.level.dimension()),m);
    }
    static void tracking(ServerPlayer viewer,ServerPlayer p){var s=ACTIVE.get(p.getUUID());if(s!=null)
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->viewer),message(p,s,SeraphShieldMessage.START));}
    private SeraphShield(){}
}
