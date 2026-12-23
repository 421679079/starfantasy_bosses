package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public enum SpearLanding implements PolearmPlunge.Impact {
    LOW(2),
    HIGH(6);

    final int radius;
    record Wave(Vec3 center, long start, WeakReference<ServerPlayer> owner, ItemStack weapon, int slot) {
        Wave(ServerPlayer player) {
            this(player.position(), player.level().getGameTime(), new WeakReference<>(player),
                    player.getMainHandItem(), player.getInventory().selected);
        }

        boolean valid(ServerPlayer player) {
            return owner.get() == player && PolearmCombat.canUseWeapon(player, weapon, slot);
        }

        void tick(ServerLevel level, int age) {
            ServerPlayer player = owner.get();
            if (player == null) return;
            if (player.level() != level || !valid(player)) {
                owner.clear();
                return;
            }
            if (age == 2 || age == 4) PolearmStrike.aftershock(player, this, age / 2);
        }
    }
    private static final Map<ServerLevel, List<Wave>> waves = new WeakHashMap<>();

    SpearLanding(int radius) { this.radius = radius; }

    @Override public int radius() { return radius; }

    static void onInventoryInput(ServerPlayer player) {
        var pending = waves.get(player.serverLevel());
        if (pending == null) return;
        for (Wave wave : pending) {
            if (wave.owner.get() == player && !wave.valid(player)) wave.owner.clear();
        }
    }

    @Override public void play(ServerPlayer player) {
        if (this == LOW) {
            PolearmPlunge.singleImpact(player, radius);
            return;
        }
        ServerLevel level = player.serverLevel();
        PolearmStrike.spearSound(player, StarFantasyLibrarySoundRegistry.SPEAR_LANDING_02.get());
        StarFantasyVfx.dirtWave(level, player.position(), radius, 6);
        waves.computeIfAbsent(level, key -> new ArrayList<>()).add(new Wave(player));
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        var pending = waves.get(level);
        if (pending == null) return;
        pending.removeIf(wave -> {
            long age = level.getGameTime() - wave.start;
            if (age >= 1 && age < HIGH.radius) wave.tick(level, (int) age);
            return age >= HIGH.radius - 1;
        });
        if (pending.isEmpty()) waves.remove(level);
    }
}
