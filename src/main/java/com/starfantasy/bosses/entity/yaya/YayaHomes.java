package com.starfantasy.bosses.entity.yaya;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class YayaHomes extends SavedData {
    public record Home(UUID pet, ResourceKey<Level> dimension, BlockPos pos) {}
    final Map<UUID, Home> owners = new HashMap<>();
    public static YayaHomes get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(YayaHomes::load, YayaHomes::new, "starfantasy_bosses_yaya");
    }
    public Home find(UUID owner) { return owners.get(owner); }
    boolean claim(UUID owner, YayaEntity pet) {
        Home last = find(owner);
        if (last != null && !last.pet().equals(pet.getUUID())) return false;
        if (last == null || last.dimension() != pet.level().dimension() || !last.pos().equals(pet.blockPosition())) {
            owners.put(owner, new Home(pet.getUUID(), pet.level().dimension(), pet.blockPosition().immutable()));
            setDirty();
        }
        return true;
    }
    boolean forget(UUID owner, Home expected) {
        if (!owners.remove(owner, expected)) return false;
        setDirty();
        return true;
    }
    public static YayaHomes load(CompoundTag root) {
        YayaHomes homes = new YayaHomes();
        for (Tag entry : root.getList("Homes", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag)entry;
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("Dimension"));
            if (dim != null && tag.hasUUID("Owner") && tag.hasUUID("Pet"))
                homes.owners.put(tag.getUUID("Owner"), new Home(tag.getUUID("Pet"),
                        ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(tag.getLong("Pos"))));
        }
        return homes;
    }
    @Override public CompoundTag save(CompoundTag root) {
        ListTag list = new ListTag();
        owners.forEach((owner, home) -> {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Owner", owner); tag.putUUID("Pet", home.pet());
            tag.putString("Dimension", home.dimension().location().toString());
            tag.putLong("Pos", home.pos().asLong()); list.add(tag);
        });
        root.put("Homes", list); return root;
    }
}
