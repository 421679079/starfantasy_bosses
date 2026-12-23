package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.VoidWormConfig;
import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class AlephOneLootDisplayEntity extends Mob {
    public static final float DISPLAY_SCALE = 5F;
    private final long previewStarted = Util.getMillis();

    public AlephOneLootDisplayEntity(EntityType<? extends AlephOneLootDisplayEntity> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setInvulnerable(true);
        setSilent(true);
        noPhysics = true;
        xpReward = VoidWormConfig.deathExperience();
    }

    public int previewFrame() {
        long age = Math.max(0, (Util.getMillis() - previewStarted) / 50);
        return age < 13 ? (int)age : 13 + (int)((age - 13) % 7);
    }

    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean isPushable() { return false; }

    @SubscribeEvent
    public static void preventWorldSpawn(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof AlephOneLootDisplayEntity) event.setCanceled(true);
    }
}
