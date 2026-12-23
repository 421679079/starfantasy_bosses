package com.starfantasy.bosses.entity.voidworm;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class ThreeRealmsMelee {
    static final int MELEE_INTERVAL=20, COMBO_HITS=7, DAMAGE_SEGMENTS=5, DAMAGE_INTERVAL=2;
    static int damageQueueTick(int segment){return ThreeRealmsAttackEntity.BURST_TICK+segment*DAMAGE_INTERVAL;}
    static float damage(double attack){return (float)Math.min(Float.MAX_VALUE,Math.max(0,attack)*5);}
    private final VoidWormEntity head;
    private final Map<UUID,Counter> counters=new HashMap<>();
    private final List<Pending> pending=new ArrayList<>();
    private static final class Counter {long lastHit=Long.MIN_VALUE,nextSlash=Long.MIN_VALUE;int hits;}
    private static final class Pending {
        final ServerPlayer player;final float damage;final ThreeRealmsAttackEntity visual;int segments;
        Pending(ServerPlayer player,float damage,ThreeRealmsAttackEntity visual){this.player=player;this.damage=damage;this.visual=visual;}
    }
    static final class BonusSource extends DamageSource {
        BonusSource(ServerPlayer player){super(player.damageSources().playerAttack(player).typeHolder(),player,player);}
    }
    ThreeRealmsMelee(VoidWormEntity head){this.head=head;}
    private boolean active(){return head.isAlive()&&!head.isRemoved()&&head.isHopeRewardStage()
            &&!head.combatHealthLocked()&&!head.isFinalSequence()&&head.phase()!=VoidWormEntity.Phase.HOPE_SUPPORT;}
    private boolean valid(ServerPlayer player){return player!=null&&player.isAlive()&&!player.isRemoved()&&!player.isSpectator()
            &&player.level()==head.level()&&((ServerLevel)head.level()).players().contains(player)
            &&ThreeRealmsProtection.protectedPlayer(player);}
    void hit(VoidWormEntity node,DamageSource source,long attackTick) {
        hit(node,source,attackTick,node==null?null:node.position());
    }
    void hit(VoidWormEntity node,DamageSource source,long attackTick,net.minecraft.world.phys.Vec3 position) {
        if(!active()||node==null||node.isRemoved()||source instanceof BonusSource||!source.is(DamageTypes.PLAYER_ATTACK)
                ||!(source.getEntity() instanceof ServerPlayer player)||source.getDirectEntity()!=player||!valid(player))return;
        long now=head.level().getGameTime();
        var counter=counters.computeIfAbsent(player.getUUID(),id->new Counter());
        if(counter.lastHit==attackTick)return;
        counter.lastHit=attackTick;
        float amount=damage(player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if(!Float.isFinite(amount)||amount<=0||now<counter.nextSlash)return;
        int hit=++counter.hits,mode=hit==COMBO_HITS?9:(hit-1)%3+1;
        counter.nextSlash=now+MELEE_INTERVAL;
        if(hit==COMBO_HITS)counter.hits=0;
        var visual=new ThreeRealmsAttackEntity((ServerLevel)head.level(),head,player,position,mode);
        head.level().addFreshEntity(visual);visual.launch();
        pending.add(new Pending(player,amount,visual));
    }
    void tick() {
        if(!active()){clear();return;}
        var level=(ServerLevel)head.level();
        counters.keySet().removeIf(id->!(level.getPlayerByUUID(id) instanceof ServerPlayer player)||!valid(player));
        for(var iterator=pending.iterator();iterator.hasNext();) {
            var attack=iterator.next();var visual=attack.visual;
            if(!valid(attack.player)||visual.isRemoved()) {visual.discard();iterator.remove();continue;}
            int count=visual.mode()==9?DAMAGE_SEGMENTS:1;
            int due=visual.mode()==9?damageQueueTick(attack.segments):ThreeRealmsAttackEntity.HIT_TICKS;
            if(attack.segments<count&&visual.age(0)>=due) {
                head.hurt(new BonusSource(attack.player),attack.damage);attack.segments++;
            }
        }
    }
    private void clear(){for(var attack:pending)attack.visual.discard();pending.clear();counters.clear();}
    int hits(UUID player){var state=counters.get(player);return state==null?0:state.hits;}
    int activeBursts(){return (int)pending.stream().filter(p->p.visual.mode()==9).count();}
}
