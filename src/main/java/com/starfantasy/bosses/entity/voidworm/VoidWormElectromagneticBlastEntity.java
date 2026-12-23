package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormElectromagneticBlastEntity extends Entity {
    public static final int EXPAND_TICKS=10, FADE_TICKS=10, DURATION=20, SHAKE_TICKS=40;
    public static final float RADIUS=90;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormElectromagneticBlastEntity.class,EntityDataSerializers.LONG);
    private final Set<UUID> hit=new HashSet<>();
    private VoidWormEntity owner;
    private boolean announced;
    public VoidWormElectromagneticBlastEntity(EntityType<? extends VoidWormElectromagneticBlastEntity> type,Level level){
        super(type,level);noPhysics=true;setNoGravity(true);
    }
    public VoidWormElectromagneticBlastEntity(ServerLevel level,VoidWormEntity owner,Vec3 at){
        this(StarFantasyBossEntityRegistry.VOID_WORM_ELECTROMAGNETIC_BLAST.get(),level);
        this.owner=owner;setPos(at);entityData.set(START,level.getGameTime());
    }
    @Override protected void defineSynchedData(){entityData.define(START,0L);}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public static float radiusAt(float age){return RADIUS*Mth.clamp(age/EXPAND_TICKS,0,1);}
    public static float fadeAt(float age){return 1-Mth.clamp((age-EXPAND_TICKS)/FADE_TICKS,0,1);}
    public float radius(float partial){return radiusAt(age(partial));}
    public float fade(float partial){return fadeAt(age(partial));}
    VoidWormEntity owner(){return owner;}
    DamageSource executionSource() {
        return new DamageSource(StarFantasyTrueKillHelper.source(level()).typeHolder(),this,owner) {
            @Override public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatableWithFallback("death.attack.starfantasy_bosses.void_worm_devour",
                        "%1$s被%2$s吞噬了",victim.getDisplayName(),owner.getDisplayName());
            }
        };
    }
    public void announce(){
        if(announced||!(level() instanceof ServerLevel level))return;
        announced=true;VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_SHOT_END.get(),VoidWormWhiteHoleSkill.BLAST_SOUND_VOLUME);
        for(var player:level.players())StarFantasyLibraryNetwork.sendShake(player,SHAKE_TICKS,1F);
    }
    @Override public void tick(){
        super.tick();if(level().isClientSide)return;
        float age=age(0);
        if(age>=DURATION){discard();return;}
        if(age<=0||age>EXPAND_TICKS)return;
        double radius=radiusAt(age);
        if(owner==null)return;
        DamageSource source=executionSource();
        for(LivingEntity target:level().getEntitiesOfClass(LivingEntity.class,new AABB(position(),position()).inflate(radius),
                e->VoidWormCoreLaserEntity.eligible(e)&&!hit.contains(e.getUUID()))){
            AABB box=target.getBoundingBox();
            Vec3 nearest=new Vec3(Mth.clamp(getX(),box.minX,box.maxX),Mth.clamp(getY(),box.minY,box.maxY),Mth.clamp(getZ(),box.minZ,box.maxZ));
            if(nearest.distanceToSqr(position())>radius*radius)continue;
            hit.add(target.getUUID());
            if(target instanceof ServerPlayer player)StarFantasyTrueKillHelper.trueKillPlayerWithSource(player,Float.MAX_VALUE,source);
            else target.kill();
        }
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override public AABB getBoundingBoxForCulling(){return new AABB(position(),position()).inflate(RADIUS+2);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
