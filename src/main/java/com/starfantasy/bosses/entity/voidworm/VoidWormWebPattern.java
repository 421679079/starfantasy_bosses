package com.starfantasy.bosses.entity.voidworm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VoidWormWebPattern {
    public static final int WAVES=3, HIDDEN_TICKS=20, ROUND_GAP_TICKS=10, GROUP_DELAY_TICKS=5;
    public static final int LAYERS = 10;
    public static final double HORIZONTAL_SPACING = 4, VERTICAL_SPACING = 2;
    public static final double LENGTH = VoidWormWebSkill.RADIUS * 2, HIT_RADIUS = .3;
    public static final int LINES = (int)Math.ceil(LENGTH / HORIZONTAL_SPACING) + 1;
    public static final double PHASE_THREE_SPACING=8, MAX_SHIFT=4;
    public static final double PHASE_THREE_LENGTH=LENGTH+2*Math.ceil(Math.sqrt(2)*MAX_SHIFT);
    public static final int PHASE_THREE_LINES=(int)Math.ceil(PHASE_THREE_LENGTH/PHASE_THREE_SPACING)+1;
    private static final float[] YAW = {0,-45,45};
    private static final List<List<Beam>> BEAMS = List.of(build(0),build(1),build(2));
    private static final List<List<Beam>> PHASE_TWO = List.of(BEAMS.get(2),buildGrid(),BEAMS.get(0));

    public static float yaw(int wave) { return YAW[wave]; }
    public static int burstTick(int warningTicks) { return warningTicks+HIDDEN_TICKS; }
    public static int waveInterval(int phase,int warningTicks) { return burstTick(warningTicks)+(groupCount(phase)-1)*GROUP_DELAY_TICKS+ROUND_GAP_TICKS; }
    public static int groupCount(int phase) { return phase==3?3:1; }
    public static int groupStart(int phase,int warningTicks,int wave,int group) { return wave*waveInterval(phase,warningTicks)+group*GROUP_DELAY_TICKS; }
    public static float groupAge(float age,int phase,int warningTicks,int wave,int group) { return age-groupStart(phase,warningTicks,wave,group); }
    public static int closeTick(int phase,int warningTicks) { return groupStart(phase,warningTicks,WAVES-1,groupCount(phase)-1)+burstTick(warningTicks); }
    public static boolean warningVisible(float age,int warningTicks) { return age>=0&&age<warningTicks; }
    public static boolean burstVisible(float age,int warningTicks) { return age>=burstTick(warningTicks)&&age<burstTick(warningTicks)+16; }
    public static List<Beam> beams(int wave) { return BEAMS.get(wave); }
    public static List<Beam> beams(int phase,int wave) { return phase==2?PHASE_TWO.get(wave):beams(wave); }

    private static List<Beam> build(int wave) {
        var beams = new ArrayList<Beam>();
        addFan(beams,YAW[wave],Vec3.ZERO);
        addParallel(beams,YAW[wave]+90);
        return List.copyOf(beams);
    }
    private static void addFan(List<Beam> beams,float axis,Vec3 shift) {
        Vec3 fanCenter = shift.add(0,VoidWormWebEntity.FAN_BASE_Y_OFFSET,0);
        for(int pitch=0;pitch<VoidWormWebEntity.FAN_PITCH_STEPS;pitch++) {
            double angle=Math.toRadians(pitch*VoidWormWebEntity.FAN_PITCH_STEP_DEGREES);
            for(int line=0;line<VoidWormWebEntity.FAN_LINE_COUNT;line++) {
                float yaw=axis+(float)((line-(VoidWormWebEntity.FAN_LINE_COUNT-1)*.5)*VoidWormWebEntity.FAN_ANGLE_STEP_DEGREES);
                Vec3 horizontal=VoidWormWebEntity.horizontalForward(yaw);
                beams.add(new Beam(fanCenter,new Vec3(horizontal.x*Math.cos(angle),Math.sin(angle),horizontal.z*Math.cos(angle)),VoidWormWebEntity.FAN_LENGTH));
            }
        }
    }
    private static List<Beam> buildGrid() {
        var beams=new ArrayList<Beam>();
        addParallel(beams,0);addParallel(beams,90);
        return List.copyOf(beams);
    }
    private static void addParallel(List<Beam> beams,float yaw) {
        addParallel(beams,yaw,Vec3.ZERO,LINES,HORIZONTAL_SPACING,LENGTH);
    }
    private static void addParallel(List<Beam> beams,float yaw,Vec3 shift,int lines,double spacing,double length) {
        Vec3 forward=VoidWormWebEntity.horizontalForward(yaw),right=VoidWormWebEntity.horizontalRight(forward);
        for(int layer=0;layer<LAYERS;layer++)for(int line=0;line<lines;line++) {
            double offset=(line-(lines-1)*.5)*spacing;
            beams.add(new Beam(shift.add(right.scale(offset)).add(0,VoidWormWebEntity.BASE_Y_OFFSET+layer*VERTICAL_SPACING,0),forward,length));
        }
    }

    public static List<List<Group>> phaseThree(long seed) {
        var random=new Random(seed);
        var rounds=new ArrayList<List<Group>>();
        for(int wave=0;wave<WAVES;wave++) {
            var first=new ArrayList<Beam>();
            addFan(first,0,shift(random));
            addParallel(first,90,shift(random),PHASE_THREE_LINES,PHASE_THREE_SPACING,PHASE_THREE_LENGTH);
            rounds.add(List.of(new Group(List.copyOf(first),List.of()),
                    shiftedGrid(45,shift(random),true),shiftedGrid(0,shift(random),false)));
        }
        return List.copyOf(rounds);
    }
    private static Vec3 shift(Random random) {
        return new Vec3((random.nextDouble()*2-1)*MAX_SHIFT,0,(random.nextDouble()*2-1)*MAX_SHIFT);
    }
    private static Group shiftedGrid(float yaw,Vec3 shift,boolean columns) {
        var damage=new ArrayList<Beam>();var decoration=new ArrayList<Beam>();
        addParallel(damage,yaw,shift,PHASE_THREE_LINES,PHASE_THREE_SPACING,PHASE_THREE_LENGTH);
        addParallel(damage,yaw+90,shift,PHASE_THREE_LINES,PHASE_THREE_SPACING,PHASE_THREE_LENGTH);
        if(columns) {
            Vec3 forward=VoidWormWebEntity.horizontalForward(yaw),right=VoidWormWebEntity.horizontalRight(forward);
            double height=LAYERS*VERTICAL_SPACING;
            for(int a=0;a<PHASE_THREE_LINES;a++)for(int b=0;b<PHASE_THREE_LINES;b++) {
                double x=(a-(PHASE_THREE_LINES-1)*.5)*PHASE_THREE_SPACING;
                double z=(b-(PHASE_THREE_LINES-1)*.5)*PHASE_THREE_SPACING;
                decoration.add(new Beam(shift.add(forward.scale(x)).add(right.scale(z)).add(0,height*.5,0),new Vec3(0,1,0),height));
            }
        }
        return new Group(List.copyOf(damage),List.copyOf(decoration));
    }

    public static boolean hits(AABB worldBox,Vec3 anchor,int wave) {
        return hits(worldBox,anchor,1,wave);
    }
    public static boolean hits(AABB worldBox,Vec3 anchor,int phase,int wave) {
        return hits(worldBox,anchor,beams(phase,wave));
    }
    public static boolean hits(AABB worldBox,Vec3 anchor,List<Beam> beams) {
        AABB box=worldBox.move(anchor.scale(-1)).inflate(HIT_RADIUS);
        for(Beam beam:beams) {
            Vec3 half=beam.direction.scale(beam.length*.5),start=beam.center.subtract(half),end=beam.center.add(half);
            if(box.contains(start)||box.contains(end)||box.clip(start,end).isPresent())return true;
        }
        return false;
    }
    public record Beam(Vec3 center,Vec3 direction,double length) {}
    public record Group(List<Beam> damage,List<Beam> decoration) {}
    private VoidWormWebPattern() {}
}
