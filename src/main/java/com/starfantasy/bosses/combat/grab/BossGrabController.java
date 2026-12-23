package com.starfantasy.bosses.combat.grab;

import com.starfantasy.bosses.entity.control.BossGrabAnchorEntity;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BossGrabController {
    private BossGrabAnchorEntity anchor;

    public boolean start(Level level, Entity target, Vec3 position, int lifetimeTicks) {
        this.release(target);
        if (!(level instanceof ServerLevel serverLevel) || target == null || !target.isAlive()) {
            return false;
        }

        BossGrabAnchorEntity newAnchor = new BossGrabAnchorEntity(level, position, target, lifetimeTicks);
        if (!serverLevel.addFreshEntity(newAnchor)) {
            return false;
        }

        this.anchor = newAnchor;
        this.moveTo(position, target);
        if (!this.ensureRiding(target)) {
            this.release(target);
            return false;
        }
        return true;
    }

    public boolean isActive() {
        return this.anchor != null && this.anchor.isAlive();
    }

    public BossGrabAnchorEntity anchor() {
        return this.anchor;
    }

    public boolean ensureRiding(Entity target) {
        if (!this.isActive() || target == null || !target.isAlive()) {
            return false;
        }
        target.setShiftKeyDown(false);
        if (target.getVehicle() == this.anchor) {
            this.holdTarget(target);
            return true;
        }
        boolean mounted = target.startRiding(this.anchor, true);
        this.holdTarget(target);
        return mounted || target.getVehicle() == this.anchor;
    }

    public void moveTo(Vec3 position, Entity target) {
        if (this.isActive()) {
            this.anchor.moveAnchorTo(position);
        }
        if (target != null) {
            this.holdTarget(target);
        }
    }

    public void release(Entity target) {
        if (this.anchor != null) {
            if (this.anchor.isAlive()) {
                this.anchor.releaseAndDiscard();
            }
            this.anchor = null;
        }
        if (target != null && target.getVehicle() instanceof BossGrabAnchorEntity anchorEntity) {
            anchorEntity.releaseAndDiscard();
        }
    }

    private void holdTarget(Entity target) {
        target.setShiftKeyDown(false);
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;
        if (target instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        } else if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(target, new ClientboundSetEntityMotionPacket(target));
        }
    }
}
