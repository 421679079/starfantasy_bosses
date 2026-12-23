package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.VoidWormConfig;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormDamage;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class VoidWormCombatEvents {
    private static final ThreadLocal<ContactDamage> CONTACT_DAMAGE = new ThreadLocal<>();

    public static boolean hurtForContact(LivingEntity victim, DamageSource source, float amount) {
        return hurtForContact(victim, source, amount, 0);
    }

    public static boolean hurtForContact(LivingEntity victim, DamageSource source, float amount, int shieldCooldown) {
        ContactDamage previous = CONTACT_DAMAGE.get();
        var contact = new ContactDamage(victim, source, new ArrayList<>(), new ArrayList<>());
        var blockingItem = victim.getUseItem().copy();
        CONTACT_DAMAGE.set(contact);
        try {
            boolean accepted = victim.hurt(source, amount);
            if (shieldCooldown > 0 && victim instanceof Player player && !blockingItem.isEmpty()
                    && contact.blocks.stream().anyMatch(block -> !block.isCanceled() && block.getBlockedDamage() > 0)) {
                player.getCooldowns().addCooldown(blockingItem.getItem(), shieldCooldown);
                player.stopUsingItem();
                player.level().broadcastEntityEvent(player, (byte)30);
            }
            return accepted && contact.events.stream().noneMatch(Event::isCanceled);
        } finally {
            if (previous == null) CONTACT_DAMAGE.remove();
            else CONTACT_DAMAGE.set(previous);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void contactAttack(LivingAttackEvent event) { observeContact(event.getEntity(), event.getSource(), event); }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void contactHurt(LivingHurtEvent event) { observeContact(event.getEntity(), event.getSource(), event); }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void contactDamage(LivingDamageEvent event) { observeContact(event.getEntity(), event.getSource(), event); }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void contactShield(ShieldBlockEvent event) {
        ContactDamage contact = CONTACT_DAMAGE.get();
        if (contact != null && contact.victim == event.getEntity() && contact.source == event.getDamageSource())
            contact.blocks.add(event);
    }

    private static void observeContact(LivingEntity victim, DamageSource source, Event event) {
        ContactDamage contact = CONTACT_DAMAGE.get();
        if (contact != null && contact.victim == victim && contact.source == source) contact.events.add(event);
    }

    private record ContactDamage(LivingEntity victim, DamageSource source, List<Event> events, List<ShieldBlockEvent> blocks) {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof VoidWormEntity
                && !VoidWormDamage.isResolved(event.getSource()) && !StarFantasyTrueKillHelper.isTrueKill(event.getSource())
                && !(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
                    && com.starfantasy.library.combat.ExecutionDeathGuard.isExecutionHit(player,event.getSource())))
            event.setAmount(event.getAmount() * (float)VoidWormConfig.damageMultiplier());
        if (event.getEntity() instanceof VoidWormEntity worm)
            event.setAmount(worm.reduceIncomingDamage(event.getSource(), event.getAmount()));
    }
    private VoidWormCombatEvents() {}
}
