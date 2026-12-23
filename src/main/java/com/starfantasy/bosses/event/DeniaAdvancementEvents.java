package com.starfantasy.bosses.event;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.effect.DeniaArenaMembership;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class DeniaAdvancementEvents {
    private static final ResourceLocation KILLED_BY_DENIA_ADVANCEMENT =
            StarFantasyBossesMod.id("killed_by_denia");

    private DeniaAdvancementEvents() {
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        UUID ownerUuid = DeniaArenaMembership.ownerUuid(player);
        Entity owner = ownerUuid == null ? null : level.getEntity(ownerUuid);
        if (!(owner instanceof DeniaEntity) || !owner.isAlive()) {
            return;
        }

        Advancement advancement = player.server.getAdvancements().getAdvancement(KILLED_BY_DENIA_ADVANCEMENT);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "denia");
        }
    }
}
