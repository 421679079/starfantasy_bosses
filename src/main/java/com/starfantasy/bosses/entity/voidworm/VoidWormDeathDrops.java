package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import com.starfantasy.library.network.ScreenShakeMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import net.minecraftforge.network.PacketDistributor;

final class VoidWormDeathDrops {
    static void explode(VoidWormEntity node, boolean head) {
        if (head && node.isHopeDying()) {
            node.syncDeathStarfall();
            VoidWormSounds.playInDimension(node, StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), 15F, 1F);
            StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.DIMENSION.with(() -> node.level().dimension()),
                    new ScreenShakeMessage(0, 5, 35, 1.5F));
            return;
        }
        var server = (ServerLevel)node.level();
        var burst = StarFantasyBossEntityRegistry.VOID_WORM_DEATH_BURST.get().create(server);
        if (burst != null) {
            burst.initializeBurst(node.position(), head ? VoidWormTuning.HEAD_DEATH_BURST_SCALE : VoidWormTuning.BODY_DEATH_BURST_SCALE);
            server.addFreshEntity(burst);
        }
        VoidWormSounds.play(node, head ? StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get() : SoundEvents.GENERIC_EXPLODE, 15F);
    }

    private VoidWormDeathDrops() {}
}
