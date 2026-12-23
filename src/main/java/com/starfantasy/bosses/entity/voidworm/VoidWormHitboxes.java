package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VoidWormHitboxes {
    private static final AABB HEAD = new AABB(-16, -14, -24, 16, 32, 28);
    private static final AABB BODY = new AABB(-20, -11.375, -15.104, 20, 14.125, 14.897);
    private static final AABB TAIL = new AABB(-22.6, -8.75, -68.903, 22.6, 13.707, 5);

    public static AABB box(VoidWormEntity part) {
        return box(part,false);
    }
    static AABB chargeEnvelope(VoidWormEntity part) { return box(part,true); }
    private static AABB box(VoidWormEntity part,boolean includeHidden) {
        if (!includeHidden&&!part.emerged()) return new AABB(part.position(), part.position());
        if (part.isCoreSegment()) {
            VoidWormEntity anchor = part.coreAnchor();
            if (anchor != null && anchor.coreScale(0) > 0.95F) {
                if (part.isCoreCenter()) {
                    double radius = VoidWormCoreLayout.RADIUS * anchor.coreScale(0);
                    return new AABB(part.position(), part.position()).inflate(
                            VoidWormTuning.NODE_HITBOX_WIDTH / 2, radius, VoidWormTuning.NODE_HITBOX_LENGTH / 2);
                }
                return new AABB(part.position(), part.position());
            }
        }
        AABB local = part.isHead() ? HEAD : part.isTail() ? TAIL : BODY;
        Vec3 center = local.getCenter();
        double halfWidth = VoidWormTuning.NODE_HITBOX_WIDTH * 8 / VoidWormTuning.MODEL_SCALE;
        double halfLength = VoidWormTuning.NODE_HITBOX_LENGTH * 8 / VoidWormTuning.MODEL_SCALE;
        local = new AABB(center.x-halfWidth,local.minY,center.z-halfLength,
                center.x+halfWidth,local.maxY,center.z+halfLength);
        AABB result = null;
        for (int i = 0; i < 8; i++) {
            Vec3 corner = new Vec3((i & 1) == 0 ? local.minX : local.maxX,
                    (i & 2) == 0 ? local.minY : local.maxY, (i & 4) == 0 ? local.minZ : local.maxZ)
                    .scale(VoidWormTuning.MODEL_SCALE / 16.0)
                    .xRot((float)Math.toRadians(part.getXRot())).yRot((float)-Math.toRadians(part.getYRot()))
                    .add(part.position());
            result = result == null ? new AABB(corner, corner) : result.minmax(new AABB(corner, corner));
        }
        return result;
    }
    private VoidWormHitboxes() {}
}
