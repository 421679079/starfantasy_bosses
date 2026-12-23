package com.starfantasy.bosses.entity.yaya;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class YayaFishingHook extends FishingHook implements IEntityAdditionalSpawnData {
    private static final ResourceLocation LAVA_LOOT = new ResourceLocation("aquaculture", "gameplay/fishing/lava/fishing");
    private static final ResourceLocation NETHER_LOOT = new ResourceLocation("aquaculture", "gameplay/fishing/nether/fishing");
    private static final int FLIGHT_TICKS = 14;
    static final double CAST_ARC = .20;

    private BlockPos target;
    private Vec3 castStart;
    private YayaFishingRig rig;
    private int attraction, approach, bite;
    private boolean openWater;
    private int clientOwnerId, lineColor, bobberColor;
    private Vec3 clientTarget = Vec3.ZERO;
    private int lerpTicks;

    public YayaFishingHook(EntityType<? extends YayaFishingHook> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    void cast(YayaEntity owner, BlockPos target, Vec3 from, YayaFishingRig rig) {
        setOwner(owner);
        this.target = target.immutable();
        this.castStart = from;
        this.rig = rig;
        lineColor = rig.lineColor();
        bobberColor = rig.bobberColor();
        int reduction = Mth.clamp(rig.lure(), 0, 5) * 100;
        attraction = Mth.nextInt(random, Math.max(100, reduction + 1), 600) - reduction;
        setPos(from);
    }

    public YayaEntity angler() {
        var entity = level().isClientSide ? level().getEntity(clientOwnerId) : getOwner();
        return entity instanceof YayaEntity pet ? pet : null;
    }

    public int lineColor() { return lineColor; }
    public int bobberColor() { return bobberColor; }
    boolean isFloating() { return tickCount >= FLIGHT_TICKS; }

    @Override public void tick() {
        baseTick();
        if (level().isClientSide) {
            if (lerpTicks > 0) {
                setPos(position().lerp(clientTarget, 1.0 / lerpTicks));
                lerpTicks--;
            }
            return;
        }

        ServerLevel level = (ServerLevel)level();
        YayaEntity pet = angler();
        if (pet == null || target == null || !pet.keepsFishingHook(this) || !isSurface(level, target, rig)) {
            discard();
            return;
        }
        Vec3 surface = YayaFishingGoal.floatPosition(target);
        if (tickCount <= FLIGHT_TICKS) {
            double fraction = Math.min(1, tickCount / (double)FLIGHT_TICKS);
            Vec3 next = castStart.lerp(surface, fraction).add(0, 4 * CAST_ARC * fraction * (1 - fraction), 0);
            if (level.clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    .getType() != HitResult.Type.MISS) {
                discard();
                return;
            }
            setPos(next);
            return;
        }

        setPos(surface.add(0, bite > 0 ? -.16 : Math.sin(tickCount * .31) * .027, 0));
        if (bite > 0) {
            if (--bite <= Mth.nextInt(random, 2, 10)) {
                openWater &= isOpen(level, target);
                pet.finishFishingHook(this, roll(level, pet.getMainHandItem(), pet));
                discard();
            }
        } else if (approach > 0) {
            openWater &= isOpen(level, target);
            approach -= waitingProgress(level, target.above());
            if (approach <= 0) {
                bite = Mth.nextInt(random, 20, 40);
                boolean lava = level.getFluidState(target).is(FluidTags.LAVA);
                level.sendParticles(lava ? ParticleTypes.LAVA : ParticleTypes.SPLASH,
                        surface.x, surface.y, surface.z, 5, .15, .05, .15, 0);
                playSound(SoundEvents.FISHING_BOBBER_SPLASH, .4f, 1);
            } else if ((tickCount & 3) == 0 && !level.getFluidState(target).is(FluidTags.LAVA)) {
                level.sendParticles(ParticleTypes.FISHING, surface.x, surface.y, surface.z, 2, .25, .02, .25, 0);
            }
        } else {
            attraction -= waitingProgress(level, target.above());
            if (attraction <= 0) {
                openWater = isOpen(level, target);
                approach = Mth.nextInt(random, 20, 80);
            }
        }
    }

    private int waitingProgress(ServerLevel level, BlockPos above) {
        int step = 1;
        if (random.nextFloat() < .25f && level.isRainingAt(above)) step++;
        if (random.nextFloat() < .5f && !level.canSeeSky(above)) step--;
        return step;
    }

    private List<ItemStack> roll(ServerLevel level, ItemStack rod, YayaEntity pet) {
        var context = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.TOOL, rod)
                .withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.KILLER_ENTITY, pet)
                .withLuck(rig.luck() + (float)pet.getAttributeValue(Attributes.LUCK))
                .create(LootContextParamSets.FISHING);
        var table = level.getServer().getLootData().getLootTable(lootTable(level));
        var results = new ArrayList<ItemStack>(table.getRandomItems(context));
        if (rig.doubleCatch() > 0 && random.nextDouble() < rig.doubleCatch()) results.addAll(table.getRandomItems(context));
        return results;
    }

    private ResourceLocation lootTable(ServerLevel level) {
        if (!rig.lava() || !level.getFluidState(target).is(FluidTags.LAVA)) return BuiltInLootTables.FISHING;
        return level.dimensionType().ultraWarm() ? NETHER_LOOT : LAVA_LOOT;
    }

    static boolean isSurface(ServerLevel level, BlockPos pos, YayaFishingRig rig) {
        if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos.above())) return false;
        var state = level.getBlockState(pos);
        var fluid = state.getFluidState();
        var above = level.getBlockState(pos.above());
        return fluid.isSource() && (fluid.is(FluidTags.WATER) || (rig.lava() && fluid.is(FluidTags.LAVA)))
                && state.getCollisionShape(level, pos).isEmpty() && (above.isAir() || above.is(Blocks.LILY_PAD));
    }

    private static boolean isOpen(ServerLevel level, BlockPos center) {
        var medium = level.getFluidState(center).is(FluidTags.LAVA) ? FluidTags.LAVA : FluidTags.WATER;
        boolean airSeen = false;
        for (int y = -1; y <= 2; y++) {
            boolean airLayer = false, fluidLayer = false;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, y, -2), center.offset(2, y, 2))) {
                if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) return false;
                var state = level.getBlockState(pos);
                var fluid = state.getFluidState();
                if (state.isAir() || state.is(Blocks.LILY_PAD)) airLayer = true;
                else if (fluid.is(medium) && fluid.isSource() && state.getCollisionShape(level, pos).isEmpty()) fluidLayer = true;
                else return false;
                if (airLayer && (fluidLayer || y == -1) || airSeen && fluidLayer) return false;
            }
            airSeen |= airLayer;
        }
        return true;
    }

    @Override public boolean isOpenWaterFishing() { return openWater; }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        clientTarget = new Vec3(x, y, z);
        lerpTicks = 2;
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeVarInt(getOwner() == null ? -1 : getOwner().getId());
        buffer.writeInt(lineColor);
        buffer.writeInt(bobberColor);
    }

    @Override public void readSpawnData(FriendlyByteBuf buffer) {
        clientOwnerId = buffer.readVarInt();
        lineColor = buffer.readInt();
        bobberColor = buffer.readInt();
    }
}
