package com.starfantasy.bosses.entity.ruingrader;

import com.starfantasy.bosses.network.GraderPullMessage;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.network.ClearWarningParticlesMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.vfx.GroundSurfaceLocator;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import static com.starfantasy.bosses.entity.ruingrader.GraderPose.flat;

public final class GraderEnergy {
    public static final double BURST_RADIUS=2.2, STAR_RADIUS=1;
    public static final int PULL_TICKS=5, INNER_RADIUS=10;
    public static final int RISE=20, ARROWS=10, INTERVAL=2, FIRST_SHOT=20, SPREAD=8, WARNING=12;
    public static final int FLIGHT=SPREAD+WARNING;
    public static final int ROUND=FIRST_SHOT+ARROWS*INTERVAL+20, SHRINK=RISE+2*ROUND, END=SHRINK+10;

    private static int indexAt(int phase,int offset) {
        int dt=phase-FIRST_SHOT-offset;
        return dt>=0 && dt<ARROWS*INTERVAL && dt%INTERVAL==0 ? dt/INTERVAL : -1;
    }
    private final RuinGraderEntity boss;
    private final List<Ball> balls=new ArrayList<>();

    GraderEnergy(RuinGraderEntity boss) { this.boss=boss; }
    private ServerLevel level() { return (ServerLevel)boss.level(); }
    static void put(CompoundTag tag,String key,Vec3 p) {
        tag.putDouble(key+"X",p.x);
        tag.putDouble(key+"Y",p.y);
        tag.putDouble(key+"Z",p.z);
    }
    public static Vec3 point(CompoundTag tag,String key) {
        return new Vec3(tag.getDouble(key+"X"),tag.getDouble(key+"Y"),tag.getDouble(key+"Z"));
    }
    public static Vec3 position(Vec3 from,double age) {
        double u=Mth.clamp(age/RISE,0,1);
        return from.add(0,5*u*(2-u),0);
    }
    static Vec3 pullStep(Vec3 from,Vec3 center,int ticksLeft) {
        Vec3 delta=flat(center.subtract(from));
        double distance=delta.length();
        if (distance<=INNER_RADIUS || ticksLeft<=0) return Vec3.ZERO;
        return delta.scale((distance-INNER_RADIUS)/(ticksLeft*distance));
    }
    private void teleportMob(LivingEntity victim,Vec3 origin) {
        Vec3 radial=flat(victim.position().subtract(origin)).normalize().scale(INNER_RADIUS);
        for (int i=0;i<16;i++) {
            int offset=(i%2==0 ? -i : i+1)/2;
            Vec3 at=origin.add(radial.yRot(offset*Mth.PI/8));
            Vec3 floor=GroundSurfaceLocator.find(level(),victim,at.x,at.z,at.y-4,at.y+2);
            if (floor!=null) at=floor;
            var box=victim.getBoundingBox().move(at.subtract(victim.position()));
            if (!level().getWorldBorder().isWithinBounds(box) || !level().noCollision(victim,box)) continue;
            victim.teleportTo(at.x,at.y,at.z);
            victim.setDeltaMovement(0,victim.getDeltaMovement().y,0);
            victim.fallDistance=0;
            return;
        }
    }
    private final class Ball {
        final Vec3 from, center;
        final Marker warnings=new Marker(EntityType.MARKER,level());
        UUID pulledPlayer;
        final Vec3[] locks=new Vec3[ARROWS];
        Vec3 lastTarget;
        int age;

