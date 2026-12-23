package com.starfantasy.bosses.entity.voidworm;

import java.util.*;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class VoidWormForceField {
    private final VoidWormCoreLaserEntity source;
    private final Set<UUID> admitted = new HashSet<>();
    private final Map<UUID, Vec3> previous = new HashMap<>();
    private final Map<UUID, Push> pushes = new HashMap<>();
    private boolean formed, finished;
    private record Push(Vec3 direction, long until) {}

    VoidWormForceField(VoidWormCoreLaserEntity source) { this.source = source; }
    public boolean contains(Vec3 point) { return point.distanceToSqr(source.fieldCenter()) <= VoidWormCoreLaser.FIELD_RADIUS * VoidWormCoreLaser.FIELD_RADIUS; }
    private void capture() {
        if (formed || !VoidWormCoreLaser.fieldActive(source.age(0))) return;
        formed = true;
        for (Player player : source.level().players())
            if (eligible(player) && contains(player.position())) admitted.add(player.getUUID());
    }
    private static boolean eligible(Player player) { return player.isAlive() && !player.isSpectator() && !player.isCreative(); }
    public boolean admitted(Player player) {
        capture();
        if (player.level() != source.level() || !eligible(player) || !contains(player.position())) admitted.remove(player.getUUID());
        return admitted.contains(player.getUUID());
    }
    public boolean allows(DamageSource damage) {
        if (!VoidWormCoreLaser.fieldActive(source.age(0))) return true;
        Entity attacker = responsibleOwner(damage.getEntity());
        if (attacker == null) attacker = responsibleOwner(damage.getDirectEntity());
        return attacker == null || attacker.level() == source.level() && contains(attacker.position());
    }
    private static Entity responsibleOwner(Entity entity) {
        Set<UUID> visited = new HashSet<>();
        for (int i = 0; entity != null && i < 8 && visited.add(entity.getUUID()); i++) {
            if (entity instanceof Projectile projectile) entity = projectile.getOwner();
            else if (entity instanceof OwnableEntity owned) entity = owned.getOwner();
            else return entity;
        }
        return null;
    }
    boolean finish() {
        if (finished) return false;
        finished = true; pushes.clear();
        return true;
    }
    void tick() {
        if (finished || !VoidWormCoreLaser.fieldActive(source.age(0))) return;
        capture();
        long now = source.level().getGameTime();
        Set<UUID> present = new HashSet<>();
        for (Player p : source.level().players()) {
            if (!(p instanceof ServerPlayer player) || !eligible(player)) continue;
            UUID id = player.getUUID(); present.add(id);
            Vec3 pos = player.position(), old = previous.put(id, pos);
            if (admitted(player)) continue;
            Vec3 delta = pos.subtract(source.fieldCenter());
            boolean approaching = old != null && pos.subtract(old).dot(delta) < 0;
            if (contains(pos) || approaching && delta.length() <= VoidWormCoreLaser.FIELD_RADIUS + .75) {
                Vec3 away = delta.lengthSqr() < 1e-8 ? new Vec3(1,0,0) : delta.normalize();
                if (contains(pos)) {
                    Vec3 outside = source.fieldCenter().add(away.scale(VoidWormCoreLaser.FIELD_RADIUS + .35));
                    player.teleportTo(outside.x, outside.y, outside.z);
                }
                pushes.put(id, new Push(away, now + 8));
            }
            Push push = pushes.get(id);
            if (push != null && now < push.until) {
                Vec3 velocity = push.direction.scale(1.25);
                player.setDeltaMovement(velocity.x, Math.max(player.getDeltaMovement().y, Math.max(.12, velocity.y)), velocity.z);
                player.hasImpulse = true; player.hurtMarked = true;
                if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
            } else pushes.remove(id);
        }
        admitted.retainAll(present); previous.keySet().retainAll(present); pushes.keySet().retainAll(present);
    }
    void clear() { admitted.clear(); previous.clear(); pushes.clear(); }
}
