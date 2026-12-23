package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossStarArrowEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class VoidWormWormholeArrowEntity extends MirrorBossStarArrowEntity {
    public static final double SPEED=4, EXPLOSION_RADIUS=3;
    public static final float DAMAGE=40;
    private VoidWormEntity owner;
    private VoidWormWormholeSkill cast;
    private Vec3 offset=Vec3.ZERO;
    public VoidWormWormholeArrowEntity(EntityType<?> type,Level level){super(type,level);}
    VoidWormWormholeArrowEntity(ServerLevel level,VoidWormEntity owner,VoidWormWormholeSkill cast,
                              Vec3 position,Vec3 direction,Vec3 offset,MirrorBossSkillConfig.ComboFly cfg) {
        super(StarFantasyBossEntityRegistry.VOID_WORM_WORMHOLE_ARROW.get(),level,owner,position,direction,
                VoidWormWormholeSkill.COLOR,(float)cfg.orbitStarArrowVisualScale*2,(float)cfg.orbitStarArrowHitboxSize,
                SPEED,Math.max(cfg.orbitStarArrowLifetime,(int)Math.ceil(position.distanceTo(cast.target().position())/SPEED)+60),
                0,offset,DAMAGE,"wormhole_star_arrow");
        this.owner=owner;this.cast=cast;this.offset=offset;
        configureBlockImpactDamageRadius(EXPLOSION_RADIUS);
        int delay=cfg.orbitStarArrowCurveDelayMinTicks+(cfg.orbitStarArrowCurveDelayRandomTicks<=0?0:
                owner.getRandom().nextInt(cfg.orbitStarArrowCurveDelayRandomTicks));
        configureStarArrowCurve(true,delay,cfg.orbitStarArrowCurveTurnFactor,cfg.orbitStarArrowCurveAccelerationTicks,SPEED);
    }
    @Override public void tick() {
        if(!level().isClientSide&&(owner==null||!owner.ownsWormhole(cast))){discard();return;}
        super.tick();
    }
    @Override protected Vec3 resolveCurrentTargetPoint() {
        LivingEntity target=cast==null?null:cast.target();
        return target==null||!target.isAlive()?null:target.position().add(0,target.getBbHeight()*.5,0).add(offset);
    }
    @Override protected float blockImpactExplosionSize(){return 6;}
    @Override protected float blockImpactSoundVolume(){return 2;}
    @Override protected boolean canHitCandidate(Entity entity) {
        return entity instanceof LivingEntity living&&VoidWormWormholeSwordEntity.eligible(living);
    }
    @Override protected void damageCandidate(Entity entity) {
        if(owner!=null&&entity instanceof LivingEntity living) {
            living.invulnerableTime=0;
            try {
                VoidWormDamage.hurt(living,VoidWormDamageSources.bypassShield(new DamageSource(level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(DamageTypes.EXPLOSION),this,owner,position())),DAMAGE,.1F);
            } finally {living.invulnerableTime=0;}
        }
    }
}
