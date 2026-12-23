package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.DistantIdealCityProtection;
import com.starfantasy.bosses.network.ChestplateRevivalMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.combat.ExecutionDeathGuard;
import com.starfantasy.library.combat.Invincibility;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class ArmorProtection {
    private record Worn(ItemStack stack, ConfiguredArmorItem armor, DamageSource source, long tick) {}
    private static final Map<ServerPlayer, Worn> HELMETS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Worn> CHESTPLATES = new WeakHashMap<>();

    private ArmorProtection() {}

    public static void register() {
        Invincibility.registerDamageLimit(ArmorProtection::helmetLimit);
        Invincibility.registerWard((player, source, damage) -> damage >= player.getHealth()
                && player.hasEffect(StarFantasyBossMobEffectRegistry.DISTANT_IDEAL_CITY.get())
                && DistantIdealCityProtection.consumeProtection(player));
        Invincibility.registerEquipment((player, source, damage) -> damage >= player.getHealth() && revive(player, source, null));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeArmor(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        remember(player, event.getSource(), EquipmentSlot.HEAD, HELMETS);
        remember(player, event.getSource(), EquipmentSlot.CHEST, CHESTPLATES);
    }

    private static void remember(ServerPlayer player, DamageSource source, EquipmentSlot slot, Map<ServerPlayer, Worn> worn) {
        var stack = player.getItemBySlot(slot);
        if (stack.getItem() instanceof ConfiguredArmorItem armor && armor.getEquipmentSlot() == slot) {
            worn.put(player, new Worn(stack, armor, source, player.level().getGameTime()));
        } else worn.remove(player);
    }

    private static ConfiguredArmorItem wornForHit(ServerPlayer player, DamageSource source, EquipmentSlot slot,
                                                  Map<ServerPlayer, Worn> worn) {
        var stack = player.getItemBySlot(slot);
        var previous = worn.remove(player);
        if (stack.getItem() instanceof ConfiguredArmorItem armor && armor.getEquipmentSlot() == slot) return armor;
        if (stack.isEmpty() && previous != null && previous.stack().isEmpty()
                && previous.tick() == player.level().getGameTime() && source == previous.source()) return previous.armor();
        return null;
    }

    private static float helmetLimit(ServerPlayer player, DamageSource source) {
        var armor = wornForHit(player, source, EquipmentSlot.HEAD, HELMETS);
        Double limit = armor == null ? null : armor.damageLimit();
        return limit == null ? Float.POSITIVE_INFINITY : limit.floatValue();
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isRemoved() && !player.isSpectator()
                && !player.isCreative() && !ExecutionDeathGuard.locked(player)
                && !Invincibility.bypasses(player, event.getSource())) revive(player, event.getSource(), event);
    }

    private static boolean revive(ServerPlayer player, DamageSource source, LivingDeathEvent death) {
        var armor = wornForHit(player, source, EquipmentSlot.CHEST, CHESTPLATES);
        if (armor == null) return false;
        var settings = armor.revival();
        if (settings == null || ArmorSkillCooldown.CHEST.active(player)) return false;
        if (death != null) {
            death.setCanceled(true);
            if (!death.isCanceled()) return false;
        }
        ArmorSkillCooldown.CHEST.start(player, settings.cooldownTicks());
        player.setHealth((float) (player.getMaxHealth() * settings.healthFraction()));
        player.deathTime = 0;
        player.fallDistance = 0;
        player.clearFire();
        Invincibility.grant(player, settings.invincibilityTicks());
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1F, 1F);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ChestplateRevivalMessage(player.getUUID(), player.level().dimension().location()));
        return true;
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HELMETS.remove(player);
            CHESTPLATES.remove(player);
        }
    }
}
