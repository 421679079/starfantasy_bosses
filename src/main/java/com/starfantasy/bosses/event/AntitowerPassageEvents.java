package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.block.AntitowerPassageBlock;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class AntitowerPassageEvents {
    private AntitowerPassageEvents() {}

    @SubscribeEvent
    public static void pearlImpact(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof ThrownEnderpearl pearl
                && event.getRayTraceResult() instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && pearl.level().getBlockState(hit.getBlockPos()).getBlock() instanceof AntitowerPassageBlock) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            pearl.discard();
        }
    }
}
