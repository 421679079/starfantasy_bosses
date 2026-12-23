package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class DeniaDevourEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(DeniaDevourEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(DeniaDevourEntity.class, EntityDataSerializers.FLOAT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID victim;
    private boolean appeared, rewarded, spawnedYaya;

    public DeniaDevourEntity(EntityType<? extends DeniaDevourEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static boolean eligible(ServerPlayer player) {
        if (player == null) return false;
        var advancement = player.server.getAdvancements().getAdvancement(StarFantasyBossesMod.id("come_home_often"));
        return advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    public static boolean start(DeniaEntity denia, ServerPlayer killer) {
        if (!(denia.level() instanceof ServerLevel level) || !eligible(killer)) return false;
        var scene = StarFantasyBossEntityRegistry.DENIA_DEVOUR.get().create(level);
        if (scene == null) return false;
        scene.setPos(denia.position());
        scene.victim = denia.getUUID();
        scene.entityData.set(START, level.getGameTime());
        scene.entityData.set(FACING, denia.getYRot());
        return level.addFreshEntity(scene);
    }

    @Override protected void defineSynchedData() { entityData.define(START, 0L); entityData.define(FACING, 0F); }
    public float age(float partial) { return Math.max(0, level().getGameTime() - entityData.get(START) + partial); }
    public float facing() { return entityData.get(FACING); }
    public Vec3 offset(double distance) { return DeniaDevourPath.orient(DeniaDevourPath.local(distance), facing()); }
    public Vec3 direction(double distance) { return DeniaDevourPath.orient(DeniaDevourPath.direction(distance), facing()); }
    public boolean rewarded() { return rewarded; }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        float age = age(0);
        Entity prey = victim == null ? null : level.getEntity(victim);
        if (!rewarded && prey instanceof DeniaEntity && !prey.isAlive()) {
            prey.setPos(position());
            prey.setDeltaMovement(Vec3.ZERO);
            prey.setNoGravity(true);
        }
        if (!appeared && age >= DeniaDevourPath.WAIT) {
            appeared = true;
            if (age < DeniaDevourPath.WAIT + 5) {
                Vec3 start = position().add(offset(0));
                level.playSound(null, start.x, start.y, start.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3F, 1F);
            }
        }
        if (!rewarded && age >= DeniaDevourPath.BITE_TICK) {
            rewarded = true;
            spawnAtLocation(new ItemStack(StarFantasyBossItemRegistry.VOID_MATTER_FRAGMENT.get()), .5F);
            if (prey instanceof DeniaEntity && !prey.isAlive()) prey.remove(RemovalReason.KILLED);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(this) > 128 * 128) continue;
                player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
                player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.starfantasy_bosses.denia.devoured").withStyle(ChatFormatting.RED)));
            }
        }
        if (!spawnedYaya && age >= DeniaDevourPath.WORM_END) {
            spawnedYaya = true;
            Vec3 exit = position().add(offset(DeniaDevourPath.LENGTH));
            YayaEntity.spawnWild(level, exit, facing());
        }
        if (age >= DeniaDevourPath.END) discard();
    }

    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(80); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256 * 256; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putLong("Start", entityData.get(START)); tag.putFloat("Facing", facing());
        if (victim != null) tag.putUUID("Victim", victim);
        tag.putBoolean("Appeared", appeared); tag.putBoolean("Rewarded", rewarded);
        tag.putBoolean("SpawnedYaya", spawnedYaya);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(START, tag.getLong("Start")); entityData.set(FACING, tag.getFloat("Facing"));
        victim = tag.hasUUID("Victim") ? tag.getUUID("Victim") : null;
        appeared = tag.getBoolean("Appeared"); rewarded = tag.getBoolean("Rewarded");
        spawnedYaya = tag.getBoolean("SpawnedYaya");
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "head", 0, state -> {
            state.setAnimation(RawAnimation.begin().thenLoop("animation.xudan.open_spin"));
            return PlayState.CONTINUE;
        }));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
