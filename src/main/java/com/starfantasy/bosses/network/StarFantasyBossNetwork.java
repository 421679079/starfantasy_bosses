package com.starfantasy.bosses.network;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import java.util.Optional;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class StarFantasyBossNetwork {
    private static final String PROTOCOL_VERSION = "121";
    private static final float DEFAULT_INSTANT_TELEPORT_SCALE = 6.0F;
    private static final float DEFAULT_INSTANT_TELEPORT_BLINK_VOLUME = 1.5F;
    private static int nextPacketId;

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            StarFantasyBossesMod.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private StarFantasyBossNetwork() {
    }

    public static void register() {
        INSTANCE.registerMessage(nextPacketId++,CreationConsoleActionMessage.class,CreationConsoleActionMessage::encode,CreationConsoleActionMessage::decode,CreationConsoleActionMessage::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++,CreationConsoleStateMessage.class,CreationConsoleStateMessage::encode,CreationConsoleStateMessage::decode,CreationConsoleStateMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,DimensionMonitorActionMessage.class,DimensionMonitorActionMessage::encode,DimensionMonitorActionMessage::decode,DimensionMonitorActionMessage::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++,DimensionMonitorStateMessage.class,DimensionMonitorStateMessage::encode,DimensionMonitorStateMessage::decode,DimensionMonitorStateMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,CreationPowerMessage.class,CreationPowerMessage::encode,CreationPowerMessage::decode,CreationPowerMessage::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++,CreationPowerStateMessage.class,CreationPowerStateMessage::encode,CreationPowerStateMessage::decode,CreationPowerStateMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ThreeRealmsExplosionMessage.class, ThreeRealmsExplosionMessage::encode,
                ThreeRealmsExplosionMessage::decode, ThreeRealmsExplosionMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, VoidWormWebArenaMessage.class, VoidWormWebArenaMessage::encode,
                VoidWormWebArenaMessage::decode, VoidWormWebArenaMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, VoidWormStarfallMessage.class, VoidWormStarfallMessage::encode,
                VoidWormStarfallMessage::decode, VoidWormStarfallMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, CreationHaloToggleMessage.class, CreationHaloToggleMessage::encode,
                CreationHaloToggleMessage::decode, CreationHaloToggleMessage::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, CreationHaloStateMessage.class, CreationHaloStateMessage::encode,
                CreationHaloStateMessage::decode, CreationHaloStateMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, FleurdelysSwordSettingsMessage.class, FleurdelysSwordSettingsMessage::encode,
                FleurdelysSwordSettingsMessage::decode, FleurdelysSwordSettingsMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, MoonGuardActivationMessage.class, MoonGuardActivationMessage::encode,
                MoonGuardActivationMessage::decode, MoonGuardActivationMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,VoidWormSupportMessage.class,VoidWormSupportMessage::encode,VoidWormSupportMessage::decode,
                VoidWormSupportMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,VoidWormHopeSceneMessage.class,VoidWormHopeSceneMessage::encode,VoidWormHopeSceneMessage::decode,
                VoidWormHopeSceneMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,VoidWormHopeReleaseMessage.class,VoidWormHopeReleaseMessage::encode,VoidWormHopeReleaseMessage::decode,
                VoidWormHopeReleaseMessage::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++,BossSubtitleMessage.class,
                BossSubtitleMessage::encode,BossSubtitleMessage::decode,
                BossSubtitleMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,VoidWormExecutionMessage.class,
                VoidWormExecutionMessage::encode,VoidWormExecutionMessage::decode,
                VoidWormExecutionMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, DeniaBossBarMessage.class,
                DeniaBossBarMessage::encode, DeniaBossBarMessage::decode,
                DeniaBossBarMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, CorruptedHeroBossBarMessage.class,
                CorruptedHeroBossBarMessage::encode,
                CorruptedHeroBossBarMessage::decode,
                CorruptedHeroBossBarMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, DeniaClawSlashMessage.class,
                DeniaClawSlashMessage::encode,
                DeniaClawSlashMessage::decode,
                DeniaClawSlashMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, DeniaInstantTeleportMessage.class,
                DeniaInstantTeleportMessage::encode,
                DeniaInstantTeleportMessage::decode,
                DeniaInstantTeleportMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, VoidWormDiveWaveMessage.class,
                VoidWormDiveWaveMessage::encode, VoidWormDiveWaveMessage::decode,
                VoidWormDiveWaveMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ThreeRealmsBlockMessage.class,
                ThreeRealmsBlockMessage::encode, ThreeRealmsBlockMessage::decode,
                ThreeRealmsBlockMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ChestplateRevivalMessage.class,
                ChestplateRevivalMessage::encode, ChestplateRevivalMessage::decode,
                ChestplateRevivalMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, BootSkillInputMessage.class,
                BootSkillInputMessage::encode, BootSkillInputMessage::decode,
                BootSkillInputMessage::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, BootDashMessage.class,
                BootDashMessage::encode, BootDashMessage::decode,
                BootDashMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ExostriderSoundMessage.class,
                ExostriderSoundMessage::encode, ExostriderSoundMessage::decode,
                ExostriderSoundMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, VoidWormBossBarMessage.class,
                VoidWormBossBarMessage::encode, VoidWormBossBarMessage::decode,
                VoidWormBossBarMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, CreationCastMessage.class, CreationCastMessage::encode,
                CreationCastMessage::decode, CreationCastMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, SeraphShieldMessage.class, SeraphShieldMessage::encode,
                SeraphShieldMessage::decode, SeraphShieldMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, CreationTransferMessage.class, CreationTransferMessage::encode,
                CreationTransferMessage::decode, CreationTransferMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++,LifeRayMessage.class,LifeRayMessage::encode,LifeRayMessage::decode,LifeRayMessage::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, YayaChestPickupMessage.class, YayaChestPickupMessage::encode,
                YayaChestPickupMessage::decode, YayaChestPickupMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, WeaponGuardInputMessage.class, WeaponGuardInputMessage::encode,
                WeaponGuardInputMessage::decode, WeaponGuardInputMessage::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, WeaponGuardHudMessage.class, WeaponGuardHudMessage::encode,
                WeaponGuardHudMessage::decode, WeaponGuardHudMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, WeaponGuardPoseMessage.class, WeaponGuardPoseMessage::encode,
                WeaponGuardPoseMessage::decode, WeaponGuardPoseMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, StarsteelSettingsMessage.class, StarsteelSettingsMessage::encode,
                StarsteelSettingsMessage::decode, StarsteelSettingsMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ThrenodianBlurMessage.class, ThrenodianBlurMessage::encode,
                ThrenodianBlurMessage::decode, ThrenodianBlurMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, ThrenodianChargeMessage.class, ThrenodianChargeMessage::encode,
                ThrenodianChargeMessage::decode, ThrenodianChargeMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, PolearmNetwork.Input.class, PolearmNetwork.Input::encode,
                PolearmNetwork.Input::decode, PolearmNetwork.Input::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, PolearmNetwork.ShotAim.class, PolearmNetwork.ShotAim::encode,
                PolearmNetwork.ShotAim::decode, PolearmNetwork.ShotAim::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        INSTANCE.registerMessage(nextPacketId++, PolearmNetwork.Motion.class, PolearmNetwork.Motion::encode,
                PolearmNetwork.Motion::decode, PolearmNetwork.Motion::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, PolearmNetwork.SweepLift.class, PolearmNetwork.SweepLift::encode,
                PolearmNetwork.SweepLift::decode, PolearmNetwork.SweepLift::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, StaffSlamMessage.class, StaffSlamMessage::encode,
                StaffSlamMessage::decode, StaffSlamMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, StaffFieldMessage.class, StaffFieldMessage::encode,
                StaffFieldMessage::decode, StaffFieldMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, StaffBeamMessage.class, StaffBeamMessage::encode,
                StaffBeamMessage::decode, StaffBeamMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, GraderPullMessage.class, GraderPullMessage::encode,
                GraderPullMessage::decode, GraderPullMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        INSTANCE.registerMessage(nextPacketId++, WeaponProfilesMessage.class, WeaponProfilesMessage::encode,
                WeaponProfilesMessage::decode, WeaponProfilesMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void showYayaChestPickup(YayaEntity pet, BlockPos chest, ItemStack stack) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> pet), new YayaChestPickupMessage(pet.getId(), chest, stack.copyWithCount(1)));
    }

    public static void cancelYayaChestPickup(YayaEntity pet) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> pet), new YayaChestPickupMessage(pet.getId(), pet.blockPosition(), ItemStack.EMPTY));
    }

    public static void syncDiveWave(com.starfantasy.bosses.entity.voidworm.VoidWormDiveWaveEntity wave,boolean remove) {
        INSTANCE.send(PacketDistributor.DIMENSION.with(()->wave.level().dimension()),
                new VoidWormDiveWaveMessage(wave.getUUID(),wave.level().dimension().location(),wave.position(),wave.startTime(),wave.processedAge(),remove));
    }

    public static void showDeniaBossBar(ServerPlayer player, UUID id, DeniaEntity boss) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new DeniaBossBarMessage(id, boss.getId(), false));
    }
    public static void hideDeniaBossBar(ServerPlayer player, UUID id) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new DeniaBossBarMessage(id, -1, true));
    }

    public static void showCorruptedHeroBossBar(ServerPlayer player, UUID bossEventId, CorruptedHeroEntity boss) {
        if (player == null || bossEventId == null || boss == null) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new CorruptedHeroBossBarMessage(bossEventId, boss.getId(), false));
    }

    public static void hideCorruptedHeroBossBar(ServerPlayer player, UUID bossEventId) {
        if (player == null || bossEventId == null) {
            return;
        }
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new CorruptedHeroBossBarMessage(bossEventId, -1, true));
    }

    public static void showDeniaClawSlash(Entity source, Vec3 origin, Vec3 forward,
                                          int style, float scale) {
        if (source == null || origin == null || forward == null || forward.lengthSqr() <= 1.0E-6D) {
            return;
        }
        Vec3 normalizedForward = forward.normalize();
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> source),
                new DeniaClawSlashMessage(
                        origin.x, origin.y, origin.z,
                        (float) normalizedForward.x, (float) normalizedForward.z,
                        style, scale));
    }

    public static void showDeniaInstantTeleport(DeniaEntity source, Vec3 from, Vec3 to) {
        if (source == null || from == null || to == null) {
            return;
        }
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> source),
                new DeniaInstantTeleportMessage(
                        source.getId(),
                        from.x, from.y, from.z,
                        to.x, to.y, to.z,
                        source.getBbHeight() * 0.5F,
                        DEFAULT_INSTANT_TELEPORT_SCALE,
                        DEFAULT_INSTANT_TELEPORT_BLINK_VOLUME));
    }

    public static void showDeniaInstantTeleportEffect(Entity source, Vec3 from, Vec3 to,
                                                       float visualYOffset) {
        showDeniaInstantTeleportEffect(source, from, to, visualYOffset,
                DEFAULT_INSTANT_TELEPORT_SCALE, DEFAULT_INSTANT_TELEPORT_BLINK_VOLUME);
    }

    public static void showDeniaInstantTeleportEffect(Entity source, Vec3 from, Vec3 to,
                                                       float visualYOffset, float visualScale,
                                                       float blinkVolume) {
        if (source == null || from == null || to == null) {
            return;
        }
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> source),
                new DeniaInstantTeleportMessage(
                        source.getId(),
                        from.x, from.y, from.z,
                        to.x, to.y, to.z,
                        visualYOffset,
                        visualScale,
                        blinkVolume));
    }
}
