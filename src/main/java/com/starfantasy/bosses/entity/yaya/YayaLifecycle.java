package com.starfantasy.bosses.entity.yaya;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.*;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class YayaLifecycle {
    private static final String COMMAND = "command.starfantasy_bosses.yaya.";
    private static final double VOID_RETURN_HEIGHT = 500;
    private static final long LOOKUP_TIMEOUT_MS = 10_000L;
    private static final int LOOKUP_TICKET_RADIUS = 2;
    private static final TicketType<UUID> LOOKUP_TICKET = TicketType.create("star_fantasy_yaya_lookup",
            UUID::compareTo);
    private static final UUID WILD = UUID.fromString("3688410f-ef02-400f-86bf-3f82334bbd6b");
    private record Lease(ServerLevel level, ChunkPos chunk, UUID owner) {
        void force(boolean add) {
            ForgeChunkManager.forceChunk(level, StarFantasyBossesMod.MODID, owner, chunk.x, chunk.z, add, true);
        }
    }
    private record Revival(ServerLevel level, UUID id, CompoundTag data) {}
    private enum LookupAction { FIND, FOLLOW, REMOVE }
    private record PendingLookup(CommandSourceStack source, ServerPlayer owner, LookupAction action, ServerLevel level,
            ChunkPos chunk, long started) {
        void ticket(boolean add) {
            var chunks = level.getChunkSource();
            if (add) chunks.addRegionTicket(LOOKUP_TICKET, chunk, LOOKUP_TICKET_RADIUS, owner.getUUID());
            else chunks.removeRegionTicket(LOOKUP_TICKET, chunk, LOOKUP_TICKET_RADIUS, owner.getUUID());
        }
    }
    private static final Set<YayaEntity> active = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<YayaEntity, Lease> leases = new IdentityHashMap<>();
    private static final Map<Lease, Integer> wildHolders = new HashMap<>();
    private static final List<Lease> releases = new ArrayList<>();
    private static final Map<UUID, Revival> revivals = new HashMap<>();
    private static final Map<UUID, PendingLookup> lookups = new HashMap<>();
    private static final Set<YayaEntity> testRemovals = Collections.newSetFromMap(new IdentityHashMap<>());

    public static void registerTicketValidation() {
        ForgeChunkManager.setForcedChunkLoadingCallback(StarFantasyBossesMod.MODID,
                (world, tickets) -> tickets.removeAllTickets(WILD));
    }
    @SubscribeEvent public static void started(ServerStartedEvent event) {
        var server = event.getServer();
        for (var home : List.copyOf(YayaHomes.get(server).owners.values())) {
            ServerLevel world = server.getLevel(home.dimension());
            if (world != null) new Lease(world, new ChunkPos(home.pos()), home.pet()).force(true);
        }
    }
    @SubscribeEvent public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof YayaEntity pet) active.add(pet);
    }
    @SubscribeEvent public static void left(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel world) || !(event.getEntity() instanceof YayaEntity pet)) return;
        active.remove(pet);
        Lease lease = leases.remove(pet);
        var reason = pet.getRemovalReason();
        boolean death = reason == Entity.RemovalReason.KILLED || (pet.isTame() && reason == Entity.RemovalReason.DISCARDED);
        if (lease != null && (lease.owner.equals(WILD) || reason == Entity.RemovalReason.CHANGED_DIMENSION || death))
            releases.add(lease);
        if (death && !testRemovals.contains(pet))
            revivals.put(pet.getUUID(), new Revival(world, pet.getUUID(), pet.saveWithoutId(new CompoundTag())));
    }
    private static void release(Lease lease) {
        if (!lease.owner.equals(WILD) || wildHolders.computeIfPresent(lease, (k,n) -> n <= 1 ? null : n - 1) == null)
            lease.force(false);
    }
    private static void track(YayaEntity pet, ServerLevel world) {
        UUID owner = pet.getOwnerUUID();
        if (pet.isTame() && owner != null) {
            YayaHomes homes = YayaHomes.get(world.getServer());
            if (!homes.claim(owner, pet)) { pet.setOwnerUUID(null); pet.setTame(false); }
        }
        Lease next = new Lease(world, pet.chunkPosition(), pet.isTame() ? pet.getUUID() : WILD);
        Lease last = leases.get(pet);
        if (next.equals(last)) return;
        if (!next.owner.equals(WILD) || wildHolders.merge(next, 1, Integer::sum) == 1) next.force(true);
        leases.put(pet, next);
        if (last != null) release(last);
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var removed = List.copyOf(releases); releases.clear();
        for (Lease lease : removed) release(lease);
        var dead = List.copyOf(revivals.values()); revivals.clear();
        for (Revival entry : dead) {
            if (entry.level.getEntity(entry.id) != null) continue;
            var replacement = StarFantasyBossEntityRegistry.YAYA.get().create(entry.level);
            if (replacement != null) {
                replacement.load(entry.data); replacement.setHealth(replacement.getMaxHealth());
                replacement.deathTime = 0; entry.level.addFreshEntity(replacement);
            }
        }
        for (YayaEntity pet : List.copyOf(active)) {
            if (pet.isRemoved() || !pet.isAddedToWorld()) { active.remove(pet); continue; }
            var world = (ServerLevel)pet.level();
            track(pet, world);
            if (pet.isTame() && pet.getOwnerUUID() != null && pet.getY() < world.getMinBuildHeight() - 64) {
                var owner = world.getServer().getPlayerList().getPlayer(pet.getOwnerUUID());
                if (owner == null || !owner.isAlive() || recallPet(owner.createCommandSourceStack().withSuppressedOutput(),
                        owner, YayaHomes.get(world.getServer()), pet) == 0) {
                    pet.recallTo(world, new Vec3(pet.getX(), VOID_RETURN_HEIGHT, pet.getZ()));
                }
            }
        }
        finishLookups(event.getServer());
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        active.clear(); leases.clear(); wildHolders.clear(); releases.clear(); revivals.clear(); lookups.clear(); testRemovals.clear();
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("yaya")
                .then(Commands.literal("find").executes(ctx -> lookupPet(ctx.getSource(), LookupAction.FIND)))
                .then(Commands.literal("follow").executes(ctx -> lookupPet(ctx.getSource(), LookupAction.FOLLOW)))
                .then(Commands.literal("remove").requires(source -> source.hasPermission(2))
                        .executes(ctx -> lookupPet(ctx.getSource(), LookupAction.REMOVE)))
                .then(Commands.literal("mind").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0, 100))
                                .executes(ctx -> setMind(ctx.getSource(), FloatArgumentType.getFloat(ctx, "value"))))));
    }

    @SubscribeEvent public static void wakeOnBedClick(PlayerInteractEvent.RightClickBlock event) {
        var world = event.getLevel();
        var state = world.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof BedBlock)) return;
        var head = state.getValue(BedBlock.PART) == BedPart.HEAD ? event.getPos()
                : event.getPos().relative(BedBlock.getConnectedDirection(state));
        var sleepers = world.getEntitiesOfClass(YayaEntity.class, new AABB(head).inflate(1),
                pet -> pet.isAlive() && pet.getSleepingPos().filter(head::equals).isPresent());
        if (sleepers.isEmpty()) return;
        if (!world.isClientSide) sleepers.get(0).stopSleeping();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(world.isClientSide));
    }

    private static int setMind(CommandSourceStack source, float value) throws CommandSyntaxException {
        var owner = source.getPlayerOrException();
        var home = YayaHomes.get(source.getServer()).find(owner.getUUID());
        if (home == null) return fail(source, "none");
        var pet = findActivePet(source.getServer().getLevel(home.dimension()), home.pet());
        if (pet == null || !pet.isAlive() || !pet.isTame() || !owner.getUUID().equals(pet.getOwnerUUID()))
            return fail(source, "mind.unavailable");
        pet.setMood(value);
        source.sendSuccess(() -> Component.translatable(COMMAND + "mind", value), false);
        return 1;
    }

    private static int lookupPet(CommandSourceStack source, LookupAction action) throws CommandSyntaxException {
        var owner = source.getPlayerOrException();
        var server = source.getServer();
        UUID id = owner.getUUID();
        var prior = lookups.remove(id);
        if (prior != null) prior.ticket(false);
        var homes = YayaHomes.get(server);
        var home = homes.find(id);
        var result = checkPet(source, owner, action, homes, home);
        if (result.isPresent()) return result.getAsInt();

        var pending = new PendingLookup(source, owner, action, server.getLevel(home.dimension()),
                new ChunkPos(home.pos()), prior == null ? Util.getMillis() : prior.started());
        pending.ticket(true);
        lookups.put(id, pending);
        if (prior == null) source.sendSuccess(() -> Component.translatable(COMMAND + "lookup.checking"), false);
        return 0;
    }

    private static void finishLookups(MinecraftServer server) {
        if (lookups.isEmpty()) return;
        var homes = YayaHomes.get(server);
        var entries = lookups.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            var pending = entry.getValue();
            if (!pending.owner().isRemoved() && pending.action() == LookupAction.REMOVE
                    && !pending.owner().createCommandSourceStack().hasPermission(2)) {
                fail(pending.source(), "remove.unavailable");
            } else if (!pending.owner().isRemoved()) {
                var result = checkPet(pending.source(), pending.owner(), pending.action(), homes, homes.find(entry.getKey()));
                if (result.isEmpty()) {
                    if (Util.getMillis() - pending.started() < LOOKUP_TIMEOUT_MS) continue;
                    fail(pending.source(), "lookup.unavailable");
                }
            }
            pending.ticket(false);
            entries.remove();
        }
    }

    private static OptionalInt checkPet(CommandSourceStack source, ServerPlayer owner, LookupAction action, YayaHomes homes,
            YayaHomes.Home home) {
        if (home == null) return OptionalInt.of(fail(source, "none"));
        var server = source.getServer();
        var pet = findLoadedPet(server, home.pet());
        if (pet != null && pet.isTame() && owner.getUUID().equals(pet.getOwnerUUID())) {
            if (action == LookupAction.FOLLOW) return OptionalInt.of(recallPet(source, owner, homes, pet));
            if (action == LookupAction.REMOVE) return OptionalInt.of(removeForTest(source, pet));
            homes.claim(owner.getUUID(), pet);
            var pos = pet.blockPosition();
            source.sendSuccess(() -> Component.translatable(COMMAND + "find",
                    pet.level().dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ()), false);
            return OptionalInt.of(1);
        }
        ServerLevel level = server.getLevel(home.dimension());
        if (level == null) return OptionalInt.of(fail(source, "lookup.unavailable"));
        if (revivals.containsKey(home.pet()) || !isEntityChunkReady(level, home.pos())) return OptionalInt.empty();

        if (action != LookupAction.REMOVE && homes.forget(owner.getUUID(), home) && pet == null) {
            active.removeIf(candidate -> candidate.getUUID().equals(home.pet()) && candidate.level() == level);
            leases.keySet().removeIf(candidate -> candidate.getUUID().equals(home.pet()) && candidate.level() == level);
            new Lease(level, new ChunkPos(home.pos()), home.pet()).force(false);
        }
        return OptionalInt.of(fail(source, "none"));
    }

    private static boolean isEntityChunkReady(ServerLevel level, BlockPos pos) {
        return level.areEntitiesLoaded(ChunkPos.asLong(pos)) && level.isPositionEntityTicking(pos);
    }

    private static YayaEntity findLoadedPet(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(uuid) instanceof YayaEntity pet && pet.isAlive()) return pet;
        }
        for (YayaEntity pet : active) {
            if (pet.getUUID().equals(uuid) && pet.isAlive() && pet.isAddedToWorld() && pet.level() instanceof ServerLevel level
                    && level.getServer() == server && !isEntityChunkReady(level, pet.blockPosition())) return pet;
        }
        return null;
    }

    private static int removeForTest(CommandSourceStack source, YayaEntity pet) {
        testRemovals.add(pet);
        try {
            pet.discard();
        } finally {
            testRemovals.remove(pet);
        }
        if (!pet.isRemoved()) return fail(source, "remove.unavailable");
        source.sendSuccess(() -> Component.translatable(COMMAND + "remove"), false);
        return 1;
    }

    private static int recallPet(CommandSourceStack source, ServerPlayer owner, YayaHomes homes, YayaEntity pet) {
        if (pet.setMode(YayaEntity.Mode.FOLLOW)) {
            owner.displayClientMessage(Component.translatable(YayaMenu.MINING_PAUSED), true);
        } else if (pet.job() == YayaEntity.Job.MINE) {
            pet.setJob(YayaEntity.Job.NONE);
        }
        pet.setOrderedToSit(false);
        pet.setInSittingPose(false);
        var target = owner.serverLevel();
        var landing = YayaFollowGoal.findLanding(pet, owner, target);
        if (landing == null) return fail(source, "follow.no_landing");
        var arriving = pet.recallTo(target, landing);
        if (arriving == null) return fail(source, "follow.unavailable");
        homes.claim(owner.getUUID(), arriving);
        source.sendSuccess(() -> Component.translatable(COMMAND + "follow"), false);
        return 1;
    }

    private static YayaEntity findActivePet(ServerLevel level, UUID id) {
        if (level == null) return null;
        if (level.getEntity(id) instanceof YayaEntity pet) return pet;
        for (YayaEntity pet : active) {
            if (pet.level() == level && pet.isAddedToWorld() && pet.getUUID().equals(id)) return pet;
        }
        return null;
    }

    private static int fail(CommandSourceStack source, String key) {
        source.sendFailure(Component.translatable(COMMAND + key));
        return 0;
    }

    private YayaLifecycle() {}
}
