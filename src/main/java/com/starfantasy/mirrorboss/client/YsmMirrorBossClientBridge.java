package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.authlib.GameProfile;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.library.vfx.client.afterimage.StarFantasyAfterimageClient;
import com.starfantasy.mirrorboss.compat.ysm.YsmCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class YsmMirrorBossClientBridge {
    public enum RenderResult {
        RENDERED,
        FALLBACK,
        SKIP_FALLBACK
    }

    private static final String YSM_RENDERERS_CLASS = "com.elfmcys.yesstevemodel.OOoO00ooO00OOO00O0o0000O";
    private static final String YSM_PLAYER_CAPABILITY_CLASS = "com.elfmcys.yesstevemodel.O0OooOo0oOOoOoOoOooO000o";
    private static final String YSM_PLAYER_CAPABILITY_FIELD = "Oo0Oo0o00O00Oo0OOoOOoooo";
    private static final String YSM_GET_PLAYER_RENDERER_METHOD = "Oo0Oo0o00O00Oo0OOoOOoooo";
    private static final String YSM_RENDER_PLAYER_METHOD = "Oo0Oo0o00O00Oo0OOoOOoooo";
    private static final String YSM_MODEL_ENABLED_METHOD = "o0ooooOo0o000OOo0oO00OoO";
    private static final String YSM_MODEL_ID_METHOD = "ooooO0o00oO0Oo0OOo0O0O0o";
    private static final String YSM_TEXTURE_ID_METHOD = "oOoO0Oo0oO0o00O0oO0ooooo";
    private static final String YSM_SET_MODEL_METHOD = "Oo0Oo0o00O00Oo0OOoOOoooo";

    private static final Set<UUID> MISSING_TARGET_LOGGED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> MISSING_MODEL_LOGGED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> MISSING_PROXY_CAPABILITY_LOGGED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, MirrorBossProxyPlayer> PROXY_PLAYERS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> RENDERED_MODEL_LOGGED = new ConcurrentHashMap<>();
    private static final double UNENGAGED_FAKE_RIDE_PROXY_Y_OFFSET = -0.70D;

    private static Capability<?> playerCapability;
    private static Method playerModelEnabledMethod;
    private static Method modelIdMethod;
    private static Method textureIdMethod;
    private static Method setModelMethod;
    private static Object playerRenderer;
    private static Method renderPlayerMethod;
    private static boolean lookupAttempted;
    private static boolean lookupWarned;
    private static boolean renderWarned;

    private YsmMirrorBossClientBridge() {
    }

    public static void clearCaches() {
        MISSING_TARGET_LOGGED.clear();
        MISSING_MODEL_LOGGED.clear();
        MISSING_PROXY_CAPABILITY_LOGGED.clear();
        PROXY_PLAYERS.clear();
        RENDERED_MODEL_LOGGED.clear();
    }

    public static void applyBladeMotion(int entityId, String comboId, boolean clearAnimationLayer) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || comboId == null || comboId.isBlank()) {
            return;
        }

        Entity entity = level.getEntity(entityId);
        if (!(entity instanceof MirrorBossEntity boss)) {
            return;
        }

        com.starfantasy.mirrorboss.animation.MirrorBladeMotion.play(boss, new ResourceLocation(comboId), clearAnimationLayer);
    }

    public static boolean tryRender(MirrorBossEntity boss, float entityYaw, float partialTick,
                                    PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        return renderMirrorBoss(boss, entityYaw, partialTick, poseStack, buffer, packedLight) == RenderResult.RENDERED;
    }

    public static RenderResult renderMirrorBoss(MirrorBossEntity boss, float entityYaw, float partialTick,
                                                PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (!YsmCompat.isLoaded()) {
            return RenderResult.FALLBACK;
        }

        UUID targetUuid = boss.getMirrorTargetUuid().orElse(null);
        if (targetUuid == null) {
            return RenderResult.FALLBACK;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return fallbackForMissingYsmState(boss);
        }

        Player target = level.getPlayerByUUID(targetUuid);
        if (!(target instanceof AbstractClientPlayer)) {
            if (MISSING_TARGET_LOGGED.add(targetUuid)) {
                StarFantasyMirrorBossMod.LOGGER.info("YSM mirror render skipped for boss {}: target player {} is not loaded on this client.",
                        boss.getStringUUID(), targetUuid);
            }
            return fallbackForMissingYsmState(boss);
        }

        Object targetModelData = getYsmModelData(target);
        YsmModelSelection modelSelection = getTargetModelSelection(targetModelData);
        if (modelSelection == null) {
            if (MISSING_MODEL_LOGGED.add(targetUuid)) {
                StarFantasyMirrorBossMod.LOGGER.info("YSM mirror render skipped for boss {}: target player {} has no active YSM player model.",
                        boss.getStringUUID(), target.getGameProfile().getName());
            }
            return fallbackForMissingYsmState(boss);
        }

        MirrorBossProxyPlayer proxy = getProxyPlayer(level, boss, target);
        syncProxyWithBoss(proxy, boss, entityYaw, true);
        if (!applyModelSelection(proxy, modelSelection)) {
            if (MISSING_PROXY_CAPABILITY_LOGGED.add(boss.getUUID())) {
                StarFantasyMirrorBossMod.LOGGER.warn("YSM mirror render skipped for boss {}: proxy player has no YSM capability.",
                        boss.getStringUUID());
            }
            return fallbackForMissingYsmState(boss);
        }

        Method method = getRenderPlayerMethod();
        Object renderer = playerRenderer;
        if (method == null || renderer == null) {
            return fallbackForMissingYsmState(boss);
        }

        try {
            float proxyYaw = Mth.rotLerp(partialTick, proxy.yBodyRotO, proxy.yBodyRot);
            method.invoke(renderer, proxy, proxyYaw, partialTick, poseStack, buffer, packedLight);
            String renderSignature = modelSelection.modelId() + "|" + modelSelection.textureId();
            String previousSignature = RENDERED_MODEL_LOGGED.put(boss.getUUID(), renderSignature);
            if (!renderSignature.equals(previousSignature)) {
                StarFantasyMirrorBossMod.LOGGER.info("YSM mirror render active: boss {} uses model '{}' texture '{}' copied from target player {}.",
                        boss.getStringUUID(), modelSelection.modelId(), modelSelection.textureId(),
                        target.getGameProfile().getName());
            }
            return RenderResult.RENDERED;
        } catch (IllegalAccessException | InvocationTargetException exception) {
            if (!renderWarned) {
                renderWarned = true;
                Throwable cause = exception instanceof InvocationTargetException invocation
                        ? invocation.getTargetException()
                        : exception;
                StarFantasyMirrorBossMod.LOGGER.warn("YSM mirror render failed for boss {} and target player {}.",
                        boss.getStringUUID(), target.getGameProfile().getName(), cause);
            }
            return fallbackForMissingYsmState(boss);
        }
    }

    private static RenderResult fallbackForMissingYsmState(MirrorBossEntity boss) {
        return boss instanceof MirrorBossFutureShadowEntity ? RenderResult.SKIP_FALLBACK : RenderResult.FALLBACK;
    }

    public static boolean tryRenderAfterimage(MirrorBossEntity boss, StarFantasyAfterimageClient.Afterimage afterimage,
                                              float partialTick, PoseStack poseStack,
                                              MultiBufferSource buffer, int packedLight) {
        if (!YsmCompat.isLoaded()) {
            return false;
        }

        UUID targetUuid = boss.getMirrorTargetUuid().orElse(null);
        if (targetUuid == null) {
            return false;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return false;
        }

        Player target = level.getPlayerByUUID(targetUuid);
        if (!(target instanceof AbstractClientPlayer)) {
            return false;
        }

        Object targetModelData = getYsmModelData(target);
        YsmModelSelection modelSelection = getTargetModelSelection(targetModelData);
        if (modelSelection == null) {
            return false;
        }

        MirrorBossProxyPlayer proxy = getProxyPlayer(level, boss, target);
        syncProxyWithBoss(proxy, boss, afterimage.yaw(), false);
        syncProxyWithAfterimage(proxy, afterimage);
        if (!applyModelSelection(proxy, modelSelection)) {
            return false;
        }

        Method method = getRenderPlayerMethod();
        Object renderer = playerRenderer;
        if (method == null || renderer == null) {
            return false;
        }

        try {
            float proxyYaw = Mth.rotLerp(partialTick, proxy.yBodyRotO, proxy.yBodyRot);
            method.invoke(renderer, proxy, proxyYaw, partialTick, poseStack, buffer, packedLight);
            return true;
        } catch (IllegalAccessException | InvocationTargetException exception) {
            if (!renderWarned) {
                renderWarned = true;
                Throwable cause = exception instanceof InvocationTargetException invocation
                        ? invocation.getTargetException()
                        : exception;
                StarFantasyMirrorBossMod.LOGGER.warn("YSM mirror afterimage render failed for boss {} and target player {}.",
                        boss.getStringUUID(), target.getGameProfile().getName(), cause);
            }
            return false;
        }
    }

    private static Object getYsmModelData(Player player) {
        Capability<?> capability = getPlayerCapability();
        if (capability == null) {
            return null;
        }

        LazyOptional<?> optional = getCapability(player, capability);
        return optional.orElse(null);
    }

    private static YsmModelSelection getTargetModelSelection(Object modelData) {
        if (modelData == null || !isYsmModelEnabled(modelData)) {
            return null;
        }

        String modelId = getStringMethodResult(modelData, getModelIdMethod(modelData));
        String textureId = getStringMethodResult(modelData, getTextureIdMethod(modelData));
        if (modelId == null || modelId.isBlank()) {
            return null;
        }
        return new YsmModelSelection(modelId, textureId == null ? "" : textureId);
    }

    private static boolean isYsmModelEnabled(Object modelData) {
        Method enabledMethod = getPlayerModelEnabledMethod(modelData);
        if (enabledMethod == null) {
            return true;
        }

        try {
            Object result = enabledMethod.invoke(modelData);
            return result instanceof Boolean enabled && enabled;
        } catch (IllegalAccessException | InvocationTargetException exception) {
            return false;
        }
    }

    private static boolean applyModelSelection(Player proxy, YsmModelSelection modelSelection) {
        Object proxyModelData = getYsmModelData(proxy);
        if (proxyModelData == null) {
            return false;
        }

        Method method = getSetModelMethod(proxyModelData);
        if (method == null) {
            return false;
        }

        try {
            method.invoke(proxyModelData, modelSelection.modelId(), modelSelection.textureId());
            return true;
        } catch (IllegalAccessException | InvocationTargetException exception) {
            if (!renderWarned) {
                renderWarned = true;
                StarFantasyMirrorBossMod.LOGGER.warn("YSM mirror render failed while applying model '{}' texture '{}'.",
                        modelSelection.modelId(), modelSelection.textureId(), exception);
            }
            return false;
        }
    }

    private static String getStringMethodResult(Object target, Method method) {
        if (method == null) {
            return null;
        }

        try {
            Object result = method.invoke(target);
            return result instanceof String string ? string : null;
        } catch (IllegalAccessException | InvocationTargetException exception) {
            return null;
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static LazyOptional<?> getCapability(Player player, Capability<?> capability) {
        return player.getCapability((Capability) capability);
    }

    private static Capability<?> getPlayerCapability() {
        if (lookupAttempted) {
            return playerCapability;
        }

        lookupAttempted = true;
        try {
            Class<?> capabilityClass = Class.forName(YSM_PLAYER_CAPABILITY_CLASS);
            Field field = capabilityClass.getDeclaredField(YSM_PLAYER_CAPABILITY_FIELD);
            field.setAccessible(true);
            playerCapability = (Capability<?>) field.get(null);
        } catch (ClassNotFoundException | NoSuchFieldException | IllegalAccessException exception) {
            warnLookupFailure("YSM player capability", exception);
        }
        return playerCapability;
    }

    private static Method getPlayerModelEnabledMethod(Object modelData) {
        if (playerModelEnabledMethod != null) {
            return playerModelEnabledMethod;
        }

        try {
            playerModelEnabledMethod = modelData.getClass().getMethod(YSM_MODEL_ENABLED_METHOD);
            playerModelEnabledMethod.setAccessible(true);
            return playerModelEnabledMethod;
        } catch (NoSuchMethodException exception) {
            return null;
        }
    }

    private static Method getModelIdMethod(Object modelData) {
        if (modelIdMethod != null) {
            return modelIdMethod;
        }

        try {
            modelIdMethod = modelData.getClass().getMethod(YSM_MODEL_ID_METHOD);
            modelIdMethod.setAccessible(true);
            return modelIdMethod;
        } catch (NoSuchMethodException exception) {
            warnLookupFailure("YSM player model id reader", exception);
            return null;
        }
    }

    private static Method getTextureIdMethod(Object modelData) {
        if (textureIdMethod != null) {
            return textureIdMethod;
        }

        try {
            textureIdMethod = modelData.getClass().getMethod(YSM_TEXTURE_ID_METHOD);
            textureIdMethod.setAccessible(true);
            return textureIdMethod;
        } catch (NoSuchMethodException exception) {
            warnLookupFailure("YSM player texture id reader", exception);
            return null;
        }
    }

    private static Method getSetModelMethod(Object modelData) {
        if (setModelMethod != null) {
            return setModelMethod;
        }

        try {
            setModelMethod = modelData.getClass().getMethod(YSM_SET_MODEL_METHOD, String.class, String.class);
            setModelMethod.setAccessible(true);
            return setModelMethod;
        } catch (NoSuchMethodException exception) {
            warnLookupFailure("YSM player model writer", exception);
            return null;
        }
    }

    private static Method getRenderPlayerMethod() {
        if (renderPlayerMethod != null) {
            return renderPlayerMethod;
        }

        try {
            Class<?> renderersClass = Class.forName(YSM_RENDERERS_CLASS);
            Method getRendererMethod = renderersClass.getDeclaredMethod(YSM_GET_PLAYER_RENDERER_METHOD);
            getRendererMethod.setAccessible(true);
            playerRenderer = getRendererMethod.invoke(null);
            renderPlayerMethod = playerRenderer.getClass().getMethod(
                    YSM_RENDER_PLAYER_METHOD,
                    Player.class,
                    float.class,
                    float.class,
                    PoseStack.class,
                    MultiBufferSource.class,
                    int.class);
            renderPlayerMethod.setAccessible(true);
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException |
                 InvocationTargetException exception) {
            warnLookupFailure("YSM player renderer", exception);
        }
        return renderPlayerMethod;
    }

    private static void warnLookupFailure(String part, Throwable exception) {
        if (!lookupWarned) {
            lookupWarned = true;
            StarFantasyMirrorBossMod.LOGGER.warn("YSM is loaded, but mirror boss could not find the {} bridge.", part, exception);
        }
    }

    private static MirrorBossProxyPlayer getProxyPlayer(ClientLevel level, MirrorBossEntity boss, Player target) {
        MirrorBossProxyPlayer existing = PROXY_PLAYERS.get(boss.getUUID());
        String proxyName = getProxyName(boss);
        if (existing != null && existing.level() == level
                && proxyName.equals(existing.getGameProfile().getName())
                && existing.sourceBoss == boss && existing.sourceTarget == target
                && existing.appearanceVersion == boss.getAppearanceVersion()
                && boss.tickCount >= existing.tickCount) {
            return existing;
        }

        MirrorBossProxyPlayer created = new MirrorBossProxyPlayer(level, new GameProfile(boss.getUUID(), proxyName));
        created.sourceBoss = boss;
        created.sourceTarget = target;
        created.appearanceVersion = boss.getAppearanceVersion();
        PROXY_PLAYERS.put(boss.getUUID(), created);
        RENDERED_MODEL_LOGGED.remove(boss.getUUID());
        MISSING_PROXY_CAPABILITY_LOGGED.remove(boss.getUUID());
        MISSING_TARGET_LOGGED.remove(target.getUUID());
        MISSING_MODEL_LOGGED.remove(target.getUUID());
        if (existing != null) {
            StarFantasyMirrorBossMod.LOGGER.info(
                    "YSM mirror proxy rebuilt for boss {}: bossChanged={} targetChanged={} appearance={} -> {} tick={} -> {}.",
                    boss.getStringUUID(), existing.sourceBoss != boss, existing.sourceTarget != target,
                    existing.appearanceVersion, boss.getAppearanceVersion(), existing.tickCount, boss.tickCount);
        }
        return created;
    }

    private static String getProxyName(MirrorBossEntity boss) {
        String name = boss.getMirrorTargetName();
        if (name == null || name.isBlank()) {
            name = "MirrorBoss";
        }
        return name.length() > 16 ? name.substring(0, 16) : name;
    }

    private static void syncProxyWithBoss(MirrorBossProxyPlayer proxy, MirrorBossEntity boss, float renderEntityYaw,
                                          boolean debugYaw) {
        proxy.sourceBoss = boss;
        Entity actualVehicle = boss.getVehicle();
        boolean useFakeUnengagedRide = boss.isMirrorUnengaged() && actualVehicle == null;
        double visualYOffset = useFakeUnengagedRide ? UNENGAGED_FAKE_RIDE_PROXY_Y_OFFSET : 0.0D;
        proxy.setPos(boss.getX(), boss.getY() + visualYOffset, boss.getZ());
        proxy.xo = boss.xo;
        proxy.yo = boss.yo + visualYOffset;
        proxy.zo = boss.zo;
        boolean forceForwardRunVisual = boss instanceof MirrorBossFutureShadowEntity shadow
                && shadow.hasPhase2VisualForwardInput();
        proxy.setDeltaMovement(forceForwardRunVisual ? Vec3.ZERO : boss.getDeltaMovement());
        proxy.setOnGround(forceForwardRunVisual || boss.onGround());
        proxy.setMirrorVehicle(useFakeUnengagedRide ? boss : actualVehicle);
        proxy.xxa = 0.0F;
        proxy.yya = 0.0F;
        proxy.zza = forceForwardRunVisual
                ? ((MirrorBossFutureShadowEntity) boss).getPhase2VisualForwardInput()
                : boss.zza;
        proxy.setSprinting(forceForwardRunVisual || boss.isSprinting());
        proxy.tickCount = boss.tickCount;
        syncProxyWalkAnimation(proxy, boss);

        boolean flightRotation = boss.hasMirrorFlightRotation();
        float yaw = flightRotation ? boss.getMirrorFlightYaw() : boss.getYRot();
        float pitch = flightRotation ? boss.getMirrorFlightPitch() : boss.getXRot();
        proxy.setYRot(yaw);
        proxy.yRotO = flightRotation ? yaw : boss.yRotO;
        proxy.setXRot(pitch);
        proxy.xRotO = flightRotation ? pitch : boss.xRotO;
        proxy.yBodyRot = flightRotation ? yaw : boss.yBodyRot;
        proxy.yBodyRotO = flightRotation ? yaw : boss.yBodyRotO;
        proxy.yHeadRot = flightRotation ? yaw : boss.yHeadRot;
        proxy.yHeadRotO = flightRotation ? yaw : boss.yHeadRotO;
        if (debugYaw) {
            debugYawSync(proxy, boss, renderEntityYaw);
        }

        Pose pose = boss.getPose();
        if (!boss.isPassenger() && !boss.isMirrorUnengaged() && pose == Pose.SITTING) {
            pose = Pose.STANDING;
        }
        if (forceForwardRunVisual) {
            pose = Pose.STANDING;
        }
        proxy.setPose(pose);
        proxy.setMirrorFallFlyingFlag(!forceForwardRunVisual && boss.isFallFlying());
        proxy.setMirrorCreativeFlyingVisual(!forceForwardRunVisual && boss.isMirrorCreativeFlyingVisualActive());
        proxy.hurtTime = boss.hurtTime;
        proxy.hurtDuration = boss.hurtDuration;
        proxy.deathTime = boss.deathTime;
        proxy.attackAnim = boss.attackAnim;
        proxy.oAttackAnim = boss.oAttackAnim;
        proxy.setCustomName(boss.getCustomName());
        proxy.setCustomNameVisible(boss.isCustomNameVisible());
        proxy.setInvisible(boss.isInvisible());

        proxy.setItemSlot(EquipmentSlot.MAINHAND, boss.getMainHandItem().copy());
        proxy.setItemSlot(EquipmentSlot.OFFHAND, boss.getOffhandItem().copy());
        proxy.setItemSlot(EquipmentSlot.HEAD, boss.getItemBySlot(EquipmentSlot.HEAD).copy());
        proxy.setItemSlot(EquipmentSlot.CHEST, boss.getItemBySlot(EquipmentSlot.CHEST).copy());
        proxy.setItemSlot(EquipmentSlot.LEGS, boss.getItemBySlot(EquipmentSlot.LEGS).copy());
        proxy.setItemSlot(EquipmentSlot.FEET, boss.getItemBySlot(EquipmentSlot.FEET).copy());
        if (boss.isMirrorBowVisualActive()) {
            if (!proxy.isNativeUsingMainHand()) {
                proxy.startUsingItem(InteractionHand.MAIN_HAND);
            }
            proxy.setMirrorBowUseVisual(true, proxy.getMainHandItem().getUseDuration());
        } else if (proxy.isUsingItem()) {
            proxy.setMirrorBowUseVisual(false, 0);
            proxy.stopUsingItem();
        } else {
            proxy.setMirrorBowUseVisual(false, 0);
        }
    }

    private static void syncProxyWithAfterimage(MirrorBossProxyPlayer proxy, StarFantasyAfterimageClient.Afterimage afterimage) {
        proxy.setPos(afterimage.position().x, afterimage.position().y, afterimage.position().z);
        proxy.xo = afterimage.position().x;
        proxy.yo = afterimage.position().y;
        proxy.zo = afterimage.position().z;
        proxy.setMirrorVehicle(null);
        proxy.setDeltaMovement(0.0D, 0.0D, 0.0D);
        proxy.setYRot(afterimage.yaw());
        proxy.yRotO = afterimage.yaw();
        proxy.setXRot(afterimage.xRot());
        proxy.xRotO = afterimage.xRot();
        proxy.yBodyRot = afterimage.bodyYaw();
        proxy.yBodyRotO = afterimage.bodyYaw();
        proxy.yHeadRot = afterimage.headYaw();
        proxy.yHeadRotO = afterimage.headYaw();
        proxy.setInvisible(false);
    }

    private static void syncProxyWalkAnimation(MirrorBossProxyPlayer proxy, MirrorBossEntity boss) {
        if (proxy.lastWalkAnimationSyncTick == boss.tickCount) {
            return;
        }
        proxy.lastWalkAnimationSyncTick = boss.tickCount;

        boolean visualLocked = boss.isMirrorVisualActionLocked();
        float speed = visualLocked ? 0.0F : boss.walkAnimation.speed();
        if (!visualLocked) {
            double xMove = boss.getX() - boss.xo;
            double zMove = boss.getZ() - boss.zo;
            double horizontalMove = Math.sqrt(xMove * xMove + zMove * zMove);
            if (horizontalMove < 1.5D) {
                speed = Math.max(speed, (float) Math.min(horizontalMove * 4.0D, 1.0D));
            }
        }
        proxy.walkAnimation.update(speed, 1.0F);
    }

    private static void debugYawSync(MirrorBossProxyPlayer proxy, MirrorBossEntity boss, float renderEntityYaw) {
        if (!MirrorBossSkillConfig.settings().debugLog) {
            return;
        }

        float bossYawBodyDiff = Mth.wrapDegrees(boss.getYRot() - boss.yBodyRot);
        float bossYawHeadDiff = Mth.wrapDegrees(boss.getYRot() - boss.yHeadRot);
        float renderYawDiff = Mth.wrapDegrees(renderEntityYaw - boss.getYRot());
        boolean mismatch = Math.abs(bossYawBodyDiff) > 10.0F
                || Math.abs(bossYawHeadDiff) > 10.0F
                || Math.abs(renderYawDiff) > 10.0F;
        boolean locked = boss.isMirrorVisualActionLocked();
        boolean flightRotation = boss.hasMirrorFlightRotation();
        int interval = flightRotation ? 2 : (locked ? 5 : 20);
        if (!locked && !mismatch) {
            return;
        }
        if (boss.tickCount % interval != 0) {
            return;
        }
        if (proxy.lastYawDebugTick == boss.tickCount) {
            return;
        }

        proxy.lastYawDebugTick = boss.tickCount;
        Float motionYaw = MirrorBossEntity.yawFromHorizontalDirection(boss.getDeltaMovement());
        StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} FACING_DIAG ysm_proxy tick={} locked={} mismatch={} flightActive={} flightYaw={} flightPitch={} renderEntityYaw={} bossYRot={} bossYRotO={} bossBody={} bossBodyO={} bossHead={} bossHeadO={} proxyYRot={} proxyYRotO={} proxyXRot={} proxyXRotO={} proxyBody={} proxyBodyO={} proxyHead={} proxyHeadO={} renderYawDiff={} yawBodyDiff={} yawHeadDiff={} motionYaw={} pos={} delta={}.",
                boss.getStringUUID(), boss.tickCount, locked, mismatch, flightRotation, boss.getMirrorFlightYaw(),
                boss.getMirrorFlightPitch(), renderEntityYaw,
                boss.getYRot(), boss.yRotO, boss.yBodyRot, boss.yBodyRotO, boss.yHeadRot, boss.yHeadRotO,
                proxy.getYRot(), proxy.yRotO, proxy.getXRot(), proxy.xRotO, proxy.yBodyRot, proxy.yBodyRotO,
                proxy.yHeadRot, proxy.yHeadRotO, renderYawDiff, bossYawBodyDiff, bossYawHeadDiff, motionYaw,
                boss.position(), boss.getDeltaMovement());
    }

    private record YsmModelSelection(String modelId, String textureId) {
    }

    public static MirrorBossEntity sourceBoss(Entity entity) {
        return entity instanceof MirrorBossProxyPlayer proxy ? proxy.sourceBoss : entity instanceof MirrorBossEntity boss ? boss : null;
    }

    private static final class MirrorBossProxyPlayer extends AbstractClientPlayer {
        private MirrorBossEntity sourceBoss;
        private Player sourceTarget;
        private int appearanceVersion;
        private int lastWalkAnimationSyncTick = Integer.MIN_VALUE;
        private int lastYawDebugTick = Integer.MIN_VALUE;
        private boolean mirrorCreativeFlyingVisual;
        private boolean mirrorBowUseVisual;
        private int mirrorBowUseTicks;
        private Entity mirrorVehicle;

        private MirrorBossProxyPlayer(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        private void setMirrorFallFlyingFlag(boolean active) {
            this.setSharedFlag(7, active);
        }

        private void setMirrorVehicle(Entity vehicle) {
            this.mirrorVehicle = vehicle;
        }

        @Override
        public boolean isPassenger() {
            return this.mirrorVehicle != null || super.isPassenger();
        }

        @Override
        public Entity getVehicle() {
            return this.mirrorVehicle != null ? this.mirrorVehicle : super.getVehicle();
        }

        private void setMirrorCreativeFlyingVisual(boolean active) {
            this.mirrorCreativeFlyingVisual = active;
            this.getAbilities().mayfly = active;
            this.getAbilities().flying = active;
        }

        private boolean isNativeUsingMainHand() {
            return super.isUsingItem() && super.getUsedItemHand() == InteractionHand.MAIN_HAND;
        }

        private void setMirrorBowUseVisual(boolean active, int useTicks) {
            this.mirrorBowUseVisual = active;
            this.mirrorBowUseTicks = Math.max(0, useTicks);
        }

        @Override
        public boolean isUsingItem() {
            return this.mirrorBowUseVisual || super.isUsingItem();
        }

        @Override
        public InteractionHand getUsedItemHand() {
            return this.mirrorBowUseVisual ? InteractionHand.MAIN_HAND : super.getUsedItemHand();
        }

        @Override
        public ItemStack getUseItem() {
            return this.mirrorBowUseVisual ? this.getMainHandItem() : super.getUseItem();
        }

        @Override
        public int getTicksUsingItem() {
            return this.mirrorBowUseVisual ? this.mirrorBowUseTicks : super.getTicksUsingItem();
        }

        @Override
        public int getUseItemRemainingTicks() {
            if (!this.mirrorBowUseVisual) {
                return super.getUseItemRemainingTicks();
            }
            ItemStack useItem = this.getUseItem();
            return Math.max(0, useItem.getUseDuration() - this.mirrorBowUseTicks);
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return this.mirrorCreativeFlyingVisual;
        }

        @Override
        public Component getName() {
            Component customName = this.getCustomName();
            return customName == null ? super.getName() : customName;
        }
    }
}