        Ball(Vec3 from,Vec3 target) {
            this.from=from;
            center=position(from,RISE);
            lastTarget=target;
            warnings.setPos(center);
        }
        void select(LivingEntity main) {
            pulledPlayer=null;
            java.util.Arrays.fill(locks,null);
            Vec3 origin=boss.position();
            if (main==null || main.level()!=level() || !boss.combat.eligible(main)
                    || main.position().subtract(origin).horizontalDistanceSqr()<=INNER_RADIUS*INNER_RADIUS) return;
            if (main instanceof ServerPlayer player) pulledPlayer=player.getUUID();
            else teleportMob(main,origin);
        }
        void pull(LivingEntity main,int phase) {
            if (!(main instanceof ServerPlayer player) || !player.getUUID().equals(pulledPlayer)
                    || player.level()!=level() || !boss.combat.eligible(player)) {
                pulledPlayer=null;
                return;
            }
            Vec3 before=player.position();
            Vec3 step=pullStep(before,boss.position(),PULL_TICKS-phase);
            if (step.lengthSqr()==0) {
                pulledPlayer=null;
                return;
            }
            player.move(MoverType.SELF,step);
            player.setDeltaMovement(0,player.getDeltaMovement().y,0);
            player.hurtMarked=player.hasImpulse=true;
            if (player.connection!=null && !(player instanceof net.minecraftforge.common.util.FakePlayer)) {
                player.connection.teleport(player.getX(),player.getY(),player.getZ(),player.getYRot(),player.getXRot(),
                        java.util.Set.of(RelativeMovement.Y_ROT,RelativeMovement.X_ROT));
                GraderPullMessage.send(player,before);
            }
        }
        boolean advance() {
            ++age;
            if (age<RISE || age>=SHRINK) return false;
            int phase=(age-RISE)%ROUND;
            if (age==RISE+FIRST_SHOT)
                boss.playAt(center,StarFantasyBossSoundRegistry.GRADER_ENERGYBALL_SHOOT.get(),RuinGraderEntity.SOUND_VOLUME);
            LivingEntity target=boss.getTarget();
            boolean pulling=pulledPlayer!=null;
            if (phase==0) select(target);
            if (phase<PULL_TICKS && pulledPlayer!=null) pull(target,phase);
            if (phase==PULL_TICKS) pulledPlayer=null;
            if (target!=null && target.isAlive()) lastTarget=target.position();
            int lock=indexAt(phase,SPREAD),hit=indexAt(phase,FLIGHT);
            if (lock>=0) {
                Vec3 end=GroundSurfaceLocator.below(boss,lastTarget);
                locks[lock]=end;
                StarFantasyVfx.groundWarningCircleOwnedStatic(warnings,end,WARNING,STAR_RADIUS,WarningColor.RED);
            }
            if (hit>=0) {
                Vec3 end=locks[hit];
                if (end!=null) {
                    boss.playAt(end,SoundEvents.GENERIC_EXPLODE,1.0F);
                    StarFantasyVfx.swordExplosion(boss,end.add(0,.07,0),STAR_RADIUS*1.5);
                    explode(boss,end,STAR_RADIUS,GraderDamage.Hit.STAR);
                }
            }
            return phase==0 || pulling!=(pulledPlayer!=null) || lock>=0;
        }
        CompoundTag data(boolean saving) {
            CompoundTag tag=new CompoundTag();
            put(tag,"Origin",from);
            tag.putLong("Start",level().getGameTime()-age);
            if (saving) {
                tag.putInt("Age",age);
                put(tag,"Target",lastTarget);
            }
            for (int i=0;i<ARROWS && locks[i]!=null;i++) put(tag,"L"+i,locks[i]);
            if (pulledPlayer!=null) {
                if (saving) tag.putUUID("PulledPlayer",pulledPlayer);
                else if (boss.getTarget() instanceof ServerPlayer player && pulledPlayer.equals(player.getUUID()))
                    tag.putInt("PullId",player.getId());
            }
            return tag;
        }
    }
    void launch(Vec3 from,Vec3 target) {
        balls.add(new Ball(from,target));
        sync();
    }
    void tick() {
        if (balls.isEmpty()) return;
        boolean changed=false;
        for (Ball ball:List.copyOf(balls)) {
            if (!boss.isAlive() || boss.isRemoved()) break;
            changed|=ball.advance();
            if (ball.age>=END) {
                balls.remove(ball);
                changed=true;
            }
        }
        if (changed) sync();
    }
    static void explode(RuinGraderEntity boss,Vec3 p,double radius,GraderDamage.Hit hit) {
        for (var victim:boss.level().getEntitiesOfClass(LivingEntity.class,new AABB(p,p).inflate(radius),boss.combat::eligible)) {
            if (!boss.isAlive() || boss.isRemoved()) return;
            if (victim.getBoundingBox().distanceToSqr(p)<=radius*radius)
                new GraderDamage(boss,victim,hit).apply();
        }
    }
    private ListTag data(boolean saving) {
        ListTag list=new ListTag();
        for (Ball b:balls) list.add(b.data(saving));
        return list;
    }
    void sync() {
        CompoundTag snapshot=new CompoundTag();
        if (!balls.isEmpty()) snapshot.put("Balls",data(false));
        boss.energyVisuals(snapshot);
    }
    void untrack() {
        for (Ball b:balls) {
            var message=new ClearWarningParticlesMessage(b.warnings.getId(),b.center,0);
            for (ServerPlayer player:level().players())
                StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),message);
        }
    }
    void retrack() {
        sync();
        for (Ball b:balls) {
            if (b.age<RISE || b.age>=SHRINK) continue;
            int phase=(b.age-RISE)%ROUND;
            for (int i=0;i<ARROWS;i++) {
                int remaining=FIRST_SHOT+i*INTERVAL+FLIGHT-phase;
                if (remaining>0 && remaining<=WARNING && b.locks[i]!=null)
                    StarFantasyVfx.groundWarningCircleOwnedStatic(b.warnings,b.locks[i],remaining,STAR_RADIUS,WarningColor.RED);
            }
        }
    }
    void clear() {
        untrack();
        balls.clear();
        sync();
    }
    void save(CompoundTag tag) {
        if (!balls.isEmpty()) tag.put("GraderBalls",data(true));
    }
    void load(CompoundTag tag) {
        clear();
        for (Tag raw:tag.getList("GraderBalls",Tag.TAG_COMPOUND)) {
            CompoundTag saved=(CompoundTag)raw;
            Ball ball=new Ball(point(saved,"Origin"),point(saved,"Target"));
            ball.age=Mth.clamp(saved.getInt("Age"),0,END-1);
            for (int i=0;i<ARROWS && saved.contains("L"+i+"X");i++) ball.locks[i]=point(saved,"L"+i);
            if (saved.hasUUID("PulledPlayer")) ball.pulledPlayer=saved.getUUID("PulledPlayer");
            balls.add(ball);
        }
        if (boss.isAddedToWorld()) retrack();
        else sync();
    }
}
