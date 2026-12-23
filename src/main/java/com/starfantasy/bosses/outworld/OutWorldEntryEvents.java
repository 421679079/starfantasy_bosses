package com.starfantasy.bosses.outworld;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.api.StarFantasySkyApi;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class OutWorldEntryEvents {
    private static final double ENTRY_X = 8.5D;
    private static final double ENTRY_Y = OutWorldMaintenance.FLOOR_Y + 1.0D;
    private static final double ENTRY_Z = 0.5D;
    private static final double VOID_DAMAGE_Y_OFFSET = 64.0D;

    private OutWorldEntryEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerVoidHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)
                || !canEnterOutWorld(player)) {
            return;
        }

        if (enterOutWorld(player)) {
            event.setCanceled(true);
            event.setAmount(0.0F);
        }
    }

    private static boolean canEnterOutWorld(ServerPlayer player) {
        return player.isAlive()
                && player.level().dimension().equals(Level.END)
                && isBelowVoidDamageY(player)
                && hasKamiyoEye(player);
    }

    private static boolean isBelowVoidDamageY(ServerPlayer player) {
        return player.getY() <= player.serverLevel().getMinBuildHeight() - VOID_DAMAGE_Y_OFFSET;
    }

    private static boolean hasKamiyoEye(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        return containsKamiyoEye(inventory.items)
                || containsKamiyoEye(inventory.armor)
                || containsKamiyoEye(inventory.offhand);
    }

    private static boolean containsKamiyoEye(Iterable<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack.is(MirrorBossItemRegistry.KAMIYO_EYE.get())) {
                return true;
            }
        }
        return false;
    }

    public static boolean enterOutWorld(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(OutWorlds.OUT_WORLD);
        if (target == null) {
            StarFantasyBossesMod.LOGGER.warn("Cannot enter out_world because dimension starfantasy_bosses:out_world is missing.");
            return false;
        }

        BlockPos landing = BlockPos.containing(ENTRY_X, OutWorldMaintenance.FLOOR_Y, ENTRY_Z);
        if (!OutWorldMaintenance.prepareLanding(target, landing)) return false;
        player.teleportTo(target, ENTRY_X, ENTRY_Y, ENTRY_Z, player.getYRot(), player.getXRot());
        if (player.serverLevel() != target) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        StarFantasySkyApi.syncDimensionSky(player);
        return true;
    }

    public static boolean returnToEnd(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(Level.END);
        if (target == null) {
            StarFantasyBossesMod.LOGGER.warn("Cannot return from out_world because dimension minecraft:the_end is missing.");
            return false;
        }

        ServerLevel.makeObsidianPlatform(target);
        BlockPos arrival = ServerLevel.END_SPAWN_POINT.below();
        player.teleportTo(target, arrival.getX() + 0.5D, arrival.getY(), arrival.getZ() + 0.5D, 90.0F, 0.0F);
        if (player.serverLevel() != target) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        StarFantasySkyApi.syncDimensionSky(player);
        return true;
    }
}
