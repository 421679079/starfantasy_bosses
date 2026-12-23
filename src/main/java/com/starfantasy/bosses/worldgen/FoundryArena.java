package com.starfantasy.bosses.worldgen;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.block.RuinGraderAltarBlock;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public record FoundryArena(ServerLevel level, Vec3 center, Direction door) {
    private static final String LAUNCH = "StarFantasyFoundryLaunch";

    public static FoundryArena find(ServerLevel level, Vec3 home) {
        var floor = BlockPos.containing(home).below();
        if (!level.hasChunkAt(floor)) return null;
        var state = level.getBlockState(floor);
        if (!state.is(StarFantasyBossBlockRegistry.RUIN_GRADER_ALTAR.get())) return null;
        var type = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(StarFantasyBossesMod.id("abandoned_foundry"));
        if (type == null || !level.structureManager().getStructureAt(floor,type).isValid()) return null;
        BlockPos origin=RuinGraderAltarBlock.origin(state,floor);
        return new FoundryArena(level,Vec3.atLowerCornerOf(origin.offset(1,1,1)),
                state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }

    public boolean contains(Vec3 position) {
        Vec3 offset = position.subtract(center);
        if (offset.y < 0 || offset.y >= 20) return false;
        double forward = offset.x*door.getStepX() + offset.z*door.getStepZ();
        double side = offset.x*door.getStepZ() - offset.z*door.getStepX();
        return Math.abs(side) < 22 && Math.abs(forward) < 22
                || Math.abs(side) < 2 && forward >= 22 && forward < 23.5 && offset.y < 9;
    }

    public boolean contains(Entity entity) {
        return entity.level()==level && contains(entity.position());
    }

    public void suppressCreativeFlight() {
        for (var player : level.players()) {
            if (!player.getAbilities().flying || !player.isAlive() || player.isCreative() || player.isSpectator() || !contains(player)) continue;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    public boolean setGateOpen(boolean open) {
        Direction across = door.getClockWise();
        BlockPos first = BlockPos.containing(center.add(door.getStepX()*23.5 + across.getStepX()*-1.5,0,
                door.getStepZ()*23.5 + across.getStepZ()*-1.5));
        if (!level.hasChunkAt(first) || !level.hasChunkAt(first.relative(across,3))) return false;
        for (int i=0;i<4;i++) for (int y=0;y<9;y++) {
            BlockPos pos=first.relative(across,i).above(y);
            var state=level.getBlockState(pos);
            if (state.is(StarFantasyBossBlockRegistry.FOUNDRY_GATE.get()) && state.getValue(BlockStateProperties.OPEN)!=open)
                level.setBlock(pos,state.setValue(BlockStateProperties.OPEN,open),Block.UPDATE_CLIENTS);
        }
        return true;
    }

    public void reopenAfterRemoval() {
        if (setGateOpen(true)) return;
        var server=level.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
            var midpoint=center.add(door.getStepX()*23.5,0,door.getStepZ()*23.5);
            var across=door.getClockWise();
            for (double side : new double[]{-1.5,1.5}) {
                var pos=BlockPos.containing(midpoint.add(side*across.getStepX(),0,side*across.getStepZ()));
                level.getChunkAt(pos);
            }
            setGateOpen(true);
        }));
    }

    @SubscribeEvent
    public static void onLaunch(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile projectile)
                || projectile.getPersistentData().contains(LAUNCH)
                || !(projectile.getOwner() instanceof Player owner)) return;
        var tag = new CompoundTag();
        tag.putDouble("X",owner.getX()); tag.putDouble("Y",owner.getY()); tag.putDouble("Z",owner.getZ());
        tag.putString("Dimension",owner.level().dimension().location().toString());
        projectile.getPersistentData().put(LAUNCH,tag);
    }

    public boolean allows(DamageSource source) {
        var owner=source.getEntity();
        if (owner instanceof OwnableEntity pet && pet.getOwner()!=null) owner=pet.getOwner();
        if (owner instanceof Player && !contains(owner)) return false;
        if (source.getDirectEntity() instanceof Projectile projectile && projectile.getPersistentData().contains(LAUNCH)) {
            var tag=projectile.getPersistentData().getCompound(LAUNCH);
            return tag.getString("Dimension").equals(level.dimension().location().toString())
                    && contains(new Vec3(tag.getDouble("X"),tag.getDouble("Y"),tag.getDouble("Z")));
        }
        return true;
    }
}
