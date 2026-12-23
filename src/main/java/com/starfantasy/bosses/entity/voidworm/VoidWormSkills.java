package com.starfantasy.bosses.entity.voidworm;

public final class VoidWormSkills {
    public enum Skill { CORE_LASER, ASSAULT, LASER_WEB, WHITE_HOLE, CONTINUOUS_DIVE, WORMHOLE, WORMHOLE_CHARGE }
    public static final boolean WEB_DEMO = false, ASSAULT_DEMO = false, WHITE_HOLE_DEMO = false, DIVE_DEMO = false, CORE_LASER_DEMO = false, WORMHOLE_DEMO = false, WORMHOLE_CHARGE_DEMO = false;
    public static Skill selected(Skill scheduled){return WORMHOLE_CHARGE_DEMO?Skill.WORMHOLE_CHARGE:WORMHOLE_DEMO?Skill.WORMHOLE:CORE_LASER_DEMO?Skill.CORE_LASER:DIVE_DEMO?Skill.CONTINUOUS_DIVE:WHITE_HOLE_DEMO?Skill.WHITE_HOLE:ASSAULT_DEMO?Skill.ASSAULT:WEB_DEMO?Skill.LASER_WEB:scheduled;}
    public static final int ROAM_TICKS = 100;
    public static final int ROAM_BEFORE_LASER_TICKS = 100;
    public static int roamTicks(Skill next) { return ROAM_TICKS; }
    public record Step(Skill skill,int roamTicks) {}
    private static final Step[][] POOLS={
        {new Step(Skill.ASSAULT,100),new Step(Skill.LASER_WEB,100),new Step(Skill.CONTINUOUS_DIVE,100)},
        {new Step(Skill.ASSAULT,100),new Step(Skill.CORE_LASER,100),new Step(Skill.CONTINUOUS_DIVE,100),new Step(Skill.LASER_WEB,100)},
        {new Step(Skill.ASSAULT,100),new Step(Skill.WHITE_HOLE,0),new Step(Skill.CONTINUOUS_DIVE,100),new Step(Skill.LASER_WEB,0),new Step(Skill.CORE_LASER,100)}
    };
    private static final Step[] HOPE_POOL={
        new Step(Skill.ASSAULT,0),new Step(Skill.WHITE_HOLE,0),new Step(Skill.CONTINUOUS_DIVE,0),
        new Step(Skill.LASER_WEB,0),new Step(Skill.CORE_LASER,0)
    };
    public static Step hopeStep(int index){return HOPE_POOL[Math.floorMod(index,HOPE_POOL.length)];}
    public static int followingHope(int index){return Math.floorMod(index+1,HOPE_POOL.length);}
    public static Step step(int phase,int index) {
        Step[] pool=POOLS[Math.max(1,Math.min(3,phase))-1];
        return pool[Math.floorMod(index,pool.length)];
    }
    public static int following(int phase,int index) {
        return Math.floorMod(index+1,POOLS[Math.max(1,Math.min(3,phase))-1].length);
    }
    private VoidWormSkills() {}
}
