package com.starfantasy.bosses.block;

import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;
import com.starfantasy.bosses.compat.waystones.AntitowerWaystonesCompat;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CorruptedKingAltarBlockEntity extends BlockEntity {
    private static final Map<ServerPlayer, LiftContact> LIFT_CONTACTS = new WeakHashMap<>();
    private final Map<UUID, Integer> ascentTicks = new HashMap<>();
    private boolean antitowerRoom;
    private boolean waystonePlaced;
    private boolean checkedWaystoneThisLoad;

    public CorruptedKingAltarBlockEntity(BlockPos pos, BlockState state) {
        super(StarFantasyBossBlockEntityRegistry.CORRUPTED_KING_ALTAR.get(), pos, state);
    }

    public int getBeamLength() {
        return level == null ? 0 : Math.max(0, worldPosition.getY() - getBeamBottomY());
    }

    public int getBeamBottomY() {
        return level == null ? worldPosition.getY()
                : Math.min(worldPosition.getY(), Math.max(level.getMinBuildHeight(), level.getSeaLevel() - 2));
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        initializeRoom(server);
        var riding = new HashSet<UUID>();
        int beamBottom = getBeamBottomY();
        AABB column = new AABB(worldPosition.getX(), beamBottom, worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY(), worldPosition.getZ() + 1);
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, column,
                p -> p.isAlive() && !p.isSpectator() && !p.isPassenger() && !p.isSleeping())) {
            if (player.blockPosition().getX() != worldPosition.getX()
                    || player.blockPosition().getZ() != worldPosition.getZ()
                    || player.getY() < beamBottom) {
                continue;
            }
            player.fallDistance = 0;
            LIFT_CONTACTS.put(player, new LiftContact(worldPosition, beamBottom, player.tickCount));
            if (player.getBoundingBox().maxY >= worldPosition.getY() - 0.05D) {
                Vec3 arrival = Vec3.atBottomCenterOf(worldPosition.above());
                if (server.noCollision(player, player.getBoundingBox().move(arrival.subtract(player.position())))) {
                    player.connection.teleport(arrival.x, arrival.y, arrival.z, player.getYRot(), player.getXRot());
                    player.setDeltaMovement(Vec3.ZERO);
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                    continue;
                }
            }
            UUID id = player.getUUID();
            riding.add(id);
            int ticks = Math.min(100, ascentTicks.getOrDefault(id, 0));
            ascentTicks.put(id, ticks + 1);
            double speed = ascentSpeed(ticks, player.getY(), worldPosition.getY());
            Vec3 motion = player.getDeltaMovement();
            boolean inRoom = player.getY() >= worldPosition.getY() - 5.0D;
            double guidedX = inRoom ? motion.x : guidedHorizontalMotion(motion.x, worldPosition.getX() + 0.5D - player.getX());
            double guidedZ = inRoom ? motion.z : guidedHorizontalMotion(motion.z, worldPosition.getZ() + 0.5D - player.getZ());
            player.setDeltaMovement(guidedX, speed, guidedZ);
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        ascentTicks.keySet().retainAll(riding);
    }

    static double guidedHorizontalMotion(double motion, double offset) {
        if (offset == 0.0D) {
            return 0.0D;
        }
        double guided = motion + Mth.clamp(offset * 0.15D, -0.05D, 0.05D);
        return offset > 0.0D ? Math.min(guided, offset) : Math.max(guided, offset);
    }

    static double ascentSpeed(int ticks, double feetY, int altarY) {
        double accelerated = Mth.lerp(Mth.clamp(ticks / 100.0D, 0.0D, 1.0D), 0.1D, 1.0D);
        double approach = Mth.clamp((altarY - 5.0D - feetY) / 3.0D, 0.0D, 1.0D);
        return Math.min(accelerated, Mth.lerp(approach, 0.05D, 1.0D));
    }

    public static boolean isBeamLiftActive(ServerPlayer player) {
        LiftContact contact = LIFT_CONTACTS.get(player);
        if (contact == null || player.tickCount - contact.tick < 0 || player.tickCount - contact.tick > 2) {
            return false;
        }
        return player.blockPosition().getX() == contact.altar.getX()
                && player.blockPosition().getZ() == contact.altar.getZ()
                && player.getY() < contact.altar.getY() && player.getY() >= contact.bottomY;
    }

    private record LiftContact(BlockPos altar, int bottomY, int tick) {
    }

    private void initializeRoom(ServerLevel server) {
        if (!antitowerRoom || waystonePlaced || checkedWaystoneThisLoad) {
            return;
        }
        Direction front = getBlockState().getValue(CorruptedKingAltarBlock.FACING);
        BlockPos stone = worldPosition.below(5).relative(front, 3);
        if (!server.hasChunkAt(stone)) {
            return;
        }
        checkedWaystoneThisLoad = true;
        waystonePlaced = AntitowerWaystonesCompat.place(server, stone, front.getOpposite());
        if (waystonePlaced) {
            setChanged();
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        antitowerRoom = tag.getBoolean("AntitowerRoom");
        waystonePlaced = tag.getBoolean("AntitowerWaystonePlaced");
        checkedWaystoneThisLoad = false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("AntitowerRoom", antitowerRoom);
        tag.putBoolean("AntitowerWaystonePlaced", waystonePlaced);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX(), worldPosition.getY() - getBeamLength(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 1, worldPosition.getZ() + 1);
    }
}
