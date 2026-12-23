package com.starfantasy.bosses.entity.ruingrader;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.RuinGraderConfig;
import com.starfantasy.library.posture.PerfectGuardEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class GraderDamage extends DamageSource {
    enum Hit {
        LASER(10,-1,true), DASH(20,1,false),
        PUNCH(30,1,false), SMASH(40,1,false),
        STOMP(30,0,false), STOMP_TWO(40,0,false), CLAP(30,0,false),
        SPIN(20,0,false), LEG(40,0,false),
        BLAST(20,-1,true), WAVE(20,-1,true),
        STAR(20,1,true), BURST(20,1,true),
        DASH_START(40,1,false), RUSH(30,1,false), DASH_FINISH(50,-1,false),
        HEAVY_STEP(30,0,false), SWEEP(40,1,false),
        CRASH(50,1,false), CRASH_FINISH(40,-1,false);

        boolean charge() { return this==DASH || this==RUSH; }

        final double base, fraction;
        final int side;
        final boolean magic;
        Hit(double base, int side, boolean magic) {
            this.base=base;
            this.fraction=base / 5.0 * 0.01;
            this.side=side;
            this.magic=magic;
        }
        float amount(double maxHealth) {
            return (float)(base * RuinGraderConfig.damageMultiplier() + maxHealth * fraction);
        }
    }

    private static final ThreadLocal<GraderDamage> ACTIVE = new ThreadLocal<>();
    private final RuinGraderEntity owner;
    private final LivingEntity victim;
    private final Hit hit;
    private final int serial;
    private LivingHurtEvent accepted;
    private LivingDamageEvent damage;

    static boolean isHitting(RuinGraderEntity owner, LivingEntity victim) {
        GraderDamage current = ACTIVE.get();
        return current != null && current.owner == owner && current.victim == victim;
    }

    GraderDamage(RuinGraderEntity owner, LivingEntity victim, Hit hit) {
        super((hit.magic ? owner.damageSources().indirectMagic(owner,owner)
                        : owner.damageSources().mobAttack(owner)).typeHolder(), owner, owner,
                hit.side == 0 ? null : victim.position().add(0,victim.getBbHeight()*.5,0)
                        .add(Vec3.directionFromRotation(0,victim.getYRot()).scale(2*hit.side)));
        this.owner=owner;
        this.victim=victim;
        this.hit=hit;
        this.serial=owner.combat.serial;
    }

    boolean apply() {
        GraderDamage previous = ACTIVE.get();
        ACTIVE.set(this);
        int invulnerability = victim.invulnerableTime;
        boolean beam = hit == Hit.LASER;
        boolean separate = hit==Hit.STAR || hit==Hit.BURST;
        boolean landed = false;
        try {
            if (beam || separate) victim.invulnerableTime=0;
            victim.hurt(this,hit.amount(victim.getMaxHealth()));
            landed = accepted != null && !accepted.isCanceled() && (hit.charge() || accepted.getAmount()>0)
                    && (damage == null || !damage.isCanceled());
            if (landed) owner.recordEncounterPlayer(victim);
            return landed;
        } finally {
            if (beam) victim.invulnerableTime = landed ? 0 : invulnerability;
            if (separate) victim.invulnerableTime = invulnerability;
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST,receiveCanceled=true)
    public static void hurt(LivingHurtEvent event) {
        if (event.getSource() instanceof GraderDamage attack && attack.victim == event.getEntity())
            attack.accepted = event;
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST,receiveCanceled=true)
    public static void damage(LivingDamageEvent event) {
        if (event.getSource() instanceof GraderDamage attack && attack.victim == event.getEntity())
            attack.damage = event;
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void knockback(LivingKnockBackEvent event) {
        GraderDamage attack = ACTIVE.get();
        if (attack != null && event.getEntity() == attack.victim &&
                (attack.hit == Hit.LASER || attack.hit.charge() || attack.hit == Hit.BLAST
                        || attack.hit==Hit.STAR || attack.hit==Hit.BURST)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void guard(PerfectGuardEvent event) {
        if (event.getSource() instanceof GraderDamage attack && attack.victim == event.getPlayer()
                && (attack.hit == Hit.STOMP || attack.hit == Hit.CLAP || attack.hit == Hit.PUNCH
                    || attack.hit==Hit.DASH_START || attack.hit==Hit.SWEEP || attack.hit==Hit.CRASH))
            attack.owner.combat.guarded(attack.serial);
    }
}
