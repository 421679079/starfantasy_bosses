package com.starfantasy.bosses.entity.fleurdelys;

import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FleurdelysBladeCombat {
    public static final double LENGTH = 100, HEIGHT = 100, DAMAGE_WIDTH = 10, BREAK_WIDTH = .5;
    private FleurdelysBladeCombat() {}

    public static void burst(FleurdelysBladeEntity effect) {
        if (!(effect.level() instanceof ServerLevel level)) return;
        Footprint damage = new Footprint(effect.position(), effect.facing(), DAMAGE_WIDTH);
        var caster = effect.casterId().map(level::getEntity).orElse(null);
        var source = caster instanceof Player player ? level.damageSources().playerAttack(player)
            : level.damageSources().indirectMagic(effect, caster);
        var targets = level.getEntitiesOfClass(LivingEntity.class,
            damage.bounds(effect.getY(), effect.getY() + HEIGHT),
            target -> caster instanceof Player player && PlayerAreaTargeting.canTarget(player, target));
        for (LivingEntity target : targets) {
            if (damage.intersects(target.getBoundingBox())) target.hurt(source, (float)com.starfantasy.bosses.config.ItemConfig.fleurdelysSkillDamage());
        }

        if (effect.surfaceMode()) return;
        Footprint cut = new Footprint(effect.position(), effect.facing(), BREAK_WIDTH);
        AABB bounds = cut.bounds(effect.getY(), effect.getY() + HEIGHT);
        int bottom = Math.max(level.getMinBuildHeight(), (int)Math.ceil(effect.getY()));
        int top = Math.min(level.getMaxBuildHeight(), (int)Math.ceil(effect.getY() + HEIGHT));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = (int)Math.floor(bounds.minX); x < Math.ceil(bounds.maxX); x++) {
            for (int z = (int)Math.floor(bounds.minZ); z < Math.ceil(bounds.maxZ); z++) {
                if (!cut.intersects(new AABB(x, bottom, z, x + 1, top, z + 1))) continue;
                pos.set(x, bottom, z);
                if (!level.hasChunkAt(pos)) continue;
                for (int y = bottom; y < top; y++) {
                    pos.setY(y);
                    var state = level.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0
                        || !state.canEntityDestroy(level, pos, effect)
                        || (caster instanceof LivingEntity living
                            && !net.minecraftforge.event.ForgeEventFactory.onEntityDestroyBlock(living, pos, state))) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
    }

    public static final class Footprint {
        private final double fx, fz, rx, rz, cx, cz, halfLength, halfWidth, extentX, extentZ;
        public Footprint(Vec3 origin, float yaw, double width) {
            this(origin, yaw, width, LENGTH);
        }
        public Footprint(Vec3 origin, float yaw, double width, double length) {
            halfLength = length / 2;
            double a = Math.toRadians(yaw);
            fx = -Math.sin(a); fz = Math.cos(a); rx = fz; rz = -fx;
            cx = origin.x + fx * halfLength; cz = origin.z + fz * halfLength;
            halfWidth = width / 2;
            extentX = Math.abs(fx) * halfLength + Math.abs(rx) * halfWidth;
            extentZ = Math.abs(fz) * halfLength + Math.abs(rz) * halfWidth;
        }
        public AABB bounds(double minY, double maxY) {
            return new AABB(cx - extentX, minY, cz - extentZ, cx + extentX, maxY, cz + extentZ);
        }
        public boolean intersects(AABB box) {
            double x = (box.minX + box.maxX) / 2 - cx, z = (box.minZ + box.maxZ) / 2 - cz;
            double ex = (box.maxX - box.minX) / 2, ez = (box.maxZ - box.minZ) / 2;
            double epsilon = 1e-7;
            return Math.abs(x) < extentX + ex - epsilon && Math.abs(z) < extentZ + ez - epsilon
                && Math.abs(x * fx + z * fz) < halfLength + ex * Math.abs(fx) + ez * Math.abs(fz) - epsilon
                && Math.abs(x * rx + z * rz) < halfWidth + ex * Math.abs(rx) + ez * Math.abs(rz) - epsilon;
        }
    }
}
