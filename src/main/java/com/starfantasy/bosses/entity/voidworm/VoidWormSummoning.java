package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.outworld.OutWorlds;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.mirrorboss.entity.MirrorBossSummonSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "starfantasy_bosses")
public final class VoidWormSummoning {
    private static final Map<ServerLevel, Set<Entity>> RESERVATIONS = new HashMap<>();
    private VoidWormSummoning() {}
    static void reserve(Entity entity) {
        if (entity.level() instanceof ServerLevel level)
            RESERVATIONS.computeIfAbsent(level, unused -> new HashSet<>()).add(entity);
    }
    static void release(Entity entity) {
        if (entity.level() instanceof ServerLevel level) {
            Set<Entity> active = RESERVATIONS.get(level);
            if (active != null) {
                active.remove(entity);
                if (active.isEmpty()) RESERVATIONS.remove(level);
            }
        }
    }
    @SubscribeEvent public static void serverStopped(ServerStoppedEvent event) { RESERVATIONS.clear(); }
    @SubscribeEvent public static void keepEncounterTicking(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.START && event.level instanceof ServerLevel level) {
            Set<Entity> active = RESERVATIONS.get(level);
            if (active != null && active.stream().anyMatch(e -> !e.isRemoved())) level.resetEmptyTime();
        }
    }
    public static Component blockedMessage() {
        return Component.translatable("message.starfantasy_bosses.other_boss_present");
    }
    public static Component wormBlockedMessage(ServerLevel level) {
        return hasVoidWorm(level) ? Component.translatable("message.starfantasy_bosses.void_worm.already_summoned",
                Component.translatable("entity.starfantasy_bosses.void_worm")) : blockedMessage();
    }
    public static boolean hasVoidWorm(ServerLevel level) {
        if(VoidWormSupportSessions.active(level))return true;
        Set<Entity> reserved = RESERVATIONS.get(level);
        if (reserved != null && reserved.stream().anyMatch(e -> !e.isRemoved())) return true;
        for (Entity entity : level.getAllEntities()) {
            if (!entity.isRemoved() && (entity instanceof VoidWormRitualEntity
                    || entity instanceof VoidWormEntity worm && worm.isHead())) return true;
        }
        return false;
    }
    public static boolean blocked(ServerLevel level) {
        return hasVoidWorm(level) || MirrorBossSummonSequence.hasActiveOrPendingMirrorBoss(level);
    }
    public static boolean hasStageTwoCinematic(ServerLevel level) {
        for(Entity entity:level.getAllEntities())if(entity instanceof VoidWormEntity worm&&worm.isHead()
                &&worm.isAlive()&&!worm.isRemoved()&&!worm.isDying()&&!worm.isDisengaged()
                &&worm.isFinalSequence()&&worm.finalCinematicStage()==2)return true;
        return false;
    }
    public static boolean start(ServerLevel level, ServerPlayer player, Vec3 origin, Vec3 forward) {
        if (!OutWorlds.isOutWorld(level) || blocked(level)) return false;
        VoidWormRitualEntity ritual = StarFantasyBossEntityRegistry.VOID_WORM_RITUAL.get().create(level);
        if (ritual == null) return false;
        ritual.initialize(player, origin, forward);
        return level.addFreshEntity(ritual);
    }
}
