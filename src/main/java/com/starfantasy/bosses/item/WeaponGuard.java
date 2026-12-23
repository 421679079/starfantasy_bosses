package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.halo.CreationCastMovement;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.WeaponGuardHudMessage;
import com.starfantasy.bosses.network.WeaponGuardPoseMessage;
import com.starfantasy.bosses.network.WeaponGuardPoseMessage.Phase;
import com.starfantasy.library.combat.ExecutionDeathGuard;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.posture.GuardProbeEvent;
import com.starfantasy.library.posture.PerfectGuardEvent;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class WeaponGuard {
    private static final ResourceLocation PRECISE_DEFENSE = StarFantasyBossesMod.id("precise_defense");
    private static final String COOLDOWN_END = "StarFantasyWeaponGuardReadyAt";
    private static final String COOLDOWN_LENGTH = "StarFantasyWeaponGuardCooldownTicks";
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    private static final class State {
        ItemStack weapon = ItemStack.EMPTY;
        long windowStart, windowEnd, immunityEnd;
        double horizontalLimit;
        long lastFeedback = Long.MIN_VALUE;
        boolean held, successful;
        WeaponGuardHudMessage lastHud;
    }

    private WeaponGuard() {}

    private static long now(ServerPlayer player) { return player.server.overworld().getGameTime(); }

    private static boolean canGuard(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && WeaponProfiles.allowsGuard(player.getMainHandItem()) && ItemConfig.guardWindowTicks() > 0;
    }

    private static boolean canHoldGuard(ServerPlayer player) {
        if (player.isUsingItem()) return false;
        if (ItemConfig.blockGuardAtZeroMovementSpeed() && player.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 0) return false;
        if (!ItemConfig.allowAirGuard() && !player.onGround()) return false;
        if (ItemConfig.allowMovingGuard()) return true;
        return player.getDeltaMovement().horizontalDistanceSqr() <= 1E-8
                && !movedHorizontally(player.getX() - player.xo, player.getZ() - player.zo);
    }

    private static boolean movedHorizontally(double dx, double dz) { return dx * dx + dz * dz > 1E-8; }

    public static void input(ServerPlayer player, boolean pressed, int slot) {
        if (pressed) press(player, slot, false);
        else release(player);
    }

    public static void press(ServerPlayer player, int slot, boolean movingInput) {
        if (!canGuard(player) || slot != player.getInventory().selected
                || com.starfantasy.bosses.combat.polearm.PolearmCombat.isDescending(player)) return;
        State state = STATES.computeIfAbsent(player, unused -> new State());
        if (state.held) return;
        state.held = true;
        if ((!movingInput || ItemConfig.allowMovingGuard()) && canHoldGuard(player)
                && now(player) >= player.getPersistentData().getLong(COOLDOWN_END)) {
            com.starfantasy.bosses.combat.polearm.PolearmCombat.cancel(player);
            state.weapon = player.getMainHandItem();
            state.successful = false;
            state.windowStart = now(player);
            state.windowEnd = state.windowStart + ItemConfig.guardWindowTicks();
            state.horizontalLimit = ItemConfig.guardHorizontalSpeedLimit();
            CreationCastMovement.beginGuard(player, state.horizontalLimit, state.windowEnd);
            broadcastPose(player, state, Phase.RAISE);
        }
        sync(player, state);
    }

    public static void release(ServerPlayer player) {
        State state = STATES.get(player);
        if (state == null) return;
        state.held = false;
        interrupt(player);
    }

    private static void interrupt(ServerPlayer player) {
        State state = STATES.get(player);
        if (state == null || state.windowEnd == 0) return;
        finish(player, state);
        sync(player, state);
    }

    public static void onMoving(ServerPlayer player) {
        if (!ItemConfig.allowMovingGuard()) interrupt(player);
    }

    public static void onAttack(ServerPlayer player) {
        if (!ItemConfig.allowAttackWhileGuarding()) interrupt(player);
    }

    public static void onMovementPacket(ServerPlayer player, Vec3 destination, boolean onGround) {
        State state = STATES.get(player);
        if (state == null || state.windowEnd == 0) return;
        if ((!onGround && !ItemConfig.allowAirGuard()) || (!ItemConfig.allowMovingGuard()
                && movedHorizontally(destination.x - player.getX(), destination.z - player.getZ()))) interrupt(player);
    }

    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !ItemConfig.allowAirGuard()) interrupt(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void itemUseStarted(VanillaGameEvent e) {
        if (e.getVanillaEvent() == GameEvent.ITEM_INTERACT_START && e.getCause() instanceof ServerPlayer p
                && p.isUsingItem()) interrupt(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void attack(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) onAttack(p);
    }

    private static void finish(ServerPlayer player, State state) {
        if (state.windowEnd == 0) return;
        if (!state.successful && ItemConfig.guardWindowTicks() > 0) {
            int cooldown = ItemConfig.guardCooldownTicks();
            player.getPersistentData().putLong(COOLDOWN_END, now(player) + cooldown);
            player.getPersistentData().putInt(COOLDOWN_LENGTH, cooldown);
        }
        CreationCastMovement.endGuard(player);
        broadcastPose(player, state, Phase.LOWER);
        state.weapon = ItemStack.EMPTY;
        state.windowEnd = 0;
    }

    private static boolean inWindow(ServerPlayer player, State state) {
        return state.windowEnd > now(player) && state.weapon == player.getMainHandItem() && canGuard(player) && canHoldGuard(player);
    }

    private static boolean excluded(ServerPlayer player, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || ExecutionDeathGuard.isExecutionHit(player, source);
    }

    private static boolean blacklisted(Entity entity) {
        return entity != null && ItemConfig.guardEntityBlacklist().contains(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType())));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void guard(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Float.isFinite(event.getAmount()) || event.getAmount() <= 0) return;
        State state = STATES.get(player);
        if (state == null || state.windowEnd == 0) return;
        if (!inWindow(player, state)) {
            interrupt(player);
            return;
        }
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity(), owner = source.getEntity();
        if ((direct == null && owner == null) || direct == player || owner == player
                || blacklisted(direct) || blacklisted(owner) || excluded(player, source)) return;
        Vec3 origin = source.getSourcePosition();
        if (origin == null) return;
        Vec3 incoming = origin.subtract(player.position()), look = player.getLookAngle();
        if (!(look.x * incoming.x + look.z * incoming.z > 1.0E-7D)) return;

        event.setCanceled(true);
        long tick = now(player);
        state.successful = true;
        player.getPersistentData().remove(COOLDOWN_END);
        player.getPersistentData().remove(COOLDOWN_LENGTH);
        state.immunityEnd = Math.max(state.immunityEnd, tick + ItemConfig.guardInvulnerabilityTicks());
        if (state.lastFeedback != tick) {
            state.lastFeedback = tick;
            broadcastPose(player, state, Phase.IMPACT);
            Vec3 offset = new Vec3(incoming.x * .5, 0, incoming.z * .5);
            double maxHorizontal = Math.sqrt(9 - 1.5 * 1.5);
            if (offset.lengthSqr() > maxHorizontal * maxHorizontal) offset = offset.normalize().scale(maxHorizontal);
            StarFantasyVfx.guardClash(player, player.position().add(offset).add(0, 1.5, 0));
            StarFantasyLibraryNetwork.sendShake(player, 10, 1F);
        }
        var advancement = player.server.getAdvancements().getAdvancement(PRECISE_DEFENSE);
        if (advancement != null) player.getAdvancements().award(advancement, "blocked_attack");
        MinecraftForge.EVENT_BUS.post(new PerfectGuardEvent(player, source));
    }

    public static void clearImmunity(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            State state = STATES.get(player);
            if (state != null) state.immunityEnd = 0;
        }
    }

    private static boolean immune(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer player)) return false;
        State state = STATES.get(player);
        return state != null && state.immunityEnd > now(player) && ItemConfig.guardWindowTicks() > 0
                && !excluded(player, source);
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void immuneAttack(LivingAttackEvent event) {
        if (!(event instanceof GuardProbeEvent) && immune(event.getEntity(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void immuneHurt(LivingHurtEvent event) {
        if (immune(event.getEntity(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        State state = STATES.get(player);
        if (state == null) {
            if (!canGuard(player)) return;
            state = STATES.computeIfAbsent(player, unused -> new State());
        }
        if (state.windowEnd != 0) {
            if (inWindow(player, state)) CreationCastMovement.apply(player);
            else finish(player, state);
        }
        sync(player, state);
    }

    private static void sync(ServerPlayer player, State state) {
        boolean visible = canGuard(player);
        if (!visible && state.lastHud == null) return;
        var data = player.getPersistentData();
        long cooldownEnd = data.getLong(COOLDOWN_END);
        int length = data.getInt(COOLDOWN_LENGTH);
        if (visible && state.lastHud != null && state.lastHud.windowEnd() == state.windowEnd
                && state.lastHud.cooldownEnd() == cooldownEnd && state.lastHud.cooldownLength() == length) return;
        var hud = new WeaponGuardHudMessage(player.getId(), player.level().dimension().location(), visible,
                now(player), state.windowEnd, cooldownEnd, length, state.horizontalLimit);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), hud);
        state.lastHud = visible ? hud : null;
    }

    private static void leave(ServerPlayer player) {
        State state = STATES.remove(player);
        if (state != null) finish(player, state);
    }
    private static WeaponGuardPoseMessage pose(ServerPlayer player, State state, Phase phase) {
        long time = now(player);
        return new WeaponGuardPoseMessage(player.getUUID(), player.level().dimension().location(), phase,
                (int)Math.max(0, time - state.windowStart), (int)Math.max(0, state.windowEnd - time));
    }

    private static void broadcastPose(ServerPlayer player, State state, Phase phase) {
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pose(player, state, phase));
    }

    @SubscribeEvent public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer guard) {
            State state = STATES.get(guard);
            if (state != null && inWindow(guard, state)) {
                StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> viewer), pose(guard, state, Phase.RAISE));
            }
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) leave(p);
    }
    @SubscribeEvent public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) leave(p);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            State state = STATES.remove(p);
            if (state != null && state.windowEnd != 0) broadcastPose(p, state, Phase.LOWER);
            CreationCastMovement.endGuard(p);
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) { STATES.clear(); }
}
