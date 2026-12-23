package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.bosses.config.DeniaConfig;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaFinalArtCoreEntity extends Monster {
    private UUID ownerUuid;
    private int attackInstanceId;
    private boolean ownerNotified;

    public DeniaFinalArtCoreEntity(EntityType<? extends DeniaFinalArtCoreEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        super.setNoAi(true);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DeniaConfig.finalArtCoreHealth())
                .add(Attributes.ARMOR, DeniaConfig.armor())
                .add(Attributes.ARMOR_TOUGHNESS, DeniaConfig.armor())
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 0.0D);
    }

    @Override
    public void canUpdate(boolean value) {
        super.canUpdate(value || BossControl.protects(this));
    }

    @Override
    public void setNoAi(boolean noAi) {
        if (!BossControl.protects(this)) super.setNoAi(noAi);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    @Override
    public void setRemainingFireTicks(int remainingFireTicks) {
        super.setRemainingFireTicks(Math.min(remainingFireTicks, 0));
    }

    public static DeniaFinalArtCoreEntity spawn(ServerLevel level, DeniaEntity owner, Vec3 homePosition) {
        DeniaFinalArtCoreEntity core = new DeniaFinalArtCoreEntity(
                StarFantasyBossEntityRegistry.DENIA_FINAL_ART_CORE.get(), level);
        core.ownerUuid = owner.getUUID();
        core.attackInstanceId = owner.currentAttackInstanceId();
        core.getAttribute(Attributes.MAX_HEALTH).setBaseValue(DeniaConfig.finalArtCoreHealth());
        core.getAttribute(Attributes.ARMOR).setBaseValue(DeniaConfig.armor());
        core.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(DeniaConfig.armor());
        core.setHealth(core.getMaxHealth());
        core.setPos(homePosition.x, homePosition.y, homePosition.z);
        level.addFreshEntity(core);
        return core;
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        super.setNoAi(true);
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            Entity ownerEntity = this.ownerUuid == null ? null : serverLevel.getEntity(this.ownerUuid);
            if (!(ownerEntity instanceof DeniaEntity owner) || !owner.isAlive()
                    || owner.isAttackInstanceInterrupted(this.attackInstanceId)
                    || !owner.isComboFinalArtActive()) {
                this.discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (amount <= 0.0F || source == null || this.ownerCausedDamage(source)) {
            return false;
        }
        if (source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            double reduction = Mth.clamp(DeniaConfig.magicDamageReduction(), 0.0D, 1.0D);
            amount = (float) (amount * (1.0D - reduction));
        }
        return super.hurt(source, amount);
    }

    private boolean ownerCausedDamage(DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof DeniaEntity
                || (attacker != null && this.ownerUuid != null && this.ownerUuid.equals(attacker.getUUID()));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            this.notifyOwnerDestroyed();
        }
    }

    private void notifyOwnerDestroyed() {
        if (this.ownerNotified || this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.ownerNotified = true;
        Entity ownerEntity = level.getEntity(this.ownerUuid);
        if (ownerEntity instanceof DeniaEntity owner) {
            owner.onFinalArtCoreDestroyed(this);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.clearFire();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
