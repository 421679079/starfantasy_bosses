package com.starfantasy.bosses.client.ruingrader;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.ruingrader.GraderMove;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import static com.starfantasy.bosses.entity.ruingrader.GraderMove.*;
import static com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class GraderSounds {
    private static final WeakHashMap<RuinGraderEntity,GraderSounds> STATES=new WeakHashMap<>();
    private GraderMove previous;
    private RuinGraderEntity.State state;
    private Vec3 position;
    private int lastAge=-1, lastPhase=-1, walking;

    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof RuinGraderEntity boss) || !boss.level().isClientSide) return;
        if (boss.isRemoved() || !boss.isAlive() || boss.isSilent()) {
            STATES.remove(boss);
            return;
        }
        STATES.computeIfAbsent(boss,b -> new GraderSounds()).update(boss);
    }

    private static void play(RuinGraderEntity boss,RegistryObject<SoundEvent> cue) {
        Minecraft.getInstance().getSoundManager().play(new MovingSound(boss,cue));
    }

    private static RegistryObject<SoundEvent> phaseCue(GraderMove move,int phase) {
        if (phase==0) return switch (move) {
            case ARM -> GRADER_COMBO_ARM;
            case LEG -> GRADER_COMBO_LEG;
            case SWIPE -> GRADER_COMBO_SWIPE;
            case STOMP -> GRADER_COMBO_STOMP;
            case BROKEN -> GRADER_BROKEN_START;
            case SPIN -> GRADER_SPIN_START;
            case DASH -> GRADER_DASH_START;
            case LASER, PUNISH, DESTROY_LASER -> GRADER_LASER_START;
            case ENERGY -> GRADER_COMBO_ENERGYBALL;
            case DESTROY_DASH -> GRADER_DESTROY_DASH_START;
            case DESTROY_MOVE -> GRADER_DESTROY_MOVE_START;
            case DESTROY_MOVEATK -> GRADER_DESTROY_MOVEATK_START;
            case DESTROY_ENHANCE -> GRADER_DESTROY_ENHANCE_START;
            default -> null;
        };
        boolean loop=move.isLoop(phase);
        return switch (move) {
            case BROKEN -> loop ? null : GRADER_BROKEN_END;
            case SPIN -> loop ? GRADER_SPIN_LOOP : GRADER_SPIN_END;
            case DASH -> loop ? null : GRADER_DASH_END;
            case DESTROY_DASH -> loop ? null : GRADER_DESTROY_DASH_END;
            case DESTROY_MOVE -> loop ? null : GRADER_DESTROY_MOVE_END;
            case DESTROY_MOVEATK -> loop ? GRADER_DESTROY_MOVEATK_LOOP : GRADER_DESTROY_MOVEATK_END;
            case DESTROY_ENHANCE -> loop ? GRADER_DESTROY_ENHANCE_LOOP : GRADER_DESTROY_ENHANCE_END;
            default -> null;
        };
    }

    private void update(RuinGraderEntity boss) {
        var move=boss.move();
        int age=boss.moveAge();
        boolean entering=previous!=move;
        if (entering) lastAge=-1;
        else age=Math.max(age,lastAge);
        int phase=move.phaseStart(age,boss.dashStop());
        if (entering || phase!=lastPhase) {
            var cue=phaseCue(move,phase);
            if (cue!=null && (!entering || age-phase<=4 || cue==GRADER_SPIN_LOOP)) play(boss,cue);
        }
        if (boss.state()==RuinGraderEntity.State.WAKING && state!=boss.state() && boss.stateAge()<=4)
            play(boss,GRADER_BROKEN_END);
        int beamStart=move==SWIPE?54:59;
        if (lastAge<beamStart && firing(move,age)) play(boss,GRADER_LASER_LOOP);
        boolean moved=position!=null && boss.position().subtract(position).horizontalDistanceSqr()>.00001;
        if (move.dash() && moved && age<boss.dashStop() && age>=move.dashStart()) {
            for (int contact : move==DASH ? DASH_STEPS : RUSH_STEPS)
                if (lastAge<contact && age>=contact && age-contact<=1) play(boss,GRADER_STEP);
        }
        if (move==IDLE && moved && (boss.state()==RuinGraderEntity.State.RETURNING
                || boss.state()==RuinGraderEntity.State.ACTIVE)) {
            if (walking++%17==0) play(boss,GRADER_STEP);
        } else walking=0;
        previous=move;
        lastPhase=phase;
        lastAge=age;
        state=boss.state();
        position=boss.position();
    }
    private static final int[] DASH_STEPS={42,51,62,71,83,92};
    private static final int[] RUSH_STEPS={86,93,102,109,119,126,135,142};

    private static boolean firing(GraderMove move,int age) {
        return move.tracking() && age>=59 && age<159 || move==SWIPE && age>=54 && age<85;
    }

    private static final class MovingSound extends AbstractTickableSoundInstance {
        final RuinGraderEntity owner;
        final GraderMove cast;
        final RegistryObject<SoundEvent> cue;

        MovingSound(RuinGraderEntity boss, RegistryObject<SoundEvent> cue) {
            super(cue.get(),SoundSource.HOSTILE,RandomSource.create());
            this.owner=boss;
            this.cast=boss.move();
            this.cue=cue;
            volume=RuinGraderEntity.SOUND_VOLUME;
            pitch=cue==GRADER_STEP ? boss.nextStepPitch() : 1F;
            relative=false;
            attenuation=Attenuation.LINEAR;
            looping=cue==GRADER_SPIN_LOOP || cue==GRADER_LASER_LOOP;
            follow();
        }

        private void follow() {
            x=owner.getX();
            y=owner.getY()+(cue==GRADER_STEP?.15:owner.getBbHeight()*.5);
            z=owner.getZ();
        }

        @Override public void tick() {
            GraderMove move=owner.move();
            int age=owner.moveAge();
            if (owner.isRemoved() || !owner.isAlive() || owner.isSilent()
                    || owner.level()!=Minecraft.getInstance().level || move==HIT
                    || move==BROKEN && cast!=BROKEN
                    || cast!=move && move!=IDLE && cast!=IDLE
                    || cue==GRADER_SPIN_LOOP && (move!=SPIN || age<45 || age>=146)
                    || cue==GRADER_LASER_LOOP && (move!=cast || !firing(move,age))) {
                stop();
                return;
            }
            follow();
        }
    }
}
