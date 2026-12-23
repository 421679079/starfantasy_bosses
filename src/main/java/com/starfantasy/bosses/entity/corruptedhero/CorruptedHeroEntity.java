package com.starfantasy.bosses.entity.corruptedhero;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.bosses.util.BossDeathExplosion;
import com.starfantasy.library.combat.CombatHealthEntity;
import com.starfantasy.library.combat.CombatHealthProtection;

import com.starfantasy.bosses.block.CorruptedHeroArenaFloorBlock;
import com.starfantasy.bosses.combat.effect.ConfiguredMobEffect;
import com.starfantasy.bosses.combat.grab.BossGrabController;
import com.starfantasy.bosses.config.CorruptedHeroConfig;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.posture.PostureHudSync;
import com.starfantasy.library.registry.StarFantasyLibraryMobEffectRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.entity.GroundRectangleWarningEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.DamageTypeTags;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CorruptedHeroEntity extends PathfinderMob implements GeoEntity, CombatHealthEntity, com.starfantasy.library.combat.EncounterDeathInventory.Encounter {
    @Override
    public boolean isInventoryProtectedParticipant(ServerPlayer player) {
        if (player.level() != this.level()) return false;
        if (this.getTarget() == player) return true;
        return this.getTarget() != null && this.isArenaBoundToStructure()
                && player.hasEffect(StarFantasyBossMobEffectRegistry.FALLING_INTO_ABYSS.get())
                && this.getBoundingBox().inflate(NEARBY_DEBUFF_RADIUS).intersects(player.getBoundingBox());
    }

    private final CombatHealthProtection healthProtection = new CombatHealthProtection();
    private DamageSource combatDamageSource;
    private static final EntityDataAccessor<String> DATA_ACTIVE_ATTACK =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_VORTEX_YAW =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_VORTEX_REVERSE =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> DATA_ATTACK_START =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DATA_FOURTH_PHASE =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SUMMON_INTRO_AGE =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_COMBAT_MUSIC_ACTIVE =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> DATA_FLOOR_WARNING =
            SynchedEntityData.defineId(CorruptedHeroEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private ArenaFloorWarning floorWarning;

    public static final int DEATH_ANIMATION_TICKS = 80;
    public static final int SUMMON_INTRO_TICKS = 80;
    private static final double SUMMON_INTRO_MIN_DISTANCE = 1.0D;
    private static final double SUMMON_INTRO_SPEED_SCALE = 0.5D;
    private static final int SUMMON_INTRO_STEP_SOUND_INTERVAL = 20;
    private static final int SUMMON_INTRO_SOUL_FIRE_INTERVAL = 2;
    private static final int SUMMON_INTRO_SOUL_FLARE_INTERVAL = 4;
    private static final int SUMMON_INTRO_GATHER_INTERVAL = 2;
    private static final double SUMMON_INTRO_SOUL_RING_RADIUS = 2.4D;
    private static final int SUMMON_INTRO_SOUL_RING_COUNT = 18;
    private static final int SUMMON_INTRO_GATHER_COUNT = 6;
    private static final double SUMMON_INTRO_GATHER_MIN_RADIUS = 5.5D;
    private static final double SUMMON_INTRO_GATHER_RADIUS_RANDOM = 4.0D;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final ChaseConfig DEFAULT_CHASE = new ChaseConfig(5, 5, 0.3D, 3.0D);
    private static final ChaseConfig NO_CHASE = new ChaseConfig(0, 0, 0.0D, 0.0D);
    private static final List<AttackMove> ATTACK_MOVES = List.of(
            move("a1", 50, 21),
            move("a2", 50, 20),
            move("a3", 50, 18),
            move("sk1", 102, 8, 20, 40, 52, 61, 83),
            move("sk2", 80, NO_CHASE, 51),
            move("sk3", 65, 35),
            move("grab", 54, 27),
            move("sk4", 50, 11, 24),
            move("sk4_kick", 82, 11, 24, 37),
            move("lion_slash", 44, 15, 30),
            move("lion_slash_combo", 72, 15, 30, 49)
    );
    private static final AttackMove PHASE_SPIRAL_ATTACK = move("spiral_slash", 65, 38);
    private static final AttackMove PHASE_RAGE_VORTEX_ATTACK = move("rage_vortex", 245, NO_CHASE);
    private static final AttackMove GRAB_FINISHER_ATTACK = move("grab_finisher", 85, NO_CHASE, 33, 60);
    private static final double ATTACK_START_RANGE = 7.0D;
    private static final double ATTACK_START_RANGE_SQR = ATTACK_START_RANGE * ATTACK_START_RANGE;
    private static final double ATTACK_RANGE = 4.0D;
    private static final double CHASE_CLOSE_RANGE = 5.0D;
    private static final double ATTACK_HEIGHT = 4.0D;
    private static final double ATTACK_WARNING_RING_RADIUS_SCALE = 4.0D / 3.0D;
    private static final double ATTACK_WARNING_HEIGHT_FRACTION = 0.55D;
    private static final double MIN_ATTACK_WARNING_HEIGHT = 1.2D;
    private static final double MAX_ATTACK_WARNING_HEIGHT = 2.8D;
    private static final double ATTACK_MIN_DOT = 0.5D;
    private static final float BASE_ATTACK_DAMAGE = 10.0F;
    private static final int ATTACK_COOLDOWN_TICKS = 20;
    private static final int DEFAULT_ATTACK_MOVE_COOLDOWN_TICKS = 160;
    private static final int SK1_ATTACK_MOVE_COOLDOWN_TICKS = 500;
    private static final int SK2_ATTACK_MOVE_COOLDOWN_TICKS = 600;
    private static final int SK4_ATTACK_MOVE_COOLDOWN_TICKS = 400;
    private static final String SK1 = "sk1";
    private static final String SK2 = "sk2";
    private static final String SK3 = "sk3";
    private static final String GRAB = "grab";
    private static final String GRAB_FINISHER = "grab_finisher";
    private static final String SK4 = "sk4";
    private static final String SK4_KICK = "sk4_kick";
    private static final String SPAWN = "spawn";
    private static final String SPIRAL_SLASH = "spiral_slash";
    private static final String RAGE_VORTEX = "rage_vortex";
    private static final String DEATH = "death";
    private static final String WALK_NAME = "walk";
    private static final String GD = "gd";
    private static final String BROKEN = "broken";
    private static final String POSTURE_STUN_IDLE = "__posture_stun_idle";
    private static final String A1 = "a1";
    private static final String A2 = "a2";
    private static final String A3 = "a3";
    private static final String LION_SLASH = "lion_slash";
    private static final String LION_SLASH_COMBO = "lion_slash_combo";
    private static final float A_COMBO_ATTACK_DAMAGE = 20.0F;
    private static final float SK1_ATTACK_DAMAGE = 15.0F;
    private static final double SK1_FINAL_SLAM_RADIUS = 4.0D;
    private static final int SK1_FINAL_HIT_INDEX = 5;
    private static final float SK3_DAMAGE = 40.0F;
    private static final float SK4_ATTACK_DAMAGE = 20.0F;
    private static final double MELEE_KNOCKBACK_HORIZONTAL_SPEED = 0.85D;
    private static final double MELEE_KNOCKBACK_UPWARD_SPEED = 0.34D;
    private static final double SLAM_FORWARD_OFFSET = 3.0D;
    private static final double LION_SLASH_FIRST_RADIUS = 4.0D;
    private static final double LION_SLASH_SECOND_RADIUS = 5.0D;
    private static final float LION_SLASH_FIRST_DAMAGE = 30.0F;
    private static final float LION_SLASH_SECOND_DAMAGE = 50.0F;
    private static final float LION_SLASH_COMBO_FINAL_MAGIC_DAMAGE = 30.0F;
    private static final float LION_SLASH_COMBO_FINAL_VOID_DAMAGE = 15.0F;
    private static final double LION_SLASH_COMBO_RECT_WIDTH = 6.0D;
    private static final double LION_SLASH_COMBO_RECT_LENGTH = 20.0D;
    private static final double LION_SLASH_COMBO_IMPACT_LENGTH = 18.0D;
    private static final float LION_SLASH_COMBO_IMPACT_SCALE = 0.75F;
    private static final double LION_SLASH_COMBO_FINAL_CHASE_DISTANCE = 0.0D;
    private static final double SK3_MIN_USE_RANGE = 8.0D;
    private static final double SK3_MIN_USE_RANGE_SQR = SK3_MIN_USE_RANGE * SK3_MIN_USE_RANGE;
    private static final double SK3_TELEPORT_STOP_DISTANCE = 3.0D;
    private static final double SK3_RECT_WIDTH = 3.0D;
    private static final double SK3_RECT_LENGTH = 4.0D;
    private static final double GRAB_TELEPORT_STOP_DISTANCE = 1.0D;
    private static final double GRAB_RECT_WIDTH = 2.0D;
    private static final double GRAB_RECT_LENGTH = 2.0D;
    private static final double GRAB_RECT_HEIGHT = 2.0D;
    private static final float GRAB_FINISHER_GRAB_DAMAGE = 5.0F;
    private static final float GRAB_FINISHER_FIRST_DAMAGE = 15.0F;
    private static final float GRAB_FINISHER_SLAM_DAMAGE = 30.0F;
    private static final double GRAB_FINISHER_SLAM_FORWARD_OFFSET = 3.0D;
    private static final double GRAB_FINISHER_SLAM_RADIUS = 4.0D;
    private static final double[][] GRAB_FINISHER_CATCH_TRAJECTORY = new double[][]{
            {0.0D, -0.36D, 0.64D, 1.19D},
            {5.0D, -0.17D, 0.39D, 1.30D},
            {10.0D, 0.08D, 0.30D, 1.50D},
            {15.0D, 0.39D, 0.66D, 1.63D},
            {20.0D, 0.14D, 2.45D, 1.63D},
            {25.0D, 0.06D, 5.45D, 2.41D},
            {30.0D, 0.06D, 4.83D, 3.73D},
            {35.0D, 0.06D, 4.16D, 3.49D},
            {40.0D, -0.05D, 4.48D, 3.34D},
            {45.0D, -0.05D, 5.90D, 1.82D},
            {50.0D, 0.12D, 4.02D, -3.43D},
            {55.0D, -0.74D, 1.26D, -3.74D},
            {56.0D, -2.10D, 1.87D, -3.15D},
            {57.0D, -0.69D, 5.26D, 2.18D},
            {58.0D, 0.85D, -0.27D, 4.25D},
            {59.0D, 0.88D, -0.18D, 4.29D},
            {60.0D, 0.95D, -0.12D, 4.38D}
    };
    private static final double SK4_KICK_RECT_WIDTH = 3.0D;
    private static final double SK4_KICK_RECT_LENGTH = 3.0D;
    private static final double SK4_KICK_RECT_HEIGHT = 3.0D;
    private static final double SK4_KICK_CHASE_CLOSE_RANGE = 8.0D;
    private static final double SK4_KICK_CHASE_CLOSE_RATIO = 0.8D;
    private static final double SK4_KICK_CHASE_FAR_FORWARD_DISTANCE = 7.0D;
    private static final int SK3_AFTERIMAGE_COUNT = 3;
    private static final int SK3_AFTERIMAGE_LIFETIME_TICKS = 8;
    private static final int SK3_AFTERIMAGE_COLOR = 0xFFFFFF;
    private static final float SK3_AFTERIMAGE_ALPHA = 0.42F;
    private static final int SK3_POST_TELEPORT_SYNC_TICKS = 5;
    private static final int RECTANGLE_WARNING_COLOR = 0xFF1F12;
    private static final int SK2_WARNING_COLOR = 0x9B3CFF;
    private static final double SK2_RECT_WIDTH = 8.0D;
    private static final double SK2_RECT_LENGTH = 24.0D;
    private static final float SK2_DAMAGE = 20.0F;
    private static final double SK2_KNOCKBACK_HORIZONTAL_SPEED = 4.0D;
    private static final double SK2_KNOCKBACK_UPWARD_SPEED = 0.45D;
    private static final double SK3_KNOCKBACK_HORIZONTAL_SPEED = SK2_KNOCKBACK_HORIZONTAL_SPEED * 0.5D;
    private static final double SK3_KNOCKBACK_UPWARD_SPEED = SK2_KNOCKBACK_UPWARD_SPEED * 0.5D;
    private static final int LION_SLASH_PHASE_THREE_SK3_BRANCH_TICK = 44;
    private static final double SK4_ECHO_RADIUS = 14.0D;
    private static final double SK4_ECHO_RECT_LENGTH = 30.0D;
    static final int SK4_ECHO_HIT_TICK = 51;
    private static final int SK4_ECHO_FADE_START_TICK = SK4_ECHO_HIT_TICK;
    static final int SK4_ECHO_FADE_TICKS = 20;
    private static final int STROLL_MIN_TICKS = 40;
    private static final int STROLL_MAX_TICKS = 40;
    private static final int STROLL_PHASE_THREE_MIN_TICKS = 30;
    private static final int STROLL_PHASE_THREE_MAX_TICKS = 30;
    private static final int STROLL_PATH_RECALC_INTERVAL = 4;
    private static final double STROLL_APPROACH_SPEED = 1.1D;
    private static final double STROLL_CLOSE_REPOSITION_DISTANCE = 0.0D;
    private static final double STROLL_CLOSE_REPOSITION_DISTANCE_SQR =
            STROLL_CLOSE_REPOSITION_DISTANCE * STROLL_CLOSE_REPOSITION_DISTANCE;
    private static final int STROLL_CLOSE_REPOSITION_CHECK_INTERVAL = 10;
    private static final double STROLL_REPOSITION_RADIUS = 3.0D;
    private static final int STROLL_REPOSITION_ATTEMPTS = 10;
    private static final int STROLL_STUCK_CHECK_INTERVAL = 20;
    private static final double STROLL_STUCK_MIN_PROGRESS_SQR = 0.12D * 0.12D;
    private static final int STROLL_STUCK_FALLBACK_COUNT = 3;
    private static final int STROLL_NAV_FAILURE_FALLBACK_COUNT = 12;
    private static final int STROLL_SPAWN_FALLBACK_COOLDOWN_TICKS = 60;
    private static final double STROLL_PARRY_DAMAGE_THRESHOLD_RATIO = 0.10D;
    private static final int STROLL_PARRY_WARNING_TICKS = 30;
    private static final int STROLL_PARRY_ORANGE_TICKS = 10;
    private static final double STROLL_PARRY_WARNING_RADIUS = 2.2D;
    private static final double STROLL_PARRY_WARNING_HEIGHT = 1.1D;
    private static final int STROLL_GUARD_TICKS = 10;
    private static final double STROLL_GUARD_KNOCKBACK_HORIZONTAL_SPEED = 0.85D;
    private static final double STROLL_GUARD_KNOCKBACK_UPWARD_SPEED = 0.34D;
    private static final double POST_STROLL_TELEPORT_DISTANCE = 4.0D;
    private static final int POST_STROLL_TELEPORT_AFTERIMAGE_COUNT = 3;
    private static final int POST_TELEPORT_ATTACK_DELAY_TICKS = 4;
    private static final double SLAM_SHAKE_RADIUS = 24.0D;
    private static final int SMALL_SLAM_SHAKE_TICKS = 8;
    private static final int LARGE_SLAM_SHAKE_TICKS = 14;
    private static final float SMALL_SLAM_SHAKE_INTENSITY = 0.65F;
    private static final float LARGE_SLAM_SHAKE_INTENSITY = 1.35F;
    private static final int LINE_SLAM_SHAKE_TICKS = 7;
    private static final float LINE_SLAM_SHAKE_INTENSITY = 0.75F;
    private static final float LINE_SLAM_STOMP_VOLUME = 0.55F;
    private static final int SK2_LINE_SLAM_SHAKE_TICKS = 8;
    private static final float SK2_LINE_SLAM_SHAKE_INTENSITY = 0.9F;
    private static final float SK2_LINE_SLAM_STOMP_VOLUME = 0.65F;
    private static final int PHASE_SPAWN_DURATION_TICKS = 40;
    private static final int PHASE_ROAR_START_TICK = 10;
    private static final int PHASE_ROAR_COUNT = 10;
    private static final int PHASE_ROAR_INTERVAL_TICKS = 2;
    private static final double PHASE_ROAR_START_SIZE = 1.4D;
    private static final int PHASE_ROAR_TICKS = 12;
    private static final double PHASE_ROAR_END_SIZE = 9.5D;
    private static final double PHASE_ONE_HEALTH_THRESHOLD = 0.75D;
    private static final double PHASE_TWO_HEALTH_THRESHOLD = 0.5D;
    private static final double PHASE_THREE_HEALTH_THRESHOLD = 0.25D;
    private static final double PHASE_SPIRAL_RADIUS = 8.0D;
    private static final float PHASE_SPIRAL_VOID_DAMAGE = 20.0F;
    private static final double PHASE_SPIRAL_SAFE_DISTANCE = 3.0D;
    private static final double PHASE_SPIRAL_CLOSE_RATIO = 0.3D;
    private static final double PHASE_SPIRAL_SLAM_EFFECT_RADIUS = 12.0D;
    private static final double PHASE_SPIRAL_SOUND_RADIUS = 64.0D;
    private static final int PHASE_SPIRAL_CHASE_START_TICK = 20;
    private static final int PHASE_SPIRAL_CHASE_END_TICK = 34;
    private static final int PHASE_SPIRAL_SHAKE_TICKS = 60;
    private static final float PHASE_SPIRAL_SHAKE_INTENSITY = 1.45F;
    private static final int PHASE_RAGE_VORTEX_RECT_START_TICK = 40;
    private static final int PHASE_RAGE_VORTEX_RECT_INTERVAL_TICKS = 5;
    public static final int PHASE_RAGE_VORTEX_RECT_COUNT = 10;
    private static final double PHASE_RAGE_VORTEX_RECT_STEP_DEGREES = 36.0D;
    private static final int PHASE_RAGE_VORTEX_RECT_WARNING_TICKS = 80;
    private static final int PHASE_RAGE_VORTEX_CENTER_WARNING_TICK = 185;
    public static final int PHASE_RAGE_VORTEX_CENTER_HIT_TICK = 230;
    private static final double PHASE_RAGE_VORTEX_CENTER_RADIUS = 8.5D;
    private static final int SK3_PHASE_CHAIN_TICK = 50;
    private static final int GRAB_MISS_CHAIN_TICK = 42;
    private static final int ENHANCED_EXPLOSION_WARNING_TICKS = 20;
    private static final int ENHANCED_EXPLOSION_INTERVAL_TICKS = 1;
    private static final double ENHANCED_METEOR_FALL_SPEED = 1.0D;
    private static final int A1_EXPLOSION_COUNT = 18;
    private static final double A1_EXPLOSION_STEP_DEGREES = 20.0D;
    private static final double A1_EXPLOSION_DISTANCE = 9.0D;
    private static final int A1_INNER_EXPLOSION_COUNT = 12;
    private static final double A1_INNER_EXPLOSION_STEP_DEGREES = 30.0D;
    private static final double A1_INNER_EXPLOSION_DISTANCE = 6.0D;
    private static final double A1_EXPLOSION_RADIUS = 1.5D;
    private static final double A1_EXPLOSION_VISUAL_SIZE = 4.0D;
    private static final int A2_INNER_EXPLOSION_COUNT = 12;
    private static final int A2_INNER_EXPLOSION_GROUP_SIZE = 2;
    private static final double A2_INNER_EXPLOSION_DISTANCE = 4.0D;
    private static final int A2_OUTER_EXPLOSION_COUNT = 18;
    private static final int A2_OUTER_EXPLOSION_GROUP_SIZE = 3;
    private static final double A2_OUTER_EXPLOSION_DISTANCE = 8.0D;
    private static final double A2_EXPLOSION_RADIUS = 1.5D;
    private static final double A2_EXPLOSION_VISUAL_SIZE = 4.0D;
    private static final double A3_EXPLOSION_RADIUS = 1.5D;
    private static final double A3_EXPLOSION_VISUAL_SIZE = 4.0D;
    private static final int A3_PHASE_THREE_EXPLOSION_COUNT = 18;
    private static final double A3_PHASE_THREE_EXPLOSION_STEP_DEGREES = 20.0D;
    private static final double A3_PHASE_THREE_EXPLOSION_DISTANCE = 9.0D;
    private static final int A3_PHASE_THREE_INNER_EXPLOSION_COUNT = 12;
    private static final double A3_PHASE_THREE_INNER_EXPLOSION_STEP_DEGREES = 30.0D;
    private static final double A3_PHASE_THREE_INNER_EXPLOSION_DISTANCE = 6.0D;
    private static final float FIRE_METEOR_DAMAGE = 30.0F;
    private static final float VOID_METEOR_DAMAGE = 15.0F;
    private static final int ARENA_PHASE_RECOVERY_CHECK_INTERVAL_TICKS = 100;
    private static final int ARENA_BIND_HORIZONTAL_RADIUS = 36;
    private static final int ARENA_BIND_VERTICAL_RADIUS = 12;
    private static final int ARENA_OUTER_RADIUS = 18;
    private static final int ARENA_STAGE_ONE_RADIUS = 14;
    private static final int ARENA_CORE_RADIUS = 10;
    private static final int ARENA_FLOOR_BLOCKS_PER_TICK = 128;
    private static final int ARENA_FLOOR_COLLAPSE_EFFECT_INTERVAL = 16;
    private static final double ARENA_BELOW_SPAWN_FALLBACK_DISTANCE = 1.0D;
    private static final double DEATH_EXPLOSION_SHAKE_RADIUS = 36.0D;
    private static final int DEATH_EXPLOSION_SHAKE_TICKS = 16;
    private static final float DEATH_EXPLOSION_SHAKE_INTENSITY = 1.3F;
    private static final double DEATH_WARNING_CLEAR_RADIUS = 80.0D;
    private static final int POSTURE_STAGE_ONE_MAX = 4;
    private static final int POSTURE_STAGE_TWO_MAX = 6;
    private static final int POSTURE_STAGE_THREE_MAX = 8;
    private static final int POSTURE_STAGE_FOUR_MAX = 10;
    private static final int NO_ARENA_FALLBACK_STAGE = 3;
    private static final int POSTURE_STUN_TICKS = 100;
    private static final int POSTURE_STUN_POSITION_SYNC_TICKS = 5;
    private static final int POSTURE_GUARDABLE_WINDOW_TICKS = 2;
    private static final int SHIELD_BREAK_COOLDOWN_TICKS = 200;
    private static final double POSTURE_STUN_PARTICLE_RADIUS = 1.2D;
    private static final int NEARBY_DEBUFF_REFRESH_INTERVAL_TICKS = 40;
    private static final int DEBUFF_REFRESH_THRESHOLD_TICKS = 60;
    private static final double NEARBY_DEBUFF_RADIUS = 48.0D;
    private static final int WEATHER_SYNC_INTERVAL_TICKS = 200;
    private static final int THUNDER_WEATHER_TICKS = 12000;
    private static final int CLEAR_WEATHER_TICKS = 6000;
    private static final int FALLING_INTO_ABYSS_DURATION_TICKS = 200;
    private static final int COMBAT_TARGET_DEBUFF_DELAY_TICKS = 20;
    private int combatTargetDebuffTicks;
    private static final int BROKEN_HEART_DURATION_TICKS = 600;
    private static final int BROKEN_HEART_MAX_AMPLIFIER = 17;
    private static final int BROKEN_HEART_STACKS_PER_HIT = 2;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.starfantasy_bosses.corrupted_hero"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS
    );
    private final Deque<BlockPos> arenaFloorUpdateQueue = new ArrayDeque<>();
    private final Map<String, Integer> attackMoveCooldowns = new HashMap<>();
    private final List<AttackDeckCard> attackDeck = new ArrayList<>();
    private final Set<ServerPlayer> bossBarTrackingPlayers = new HashSet<>();
    private final BossGrabController grabController = new BossGrabController();
    private AttackMove activeAttack;
    private int activeAttackTick;
    private int attackCooldownTicks;
    private boolean openingAttackPending = true;
    private Vec3 chaseStep = Vec3.ZERO;
    private int chaseTicksRemaining;
    private Vec3 phaseSpiralChaseStep = Vec3.ZERO;
    private int phaseSpiralChaseTicksRemaining;
    private boolean phaseSpiralChaseStarted;
    private final List<ScheduledLineAttack> phaseRageVortexLineAttacks = new ArrayList<>();
    private int vortexLineRevision;
    private double phaseRageVortexBaseYaw;
    private double phaseRageVortexYawDirection = 1.0D;
    private int phaseRageVortexWarningsSpawned;
    private boolean phaseRageVortexCenterWarningSpawned;
    private boolean phaseRageVortexCenterSlamDone;
    private final List<LineSlamVisual> lineSlamVisuals = new ArrayList<>();
    private final List<ScheduledExplosion> scheduledExplosions = new ArrayList<>();
    private int scheduledExplosionRevision;
    private final Set<String> activeAComboAnimations = new HashSet<>();
    private boolean lionSlashSk3ComboPending;
    private boolean sk1UnlockedAfterSk2;
    private Vec3 lockedAttackForward = Vec3.ZERO;
    private boolean hasLockedAttackForward;
    private Vec3 sk3LockedForward = Vec3.ZERO;
    private boolean sk3HasLockedTarget;
    private int sk3PostTeleportSyncTicks;
    private ServerPlayer grabbedPlayer;
    private Vec3 grabFinisherForward = Vec3.ZERO;
    private boolean grabFinisherReleased;
    private int strollTicksRemaining;
    private int strollPathRecalcTicks;
    private float strollDamageTaken;
    private int strollParryWarningTicks;
    private int strollGuardTicks;
    private int postGuardSelectDelayTicks;
    private int postTeleportAttackDelayTicks;
    private int strollCloseRepositionCheckTicks;
    private Vec3 strollCurrentDestination = Vec3.ZERO;
    private Vec3 strollLastProgressPosition = Vec3.ZERO;
    private int strollStuckCheckTicks;
    private int strollStuckFailureCount;
    private int strollNavigationFailureCount;
    private int strollSpawnFallbackCooldownTicks;
    private final List<GroundRectangleWarningEntity> activeWarningRectangles = new ArrayList<>();
    private boolean arenaInitialized;
    private boolean arenaBound;
    private BlockPos arenaAltarPos = BlockPos.ZERO;
    private Vec3 arenaSpawnPos = Vec3.ZERO;
    private int arenaFloorStage;
    private boolean arenaFloorStageNeedsSync;
    private int arenaTransitionTargetStage;
    private int arenaTransitionTick;
    private int arenaPhaseRecoveryCheckTicks;
    private int arenaFloorCollapseEffectCounter;
    private boolean preferSk2AfterPhaseTransition;
    private int posture = -1;
    private int postureStunTicks;
    private int postureStunPositionSyncTicks;
    private int postureGuardableAttackTick = Integer.MIN_VALUE;
    private int lastPostureGuardTick = Integer.MIN_VALUE;
    private int lastPostureHitTick = Integer.MIN_VALUE;
    private boolean summonIntroActive;
    private int summonIntroAge;
    private Vec3 summonIntroStartPos = Vec3.ZERO;
    private Vec3 summonIntroTargetPos = Vec3.ZERO;

    public CorruptedHeroEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.xpReward = CorruptedHeroConfig.deathExperience();
        this.healthProtection.enable();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(6.0);
    }

    @Override
    public CombatHealthProtection combatHealthProtection() {
        return this.healthProtection;
    }

    @Override
    public double combatDamageCap() {
        return CorruptedHeroConfig.damageCap();
    }

    @Override
    public int combatHitInvulnerabilityTicks() {
        return CorruptedHeroConfig.hitInvulnerabilityTicks();
    }

    private void setScriptedHealth(float health) {
        this.healthProtection.beginRestore();
        try {
            this.setHealth(health);
        } finally {
            this.healthProtection.endRestore();
        }
    }

    @Override
    public boolean combatHealthLocked() {
        return this.isInvulnerable() || this.isArenaPhaseTransitioning()
                || this.isGrabFinisher() || this.summonIntroActive;
    }

    @Override
    public boolean handleCombatHealthLoss(float loss) {
        if (!this.shouldUseArenaPhaseLock(this.combatDamageSource, loss)) {
            return false;
        }
        int nextStage = this.nextArenaStageForDamage(loss);
        if (nextStage <= this.arenaFloorStage) {
            return false;
        }
        this.setScriptedHealth(Math.min(this.getHealth(),
                Math.max(1.0F, this.getMaxHealth() * arenaHealthThreshold(nextStage))));
        this.startArenaPhaseTransition(nextStage);
        this.healthProtection.setInvulnerabilityTicks(this.combatHitInvulnerabilityTicks());
        return true;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        DamageSource previousSource = this.combatDamageSource;
        this.combatDamageSource = source;
        boolean administrativeKill = this.bypassesArenaPhaseLock(source);
        if (administrativeKill) {
            this.healthProtection.beginRestore();
        }
        try {
            super.actuallyHurt(source, amount);
        } finally {
            if (administrativeKill) {
                this.healthProtection.endRestore();
            }
            this.combatDamageSource = previousSource;
        }
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            this.healthProtection.tick();
        }
        super.tick();
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_FOURTH_PHASE, isFourthPhase());
            this.entityData.set(DATA_COMBAT_MUSIC_ACTIVE, this.canRunCombat()
                    && !this.isPlayingDeathAnimation() && this.canUseCombatTarget(this.getTarget())
                    && !isCreativeOrSpectatorPlayer(this.getTarget()));
        }
    }

    public boolean isCombatMusicActive() {
        return this.entityData.get(DATA_COMBAT_MUSIC_ACTIVE);
    }


    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, CorruptedHeroConfig.bossHealth())
                .add(Attributes.ARMOR, CorruptedHeroConfig.armor())
                .add(Attributes.ARMOR_TOUGHNESS, CorruptedHeroConfig.armor())
                .add(Attributes.ATTACK_DAMAGE, 14.0D * CorruptedHeroConfig.damageMultiplier())
                .add(Attributes.MOVEMENT_SPEED, 0.14D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    private void applyConfiguredAttributes(boolean healToFull) {
        this.healthProtection.beginRestore();
        try {
            this.applyConfiguredHealthAndAttributes(healToFull);
        } finally {
            this.healthProtection.endRestore();
        }
    }

    private void applyConfiguredHealthAndAttributes(boolean healToFull) {
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            double configuredHealth = Mth.clamp(CorruptedHeroConfig.bossHealth(), 1.0D, 100000.0D);
            double oldMaxHealth = Math.max(1.0D, this.getMaxHealth());
            float currentHealth = this.getHealth();
            boolean wasFull = currentHealth >= oldMaxHealth - 0.5D;
            if (Math.abs(maxHealth.getBaseValue() - configuredHealth) > 1.0E-4D) {
                maxHealth.setBaseValue(configuredHealth);
            }
            if (healToFull || wasFull) {
                this.setHealth((float) configuredHealth);
            } else if (currentHealth > configuredHealth) {
                this.setHealth((float) configuredHealth);
            }
        }

        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        double configuredArmor = Mth.clamp(CorruptedHeroConfig.armor(), 0.0D, 1000.0D);
        if (armor != null) {
            if (Math.abs(armor.getBaseValue() - configuredArmor) > 1.0E-4D) {
                armor.setBaseValue(configuredArmor);
            }
        }

        AttributeInstance armorToughness = this.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (armorToughness != null && Math.abs(armorToughness.getBaseValue() - configuredArmor) > 1.0E-4D) {
            armorToughness.setBaseValue(configuredArmor);
        }

        AttributeInstance attackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null) {
            double configuredAttackDamage = Math.max(0.0D, 14.0D * CorruptedHeroConfig.damageMultiplier());
            if (Math.abs(attackDamage.getBaseValue() - configuredAttackDamage) > 1.0E-4D) {
                attackDamage.setBaseValue(configuredAttackDamage);
            }
        }

        this.xpReward = CorruptedHeroConfig.deathExperience();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (this.isPlayerBelowWhileIdle(target)) {
            return false;
        }
        return super.canAttack(target);
    }

    private boolean isPlayerBelowWhileIdle(Entity entity) {
        if (this.getTarget() != null || !(entity instanceof Player player)) {
            return false;
        }
        Player currentPlayer = this.level().getPlayerByUUID(player.getUUID());
        return (currentPlayer != null ? currentPlayer : player).getY() < this.getY() - 1.0D;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ACTIVE_ATTACK, "");
        this.entityData.define(DATA_ATTACK_START, 0L);
        this.entityData.define(DATA_VORTEX_YAW, 0F);
        this.entityData.define(DATA_VORTEX_REVERSE, false);
        this.entityData.define(DATA_FOURTH_PHASE, false);
        this.entityData.define(DATA_SUMMON_INTRO_AGE, -1);
        this.entityData.define(DATA_COMBAT_MUSIC_ACTIVE, false);
        this.entityData.define(DATA_FLOOR_WARNING, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FLOOR_WARNING.equals(key)) {
            this.floorWarning = ArenaFloorWarning.read(this.entityData.get(DATA_FLOOR_WARNING));
        }
    }

    public ArenaFloorWarning getFloorWarning() {
        return this.floorWarning;
    }

    private void clearFloorWarning() {
        if (this.floorWarning != null) {
            this.entityData.set(DATA_FLOOR_WARNING, new CompoundTag());
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    public void canUpdate(boolean value) {
        super.canUpdate(value || BossControl.protects(this));
    }

    @Override
    public void setNoAi(boolean noAi) {
        if (!BossControl.protects(this)) super.setNoAi(noAi);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    private void stopIllegalVehicleRide() {
        if (this.isPassenger()) {
            this.stopRiding();
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.healthProtection.beginRestore();
        try {
            this.readCombatSaveData(tag);
        } finally {
            this.healthProtection.endRestore();
        }
    }

    private void readCombatSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.readArenaData(tag);
        this.applyConfiguredAttributes(false);
        this.resetAfterReload();
        this.healthProtection.setInvulnerabilityTicks(tag.getInt("CombatHitInvulnerabilityTicks"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("CombatHitInvulnerabilityTicks", this.healthProtection.invulnerabilityTicks());
        super.addAdditionalSaveData(tag);
        this.writeArenaData(tag);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData, CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        this.applyConfiguredAttributes(true);
        return result;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source != null && source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        if (source != null && (source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL))) {
            return false;
        }
        if (!this.level().isClientSide && source != null && this.isPlayerBelowWhileIdle(source.getEntity())) {
            return false;
        }
        if (!this.level().isClientSide && this.isGrabFinisher()) {
            return false;
        }
        if (!this.level().isClientSide && this.summonIntroActive) {
            this.cancelSummonIntroAndDiscard();
            return true;
        }

        if (!this.level().isClientSide && (this.combatHealthLocked()
                || this.healthProtection.invulnerabilityTicks() > 0)) {
            return false;
        }

        if (!this.level().isClientSide && this.isStrollGuardDamageImmune(source)) {
            return false;
        }

        if (!this.level().isClientSide && this.tryGuardStrollParry(source)) {
            return false;
        }

        float healthBefore = this.getHealth();
        boolean hurt = super.hurt(source, amount);
        if (!this.level().isClientSide && hurt) {
            float actualDamageTaken = Math.max(0.0F, healthBefore - this.getHealth());
            if (actualDamageTaken > 0.0F) {
                this.applyFallingIntoAbyssToDamageSourceAttacker(source);
            }
            this.recordStrollDefenseDamage(source, actualDamageTaken, amount);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide) {
            this.cancelArenaPhaseTransition();
            this.stopCombatRuntime(false);
            this.clearPostureControlState();
            this.clearArenaWeather();
            StarFantasyVfx.clearWarnings(this, this.position(), DEATH_WARNING_CLEAR_RADIUS);
            PostureHudSync.hide(this, this.bossEvent, this.currentPostureMax());
            this.playNotifySoundAtNearbyPlayers(this.position(), PHASE_SPIRAL_SOUND_RADIUS,
                    StarFantasyBossSoundRegistry.CORRUPTED_HERO_DEATH.get(), 1.0F, 1.0F);
            this.getNavigation().stop();
            this.setTarget(null);
            this.setAggressive(false);
        }
        super.die(damageSource);
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_ACTIVE_ATTACK, DEATH);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        if (!this.level().isClientSide && this.deathTime >= DEATH_ANIMATION_TICKS) {
            this.playDeathExplosion();
            this.restoreArenaFloorNow();
            this.hideCorruptedHeroBossBarFromTrackingPlayers();
            this.bossEvent.removeAllPlayers();
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
        this.bossBarTrackingPlayers.add(player);
        StarFantasyBossNetwork.showCorruptedHeroBossBar(player, this.bossEvent.getId(), this);
        this.syncPostureHud();
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBarTrackingPlayers.remove(player);
        StarFantasyBossNetwork.hideCorruptedHeroBossBar(player, this.bossEvent.getId());
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide) {
            this.hideCorruptedHeroBossBarFromTrackingPlayers();
        }
        super.remove(reason);
    }

    private void hideCorruptedHeroBossBarFromTrackingPlayers() {
        if (this.bossBarTrackingPlayers.isEmpty()) {
            return;
        }
        for (ServerPlayer player : List.copyOf(this.bossBarTrackingPlayers)) {
            StarFantasyBossNetwork.hideCorruptedHeroBossBar(player, this.bossEvent.getId());
        }
        this.bossBarTrackingPlayers.clear();
    }

    @Override
    public void aiStep() {
        boolean lockSummonIntroAi = !this.level().isClientSide && this.summonIntroActive;
        if (lockSummonIntroAi) {
            this.prepareSummonIntroTick();
        }

        boolean lockPostureAi = !this.level().isClientSide && this.shouldLockAiForPostureControl();
        if (lockPostureAi) {
            super.setNoAi(true);
            this.hardStopPostureAiTakeover();
        }

        super.aiStep();

        if (!this.level().isClientSide) {
            this.stopIllegalVehicleRide();
            if (lockPostureAi) {
                this.hardStopPostureAiTakeover();
            }
            if (this.deathTime > 0 || this.getHealth() <= 0.0F) {
                return;
            }
            if (this.tickCount % WEATHER_SYNC_INTERVAL_TICKS == 0) {
                this.ensureArenaThunderstorm();
            }
            if (this.summonIntroActive) {
                this.tickSummonIntro();
                return;
            }
            if (this.tickCount % 20 == 0) {
                this.applyConfiguredAttributes(false);
            }
            this.tickCombatTargetDebuff();
            this.tickNearbyPlayerDebuffs();
            this.tickAttackMoveCooldowns();
            if (!this.canRunCombat()) {
                this.stopCombatRuntime(false);
                return;
            }
            this.tickArenaBehavior();
            this.updateBossBar();
            this.ensurePostureInitialized();
            this.syncPostureHudPeriodically();
            this.tryBelowSpawnFallbackTeleport();
            if (this.isArenaPhaseTransitioning()) {
                this.tickArenaPhaseTransition();
                this.tickSk3PostTeleportSync();
                this.tickScheduledExplosions();
                return;
            }
            if (this.tickPostureControl()) {
                this.tickScheduledExplosions();
                this.tickSk3PostTeleportSync();
                return;
            }
            this.updateCombatBehavior();
            this.tickScheduledExplosions();
            this.tickSk3PostTeleportSync();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, state -> {
            String activeAttackName = this.getActiveAttackName();
            state.setControllerSpeed(this.animationControllerSpeed());
            if (!activeAttackName.isEmpty()) {
                if (POSTURE_STUN_IDLE.equals(activeAttackName)) {
                    state.setAnimation(IDLE);
                } else if (WALK_NAME.equals(activeAttackName)) {
                    state.setAnimation(RawAnimation.begin().thenLoop(activeAttackName));
                } else {
                    state.setAnimation(RawAnimation.begin().thenPlay(this.animationNameForAction(activeAttackName)));
                }
            } else {
                state.setAnimation(state.isMoving() ? WALK : IDLE);
            }
            return PlayState.CONTINUE;
        }));
    }

    private String animationNameForAction(String action) {
        return switch (action) {
            case A1 -> "heavy_left_slash";
            case A2 -> "upper_slash";
            case A3 -> "heavy_right_slash";
            case SK1 -> "combo";
            case SK2 -> "rage_slash";
            case SK3 -> "uppercut_slash_slow";
            case GRAB -> "grab";
            case GRAB_FINISHER -> "grab_finisher";
            case SK4 -> "punch_uppercut_slash";
            case SK4_KICK -> "punch_uppercut_slash_kick";
            case SPAWN -> "phase_transition";
            case SPIRAL_SLASH -> "leap";
            case RAGE_VORTEX -> "rage_vortex";
            case GD -> "kick";
            case LION_SLASH -> "leap_upper";
            case LION_SLASH_COMBO -> "leap_upper_spin";
            default -> action;
        };
    }

    private float animationControllerSpeed() {
        return 1.0F;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    private void startAttackAnimation(String action) {
        this.entityData.set(DATA_ATTACK_START, this.level().getGameTime());
        this.entityData.set(DATA_ACTIVE_ATTACK, action);
    }

    public long attackStartTime() {
        return this.entityData.get(DATA_ATTACK_START);
    }

    public boolean isFourthPhase() {
        return this.level().isClientSide ? this.entityData.get(DATA_FOURTH_PHASE)
                : this.arenaFloorStage >= 3 || this.arenaTransitionTargetStage >= 3;
    }

    public String getActiveAttackName() {
        return this.entityData.get(DATA_ACTIVE_ATTACK);
    }

    public boolean isSummonIntroRendering() {
        return this.entityData.get(DATA_SUMMON_INTRO_AGE) >= 0;
    }

    public float summonIntroAlpha(float partialTick) {
        int age = this.entityData.get(DATA_SUMMON_INTRO_AGE);
        if (age < 0) {
            return 1.0F;
        }
        return Mth.clamp((age + partialTick) / (float) SUMMON_INTRO_TICKS, 0.0F, 1.0F);
    }

    public void beginSummonIntro(ServerPlayer summoner, BlockPos altarPos) {
        if (this.level().isClientSide) {
            return;
        }

        Vec3 target = Vec3.atBottomCenterOf(altarPos.above());
        Vec3 direction = new Vec3(target.x - summoner.getX(), 0.0D, target.z - summoner.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        }

        double introDistance = Math.max(
                SUMMON_INTRO_MIN_DISTANCE,
                Math.max(0.01D, this.getAttributeValue(Attributes.MOVEMENT_SPEED))
                        * SUMMON_INTRO_SPEED_SCALE
                        * SUMMON_INTRO_TICKS
        );
        Vec3 start = target.add(direction.normalize().scale(introDistance));

        this.cancelArenaPhaseTransition();
        this.stopCombatRuntime(false);
        this.clearPostureControlState();
        this.resetPostureToCurrentStage();
        this.arenaInitialized = true;
        this.arenaBound = true;
        this.arenaAltarPos = altarPos.immutable();
        this.arenaSpawnPos = target;
        this.arenaFloorStage = 0;
        this.arenaFloorStageNeedsSync = true;
        this.arenaFloorUpdateQueue.clear();
        this.ensureArenaThunderstorm();
        this.summonIntroActive = true;
        this.summonIntroAge = 0;
        this.summonIntroStartPos = start;
        this.summonIntroTargetPos = target;
        this.entityData.set(DATA_SUMMON_INTRO_AGE, 0);
        this.entityData.set(DATA_ACTIVE_ATTACK, WALK_NAME);
        this.prepareSummonIntroTick();
        this.moveSummonIntroTo(start);
        this.syncCombatPosition();
    }

    @Override
    public boolean isPickable() {
        return !this.isSummonIntroRendering() && super.isPickable();
    }

    @Override
    public boolean isAttackable() {
        return !this.isSummonIntroRendering() && super.isAttackable();
    }

    public boolean isPlayingDeathAnimation() {
        return this.deathTime > 0 || (this.getHealth() <= 0.0F && DEATH.equals(this.getActiveAttackName()));
    }

    public int getDeathAnimationTicks() {
        return this.deathTime;
    }

    public int getDeathAnimationDurationTicks() {
        return DEATH_ANIMATION_TICKS;
    }

    public float applyNormalDamageTakenMultiplier(DamageSource source, float amount) {
        if (this.level().isClientSide || amount <= 0.0F || this.bypassesArenaPhaseLock(source)) {
            return amount;
        }
        amount = this.applyMagicDamageReduction(source, amount);
        amount = this.applyFixedDamageReduction(amount);
        if (this.isPostureStunnedForDamage()) {
            return amount;
        }
        double multiplier = Mth.clamp(CorruptedHeroConfig.damageTakenMultiplier(), 0.0D, 1000.0D);
        return (float) (amount * multiplier);
    }

    public float clampFinalDamageForPhaseLock(DamageSource source, float amount) {
        if (!this.bypassesArenaPhaseLock(source) && (this.combatHealthLocked()
                || this.healthProtection.invulnerabilityTicks() > 0)) {
            return 0.0F;
        }
        if (amount > 0.0F && this.isPostureWakeInvulnerableTo(source)) {
            return 0.0F;
        }
        return this.clampDamageCap(source, amount);
    }

    private float applyMagicDamageReduction(DamageSource source, float amount) {
        if (amount <= 0.0F || source == null || !source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            return amount;
        }

        double reduction = Mth.clamp(CorruptedHeroConfig.magicDamageReduction(), 0.0D, 1.0D);
        return (float) (amount * (1.0D - reduction));
    }

    private float applyFixedDamageReduction(float amount) {
        if (amount <= 0.0F) {
            return amount;
        }
        double reduction = Mth.clamp(CorruptedHeroConfig.fixedDamageReduction(), 0.0D, 1.0D);
        return (float) (amount * (1.0D - reduction));
    }

    private float clampDamageCap(DamageSource source, float amount) {
        if (amount <= 0.0F || this.bypassesArenaPhaseLock(source)) {
            return amount;
        }

        double cap = CorruptedHeroConfig.damageCap();
        if (cap <= 0.0D) {
            return amount;
        }

        return Math.min(amount, (float) Mth.clamp(cap, 0.0D, 100000.0D));
    }

    public void recordPosturePerfectGuard(ServerPlayer player) {
        if (this.level().isClientSide || player == null || !this.canRewardPostureGuardNow()) {
            return;
        }

        this.reducePostureFromGuard(player);
    }

    private void reducePostureFromGuard(ServerPlayer player) {
        if (this.level().isClientSide || !this.isAlive() || this.isArenaPhaseTransitioning()
                || this.postureStunTicks > 0) {
            return;
        }
        if (this.tickCount == this.lastPostureGuardTick) {
            return;
        }

        this.ensurePostureInitialized();
        this.lastPostureGuardTick = this.tickCount;
        this.posture = Math.max(0, this.posture - 1);
        if (this.posture <= 0) {
            this.startPostureStun(player);
        } else {
            this.syncPostureHud();
        }
    }

    public boolean canRewardPostureGuardNow() {
        return this.isAlive()
                && !this.isArenaPhaseTransitioning()
                && this.postureStunTicks <= 0
                && this.postureGuardableAttackTick != Integer.MIN_VALUE
                && this.tickCount - this.postureGuardableAttackTick <= POSTURE_GUARDABLE_WINDOW_TICKS;
    }

    public boolean isPostureStunnedForDamage() {
        return this.postureStunTicks > 0;
    }

    private boolean tickPostureControl() {
        if (this.postureStunTicks > 0) {
            this.tickPostureStun();
            return true;
        }
        return false;
    }

    private void tickPostureStun() {
        this.getNavigation().stop();
        this.setAggressive(false);
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        if (!BROKEN.equals(this.getActiveAttackName())) {
            this.entityData.set(DATA_ACTIVE_ATTACK, BROKEN);
        }

        this.spawnPostureStunParticles();
        this.tickPostureStunPositionSync();
        this.postureStunTicks--;
        if (this.postureStunTicks <= 0) {
            this.finishPostureStun();
        }
    }

    private void tickPostureStunPositionSync() {
        if (this.postureStunPositionSyncTicks <= 0) {
            return;
        }
        this.syncCombatPosition();
        this.postureStunPositionSyncTicks--;
    }

    private void finishPostureStun() {
        LivingEntity target = this.getTarget();
        this.postureStunTicks = 0;
        super.setNoAi(false);
        this.resetPostureToCurrentStage();
        this.entityData.set(DATA_ACTIVE_ATTACK, "");
        this.attackCooldownTicks = 0;
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            if (!this.startForcedAttackIgnoringDistance()) {
                this.attackCooldownTicks = ATTACK_COOLDOWN_TICKS;
            }
        } else {
            this.attackCooldownTicks = ATTACK_COOLDOWN_TICKS;
        }
    }

    private void startPostureStun(ServerPlayer player) {
        this.posture = 0;
        this.postureStunTicks = POSTURE_STUN_TICKS;
        this.postureStunPositionSyncTicks = POSTURE_STUN_POSITION_SYNC_TICKS;
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        this.resetAttackRuntime();
        this.clearStrollState();
        this.attackCooldownTicks = 0;
        this.getNavigation().stop();
        super.setNoAi(true);
        this.setAggressive(false);
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        if (player != null) {
            this.faceTarget(player);
        }
        this.entityData.set(DATA_ACTIVE_ATTACK, BROKEN);
        this.playPostureBreakBurst();
        this.syncCombatPosition();
        this.syncPostureHud();
    }

    private void playPostureBreakBurst() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.55D, 0.0D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 1.15F);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z,
                8, 1.2D, 1.0D, 1.2D, 0.05D);
        StarFantasyVfx.swordExplosion(this, center, 3.5D);
    }

    private void spawnPostureStunParticles() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double radius = this.random.nextDouble() * POSTURE_STUN_PARTICLE_RADIUS;
        double x = this.getX() + Math.cos(angle) * radius;
        double y = this.getY() + this.getBbHeight() + 0.35D + this.random.nextDouble() * 0.25D;
        double z = this.getZ() + Math.sin(angle) * radius;
        level.sendParticles(ParticleTypes.CRIT, x, y, z,
                2, 0.12D, 0.1D, 0.12D, 0.02D);
        if (this.tickCount % 5 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, x, y, z,
                    1, 0.08D, 0.08D, 0.08D, 0.01D);
        }
    }

    private void markPostureGuardableAttackWindow() {
        this.postureGuardableAttackTick = this.tickCount;
    }

    private void recoverPostureFromYellowHit() {
        if (this.level().isClientSide || this.postureStunTicks > 0
                || this.isArenaPhaseTransitioning()) {
            return;
        }
        if (this.tickCount == this.lastPostureHitTick) {
            return;
        }

        this.ensurePostureInitialized();
        int maxPosture = this.currentPostureMax();
        if (this.posture >= maxPosture) {
            return;
        }

        this.lastPostureHitTick = this.tickCount;
        this.posture = Math.min(maxPosture, this.posture + 1);
        this.syncPostureHud();
    }

    private boolean hurtAttackTarget(LivingEntity target, DamageSource source, float damage,
                                     AttackGuardType guardType, boolean recoverPostureOnHit) {
        if (target == null || source == null || damage <= 0.0F) {
            return false;
        }

        if (guardType == AttackGuardType.YELLOW) {
            this.markPostureGuardableAttackWindow();
        } else if (guardType == AttackGuardType.RED) {
            this.breakShieldIfBlocking(target);
        }

        target.invulnerableTime = 0;
        boolean hurt = target.hurt(source, this.scaledDamage(damage));
        if (hurt) {
            this.applyAttackHitEffects(target);
        }
        if (hurt && recoverPostureOnHit && guardType == AttackGuardType.YELLOW) {
            this.recoverPostureFromYellowHit();
        }
        return hurt;
    }

    void applyAttackHitEffects(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }

        if (target instanceof ServerPlayer player) {
            this.refreshFallingIntoAbyss(player);
        }
        this.applyConfiguredEffects(target, ConfiguredMobEffect.parseList(CorruptedHeroConfig.attackHitDebuffs()));
        this.stackBrokenHeart(target);
    }

    private void applyFallingIntoAbyssToDamageSourceAttacker(DamageSource source) {
        Entity attacker = source == null ? null : source.getEntity();
        if (attacker instanceof ServerPlayer player) {
            this.refreshFallingIntoAbyss(player);
        }
    }

    private void refreshFallingIntoAbyss(ServerPlayer player) {
        if (this.isArenaBoundToStructure()) {
            this.refreshMobEffect(player, StarFantasyBossMobEffectRegistry.FALLING_INTO_ABYSS.get(),
                    FALLING_INTO_ABYSS_DURATION_TICKS, 0);
        }
    }

    private void stackBrokenHeart(LivingEntity target) {
        MobEffect effect = StarFantasyLibraryMobEffectRegistry.BROKEN_HEART.get();
        MobEffectInstance current = target.getEffect(effect);
        int nextAmplifier = current == null
                ? BROKEN_HEART_STACKS_PER_HIT - 1
                : Math.min(BROKEN_HEART_MAX_AMPLIFIER, current.getAmplifier() + BROKEN_HEART_STACKS_PER_HIT);
        target.addEffect(new MobEffectInstance(effect, BROKEN_HEART_DURATION_TICKS, nextAmplifier, true, true));
    }

    private void tickCombatTargetDebuff() {
        LivingEntity target = this.getTarget();
        if (!this.canRunCombat() || !this.canUseCombatTarget(target)) {
            this.combatTargetDebuffTicks = 0;
            return;
        }
        this.combatTargetDebuffTicks = Math.min(COMBAT_TARGET_DEBUFF_DELAY_TICKS, this.combatTargetDebuffTicks + 1);
        if (this.combatTargetDebuffTicks >= COMBAT_TARGET_DEBUFF_DELAY_TICKS
                && target instanceof ServerPlayer player && !this.isIgnoredDebuffPlayer(player)) {
            this.refreshFallingIntoAbyss(player);
        }
    }

    private void tickNearbyPlayerDebuffs() {
        if (this.tickCount % NEARBY_DEBUFF_REFRESH_INTERVAL_TICKS != 0 || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (!this.canUseCombatTarget(this.getTarget())) {
            return;
        }

        List<ConfiguredMobEffect> configuredEffects =
                ConfiguredMobEffect.parseList(CorruptedHeroConfig.nearbyPlayerDebuffs());
        AABB searchBox = this.getBoundingBox().inflate(NEARBY_DEBUFF_RADIUS);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, searchBox)) {
            if (this.isIgnoredDebuffPlayer(player)) {
                continue;
            }
            if (!player.hasEffect(StarFantasyBossMobEffectRegistry.FALLING_INTO_ABYSS.get())) {
                continue;
            }

            this.refreshFallingIntoAbyss(player);
            this.applyConfiguredEffects(player, configuredEffects);
        }
    }

    private boolean isIgnoredDebuffPlayer(ServerPlayer player) {
        return player.isSpectator() || player.isCreative() || !player.isAlive();
    }

    private void applyConfiguredEffects(LivingEntity target, List<ConfiguredMobEffect> effects) {
        for (ConfiguredMobEffect effect : effects) {
            this.refreshMobEffect(target, effect.effect(), effect.durationTicks(), effect.amplifier());
        }
    }

    private void refreshMobEffect(LivingEntity target, MobEffect effect, int durationTicks, int amplifier) {
        MobEffectInstance current = target.getEffect(effect);
        if (current == null || current.getAmplifier() < amplifier
                || current.getDuration() < DEBUFF_REFRESH_THRESHOLD_TICKS) {
            target.addEffect(new MobEffectInstance(effect, durationTicks, amplifier, true, true));
        }
    }

    private void breakShieldIfBlocking(LivingEntity target) {
        if (!(target instanceof Player player) || !player.isBlocking()) {
            return;
        }

        ItemStack useItem = player.getUseItem();
        if (useItem.isEmpty()) {
            return;
        }

        player.getCooldowns().addCooldown(useItem.getItem(), SHIELD_BREAK_COOLDOWN_TICKS);
        player.stopUsingItem();
        player.level().broadcastEntityEvent(player, (byte) 30);
    }

    private AttackGuardType guardTypeForAttackHit(int hitIndex) {
        if (this.activeAttack == null) {
            return AttackGuardType.RED;
        }
        return this.guardTypeForAttackHit(this.activeAttack.animation(), hitIndex);
    }

    private AttackGuardType guardTypeForAttackHit(String animation, int hitIndex) {
        if (A1.equals(animation) || A2.equals(animation) || A3.equals(animation) || SK3.equals(animation)) {
            return AttackGuardType.YELLOW;
        }
        if (SK1.equals(animation)) {
            return hitIndex == SK1_FINAL_HIT_INDEX ? AttackGuardType.RED : AttackGuardType.YELLOW;
        }
        if (SK4.equals(animation)) {
            return AttackGuardType.YELLOW;
        }
        if (SK4_KICK.equals(animation)) {
            return hitIndex == 2 ? AttackGuardType.RED : AttackGuardType.YELLOW;
        }
        if (GRAB.equals(animation) || GRAB_FINISHER.equals(animation)) {
            return AttackGuardType.PURPLE;
        }
        if (LION_SLASH.equals(animation)) {
            return hitIndex == 0 ? AttackGuardType.RED : AttackGuardType.YELLOW;
        }
        if (LION_SLASH_COMBO.equals(animation)) {
            if (hitIndex == 0) {
                return AttackGuardType.RED;
            }
            if (hitIndex == 1) {
                return AttackGuardType.YELLOW;
            }
            return hitIndex == 2 && this.isLionSlashComboVoidFinal()
                    ? AttackGuardType.PURPLE
                    : AttackGuardType.RED;
        }
        if (SK2.equals(animation) || SPIRAL_SLASH.equals(animation)) {
            return AttackGuardType.PURPLE;
        }
        return AttackGuardType.RED;
    }

    private void spawnAttackWarningRing(AttackGuardType guardType, int warningTicks) {
        double radius = this.attackWarningRingRadius();
        double height = this.attackWarningRingHeight();
        switch (guardType) {
            case YELLOW -> StarFantasyVfx.warningRing(this, warningTicks, radius, height);
            case PURPLE -> StarFantasyVfx.purpleWarningRing(this, warningTicks, radius, height);
            case RED -> StarFantasyVfx.redWarningRing(this, warningTicks, radius, height);
        }
    }

    private void ensurePostureInitialized() {
        int maxPosture = this.currentPostureMax();
        if (this.posture < 0) {
            this.posture = maxPosture;
            this.syncPostureHud();
            return;
        }
        if (this.posture > maxPosture) {
            this.posture = maxPosture;
            this.syncPostureHud();
        }
    }

    private void resetPostureToCurrentStage() {
        this.resetPostureToStage(this.arenaFloorStage);
    }

    private void resetPostureToStage(int stage) {
        this.posture = this.maxPostureForStage(stage);
        this.clearPostureControlState();
        this.syncPostureHud();
    }

    private void resetPostureForArenaTransition(int targetStage) {
        this.resetPostureToStage(targetStage);
    }

    private void clearPostureControlState() {
        this.postureStunTicks = 0;
        this.postureStunPositionSyncTicks = 0;
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        if (!this.level().isClientSide) {
            super.setNoAi(false);
        }
    }

    private boolean shouldLockAiForPostureControl() {
        return this.postureStunTicks > 0;
    }

    private void hardStopPostureAiTakeover() {
        this.getNavigation().stop();
        this.setAggressive(false);
        Vec3 movement = this.getDeltaMovement();
        this.setDeltaMovement(0.0D, movement.y, 0.0D);
        this.clearChase();
        this.clearPhaseSpiralChase();
        this.clearLineSlamVisuals();
        this.strollTicksRemaining = 0;
        this.strollPathRecalcTicks = 0;
    }

    private int currentPostureMax() {
        int stage = this.arenaTransitionTargetStage > 0 ? this.arenaTransitionTargetStage : this.arenaFloorStage;
        return this.maxPostureForStage(stage);
    }

    private int maxPostureForStage(int stage) {
        if (stage >= 3) {
            return POSTURE_STAGE_FOUR_MAX;
        }
        if (stage >= 2) {
            return POSTURE_STAGE_THREE_MAX;
        }
        if (stage >= 1) {
            return POSTURE_STAGE_TWO_MAX;
        }
        return POSTURE_STAGE_ONE_MAX;
    }

    private void syncPostureHudPeriodically() {
        if (this.tickCount % 20 == 0) {
            this.syncPostureHud();
        }
    }

    private void syncPostureHud() {
        if (this.level().isClientSide) {
            return;
        }
        PostureHudSync.sync(this, this.bossEvent, Math.max(0, this.posture), this.currentPostureMax(), this.isAlive());
    }

    private void updateCombatBehavior() {
        if (this.activeAttack != null) {
            this.tickActiveAttack();
            return;
        }

        if (this.strollGuardTicks > 0 || this.postGuardSelectDelayTicks > 0) {
            this.tickStrollGuardRecovery();
            return;
        }

        if (this.attackCooldownTicks > 0) {
            this.attackCooldownTicks--;
        }

        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(false);
            this.setTarget(null);
            this.setAggressive(false);
            return;
        }

        this.setAggressive(true);
        if (this.strollTicksRemaining <= 0) {
            this.faceTarget(target);
        }

        if (this.postTeleportAttackDelayTicks > 0) {
            this.tickPostTeleportAttackDelay(target);
            return;
        }

        if (this.attackCooldownTicks <= 0 && this.preferSk2AfterPhaseTransition) {
            this.preferSk2AfterPhaseTransition = false;
            this.clearStrollState();
            this.getNavigation().stop();
            this.startAttack(SK2);
            return;
        }

        if (this.openingAttackPending) {
            this.openingAttackPending = false;
            this.clearStrollState();
            this.getNavigation().stop();
            this.attackCooldownTicks = 0;
            this.faceTarget(target);
            if (this.startForcedAttackIgnoringDistance()) {
                return;
            }
        }

        if (this.strollTicksRemaining > 0) {
            this.tickStrollMovement(target);
            return;
        }

        this.startStroll(target);
    }

    private boolean startRandomAttack() {
        AttackMove attack = this.pickAttackFromDeck();
        if (attack == null) {
            this.attackCooldownTicks = ATTACK_COOLDOWN_TICKS;
            return false;
        }
        this.startAttack(attack);
        return true;
    }

    private boolean startForcedAttackIgnoringDistance() {
        if (this.isAttackMoveReady(SK2)) {
            this.getNavigation().stop();
            this.startAttack(SK2);
            return true;
        }
        if (this.canStartSk1AfterSk2()) {
            this.getNavigation().stop();
            this.startAttack(SK1);
            return true;
        }

        AttackMove attack = this.pickAttackFromDeck();
        if (attack != null) {
            this.getNavigation().stop();
            this.startAttack(attack);
            return true;
        }
        return false;
    }

    private boolean tryStartReadyAttack(LivingEntity target) {
        if (this.attackCooldownTicks > 0 || !this.canUseCombatTarget(target)) {
            return false;
        }

        double targetDistanceSqr = this.distanceToSqr(target);
        if (this.isAttackMoveReady(SK2)) {
            this.getNavigation().stop();
            this.startAttack(SK2);
            return true;
        }

        if (this.canStartSk1AfterSk2()) {
            this.getNavigation().stop();
            this.teleportNearTargetAndSelectAttack(target);
            return true;
        }

        AttackMove remoteAttack = targetDistanceSqr >= SK3_MIN_USE_RANGE_SQR
                ? this.pickReadyRemoteAttack()
                : null;
        if (remoteAttack != null) {
            this.getNavigation().stop();
            this.startAttack(remoteAttack);
            return true;
        }

        if (targetDistanceSqr > ATTACK_START_RANGE_SQR) {
            return false;
        }

        this.getNavigation().stop();
        return this.startRandomAttack();
    }

    private void tickPostTeleportAttackDelay(LivingEntity target) {
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_ACTIVE_ATTACK, "");
        this.faceTarget(target);
        this.syncCombatPosition();
        this.postTeleportAttackDelayTicks--;
        if (this.postTeleportAttackDelayTicks > 0) {
            return;
        }

        this.attackCooldownTicks = 0;
        if (!this.startForcedAttackIgnoringDistance()) {
            this.startStroll(target);
        }
    }

    private boolean canStartSk1AfterSk2() {
        return this.arenaFloorStage >= 1
                && this.sk1UnlockedAfterSk2
                && this.isAttackMoveReady(SK1);
    }

    private AttackMove pickReadyRemoteAttack() {
        List<AttackMove> readyAttacks = new ArrayList<>();
        AttackMove sk3 = this.attackMoveByAnimation(SK3);
        if (sk3 != null && this.isAttackMoveReady(SK3)) {
            readyAttacks.add(sk3);
        }
        AttackMove grab = this.attackMoveByAnimation(GRAB);
        if (grab != null && this.isAttackMoveReady(GRAB)) {
            readyAttacks.add(grab);
        }
        if (readyAttacks.isEmpty()) {
            return null;
        }
        return readyAttacks.get(this.random.nextInt(readyAttacks.size()));
    }

    private void startStroll(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            return;
        }

        this.strollTicksRemaining = this.randomStrollDurationTicks();
        this.strollPathRecalcTicks = 0;
        this.strollCloseRepositionCheckTicks = 0;
        this.strollDamageTaken = 0.0F;
        this.strollParryWarningTicks = 0;
        this.strollLastProgressPosition = this.position();
        this.strollStuckCheckTicks = 0;
        this.strollStuckFailureCount = 0;
        this.strollNavigationFailureCount = 0;
        this.strollSpawnFallbackCooldownTicks = 0;
        this.entityData.set(DATA_ACTIVE_ATTACK, "");
        this.tickStrollMovement(target);
    }

    private void tickStrollMovement(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            this.clearStrollState();
            return;
        }

        this.strollTicksRemaining--;
        if (this.strollParryWarningTicks > 0) {
            this.strollParryWarningTicks--;
        }
        if (this.strollSpawnFallbackCooldownTicks > 0) {
            this.strollSpawnFallbackCooldownTicks--;
        }

        this.faceStrollTarget(target);
        this.entityData.set(DATA_ACTIVE_ATTACK, WALK_NAME);
        this.strollCloseRepositionCheckTicks--;
        boolean shouldCheckCloseReposition = this.strollCloseRepositionCheckTicks <= 0;
        if (shouldCheckCloseReposition) {
            this.strollCloseRepositionCheckTicks = STROLL_CLOSE_REPOSITION_CHECK_INTERVAL;
        }
        if (shouldCheckCloseReposition && this.distanceToSqr(target) < STROLL_CLOSE_REPOSITION_DISTANCE_SQR) {
            this.teleportForCloseStrollReposition(target);
        } else {
            this.strollPathRecalcTicks--;
            if (this.strollPathRecalcTicks <= 0 || this.getNavigation().isDone()) {
                this.startStrollApproachNavigation(target);
            }
            this.tickStrollNavigationFallback(target);
        }

        if (this.strollTicksRemaining <= 0) {
            this.finishStroll(target);
        }
    }

    private int randomStrollDurationTicks() {
        return this.arenaFloorStage >= 2 ? STROLL_PHASE_THREE_MIN_TICKS : STROLL_MIN_TICKS;
    }

    private void faceStrollTarget(LivingEntity target) {
        this.getLookControl().setLookAt(target, 90.0F, 90.0F);
        this.lookAt(target, 90.0F, 90.0F);
        this.faceTarget(target);
    }

    private void startStrollApproachNavigation(LivingEntity target) {
        boolean navigationStarted = this.getNavigation().moveTo(target, STROLL_APPROACH_SPEED);
        if (!navigationStarted) {
            this.handleStrollNavigationFailure(target);
            return;
        }

        this.strollNavigationFailureCount = 0;
        this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), STROLL_APPROACH_SPEED);
        this.strollCurrentDestination = target.position();
        this.strollPathRecalcTicks = STROLL_PATH_RECALC_INTERVAL;
    }

    private void teleportForCloseStrollReposition(LivingEntity target) {
        Vec3 destination = this.findCloseStrollReposition(target);
        if (destination == null) {
            return;
        }
        this.getNavigation().stop();
        this.teleportWithAfterimage(destination, POST_STROLL_TELEPORT_AFTERIMAGE_COUNT);
        this.forceNextStrollDirectionUpdate();
        if (this.canUseCombatTarget(target)) {
            this.faceStrollTarget(target);
            this.startStrollApproachNavigation(target);
        }
    }

    private Vec3 findCloseStrollReposition(LivingEntity target) {
        for (int i = 0; i < STROLL_REPOSITION_ATTEMPTS; i++) {
            Vec3 direction = this.randomHorizontalDirection();
            Vec3 candidate = this.groundedPositionNear(
                    target.position().add(direction.scale(STROLL_REPOSITION_RADIUS)),
                    target.getY() + 4.0D
            );
            if (this.isValidStrollReposition(candidate)) {
                return candidate;
            }
        }

        return null;
    }

    private Vec3 horizontalVectorFromTargetAwayFromBoss(LivingEntity target) {
        Vec3 toBoss = new Vec3(this.getX() - target.getX(), 0.0D, this.getZ() - target.getZ());
        if (toBoss.lengthSqr() > 1.0E-6D) {
            return toBoss.normalize();
        }

        Vec3 targetLook = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (targetLook.lengthSqr() > 1.0E-6D) {
            return targetLook.normalize().scale(-1.0D);
        }

        return this.horizontalForward().scale(-1.0D);
    }

    private Vec3 randomHorizontalDirection() {
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        return new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
    }

    private boolean isValidStrollReposition(Vec3 candidate) {
        if (candidate == null || !this.canOccupyPosition(candidate)) {
            return false;
        }

        return !this.arenaBound || !this.hasRecordedSpawnPoint() || this.isWithinCurrentArena(candidate);
    }

    private boolean isWithinCurrentArena(Vec3 position) {
        double dx = position.x - this.arenaSpawnPos.x;
        double dz = position.z - this.arenaSpawnPos.z;
        double radius = switch (this.arenaFloorStage) {
            case 1 -> ARENA_STAGE_ONE_RADIUS;
            case 2, 3 -> ARENA_CORE_RADIUS;
            default -> ARENA_OUTER_RADIUS;
        };
        return dx * dx + dz * dz <= radius * radius;
    }

    private void tickStrollNavigationFallback(LivingEntity target) {
        if (!this.arenaBound || !this.hasRecordedSpawnPoint()) {
            return;
        }

        this.strollStuckCheckTicks++;
        if (this.strollStuckCheckTicks < STROLL_STUCK_CHECK_INTERVAL) {
            return;
        }

        double movedSqr = this.horizontalDistanceSqr(this.position(), this.strollLastProgressPosition);
        this.strollLastProgressPosition = this.position();
        this.strollStuckCheckTicks = 0;
        if (movedSqr < STROLL_STUCK_MIN_PROGRESS_SQR && !this.getNavigation().isDone()) {
            this.strollStuckFailureCount++;
            if (this.strollStuckFailureCount >= STROLL_STUCK_FALLBACK_COUNT) {
                this.tryTeleportToSpawnForStrollFallback(target);
            }
        } else {
            this.strollStuckFailureCount = 0;
        }
    }

    private double horizontalDistanceSqr(Vec3 first, Vec3 second) {
        double dx = first.x - second.x;
        double dz = first.z - second.z;
        return dx * dx + dz * dz;
    }

    private void handleStrollNavigationFailure(LivingEntity target) {
        this.strollNavigationFailureCount++;
        this.strollCurrentDestination = target.position();
        this.strollPathRecalcTicks = STROLL_PATH_RECALC_INTERVAL;
        this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), STROLL_APPROACH_SPEED);
        if (this.strollNavigationFailureCount >= STROLL_NAV_FAILURE_FALLBACK_COUNT) {
            this.tryTeleportToSpawnForStrollFallback(target);
        }
    }

    private boolean tryTeleportToSpawnForStrollFallback(LivingEntity target) {
        if (!this.hasRecordedSpawnPoint() || this.strollSpawnFallbackCooldownTicks > 0) {
            return false;
        }

        this.getNavigation().stop();
        this.teleportWithAfterimage(this.spawnFallbackDestination(), POST_STROLL_TELEPORT_AFTERIMAGE_COUNT);
        this.forceNextStrollDirectionUpdate();
        this.strollLastProgressPosition = this.position();
        this.strollStuckCheckTicks = 0;
        this.strollStuckFailureCount = 0;
        this.strollNavigationFailureCount = 0;
        this.strollSpawnFallbackCooldownTicks = STROLL_SPAWN_FALLBACK_COOLDOWN_TICKS;
        if (this.canUseCombatTarget(target)) {
            this.faceStrollTarget(target);
        }
        return true;
    }

    private void finishStroll(LivingEntity target) {
        this.clearStrollState();
        this.getNavigation().stop();
        if (this.tryStartReadyAttack(target)) {
            return;
        }

        this.teleportNearTargetAndSelectAttack(target);
    }

    private void teleportNearTargetAndSelectAttack(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 destination = this.destinationNearTarget(target, POST_STROLL_TELEPORT_DISTANCE);
        this.teleportWithAfterimage(destination, POST_STROLL_TELEPORT_AFTERIMAGE_COUNT);
        this.forceNextStrollDirectionUpdate();
        this.faceTarget(target);
        this.attackCooldownTicks = 0;
        this.postTeleportAttackDelayTicks = POST_TELEPORT_ATTACK_DELAY_TICKS;
    }

    private Vec3 destinationNearTarget(LivingEntity target, double distance) {
        Vec3 targetFacing = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (targetFacing.lengthSqr() <= 1.0E-6D) {
            targetFacing = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        }
        if (targetFacing.lengthSqr() <= 1.0E-6D) {
            targetFacing = this.horizontalForward();
        }

        Vec3 direction = targetFacing.normalize();
        Vec3 preferred = new Vec3(
                target.getX() + direction.x * distance,
                target.getY(),
                target.getZ() + direction.z * distance
        );
        Vec3 grounded = this.groundedPositionNear(preferred, target.getY() + 4.0D);
        if (this.canOccupyPosition(grounded)) {
            return grounded;
        }

        for (int i = 0; i < 12; i++) {
            Vec3 rotated = this.rotateHorizontal(direction, i * 30.0D);
            Vec3 candidate = this.groundedPositionNear(
                    new Vec3(
                            target.getX() + rotated.x * distance,
                            target.getY(),
                            target.getZ() + rotated.z * distance
                    ),
                    target.getY() + 4.0D
            );
            if (this.canOccupyPosition(candidate)) {
                return candidate;
            }
        }
        return this.position();
    }

    private Vec3 groundedPositionNear(Vec3 desired, double startY) {
        int x = Mth.floor(desired.x);
        int z = Mth.floor(desired.z);
        int maxY = Math.min(this.level().getMaxBuildHeight() - 2, Mth.floor(startY));
        int minY = this.level().getMinBuildHeight() + 1;
        for (int y = maxY; y >= minY; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos below = feet.below();
            if (this.level().getBlockState(below).isFaceSturdy(this.level(), below, Direction.UP)
                    && !this.level().getBlockState(feet).blocksMotion()) {
                return new Vec3(desired.x, y, desired.z);
            }
        }
        return new Vec3(desired.x, Math.max(minY, Math.min(startY, this.level().getMaxBuildHeight() - 2.0D)), desired.z);
    }

    private boolean canOccupyPosition(Vec3 position) {
        if (!this.hasSolidGroundAt(position)) {
            return false;
        }

        AABB movedBox = this.getBoundingBox().move(position.subtract(this.position()));
        return this.level().noCollision(this, movedBox) && !this.level().containsAnyLiquid(movedBox);
    }

    private boolean hasSolidGroundAt(Vec3 position) {
        if (position == null) {
            return false;
        }

        BlockPos below = BlockPos.containing(position.x, position.y - 0.05D, position.z);
        return this.level().getBlockState(below).isFaceSturdy(this.level(), below, Direction.UP);
    }

    private void tickStrollGuardRecovery() {
        LivingEntity target = this.getTarget();
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
        }

        if (this.strollGuardTicks > 0) {
            this.strollGuardTicks--;
            if (this.strollGuardTicks <= 0) {
                this.postGuardSelectDelayTicks = 0;
                if (this.canUseCombatTarget(target)) {
                    this.entityData.set(DATA_ACTIVE_ATTACK, "");
                    this.teleportNearTargetAndSelectAttack(target);
                }
            }
            return;
        }

        if (this.postGuardSelectDelayTicks > 0) {
            this.postGuardSelectDelayTicks--;
            if (this.postGuardSelectDelayTicks <= 0 && this.canUseCombatTarget(target)) {
                this.entityData.set(DATA_ACTIVE_ATTACK, "");
                this.teleportNearTargetAndSelectAttack(target);
            }
        }
    }

    private boolean tryGuardStrollParry(DamageSource source) {
        if (!this.isStrollParryOrangeWindow() || this.strollGuardTicks > 0 || source == null) {
            return false;
        }

        ServerPlayer attacker = this.directPlayerMeleeAttacker(source);
        if (attacker == null) {
            return false;
        }

        this.performStrollParry(attacker);
        return true;
    }

    private boolean isStrollGuardDamageImmune(DamageSource source) {
        return this.strollGuardTicks > 0 && this.directPlayerMeleeAttacker(source) != null;
    }

    private void recordStrollDefenseDamage(DamageSource source, float actualDamageTaken, float incomingDamage) {
        if (!this.isStrolling() || this.strollParryWarningTicks > 0 || incomingDamage <= 0.0F
                || this.arenaFloorStage < 1) {
            return;
        }

        if (this.arenaFloorStage >= 2 && this.directPlayerMeleeAttacker(source) == null) {
            return;
        }

        if (this.arenaFloorStage < 2) {
            this.strollDamageTaken += incomingDamage;
            if (this.strollDamageTaken < this.getMaxHealth() * STROLL_PARRY_DAMAGE_THRESHOLD_RATIO) {
                return;
            }
        }

        LivingEntity warningTarget = this.warningRingTargetFor(source);
        if (warningTarget == null) {
            return;
        }

        this.strollParryWarningTicks = STROLL_PARRY_WARNING_TICKS;
        this.strollTicksRemaining = STROLL_PARRY_WARNING_TICKS;
        this.strollDamageTaken = 0.0F;
        StarFantasyVfx.warningRing(
                warningTarget,
                STROLL_PARRY_WARNING_TICKS,
                STROLL_PARRY_WARNING_RADIUS,
                STROLL_PARRY_WARNING_HEIGHT
        );
    }

    private boolean isStrolling() {
        return this.strollTicksRemaining > 0 && this.activeAttack == null && this.strollGuardTicks <= 0;
    }

    private boolean isStrollParryOrangeWindow() {
        return this.strollParryWarningTicks > 0 && this.strollParryWarningTicks <= STROLL_PARRY_ORANGE_TICKS;
    }

    private ServerPlayer directPlayerMeleeAttacker(DamageSource source) {
        if (source == null || !source.is(DamageTypes.PLAYER_ATTACK)) {
            return null;
        }

        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();
        if (attacker instanceof ServerPlayer serverPlayer && direct == serverPlayer) {
            return serverPlayer;
        }
        return null;
    }

    private LivingEntity warningRingTargetFor(DamageSource source) {
        Entity attacker = source == null ? null : source.getEntity();
        if (attacker instanceof LivingEntity livingAttacker) {
            return livingAttacker;
        }

        LivingEntity target = this.getTarget();
        return this.canUseCombatTarget(target) ? target : null;
    }

    private void performStrollParry(ServerPlayer attacker) {
        this.clearStrollState();
        this.getNavigation().stop();
        this.strollGuardTicks = STROLL_GUARD_TICKS;
        this.postGuardSelectDelayTicks = 0;
        this.startAttackAnimation(GD);
        this.faceTarget(attacker);

        Vec3 origin = this.position().add(attacker.position()).scale(0.5D);
        StarFantasyVfx.guardClash(this, new Vec3(origin.x, this.getY() + 1.5D, origin.z));
        this.applyStrollGuardKnockback(attacker);
    }

    private void applyStrollGuardKnockback(ServerPlayer player) {
        Vec3 away = player.position().subtract(this.position());
        away = new Vec3(away.x, 0.0D, away.z);
        if (away.lengthSqr() <= 1.0E-6D) {
            away = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z).scale(-1.0D);
        }
        if (away.lengthSqr() <= 1.0E-6D) {
            away = this.horizontalForward().scale(-1.0D);
        }

        Vec3 knockback = away.normalize().scale(STROLL_GUARD_KNOCKBACK_HORIZONTAL_SPEED)
                .add(0.0D, STROLL_GUARD_KNOCKBACK_UPWARD_SPEED, 0.0D);
        player.setDeltaMovement(scaledKnockback(knockback));
        player.hurtMarked = true;
        player.hasImpulse = true;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private void clearStrollState() {
        this.strollTicksRemaining = 0;
        this.strollPathRecalcTicks = 0;
        this.strollCloseRepositionCheckTicks = 0;
        this.strollDamageTaken = 0.0F;
        this.strollParryWarningTicks = 0;
        this.strollGuardTicks = 0;
        this.postGuardSelectDelayTicks = 0;
        this.postTeleportAttackDelayTicks = 0;
        this.strollCurrentDestination = Vec3.ZERO;
        this.strollLastProgressPosition = Vec3.ZERO;
        this.strollStuckCheckTicks = 0;
        this.strollStuckFailureCount = 0;
        this.strollNavigationFailureCount = 0;
        this.strollSpawnFallbackCooldownTicks = 0;
        if (this.activeAttack == null && this.isMovementAnimation(this.getActiveAttackName())) {
            this.entityData.set(DATA_ACTIVE_ATTACK, "");
        }
    }

    private boolean isMovementAnimation(String animation) {
        return WALK_NAME.equals(animation) || GD.equals(animation);
    }

    private boolean tryBelowSpawnFallbackTeleport() {
        if (!this.arenaBound || !this.isAlive() || this.isRemoved() || !this.hasRecordedSpawnPoint()) {
            return false;
        }
        if (this.getY() >= this.arenaSpawnPos.y - ARENA_BELOW_SPAWN_FALLBACK_DISTANCE) {
            return false;
        }

        Vec3 destination = this.spawnFallbackDestination();
        this.teleportWithAfterimage(destination, POST_STROLL_TELEPORT_AFTERIMAGE_COUNT);
        this.forceNextStrollDirectionUpdate();
        LivingEntity target = this.getTarget();
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
        }
        return true;
    }

    private boolean hasRecordedSpawnPoint() {
        return this.arenaInitialized && this.arenaSpawnPos.lengthSqr() > 1.0E-6D;
    }

    public boolean isArenaBoundToStructure() {
        return this.arenaBound && this.hasRecordedSpawnPoint();
    }

    public Vec3 getArenaSpawnPosition() {
        return this.arenaSpawnPos;
    }

    private Vec3 spawnFallbackDestination() {
        return new Vec3(this.arenaSpawnPos.x, this.arenaSpawnPos.y, this.arenaSpawnPos.z);
    }

    private void teleportWithAfterimage(Vec3 destination, int afterimageCount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 from = this.position();
        if (from.distanceToSqr(destination) > 1.0E-4D) {
            StarFantasyVfx.afterimageTrail(this, from, destination, Math.max(1, afterimageCount),
                    SK3_AFTERIMAGE_LIFETIME_TICKS, SK3_AFTERIMAGE_COLOR, SK3_AFTERIMAGE_ALPHA);
        }
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.95F, 0.9F + this.random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + this.getBbHeight() * 0.5D, from.z,
                48, 0.55D, 0.8D, 0.55D, 0.08D);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.syncCombatPosition();
        level.playSound(null, destination.x, destination.y, destination.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.95F, 1.0F + this.random.nextFloat() * 0.15F);
        level.sendParticles(ParticleTypes.PORTAL, destination.x, destination.y + this.getBbHeight() * 0.5D, destination.z,
                48, 0.55D, 0.8D, 0.55D, 0.08D);
    }

    private AttackMove pickAttackFromDeck() {
        if (this.attackDeck.isEmpty()) {
            this.refillAttackDeck();
        }
        if (this.attackDeck.isEmpty()) {
            return null;
        }

        int deckIndex = this.random.nextInt(this.attackDeck.size());
        AttackDeckCard card = this.attackDeck.remove(deckIndex);
        return this.pickAttackForDeckCard(card);
    }

    private void refillAttackDeck() {
        this.attackDeck.clear();
        this.attackDeck.add(AttackDeckCard.A_COMBO);
        this.attackDeck.add(AttackDeckCard.LION);
        this.attackDeck.add(AttackDeckCard.SK4);
    }

    private AttackMove pickAttackForDeckCard(AttackDeckCard card) {
        List<String> animations = switch (card) {
            case A_COMBO -> List.of(A1, A2, A3);
            case LION -> this.arenaFloorStage >= 1
                    ? List.of(LION_SLASH, LION_SLASH_COMBO)
                    : List.of(LION_SLASH);
            case SK4 -> List.of(this.pickSk4Variant());
        };

        String animation = animations.get(this.random.nextInt(animations.size()));
        return this.attackMoveByAnimation(animation);
    }

    private String pickSk4Variant() {
        if (this.arenaFloorStage >= 2) {
            return SK4_KICK;
        }
        if (this.arenaFloorStage >= 1 && this.random.nextFloat() < 0.5F) {
            return SK4_KICK;
        }
        return SK4;
    }

    private void tickAttackMoveCooldowns() {
        if (this.attackMoveCooldowns.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<String, Integer>> iterator = this.attackMoveCooldowns.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Integer> entry = iterator.next();
            int ticks = entry.getValue() - 1;
            if (ticks <= 0) {
                iterator.remove();
            } else {
                entry.setValue(ticks);
            }
        }
    }

    private boolean isAttackMoveReady(String animation) {
        return this.attackMoveCooldowns.getOrDefault(animation, 0) <= 0;
    }

    private void putAttackMoveOnCooldown(String animation) {
        if (animation == null || animation.isEmpty() || SPAWN.equals(animation)) {
            return;
        }
        if (this.isDeckControlledAttack(animation)) {
            return;
        }

        this.attackMoveCooldowns.put(animation, this.cooldownForAttackMove(animation));
    }

    private void putCompletedAttackMoveOnCooldown(String animation) {
        if (GRAB_FINISHER.equals(animation)) {
            this.putAttackMoveOnCooldown(GRAB);
            return;
        }
        if (this.isAComboAnimation(animation)) {
            this.putAComboMovesOnCooldown();
        } else {
            this.putAttackMoveOnCooldown(animation);
        }
    }

    private void putAComboMovesOnCooldown() {
        this.putAttackMoveOnCooldown(A1);
        this.putAttackMoveOnCooldown(A2);
        this.putAttackMoveOnCooldown(A3);
    }

    private int cooldownForAttackMove(String animation) {
        if (SK2.equals(animation)) {
            return SK2_ATTACK_MOVE_COOLDOWN_TICKS;
        }
        if (SK1.equals(animation)) {
            return SK1_ATTACK_MOVE_COOLDOWN_TICKS;
        }
        if (SK4.equals(animation) || SK4_KICK.equals(animation)) {
            return SK4_ATTACK_MOVE_COOLDOWN_TICKS;
        }
        return DEFAULT_ATTACK_MOVE_COOLDOWN_TICKS;
    }

    private void startAttack(String animation) {
        AttackMove attack = this.attackMoveByAnimation(animation);
        if (attack != null) {
            this.startAttack(attack);
        }
    }

    private AttackMove attackMoveByAnimation(String animation) {
        for (AttackMove attack : ATTACK_MOVES) {
            if (attack.animation().equals(animation)) {
                return attack;
            }
        }
        return null;
    }

    private void startAttack(AttackMove attack) {
        this.openingAttackPending = false;
        this.clearStrollState();
        this.releaseGrabbedTarget();
        if (this.isAComboAnimation(attack.animation())) {
            this.activeAComboAnimations.add(attack.animation());
        } else {
            this.clearAComboSequence();
        }
        this.activeAttack = attack;
        this.activeAttackTick = 0;
        this.postTeleportAttackDelayTicks = 0;
        if (SK1.equals(attack.animation())) {
            this.sk1UnlockedAfterSk2 = false;
        }
        this.clearChase();
        this.clearLineSlamVisuals();
        this.clearLockedAttackForward();
        this.clearSk3LockedTarget();
        this.startAttackAnimation(attack.animation());
        this.spawnNextAttackWarning();
    }

    private void tickActiveAttack() {
        this.getNavigation().stop();
        Vec3 movement = this.getDeltaMovement();
        this.setDeltaMovement(movement.x * 0.1D, movement.y, movement.z * 0.1D);

        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            if (this.isArenaPhaseTransitioning()) {
                this.cancelArenaPhaseTransition();
            } else {
                this.stopCombatRuntime(true);
            }
            this.setTarget(null);
            return;
        }

        if (this.isScriptedSpiralAttack()) {
            this.faceScriptedSpiralCenter();
        } else {
            this.faceActiveAttackTarget(target);
        }
        this.activeAttackTick++;
        if (this.isGrabFinisher()) {
            this.tickGrabFinisherAnchor();
        }
        if (this.isScriptedSpiralAttack()) {
            this.tryStartPhaseSpiralChase();
        } else {
            this.tryStartChase(target);
        }
        this.tickChaseMovement();
        this.tickPhaseSpiralChaseMovement();
        if (this.isPhaseTransitionRageVortexAttack()) {
            this.tickPhaseRageVortexAttack();
        }
        if (this.activeAttack.hasHitAt(this.activeAttackTick)) {
            int hitIndex = this.activeAttack.hitIndexAt(this.activeAttackTick);
            this.performAttackHit(hitIndex);
            if (this.activeAttack == null) {
                return;
            }
            this.spawnNextAttackWarning();
        }
        if (this.activeAttack == null) {
            return;
        }
        this.tickLineSlamVisuals();
        if (this.shouldBranchLionSlashIntoSk3()) {
            this.branchActiveAttack(SK3);
            return;
        }
        if (this.shouldChainRemoteAttackAfterStrike()) {
            if (!this.tryChainLionSlashSk3IntoCombo()) {
                this.chainCurrentAttackIntoNextAttack();
            }
            return;
        }

        if (this.activeAttackTick >= this.activeAttack.durationTicks()) {
            if (this.isPhaseTransitionSpiralAttack()) {
                if (this.arenaTransitionTargetStage >= 3) {
                    this.startPhaseRageVortex();
                } else {
                    this.finishArenaPhaseTransition();
                }
            } else if (this.isPhaseTransitionRageVortexAttack()) {
                this.finishArenaPhaseTransition();
            } else {
                this.endActiveAttack();
            }
        }
    }

    private void endActiveAttack() {
        String completedAnimation = this.activeAttack == null ? "" : this.activeAttack.animation();
        if (this.tryChainAComboAfter(completedAnimation)) {
            return;
        }
        this.clearAComboSequence();
        this.resetAttackRuntime();
        this.putCompletedAttackMoveOnCooldown(completedAnimation);
        if (SK2.equals(completedAnimation)) {
            this.sk1UnlockedAfterSk2 = true;
            this.attackMoveCooldowns.remove(SK1);
        }
        this.attackCooldownTicks = ATTACK_COOLDOWN_TICKS;
    }

    private void stopCombatRuntime(boolean applyCooldown) {
        this.resetAttackRuntime();
        this.clearStrollState();
        this.clearScheduledExplosions();
        this.attackCooldownTicks = applyCooldown ? ATTACK_COOLDOWN_TICKS : 0;
        this.openingAttackPending = true;
        this.getNavigation().stop();
        this.setAggressive(false);
    }

    private void resetAfterReload() {
        this.combatTargetDebuffTicks = 0;
        this.cancelArenaPhaseTransition();
        this.stopCombatRuntime(false);
        this.attackMoveCooldowns.clear();
        this.clearStrollState();
        this.resetPostureToCurrentStage();
        this.resetSummonIntroState();
        this.setTarget(null);
        super.setNoAi(false);
        this.noPhysics = false;
        this.setNoGravity(false);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void resetAttackRuntime() {
        this.resetAttackRuntime(true);
    }

    private void resetAttackRuntime(boolean clearAComboSequence) {
        this.clearActiveAttackWarnings();
        this.activeAttack = null;
        this.activeAttackTick = 0;
        this.postTeleportAttackDelayTicks = 0;
        this.clearChase();
        this.clearPhaseSpiralChase();
        this.clearPhaseRageVortexState();
        this.clearLineSlamVisuals();
        this.clearLockedAttackForward();
        this.clearSk3LockedTarget();
        this.sk3PostTeleportSyncTicks = 0;
        this.lionSlashSk3ComboPending = false;
        this.sk1UnlockedAfterSk2 = false;
        this.releaseGrabbedTarget();
        if (clearAComboSequence) {
            this.clearAComboSequence();
        }
        this.entityData.set(DATA_ACTIVE_ATTACK, "");
    }

    private void readArenaData(CompoundTag tag) {
        this.arenaInitialized = tag.getBoolean("ArenaInitialized");
        this.arenaBound = tag.getBoolean("ArenaBound");
        this.arenaFloorStage = Mth.clamp(tag.getInt("ArenaFloorStage"), 0, 3);

        if (tag.contains("ArenaAltarX")) {
            this.arenaAltarPos = new BlockPos(
                    tag.getInt("ArenaAltarX"),
                    tag.getInt("ArenaAltarY"),
                    tag.getInt("ArenaAltarZ")
            );
        } else {
            this.arenaAltarPos = BlockPos.ZERO;
        }

        if (tag.contains("ArenaSpawnX")) {
            this.arenaSpawnPos = new Vec3(
                    tag.getDouble("ArenaSpawnX"),
                    tag.getDouble("ArenaSpawnY"),
                    tag.getDouble("ArenaSpawnZ")
            );
        } else {
            this.arenaSpawnPos = Vec3.ZERO;
        }

        this.arenaFloorUpdateQueue.clear();
        this.arenaFloorStageNeedsSync = this.arenaBound;
        this.setNoGravity(false);
    }

    private void writeArenaData(CompoundTag tag) {
        tag.putBoolean("ArenaInitialized", this.arenaInitialized);
        tag.putBoolean("ArenaBound", this.arenaBound);
        tag.putInt("ArenaFloorStage", this.arenaFloorStage);
        tag.putInt("ArenaAltarX", this.arenaAltarPos.getX());
        tag.putInt("ArenaAltarY", this.arenaAltarPos.getY());
        tag.putInt("ArenaAltarZ", this.arenaAltarPos.getZ());
        tag.putDouble("ArenaSpawnX", this.arenaSpawnPos.x);
        tag.putDouble("ArenaSpawnY", this.arenaSpawnPos.y);
        tag.putDouble("ArenaSpawnZ", this.arenaSpawnPos.z);
    }

    private void tickArenaBehavior() {
        this.initializeArenaBindingIfNeeded();
        if (!this.arenaBound) {
            return;
        }

        this.setNoGravity(false);
        if (this.arenaFloorStageNeedsSync) {
            this.queueArenaFloorStage(this.arenaFloorStage, true);
            this.arenaFloorStageNeedsSync = false;
        }
        this.tickArenaFloorUpdates();
        this.tickArenaPhaseRecovery();
    }

    private void initializeArenaBindingIfNeeded() {
        if (this.arenaInitialized) {
            return;
        }

        this.arenaInitialized = true;
        this.arenaSpawnPos = this.position();
        BlockPos altar = this.findNearbyArenaAltar();
        if (altar == null) {
            this.arenaBound = false;
            this.arenaFloorStage = NO_ARENA_FALLBACK_STAGE;
            this.arenaFloorStageNeedsSync = false;
            this.arenaFloorUpdateQueue.clear();
            this.arenaFloorCollapseEffectCounter = 0;
            this.resetPostureToCurrentStage();
            this.setNoGravity(false);
            return;
        }

        this.arenaBound = true;
        this.arenaAltarPos = altar;
        this.arenaSpawnPos = Vec3.atBottomCenterOf(altar.above());
        this.setNoGravity(false);
        this.queueArenaFloorStage(0, true);
    }

    private BlockPos findNearbyArenaAltar() {
        BlockPos origin = this.blockPosition();
        BlockPos nearest = null;
        double nearestDistanceSqr = Double.MAX_VALUE;
        BlockPos min = origin.offset(-ARENA_BIND_HORIZONTAL_RADIUS, -ARENA_BIND_VERTICAL_RADIUS, -ARENA_BIND_HORIZONTAL_RADIUS);
        BlockPos max = origin.offset(ARENA_BIND_HORIZONTAL_RADIUS, ARENA_BIND_VERTICAL_RADIUS, ARENA_BIND_HORIZONTAL_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!this.level().getBlockState(pos).is(StarFantasyBossBlockRegistry.CORRUPTED_KING_ALTAR.get())) {
                continue;
            }

            double dx = pos.getX() + 0.5D - this.getX();
            double dy = pos.getY() + 0.5D - this.getY();
            double dz = pos.getZ() + 0.5D - this.getZ();
            double distanceSqr = dx * dx + dy * dy + dz * dz;
            if (distanceSqr < nearestDistanceSqr) {
                nearestDistanceSqr = distanceSqr;
                nearest = pos.immutable();
            }
        }
        return nearest;
    }

    private boolean shouldUseArenaPhaseLock(DamageSource source, float amount) {
        return this.arenaBound
                && this.isAlive()
                && amount > 0.0F
                && !this.bypassesArenaPhaseLock(source);
    }

    private boolean bypassesArenaPhaseLock(DamageSource source) {
        return source != null && source.is(DamageTypes.GENERIC_KILL);
    }

    private boolean isPostureWakeInvulnerableTo(DamageSource source) {
        return false;
    }

    private int nextArenaStageForDamage(float amount) {
        if (this.arenaFloorStage >= 3) {
            return this.arenaFloorStage;
        }

        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        float projectedHealth = this.getHealth() - amount;
        int candidate = this.arenaFloorStage + 1;
        float thresholdHealth = maxHealth * arenaHealthThreshold(candidate);
        return projectedHealth <= thresholdHealth ? candidate : this.arenaFloorStage;
    }

    private static float arenaHealthThreshold(int stage) {
        if (stage >= 3) {
            return (float) PHASE_THREE_HEALTH_THRESHOLD;
        }
        return stage >= 2 ? (float) PHASE_TWO_HEALTH_THRESHOLD : (float) PHASE_ONE_HEALTH_THRESHOLD;
    }

    private boolean isArenaPhaseTransitioning() {
        return this.arenaTransitionTargetStage > 0;
    }

    private boolean isPhaseTransitionSpiralAttack() {
        return this.isArenaPhaseTransitioning()
                && this.activeAttack != null
                && SPIRAL_SLASH.equals(this.activeAttack.animation());
    }

    private boolean isPhaseTransitionRageVortexAttack() {
        return this.isArenaPhaseTransitioning()
                && this.activeAttack != null
                && RAGE_VORTEX.equals(this.activeAttack.animation());
    }

    private boolean isPostureWakeSpiralAttack() {
        return false;
    }

    private boolean isScriptedSpiralAttack() {
        return this.isPhaseTransitionSpiralAttack() || this.isPostureWakeSpiralAttack();
    }

    private void startArenaPhaseTransition(int targetStage) {
        this.arenaTransitionTargetStage = Mth.clamp(targetStage, 1, 3);
        this.arenaTransitionTick = 0;
        this.stopCombatRuntime(false);
        this.resetPostureForArenaTransition(this.arenaTransitionTargetStage);
        this.getNavigation().stop();
        this.setAggressive(true);
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.entityData.set(DATA_ACTIVE_ATTACK, SPAWN);
        this.syncCombatPosition();
        this.playNotifySoundAtNearbyPlayers(this.position(), PHASE_SPIRAL_SOUND_RADIUS,
                StarFantasyBossSoundRegistry.CORRUPTED_TRANSITION.get(), 1.0F, 1.0F);
        int warningTicks = PHASE_SPAWN_DURATION_TICKS + PHASE_SPIRAL_ATTACK.hitTickAt(0);
        this.spawnPhaseSpiralGroundWarning(warningTicks);
        if (this.arenaBound && this.arenaTransitionTargetStage < 3) {
            ArenaFloorWarning warning = ArenaFloorWarning.capture(this.level(), this.arenaAltarPos,
                    ARENA_OUTER_RADIUS, arenaFloorRadius(this.arenaTransitionTargetStage), warningTicks);
            this.entityData.set(DATA_FLOOR_WARNING, warning.write());
        }
    }

    private void tickArenaPhaseTransition() {
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.cancelArenaPhaseTransition();
            this.setTarget(null);
            return;
        }

        this.getNavigation().stop();
        this.setAggressive(true);
        Vec3 movement = this.getDeltaMovement();
        this.setDeltaMovement(movement.x * 0.1D, movement.y, movement.z * 0.1D);

        if (this.activeAttack == null) {
            this.arenaTransitionTick++;
            this.spawnPhaseRoarIfDue();
            if (this.arenaTransitionTick >= PHASE_SPAWN_DURATION_TICKS) {
                this.startPhaseSpiralSlash();
            }
            return;
        }

        this.tickActiveAttack();
    }

    private void spawnPhaseRoarIfDue() {
        int roarIndex = this.arenaTransitionTick - PHASE_ROAR_START_TICK;
        if (roarIndex < 0 || roarIndex >= PHASE_ROAR_COUNT * PHASE_ROAR_INTERVAL_TICKS
                || roarIndex % PHASE_ROAR_INTERVAL_TICKS != 0) {
            return;
        }

        Vec3 origin = this.position().add(0.0D, this.getBbHeight() - 0.25D, 0.0D);
        StarFantasyVfx.roarWave(this, origin, PHASE_ROAR_START_SIZE, PHASE_ROAR_TICKS, PHASE_ROAR_END_SIZE);
        if (roarIndex == 0) {
            StarFantasyVfx.roarSound(this, 1.15F, 1.0F);
        }
    }

    private void spawnPhaseSpiralGroundWarning(int warningTicks) {
        StarFantasyVfx.purpleGroundWarningCircleOwnedStatic(
                this,
                this.scriptedSpiralCenter(),
                warningTicks,
                PHASE_SPIRAL_RADIUS
        );
    }

    private void startPhaseSpiralSlash() {
        this.activeAttack = PHASE_SPIRAL_ATTACK;
        this.activeAttackTick = 0;
        this.clearChase();
        this.clearPhaseSpiralChase();
        this.clearPhaseRageVortexState();
        this.clearLineSlamVisuals();
        this.clearSk3LockedTarget();
        this.startAttackAnimation(SPIRAL_SLASH);
        this.faceScriptedSpiralCenter();
        this.syncCombatPosition();
    }

    private void startPhaseRageVortex() {
        Vec3 center = this.scriptedSpiralCenter();
        this.teleportTo(center.x, center.y, center.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.activeAttack = PHASE_RAGE_VORTEX_ATTACK;
        this.activeAttackTick = 0;
        this.clearChase();
        this.clearPhaseSpiralChase();
        this.clearPhaseRageVortexState();
        this.clearLineSlamVisuals();
        this.clearLockedAttackForward();
        this.clearSk3LockedTarget();
        this.phaseRageVortexBaseYaw = this.random.nextDouble() * 360.0D;
        this.phaseRageVortexYawDirection = this.random.nextBoolean() ? 1.0D : -1.0D;
        this.entityData.set(DATA_VORTEX_YAW, (float) this.phaseRageVortexBaseYaw);
        this.entityData.set(DATA_VORTEX_REVERSE, this.phaseRageVortexYawDirection < 0);
        this.startAttackAnimation(RAGE_VORTEX);
        this.setForwardYaw(this.forwardFromYaw(this.phaseRageVortexBaseYaw));
        this.syncCombatPosition();
    }

    private void playNotifySoundAtNearbyPlayers(Vec3 center, double radius, SoundEvent sound,
                                                float volume, float pitch) {
        if (!(this.level() instanceof ServerLevel level) || radius <= 0.0D) {
            return;
        }

        double radiusSqr = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= radiusSqr) {
                player.playNotifySound(sound, SoundSource.HOSTILE, volume, pitch);
            }
        }
    }

    private void finishArenaPhaseTransition() {
        this.clearFloorWarning();
        int completedStage = this.arenaTransitionTargetStage;
        this.endActiveAttack();
        this.arenaTransitionTargetStage = 0;
        this.arenaTransitionTick = 0;
        this.clearPhaseSpiralChase();
        this.clearPhaseRageVortexState();
        this.attackCooldownTicks = 0;
        this.preferSk2AfterPhaseTransition = true;
        if (completedStage > this.arenaFloorStage) {
            if (completedStage >= 3 && this.arenaFloorStage >= 2) {
                this.arenaFloorStage = completedStage;
                this.arenaFloorUpdateQueue.clear();
                this.arenaFloorCollapseEffectCounter = 0;
            } else {
                this.queueArenaFloorStage(completedStage, false);
            }
        }
        this.resetPostureForArenaTransition(completedStage);
    }

    private void cancelArenaPhaseTransition() {
        this.clearFloorWarning();
        boolean shouldClearAnimation = SPAWN.equals(this.getActiveAttackName())
                || this.isPhaseTransitionSpiralAttack()
                || this.isPhaseTransitionRageVortexAttack();
        this.arenaTransitionTargetStage = 0;
        this.arenaTransitionTick = 0;
        this.clearPhaseSpiralChase();
        this.clearPhaseRageVortexState();
        if (shouldClearAnimation) {
            this.resetAttackRuntime();
        }
        this.clearScheduledExplosions();
        this.clearStrollState();
        this.attackCooldownTicks = ATTACK_COOLDOWN_TICKS;
        this.setAggressive(false);
    }

    private void tickArenaPhaseRecovery() {
        if (this.isArenaPhaseTransitioning() || !this.isAlive()) {
            return;
        }

        this.arenaPhaseRecoveryCheckTicks++;
        if (this.arenaPhaseRecoveryCheckTicks < ARENA_PHASE_RECOVERY_CHECK_INTERVAL_TICKS) {
            return;
        }
        this.arenaPhaseRecoveryCheckTicks = 0;

        int healthStage = this.arenaStageForCurrentHealth();
        if (healthStage < this.arenaFloorStage) {
            this.preferSk2AfterPhaseTransition = false;
            this.queueArenaFloorStage(healthStage, false);
            this.resetPostureToStage(healthStage);
        }
    }

    private int arenaStageForCurrentHealth() {
        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        float healthRatio = this.getHealth() / maxHealth;
        if (healthRatio > PHASE_ONE_HEALTH_THRESHOLD) {
            return 0;
        }
        if (healthRatio > PHASE_TWO_HEALTH_THRESHOLD) {
            return 1;
        }
        if (healthRatio > PHASE_THREE_HEALTH_THRESHOLD) {
            return 2;
        }
        return 3;
    }

    private void queueArenaFloorStage(int stage, boolean force) {
        int clampedStage = Mth.clamp(stage, 0, 3);
        if (!force && clampedStage == this.arenaFloorStage && this.arenaFloorUpdateQueue.isEmpty()) {
            return;
        }

        this.arenaFloorStage = clampedStage;
        this.arenaFloorUpdateQueue.clear();
        this.arenaFloorCollapseEffectCounter = 0;
        for (int dx = -ARENA_OUTER_RADIUS; dx <= ARENA_OUTER_RADIUS; dx++) {
            for (int dz = -ARENA_OUTER_RADIUS; dz <= ARENA_OUTER_RADIUS; dz++) {
                int distanceSqr = dx * dx + dz * dz;
                if (distanceSqr > ARENA_OUTER_RADIUS * ARENA_OUTER_RADIUS) {
                    continue;
                }
                this.arenaFloorUpdateQueue.add(this.arenaAltarPos.offset(dx, 0, dz));
            }
        }
    }

    private void tickArenaFloorUpdates() {
        for (int i = 0; i < ARENA_FLOOR_BLOCKS_PER_TICK && !this.arenaFloorUpdateQueue.isEmpty(); i++) {
            this.applyArenaFloorState(this.arenaFloorUpdateQueue.removeFirst(), this.arenaFloorStage);
        }
    }

    private void restoreArenaFloorNow() {
        if (!this.arenaBound) {
            return;
        }

        this.arenaFloorStage = 0;
        this.arenaFloorUpdateQueue.clear();
        this.arenaFloorCollapseEffectCounter = 0;
        for (int dx = -ARENA_OUTER_RADIUS; dx <= ARENA_OUTER_RADIUS; dx++) {
            for (int dz = -ARENA_OUTER_RADIUS; dz <= ARENA_OUTER_RADIUS; dz++) {
                int distanceSqr = dx * dx + dz * dz;
                if (distanceSqr <= ARENA_OUTER_RADIUS * ARENA_OUTER_RADIUS) {
                    this.applyArenaFloorState(this.arenaAltarPos.offset(dx, 0, dz), 0);
                }
            }
        }
    }

    private void applyArenaFloorState(BlockPos pos, int stage) {
        if (!this.level().hasChunkAt(pos)) {
            return;
        }

        BlockState state = this.level().getBlockState(pos);
        if (!state.is(StarFantasyBossBlockRegistry.CORRUPTED_HERO_ARENA_FLOOR.get())) {
            return;
        }

        boolean intact = this.shouldArenaFloorBeIntact(pos, stage);
        boolean wasIntact = state.getValue(CorruptedHeroArenaFloorBlock.INTACT);
        if (wasIntact == intact) {
            return;
        }

        boolean changed = this.level().setBlock(pos, state.setValue(CorruptedHeroArenaFloorBlock.INTACT, intact),
                Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        if (changed && wasIntact && !intact) {
            this.tickArenaFloorCollapseEffect(pos);
        }
    }

    private void tickArenaFloorCollapseEffect(BlockPos pos) {
        this.arenaFloorCollapseEffectCounter++;
        if (this.arenaFloorCollapseEffectCounter % ARENA_FLOOR_COLLAPSE_EFFECT_INTERVAL != 0) {
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1,
                0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                1.0F, 0.85F + this.random.nextFloat() * 0.25F);
    }

    private boolean shouldArenaFloorBeIntact(BlockPos pos, int stage) {
        int dx = pos.getX() - this.arenaAltarPos.getX();
        int dz = pos.getZ() - this.arenaAltarPos.getZ();
        int distanceSqr = dx * dx + dz * dz;
        int intactRadius = arenaFloorRadius(stage);
        return distanceSqr <= intactRadius * intactRadius;
    }

    private static int arenaFloorRadius(int stage) {
        return switch (stage) {
            case 1 -> ARENA_STAGE_ONE_RADIUS;
            case 2, 3 -> ARENA_CORE_RADIUS;
            default -> ARENA_OUTER_RADIUS;
        };
    }

    private void tryStartChase(LivingEntity target) {
        int chaseHitIndex = this.activeAttack.chaseStartHitIndexAt(this.activeAttackTick);
        if (chaseHitIndex < 0) {
            return;
        }

        if (this.isRemoteTeleportAttack()) {
            this.lockSk3TeleportTarget(target);
            return;
        }

        ChaseConfig chase = this.activeAttack.chaseConfig();
        Vec3 displacement;

        if (this.isLionSlashComboFinalHit(chaseHitIndex)) {
            displacement = this.horizontalForward().scale(LION_SLASH_COMBO_FINAL_CHASE_DISTANCE);
        } else if (this.isSk4KickFinalHit(chaseHitIndex)) {
            displacement = this.sk4KickFinalChaseDisplacement(target);
        } else {
            if (!this.canUseCombatTarget(target)) {
                return;
            }

            Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
            double horizontalDistance = toTarget.length();
            if (horizontalDistance <= CHASE_CLOSE_RANGE) {
                displacement = horizontalDistance > 0.001D
                        ? toTarget.normalize().scale(horizontalDistance * chase.closeDistanceRatio())
                        : Vec3.ZERO;
            } else {
                displacement = this.horizontalForward().scale(chase.farForwardDistance());
            }
        }

        if (chase.durationTicks() <= 0 || displacement.lengthSqr() <= 0.000001D) {
            this.clearChase();
            return;
        }

        this.chaseStep = displacement.scale(1.0D / chase.durationTicks());
        this.chaseTicksRemaining = chase.durationTicks();
    }

    private boolean isSk4KickFinalHit(int hitIndex) {
        return this.activeAttack != null
                && SK4_KICK.equals(this.activeAttack.animation())
                && hitIndex == 2;
    }

    private Vec3 sk4KickFinalChaseDisplacement(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            return Vec3.ZERO;
        }

        Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        double horizontalDistance = toTarget.length();
        if (horizontalDistance <= SK4_KICK_CHASE_CLOSE_RANGE) {
            return horizontalDistance > 0.001D
                    ? toTarget.normalize().scale(horizontalDistance * SK4_KICK_CHASE_CLOSE_RATIO)
                    : Vec3.ZERO;
        }

        Vec3 forward = this.activeAttackForward();
        return forward.lengthSqr() > 1.0E-6D
                ? forward.normalize().scale(SK4_KICK_CHASE_FAR_FORWARD_DISTANCE)
                : this.horizontalForward().scale(SK4_KICK_CHASE_FAR_FORWARD_DISTANCE);
    }

    private void tickChaseMovement() {
        if (this.chaseTicksRemaining <= 0) {
            return;
        }

        this.move(MoverType.SELF, this.chaseStep);
        this.hasImpulse = true;
        this.chaseTicksRemaining--;
        if (this.chaseTicksRemaining <= 0) {
            this.chaseStep = Vec3.ZERO;
        }
    }

    private void clearChase() {
        this.chaseStep = Vec3.ZERO;
        this.chaseTicksRemaining = 0;
    }

    private void tryStartPhaseSpiralChase() {
        if (this.phaseSpiralChaseStarted || this.activeAttackTick != PHASE_SPIRAL_CHASE_START_TICK) {
            return;
        }

        this.phaseSpiralChaseStarted = true;
        Vec3 toSpawn = this.horizontalVectorToScriptedSpiralCenter();
        double distance = toSpawn.length();
        if (distance <= 0.001D) {
            this.clearPhaseSpiralChase();
            this.phaseSpiralChaseStarted = true;
            return;
        }

        Vec3 direction = toSpawn.normalize();
        double moveDistance = this.phaseSpiralMustLandAtCenter()
                ? distance
                : distance > PHASE_SPIRAL_SAFE_DISTANCE
                ? distance - PHASE_SPIRAL_SAFE_DISTANCE
                : distance * PHASE_SPIRAL_CLOSE_RATIO;
        int duration = Math.max(1, PHASE_SPIRAL_CHASE_END_TICK - PHASE_SPIRAL_CHASE_START_TICK);
        this.phaseSpiralChaseStep = direction.scale(moveDistance / duration);
        this.phaseSpiralChaseTicksRemaining = duration;
    }

    private void tickPhaseSpiralChaseMovement() {
        if (this.phaseSpiralChaseTicksRemaining <= 0) {
            return;
        }

        this.move(MoverType.SELF, this.phaseSpiralChaseStep);
        this.hasImpulse = true;
        this.phaseSpiralChaseTicksRemaining--;
        if (this.phaseSpiralChaseTicksRemaining <= 0) {
            this.phaseSpiralChaseStep = Vec3.ZERO;
            if (this.phaseSpiralMustLandAtCenter()) {
                Vec3 center = this.scriptedSpiralCenter();
                this.teleportTo(center.x, center.y, center.z);
                this.setDeltaMovement(Vec3.ZERO);
                this.hasImpulse = true;
                this.syncCombatPosition();
            }
        }
    }

    private boolean phaseSpiralMustLandAtCenter() {
        return this.arenaTransitionTargetStage >= 3;
    }

    private void clearPhaseSpiralChase() {
        this.phaseSpiralChaseStep = Vec3.ZERO;
        this.phaseSpiralChaseTicksRemaining = 0;
        this.phaseSpiralChaseStarted = false;
    }

    private void performAttackHit(int hitIndex) {
        boolean specialHit = this.tryPerformSpecialAttackHit(hitIndex);
        if (!specialHit) {
            if (this.isA2()) {
                this.performCircularGenericAttackHit(hitIndex);
            } else {
                this.performGenericAttackHit(hitIndex);
            }
            this.scheduleEnhancedBasicAttackExplosions(hitIndex);
        }
        this.spawnEchoFollowUpForAttackHit(hitIndex);
    }

    private void performGenericAttackHit(int hitIndex) {
        this.playAttackHeavySound();
        AttackGuardType guardType = this.guardTypeForAttackHit(hitIndex);
        String animation = this.activeAttack == null ? "" : this.activeAttack.animation();
        float damage = this.directAttackDamage(animation);
        ForcedKnockback knockback = this.directAttackKnockback(animation, hitIndex);

        Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        forward = new Vec3(forward.x, 0.0D, forward.z).normalize();
        AABB area = new AABB(
                this.getX() - ATTACK_RANGE,
                this.getY(),
                this.getZ() - ATTACK_RANGE,
                this.getX() + ATTACK_RANGE,
                this.getY() + ATTACK_HEIGHT,
                this.getZ() + ATTACK_RANGE
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - this.getX(), 0.0D, entity.getZ() - this.getZ());
            double horizontalDistance = toTarget.length();
            if (horizontalDistance > ATTACK_RANGE) {
                continue;
            }

            if (horizontalDistance > 0.001D && forward.dot(toTarget.normalize()) < ATTACK_MIN_DOT) {
                continue;
            }

            if (this.hurtAttackTarget(entity, this.damageSources().mobAttack(this),
                    damage, guardType, true) && knockback != null) {
                this.applyStrongKnockback(entity, forward, knockback.horizontalSpeed(), knockback.upwardSpeed());
            }
        }
    }

    private void performCircularGenericAttackHit(int hitIndex) {
        this.playAttackHeavySound();
        String animation = this.activeAttack == null ? "" : this.activeAttack.animation();
        this.damageCircle(this.position(), ATTACK_RANGE, this.directAttackDamage(animation),
                this.damageSources().mobAttack(this), this.guardTypeForAttackHit(hitIndex), true,
                this.directAttackKnockback(animation, hitIndex));
    }

    private float directAttackDamage(String animation) {
        if (A1.equals(animation) || A2.equals(animation) || A3.equals(animation)) {
            return A_COMBO_ATTACK_DAMAGE;
        }
        if (SK1.equals(animation)) {
            return SK1_ATTACK_DAMAGE;
        }
        if (SK4.equals(animation) || SK4_KICK.equals(animation)) {
            return SK4_ATTACK_DAMAGE;
        }
        return BASE_ATTACK_DAMAGE;
    }

    private ForcedKnockback directAttackKnockback(String animation, int hitIndex) {
        if (A1.equals(animation) || A2.equals(animation) || A3.equals(animation)) {
            return scaledMeleeKnockback(0.5D);
        }
        if (SK1.equals(animation)) {
            return scaledMeleeKnockback(0.3D);
        }
        if (SK4.equals(animation) || SK4_KICK.equals(animation)) {
            if (SK4_KICK.equals(animation) && hitIndex == 2) {
                return scaledMeleeKnockback(2.0D);
            }
            return scaledMeleeKnockback(hitIndex == 0 ? 1.0D : 1.5D);
        }
        return null;
    }

    private static ForcedKnockback scaledMeleeKnockback(double scale) {
        return new ForcedKnockback(
                MELEE_KNOCKBACK_HORIZONTAL_SPEED * scale,
                MELEE_KNOCKBACK_UPWARD_SPEED * scale
        );
    }

    private static ForcedKnockback meleeKnockbackWithUpwardScale(double upwardScale) {
        return new ForcedKnockback(
                MELEE_KNOCKBACK_HORIZONTAL_SPEED,
                MELEE_KNOCKBACK_UPWARD_SPEED * upwardScale
        );
    }

    private void scheduleEnhancedBasicAttackExplosions(int hitIndex) {
        if (this.activeAttack == null) {
            return;
        }

        String animation = this.activeAttack.animation();
        Vec3 origin = this.position();
        Vec3 forward = this.activeAttackForward();
        boolean voidExplosion = this.useVoidEnhancedExplosions();
        if (SK1.equals(animation)) {
            return;
        }

        if (A1.equals(animation)) {
            this.scheduleExplosionRing(origin, forward, A1_EXPLOSION_DISTANCE, A1_EXPLOSION_COUNT,
                    A1_EXPLOSION_STEP_DEGREES, true, 0, 0,
                    A1_EXPLOSION_RADIUS, A1_EXPLOSION_VISUAL_SIZE, voidExplosion);
            this.scheduleExplosionRing(origin, forward, A1_INNER_EXPLOSION_DISTANCE, A1_INNER_EXPLOSION_COUNT,
                    A1_INNER_EXPLOSION_STEP_DEGREES, true, 0, 0,
                    A1_EXPLOSION_RADIUS, A1_EXPLOSION_VISUAL_SIZE, voidExplosion);
            if (this.hasAdditionalEnhancedExplosions()) {
                this.scheduleExplosionCross(origin, forward, ENHANCED_EXPLOSION_WARNING_TICKS, 0,
                        A1_EXPLOSION_RADIUS, A1_EXPLOSION_VISUAL_SIZE, voidExplosion);
            }
            return;
        }

        if (A2.equals(animation)) {
            this.scheduleA2MeteorWaves(origin, forward, this.hasAdditionalEnhancedExplosions(), voidExplosion);
            return;
        }

        if (A3.equals(animation)) {
            Vec3 xForward = this.rotateHorizontal(forward, 45.0D);
            this.scheduleExplosionCross(origin, xForward, 0, 0,
                    A3_EXPLOSION_RADIUS, A3_EXPLOSION_VISUAL_SIZE, voidExplosion);
            if (this.hasAdditionalEnhancedExplosions()) {
                this.scheduleExplosionRing(origin, forward, A3_PHASE_THREE_EXPLOSION_DISTANCE,
                        A3_PHASE_THREE_EXPLOSION_COUNT, A3_PHASE_THREE_EXPLOSION_STEP_DEGREES, true,
                        ENHANCED_EXPLOSION_WARNING_TICKS, 0,
                        A3_EXPLOSION_RADIUS, A3_EXPLOSION_VISUAL_SIZE, voidExplosion);
                this.scheduleExplosionRing(origin, forward, A3_PHASE_THREE_INNER_EXPLOSION_DISTANCE,
                        A3_PHASE_THREE_INNER_EXPLOSION_COUNT, A3_PHASE_THREE_INNER_EXPLOSION_STEP_DEGREES, true,
                        ENHANCED_EXPLOSION_WARNING_TICKS, 0,
                        A3_EXPLOSION_RADIUS, A3_EXPLOSION_VISUAL_SIZE, voidExplosion);
            }
        }
    }

    private boolean hasAdditionalEnhancedExplosions() {
        return this.arenaFloorStage >= 1;
    }

    private boolean useVoidEnhancedExplosions() {
        return this.arenaFloorStage >= 2;
    }

    private void scheduleA2MeteorWaves(Vec3 origin, Vec3 forward, boolean includeSecondWave, boolean voidExplosion) {
        this.scheduleA2MeteorWave(origin, forward, false, 0, voidExplosion);
        if (includeSecondWave) {
            this.scheduleA2MeteorWave(origin, forward, true, ENHANCED_EXPLOSION_WARNING_TICKS, voidExplosion);
        }
    }

    private void scheduleA2MeteorWave(Vec3 origin, Vec3 forward, boolean fillSkippedSlots,
                                      int baseDelayTicks, boolean voidExplosion) {
        this.scheduleAlternatingExplosionRing(origin, forward, A2_INNER_EXPLOSION_DISTANCE,
                A2_INNER_EXPLOSION_COUNT, A2_INNER_EXPLOSION_GROUP_SIZE, fillSkippedSlots,
                baseDelayTicks, A2_EXPLOSION_RADIUS, A2_EXPLOSION_VISUAL_SIZE, voidExplosion);
        this.scheduleAlternatingExplosionRing(origin, forward, A2_OUTER_EXPLOSION_DISTANCE,
                A2_OUTER_EXPLOSION_COUNT, A2_OUTER_EXPLOSION_GROUP_SIZE, fillSkippedSlots,
                baseDelayTicks, A2_EXPLOSION_RADIUS, A2_EXPLOSION_VISUAL_SIZE, voidExplosion);
    }

    private void scheduleAlternatingExplosionRing(Vec3 origin, Vec3 forward, double distance,
                                                  int count, int groupSize, boolean fillSkippedSlots,
                                                  int baseDelayTicks, double radius, double visualSize,
                                                  boolean voidExplosion) {
        double stepDegrees = 360.0D / count;
        for (int i = 0; i < count; i++) {
            boolean createSlot = (i / groupSize) % 2 == 0;
            if (fillSkippedSlots) {
                createSlot = !createSlot;
            }
            if (!createSlot) {
                continue;
            }

            Vec3 direction = this.rotateHorizontal(forward, -i * stepDegrees);
            Vec3 center = this.groundCenterAt(origin.add(direction.scale(distance)));
            this.scheduleExplosion(center, baseDelayTicks, radius, visualSize, voidExplosion);
        }
    }

    private void scheduleExplosionRing(Vec3 origin, Vec3 forward, double distance, int count, double stepDegrees,
                                       boolean counterClockwise, int baseDelayTicks, int intervalTicks,
                                       double radius, double visualSize, boolean voidExplosion) {
        for (int i = 0; i < count; i++) {
            double degrees = (counterClockwise ? 1.0D : -1.0D) * i * stepDegrees;
            Vec3 direction = this.rotateHorizontal(forward, degrees);
            Vec3 center = this.groundCenterAt(origin.add(direction.scale(distance)));
            this.scheduleExplosion(center, baseDelayTicks + i * intervalTicks, radius, visualSize, voidExplosion);
        }
    }

    private void scheduleExplosionCrossAndRingDedup(Vec3 origin, Vec3 forward, int warningDelayTicks,
                                                    double radius, double visualSize, boolean voidExplosion) {
        Set<String> seenCenters = new HashSet<>();
        this.scheduleExplosionRingDedup(seenCenters, origin, forward, A3_PHASE_THREE_EXPLOSION_DISTANCE,
                A3_PHASE_THREE_EXPLOSION_COUNT, A3_PHASE_THREE_EXPLOSION_STEP_DEGREES, true,
                warningDelayTicks, radius, visualSize, voidExplosion);
        this.scheduleExplosionCrossDedup(seenCenters, origin, forward, warningDelayTicks,
                radius, visualSize, voidExplosion);
    }

    private void scheduleExplosionRingDedup(Set<String> seenCenters, Vec3 origin, Vec3 forward, double distance,
                                            int count, double stepDegrees, boolean counterClockwise,
                                            int warningDelayTicks, double radius, double visualSize,
                                            boolean voidExplosion) {
        for (int i = 0; i < count; i++) {
            double degrees = (counterClockwise ? 1.0D : -1.0D) * i * stepDegrees;
            Vec3 direction = this.rotateHorizontal(forward, degrees);
            Vec3 center = this.groundCenterAt(origin.add(direction.scale(distance)));
            this.scheduleExplosionIfNew(seenCenters, center, warningDelayTicks, radius, visualSize, voidExplosion);
        }
    }

    private void scheduleExplosionCrossDedup(Set<String> seenCenters, Vec3 origin, Vec3 forward,
                                             int warningDelayTicks, double radius, double visualSize,
                                             boolean voidExplosion) {
        this.scheduleExplosionIfNew(seenCenters, this.groundCenterAt(origin), warningDelayTicks,
                radius, visualSize, voidExplosion);
        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        Vec3 right = new Vec3(normalizedForward.z, 0.0D, -normalizedForward.x).normalize();
        Vec3[] directions = new Vec3[]{normalizedForward, right, normalizedForward.scale(-1.0D), right.scale(-1.0D)};
        for (double distance : new double[]{3.0D, 6.0D}) {
            for (Vec3 direction : directions) {
                Vec3 center = this.groundCenterAt(origin.add(direction.scale(distance)));
                this.scheduleExplosionIfNew(seenCenters, center, warningDelayTicks, radius, visualSize,
                        voidExplosion);
            }
        }
    }

    private void scheduleExplosionIfNew(Set<String> seenCenters, Vec3 center, int warningDelayTicks,
                                        double radius, double visualSize, boolean voidExplosion) {
        if (seenCenters.add(this.explosionCenterKey(center))) {
            this.scheduleExplosion(center, warningDelayTicks, radius, visualSize, voidExplosion);
        }
    }

    private String explosionCenterKey(Vec3 center) {
        long x = Math.round(center.x * 100.0D);
        long y = Math.round(center.y * 100.0D);
        long z = Math.round(center.z * 100.0D);
        return x + ":" + y + ":" + z;
    }

    private void scheduleExplosionCross(Vec3 origin, Vec3 forward, int baseDelayTicks, int intervalTicks,
                                        double radius, double visualSize, boolean voidExplosion) {
        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        Vec3 right = new Vec3(normalizedForward.z, 0.0D, -normalizedForward.x).normalize();
        Vec3[] directions = new Vec3[]{normalizedForward, right, normalizedForward.scale(-1.0D), right.scale(-1.0D)};
        int index = 0;
        this.scheduleExplosion(this.groundCenterAt(origin), baseDelayTicks, radius, visualSize, voidExplosion);
        index++;
        for (double distance : new double[]{3.0D, 6.0D, 9.0D}) {
            for (Vec3 direction : directions) {
                Vec3 center = this.groundCenterAt(origin.add(direction.scale(distance)));
                this.scheduleExplosion(center, baseDelayTicks + index * intervalTicks, radius, visualSize,
                        voidExplosion);
                index++;
            }
        }
    }

    private void scheduleExplosion(Vec3 center, int warningDelayTicks, double radius, double visualSize,
                                   boolean voidExplosion) {
        int clampedWarningDelay = Math.max(0, warningDelayTicks);
        ScheduledExplosion explosion = new ScheduledExplosion(
                center,
                clampedWarningDelay > 0 ? clampedWarningDelay + 1 : 0,
                clampedWarningDelay + ENHANCED_EXPLOSION_WARNING_TICKS + 1,
                Math.max(0.1D, radius),
                Math.max(0.1D, visualSize),
                voidExplosion
        );
        if (explosion.warningDelayTicks <= 0) {
            this.showScheduledExplosionWarning(explosion);
            explosion.warningShown = true;
        }
        this.scheduledExplosions.add(explosion);
    }

    private void tickScheduledExplosions() {
        if (this.scheduledExplosions.isEmpty()) {
            return;
        }

        int revision = this.scheduledExplosionRevision;
        List<ScheduledExplosion> due = new ArrayList<>();
        Iterator<ScheduledExplosion> iterator = this.scheduledExplosions.iterator();
        while (iterator.hasNext()) {
            ScheduledExplosion explosion = iterator.next();
            if (!explosion.warningShown) {
                explosion.warningDelayTicks--;
                if (explosion.warningDelayTicks <= 0) {
                    this.showScheduledExplosionWarning(explosion);
                    explosion.warningShown = true;
                }
            }

            explosion.explosionDelayTicks--;
            if (explosion.explosionDelayTicks <= 0) {
                iterator.remove();
                due.add(explosion);
            }
        }
        for (ScheduledExplosion explosion : due) {
            if (revision != this.scheduledExplosionRevision || !this.isAlive() || this.isRemoved()) return;
            this.detonateScheduledExplosion(explosion);
            if (revision != this.scheduledExplosionRevision || !this.isAlive() || this.isRemoved()) return;
        }
    }

    private void showScheduledExplosionWarning(ScheduledExplosion explosion) {
        if (explosion.voidExplosion) {
            StarFantasyVfx.purpleGroundWarningCircle(this, explosion.center,
                    ENHANCED_EXPLOSION_WARNING_TICKS, explosion.radius);
            StarFantasyVfx.voidMeteor(this, explosion.center, ENHANCED_EXPLOSION_WARNING_TICKS,
                    ENHANCED_METEOR_FALL_SPEED);
        } else {
            StarFantasyVfx.redGroundWarningCircle(this, explosion.center,
                    ENHANCED_EXPLOSION_WARNING_TICKS, explosion.radius);
            StarFantasyVfx.fireMeteor(this, explosion.center, ENHANCED_EXPLOSION_WARNING_TICKS,
                    ENHANCED_METEOR_FALL_SPEED);
        }
    }

    private void detonateScheduledExplosion(ScheduledExplosion explosion) {
        this.level().playSound(null, explosion.center.x, explosion.center.y, explosion.center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.0F);
        StarFantasyVfx.swordExplosion(this, explosion.center, explosion.visualSize);
        StarFantasyVfx.horizontalRoarWave(this, explosion.center, 1.0D, 14, explosion.visualSize);
        this.damageEnhancedExplosion(explosion.center, explosion.radius, explosion.voidExplosion);
    }

    private void damageEnhancedExplosion(Vec3 center, double radius, boolean voidExplosion) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        DamageSource source = voidExplosion
                ? this.damageSources().fellOutOfWorld()
                : this.damageSources().indirectMagic(this, this);
        float damage = voidExplosion ? VOID_METEOR_DAMAGE : FIRE_METEOR_DAMAGE;
        AABB searchBox = new AABB(center, center).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox, this::canDamageWithAttack)) {
            if (!this.intersectsSphere(target.getBoundingBox(), center, radius)) {
                continue;
            }

            this.hurtAttackTarget(target, source, damage,
                    voidExplosion ? AttackGuardType.PURPLE : AttackGuardType.RED, false);
        }
    }

    private boolean intersectsSphere(AABB box, Vec3 center, double radius) {
        double closestX = Mth.clamp(center.x, box.minX, box.maxX);
        double closestY = Mth.clamp(center.y, box.minY, box.maxY);
        double closestZ = Mth.clamp(center.z, box.minZ, box.maxZ);
        return center.distanceToSqr(closestX, closestY, closestZ) <= radius * radius;
    }

    private Vec3 groundCenterAt(Vec3 desired) {
        int x = Mth.floor(desired.x);
        int z = Mth.floor(desired.z);
        int startY = Math.min(this.level().getMaxBuildHeight() - 1, Mth.floor(this.getY() + 3.0D));
        int minY = this.level().getMinBuildHeight() + 1;
        for (int y = startY; y >= minY; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            if (this.level().getBlockState(feet.below()).isFaceSturdy(this.level(), feet.below(), Direction.UP)
                    && !this.level().getBlockState(feet).blocksMotion()) {
                return new Vec3(desired.x, y, desired.z);
            }
        }
        return desired;
    }

    private void clearScheduledExplosions() {
        this.scheduledExplosionRevision++;
        this.scheduledExplosions.clear();
    }

    private void playAttackHeavySound() {
        this.level().playSound(
                null,
                this.getX(),
                this.getY() + 1.0D,
                this.getZ(),
                StarFantasyBossSoundRegistry.ATTACK_HEAVY.get(),
                SoundSource.HOSTILE,
                1.2F,
                0.9F + this.random.nextFloat() * 0.2F
        );
    }

    private void playGrabFinisherSound() {
        this.level().playSound(
                null,
                this.getX(),
                this.getY() + 1.0D,
                this.getZ(),
                StarFantasyBossSoundRegistry.CORRUPTED_HERO_GRABFINISHER.get(),
                SoundSource.HOSTILE,
                1.0F,
                1.0F
        );
    }

    private void playDeathExplosion() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 center = this.position();
        level.playSound(null, BlockPos.containing(center),
                StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        BossDeathExplosion.spawnSphere(level, center, ParticleTypes.SOUL_FIRE_FLAME);
        BossDeathExplosion.spawnSphere(level, center, ParticleTypes.SOUL);
        BossDeathExplosion.spawnSphere(level, center, ParticleTypes.LARGE_SMOKE);
        StarFantasyVfx.areaShake(this, center, DEATH_EXPLOSION_SHAKE_RADIUS,
                DEATH_EXPLOSION_SHAKE_TICKS, DEATH_EXPLOSION_SHAKE_INTENSITY);
    }

    private boolean tryPerformSpecialAttackHit(int hitIndex) {
        if (this.activeAttack == null) {
            return false;
        }

        String animation = this.activeAttack.animation();
        if (SK2.equals(animation)) {
            this.performSk2VoidRectangles();
            return true;
        }

        if (SK3.equals(animation)) {
            this.performSk3TeleportStrike();
            return true;
        }

        if (GRAB.equals(animation)) {
            this.performGrabAttempt();
            return true;
        }

        if (GRAB_FINISHER.equals(animation)) {
            this.performGrabFinisherHit(hitIndex);
            return true;
        }

        if (this.isSk1FinalSlamHit(animation, hitIndex)) {
            this.performForwardSlamCircle(SK1_FINAL_SLAM_RADIUS, SMALL_SLAM_SHAKE_TICKS,
                    SMALL_SLAM_SHAKE_INTENSITY, true, SK1_ATTACK_DAMAGE,
                    this.damageSources().mobAttack(this), AttackGuardType.RED, false,
                    scaledMeleeKnockback(0.3D));
            return true;
        }

        if (SK4_KICK.equals(animation) && hitIndex == 2) {
            Vec3 forward = this.activeAttackForward();
            this.playAttackHeavySound();
            this.damageRectangle(this.position(), forward, SK4_KICK_RECT_WIDTH, SK4_KICK_RECT_LENGTH,
                    SK4_KICK_RECT_HEIGHT, SK4_ATTACK_DAMAGE, this.damageSources().mobAttack(this),
                    AttackGuardType.RED, false, scaledMeleeKnockback(2.0D));
            return true;
        }

        if (SPIRAL_SLASH.equals(animation)) {
            if (this.isScriptedSpiralAttack()) {
                this.performPhaseSpiralSlam();
                return true;
            }
            return false;
        }

        if (LION_SLASH.equals(animation)) {
            if (hitIndex == 0) {
                this.performForwardSlamCircle(LION_SLASH_FIRST_RADIUS, SMALL_SLAM_SHAKE_TICKS,
                        SMALL_SLAM_SHAKE_INTENSITY, true, LION_SLASH_FIRST_DAMAGE,
                        this.damageSources().mobAttack(this), AttackGuardType.RED, false,
                        scaledMeleeKnockback(0.5D));
                return true;
            }
            if (hitIndex == 1) {
                this.performForwardSlamCircle(LION_SLASH_SECOND_RADIUS, LARGE_SLAM_SHAKE_TICKS,
                        LARGE_SLAM_SHAKE_INTENSITY, true, LION_SLASH_SECOND_DAMAGE,
                        this.damageSources().mobAttack(this), AttackGuardType.YELLOW, true,
                        scaledMeleeKnockback(1.0D));
                return true;
            }
        }

        if (LION_SLASH_COMBO.equals(animation)) {
            if (hitIndex == 0) {
                this.performForwardSlamCircle(LION_SLASH_FIRST_RADIUS, SMALL_SLAM_SHAKE_TICKS,
                        SMALL_SLAM_SHAKE_INTENSITY, true, LION_SLASH_FIRST_DAMAGE,
                        this.damageSources().mobAttack(this), AttackGuardType.RED, false,
                        scaledMeleeKnockback(0.5D));
                return true;
            }
            if (hitIndex == 1) {
                this.performForwardSlamCircle(LION_SLASH_SECOND_RADIUS, LARGE_SLAM_SHAKE_TICKS,
                        LARGE_SLAM_SHAKE_INTENSITY, true, LION_SLASH_SECOND_DAMAGE,
                        this.damageSources().mobAttack(this), AttackGuardType.YELLOW, true,
                        scaledMeleeKnockback(1.0D));
                return true;
            }
            if (hitIndex == 2) {
                Vec3 forward = this.horizontalForward();
                Vec3 origin = this.lionSlashComboFinalOrigin();
                DamageSource source = this.isLionSlashComboVoidFinal()
                        ? this.damageSources().fellOutOfWorld()
                        : this.damageSources().indirectMagic(this, this);
                float damage = this.isLionSlashComboVoidFinal()
                        ? LION_SLASH_COMBO_FINAL_VOID_DAMAGE
                        : LION_SLASH_COMBO_FINAL_MAGIC_DAMAGE;
                this.damageRectangle(origin, forward, LION_SLASH_COMBO_RECT_WIDTH, LION_SLASH_COMBO_RECT_LENGTH,
                        damage, source, this.guardTypeForAttackHit(hitIndex), false,
                        scaledMeleeKnockback(1.5D));
                this.spawnLionSlashComboRageImpact(origin, forward);
                return true;
            }
        }

        return false;
    }

    private boolean isSk1FinalSlamHit(String animation, int hitIndex) {
        return SK1.equals(animation)
                && this.activeAttack != null
                && hitIndex == this.activeAttack.hitTicks().length - 1;
    }

    private void performForwardSlamCircle(double radius, int shakeTicks, float shakeIntensity, boolean playStomp,
                                          float damage, DamageSource source, AttackGuardType guardType,
                                          boolean recoverPostureOnHit) {
        this.performForwardSlamCircle(radius, shakeTicks, shakeIntensity, playStomp,
                damage, source, guardType, recoverPostureOnHit, null);
    }

    private void performForwardSlamCircle(double radius, int shakeTicks, float shakeIntensity, boolean playStomp,
                                          float damage, DamageSource source, AttackGuardType guardType,
                                          boolean recoverPostureOnHit, ForcedKnockback knockback) {
        Vec3 center = this.currentForwardSlamCenter();
        this.playSlamImpact(center, radius, shakeTicks, shakeIntensity, playStomp);
        this.damageCircle(center, radius, damage, source, guardType, recoverPostureOnHit, knockback);
    }

    private void performSk2VoidRectangles() {
        this.playAttackHeavySound();
        Vec3 origin = this.position();
        Vec3 primaryForward = this.activeAttackForward();
        for (double yawOffset : this.sk2YawOffsets()) {
            Vec3 forward = this.rotateHorizontal(primaryForward, yawOffset);
            this.damageSk2Rectangle(origin, forward);
            this.spawnSk2RageImpact(origin, forward);
        }
    }

    public float vortexLineYaw(int index) {
        double base = level().isClientSide ? entityData.get(DATA_VORTEX_YAW) : phaseRageVortexBaseYaw;
        double direction = level().isClientSide ? (entityData.get(DATA_VORTEX_REVERSE) ? -1 : 1) : phaseRageVortexYawDirection;
        return (float) (base + direction * index * PHASE_RAGE_VORTEX_RECT_STEP_DEGREES);
    }

    public static int vortexLineHitTick(int index) {
        return PHASE_RAGE_VORTEX_RECT_START_TICK + index * PHASE_RAGE_VORTEX_RECT_INTERVAL_TICKS
                + PHASE_RAGE_VORTEX_RECT_WARNING_TICKS;
    }

    private void tickPhaseRageVortexAttack() {
        this.tickPhaseRageVortexLineAttacks();
        this.spawnPhaseRageVortexRectangleWarningIfDue();
        this.spawnPhaseRageVortexCenterWarningIfDue();
        this.performPhaseRageVortexCenterSlamIfDue();
    }

    private void spawnPhaseRageVortexRectangleWarningIfDue() {
        if (this.phaseRageVortexWarningsSpawned >= PHASE_RAGE_VORTEX_RECT_COUNT) {
            return;
        }

        int elapsed = this.activeAttackTick - PHASE_RAGE_VORTEX_RECT_START_TICK;
        if (elapsed < 0 || elapsed % PHASE_RAGE_VORTEX_RECT_INTERVAL_TICKS != 0) {
            return;
        }

        int warningIndex = elapsed / PHASE_RAGE_VORTEX_RECT_INTERVAL_TICKS;
        if (warningIndex != this.phaseRageVortexWarningsSpawned || warningIndex >= PHASE_RAGE_VORTEX_RECT_COUNT) {
            return;
        }

        double yaw = vortexLineYaw(warningIndex);
        Vec3 forward = this.forwardFromYaw(yaw);
        Vec3 origin = this.scriptedSpiralCenter();
        this.trackWarningRectangle(StarFantasyVfx.groundRectangleWarning(
                this,
                origin.add(0.0D, 0.06D, 0.0D),
                PHASE_RAGE_VORTEX_RECT_WARNING_TICKS,
                SK2_RECT_WIDTH,
                SK2_RECT_LENGTH,
                this.yawFromForward(forward),
                SK2_WARNING_COLOR,
                false,
                false
        ));
        this.phaseRageVortexLineAttacks.add(new ScheduledLineAttack(
                origin,
                forward,
                PHASE_RAGE_VORTEX_RECT_WARNING_TICKS
        ));
        this.phaseRageVortexWarningsSpawned++;
    }

    private void tickPhaseRageVortexLineAttacks() {
        if (this.phaseRageVortexLineAttacks.isEmpty()) {
            return;
        }

        int revision = this.vortexLineRevision;
        List<ScheduledLineAttack> due = new ArrayList<>();
        Iterator<ScheduledLineAttack> iterator = this.phaseRageVortexLineAttacks.iterator();
        while (iterator.hasNext()) {
            ScheduledLineAttack attack = iterator.next();
            attack.delayTicks--;
            if (attack.delayTicks <= 0) {
                iterator.remove();
                due.add(attack);
            }
        }
        for (ScheduledLineAttack attack : due) {
            if (revision != this.vortexLineRevision || !this.isAlive() || this.isRemoved()) return;
            this.performPhaseRageVortexLineAttack(attack);
            if (revision != this.vortexLineRevision || !this.isAlive() || this.isRemoved()) return;
        }
    }

    private void performPhaseRageVortexLineAttack(ScheduledLineAttack attack) {
        this.damageSk2Rectangle(attack.origin, attack.forward);
        this.spawnSk2RageImpact(attack.origin, attack.forward, attack.origin);
    }

    private void spawnPhaseRageVortexCenterWarningIfDue() {
        if (this.phaseRageVortexCenterWarningSpawned
                || this.activeAttackTick < PHASE_RAGE_VORTEX_CENTER_WARNING_TICK) {
            return;
        }

        this.phaseRageVortexCenterWarningSpawned = true;
        StarFantasyVfx.purpleGroundWarningCircleOwnedStatic(
                this,
                this.scriptedSpiralCenter(),
                PHASE_RAGE_VORTEX_CENTER_HIT_TICK - PHASE_RAGE_VORTEX_CENTER_WARNING_TICK,
                PHASE_RAGE_VORTEX_CENTER_RADIUS
        );
    }

    private void performPhaseRageVortexCenterSlamIfDue() {
        if (this.phaseRageVortexCenterSlamDone
                || this.activeAttackTick < PHASE_RAGE_VORTEX_CENTER_HIT_TICK) {
            return;
        }

        this.phaseRageVortexCenterSlamDone = true;
        Vec3 center = this.scriptedSpiralCenter();
        StarFantasyVfx.slamShockwave(this, center, PHASE_SPIRAL_SLAM_EFFECT_RADIUS);
        StarFantasyVfx.areaShake(this, center, SLAM_SHAKE_RADIUS,
                PHASE_SPIRAL_SHAKE_TICKS, PHASE_SPIRAL_SHAKE_INTENSITY);
        StarFantasyVfx.stompAtNearbyPlayers(this, center, PHASE_SPIRAL_SOUND_RADIUS,
                1.15F, 0.92F + this.random.nextFloat() * 0.12F);
        this.damageVoidCircleWithRadialKnockback(center, PHASE_RAGE_VORTEX_CENTER_RADIUS, PHASE_SPIRAL_VOID_DAMAGE);
    }

    private void clearPhaseRageVortexState() {
        this.vortexLineRevision++;
        this.phaseRageVortexLineAttacks.clear();
        this.phaseRageVortexBaseYaw = 0.0D;
        this.phaseRageVortexYawDirection = 1.0D;
        this.phaseRageVortexWarningsSpawned = 0;
        this.phaseRageVortexCenterWarningSpawned = false;
        this.phaseRageVortexCenterSlamDone = false;
    }

    private boolean isSk4EchoTriggerHit(int hitIndex) {
        if (this.activeAttack == null) {
            return false;
        }
        String animation = this.activeAttack.animation();
        return (SK4.equals(animation) && hitIndex == 1)
                || (SK4_KICK.equals(animation) && hitIndex == 2);
    }

    private void spawnEchoFollowUpForAttackHit(int hitIndex) {
        if (this.activeAttack == null) {
            return;
        }

        String animation = this.activeAttack.animation();
        int echoCount = 0;
        if (SK1.equals(animation) && hitIndex == this.activeAttack.hitTicks().length - 1) {
            echoCount = this.phaseEchoCount(0, 1, 2);
        } else if (SK2.equals(animation)) {
            echoCount = this.phaseEchoCount(1, 2, 3);
        } else if (LION_SLASH.equals(animation) && hitIndex == 1) {
            echoCount = this.phaseEchoCount(0, 1, 2);
        } else if (LION_SLASH_COMBO.equals(animation) && hitIndex == 2) {
            echoCount = this.phaseEchoCount(0, 2, 2);
        } else if (this.isSk4EchoTriggerHit(hitIndex)) {
            echoCount = this.sk4EchoCount();
        }

        this.spawnSk2EchoFollowUpAttacks(echoCount);
    }

    private void spawnSk2EchoFollowUpAttacks(int echoCount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 center = this.arenaBound ? this.arenaSpawnPos : this.position();
        if (echoCount <= 0) {
            return;
        }

        double baseAngle = this.random.nextDouble() * 360.0D;
        double[] angleOffsets = this.sk4EchoAngleOffsets(echoCount);
        for (int i = 0; i < angleOffsets.length; i++) {
            double angleOffset = angleOffsets[i];
            double radians = Math.toRadians(baseAngle + angleOffset);
            Vec3 radial = new Vec3(Math.cos(radians), 0.0D, Math.sin(radians));
            Vec3 position = center.add(radial.scale(SK4_ECHO_RADIUS));
            Vec3 forward = center.subtract(position);
            forward = new Vec3(forward.x, 0.0D, forward.z);
            if (forward.lengthSqr() <= 1.0E-6D) {
                forward = this.horizontalForward();
            }

            CorruptedHeroSk4EchoEntity.spawn(
                    level,
                    this,
                    position,
                    forward.normalize(),
                    SK4_ECHO_HIT_TICK,
                    SK4_ECHO_FADE_START_TICK,
                    SK4_ECHO_FADE_TICKS,
                    SK2_RECT_WIDTH,
                    SK4_ECHO_RECT_LENGTH,
                    SK2_DAMAGE,
                    SK2_KNOCKBACK_HORIZONTAL_SPEED,
                    SK2_KNOCKBACK_UPWARD_SPEED,
                    SK2_WARNING_COLOR,
                    0.1D * (i + 1)
            );
        }
    }

    private int phaseEchoCount(int phaseOneCount, int phaseTwoCount, int phaseThreeCount) {
        if (this.arenaFloorStage >= 2) {
            return phaseThreeCount;
        }
        return this.arenaFloorStage >= 1 ? phaseTwoCount : phaseOneCount;
    }

    private int sk4EchoCount() {
        if (this.arenaFloorStage >= 2) {
            return 3;
        }
        return this.arenaFloorStage >= 1 ? 2 : 1;
    }

    private double[] sk4EchoAngleOffsets(int echoCount) {
        if (echoCount >= 3) {
            return new double[]{0.0D, 45.0D, 90.0D};
        }
        if (echoCount == 2) {
            return new double[]{0.0D, 90.0D};
        }
        return new double[]{0.0D};
    }

    private void damageSk2Rectangle(Vec3 origin, Vec3 forward) {
        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        Vec3 right = new Vec3(normalizedForward.z, 0.0D, -normalizedForward.x).normalize();
        double halfWidth = SK2_RECT_WIDTH * 0.5D;
        AABB area = new AABB(
                origin.x - SK2_RECT_LENGTH - SK2_RECT_WIDTH,
                this.getY(),
                origin.z - SK2_RECT_LENGTH - SK2_RECT_WIDTH,
                origin.x + SK2_RECT_LENGTH + SK2_RECT_WIDTH,
                this.getY() + ATTACK_HEIGHT,
                origin.z + SK2_RECT_LENGTH + SK2_RECT_WIDTH
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - origin.x, 0.0D, entity.getZ() - origin.z);
            double forwardDistance = toTarget.dot(normalizedForward);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > SK2_RECT_LENGTH || sideDistance > halfWidth) {
                continue;
            }

            if (this.hurtAttackTarget(entity, this.damageSources().fellOutOfWorld(),
                    SK2_DAMAGE, AttackGuardType.PURPLE, false)) {
                this.applySk2Knockback(entity, normalizedForward);
            }
        }
    }

    private void applySk2Knockback(LivingEntity entity, Vec3 forward) {
        this.applyStrongKnockback(entity, forward, SK2_KNOCKBACK_HORIZONTAL_SPEED, SK2_KNOCKBACK_UPWARD_SPEED);
    }

    private void applySk3Knockback(LivingEntity entity, Vec3 forward) {
        this.applyStrongKnockback(entity, forward, SK3_KNOCKBACK_HORIZONTAL_SPEED, SK3_KNOCKBACK_UPWARD_SPEED);
    }

    void applyStrongKnockback(LivingEntity entity, Vec3 forward, double horizontalSpeed, double upwardSpeed) {
        setAttackVelocity(entity, scaledKnockback(attackVelocity(forward, horizontalSpeed, upwardSpeed)));
    }

    private Vec3 attackVelocity(Vec3 forward, double horizontalSpeed, double upwardSpeed) {
        Vec3 direction = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        return direction.scale(horizontalSpeed).add(0.0D, upwardSpeed, 0.0D);
    }

    private static void setAttackVelocity(LivingEntity entity, Vec3 knockback) {
        if (isCreativeOrSpectatorPlayer(entity)) {
            return;
        }
        entity.setDeltaMovement(knockback);
        entity.hasImpulse = true;
        entity.hurtMarked = true;
        if (entity instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(entity));
        } else if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(entity, new ClientboundSetEntityMotionPacket(entity));
        }
    }

    private void performPhaseSpiralSlam() {
        Vec3 center = this.scriptedSpiralCenter();
        StarFantasyVfx.slamShockwave(this, center, PHASE_SPIRAL_SLAM_EFFECT_RADIUS);
        StarFantasyVfx.areaShake(this, center, SLAM_SHAKE_RADIUS,
                PHASE_SPIRAL_SHAKE_TICKS, PHASE_SPIRAL_SHAKE_INTENSITY);
        StarFantasyVfx.stompAtNearbyPlayers(this, center, PHASE_SPIRAL_SOUND_RADIUS,
                1.15F, 0.92F + this.random.nextFloat() * 0.12F);
        if (this.isArenaPhaseTransitioning() && this.arenaTransitionTargetStage < 3) {
            this.clearFloorWarning();
            this.queueArenaFloorStage(this.arenaTransitionTargetStage, false);
        }
        this.damageVoidCircleWithRadialKnockback(center, PHASE_SPIRAL_RADIUS,
                PHASE_SPIRAL_VOID_DAMAGE);
    }

    private void damageCircle(Vec3 center, double radius) {
        this.damageCircle(center, radius, BASE_ATTACK_DAMAGE, this.damageSources().mobAttack(this));
    }

    private void damageCircle(Vec3 center, double radius, float damage, DamageSource source) {
        this.damageCircle(center, radius, damage, source, AttackGuardType.RED, false);
    }

    private void damageCircle(Vec3 center, double radius, float damage, DamageSource source,
                              AttackGuardType guardType, boolean recoverPostureOnHit) {
        this.damageCircle(center, radius, damage, source, guardType, recoverPostureOnHit, null);
    }

    private void damageCircle(Vec3 center, double radius, float damage, DamageSource source,
                              AttackGuardType guardType, boolean recoverPostureOnHit,
                              ForcedKnockback knockback) {
        AABB area = new AABB(
                center.x - radius,
                center.y - 0.5D,
                center.z - radius,
                center.x + radius,
                center.y + ATTACK_HEIGHT,
                center.z + radius
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - center.x, 0.0D, entity.getZ() - center.z);
            if (toTarget.length() > radius) {
                continue;
            }

            if (this.hurtAttackTarget(entity, source, damage, guardType, recoverPostureOnHit)
                    && knockback != null) {
                Vec3 direction = toTarget.lengthSqr() > 1.0E-6D
                        ? toTarget.normalize()
                        : this.horizontalForward();
                this.applyStrongKnockback(entity, direction, knockback.horizontalSpeed(), knockback.upwardSpeed());
            }
        }
    }

    private void damageVoidCircleWithRadialKnockback(Vec3 center, double radius, float damage) {
        AABB area = new AABB(
                center.x - radius,
                center.y - 0.5D,
                center.z - radius,
                center.x + radius,
                center.y + ATTACK_HEIGHT,
                center.z + radius
        );

        DamageSource source = this.damageSources().fellOutOfWorld();
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - center.x, 0.0D, entity.getZ() - center.z);
            if (toTarget.length() > radius) {
                continue;
            }

            if (this.hurtAttackTarget(entity, source, damage, AttackGuardType.PURPLE, false)) {
                Vec3 knockbackDirection = toTarget.lengthSqr() > 1.0E-6D
                        ? toTarget.normalize()
                        : this.horizontalForward();
                this.applySk2Knockback(entity, knockbackDirection);
            }
        }
    }

    private void damageRectangle(Vec3 origin, Vec3 forward, double width, double length) {
        this.damageRectangle(origin, forward, width, length, BASE_ATTACK_DAMAGE, this.damageSources().mobAttack(this));
    }

    private void damageRectangle(Vec3 origin, Vec3 forward, double width, double length,
                                 float damage, DamageSource source) {
        this.damageRectangle(origin, forward, width, length, damage, source, AttackGuardType.RED, false);
    }

    private void damageRectangle(Vec3 origin, Vec3 forward, double width, double length,
                                 float damage, DamageSource source, AttackGuardType guardType,
                                 boolean recoverPostureOnHit) {
        this.damageRectangle(origin, forward, width, length, damage, source, guardType, recoverPostureOnHit, null);
    }

    private void damageRectangle(Vec3 origin, Vec3 forward, double width, double length,
                                 float damage, DamageSource source, AttackGuardType guardType,
                                 boolean recoverPostureOnHit, ForcedKnockback knockback) {
        this.damageRectangle(origin, forward, width, length, ATTACK_HEIGHT, damage, source,
                guardType, recoverPostureOnHit, knockback);
    }

    private void damageRectangle(Vec3 origin, Vec3 forward, double width, double length, double height,
                                 float damage, DamageSource source, AttackGuardType guardType,
                                 boolean recoverPostureOnHit, ForcedKnockback knockback) {
        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        Vec3 right = new Vec3(normalizedForward.z, 0.0D, -normalizedForward.x).normalize();
        double halfWidth = width * 0.5D;
        AABB area = new AABB(
                origin.x - length - width,
                this.getY(),
                origin.z - length - width,
                origin.x + length + width,
                this.getY() + height,
                origin.z + length + width
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - origin.x, 0.0D, entity.getZ() - origin.z);
            double forwardDistance = toTarget.dot(normalizedForward);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > length || sideDistance > halfWidth) {
                continue;
            }

            if (this.hurtAttackTarget(entity, source, damage, guardType, recoverPostureOnHit)
                    && knockback != null) {
                this.applyStrongKnockback(entity, normalizedForward,
                        knockback.horizontalSpeed(), knockback.upwardSpeed());
            }
        }
    }

    private void damageSk3Rectangle(Vec3 origin, Vec3 forward) {
        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        Vec3 right = new Vec3(normalizedForward.z, 0.0D, -normalizedForward.x).normalize();
        double halfWidth = SK3_RECT_WIDTH * 0.5D;
        AABB area = new AABB(
                origin.x - SK3_RECT_LENGTH - SK3_RECT_WIDTH,
                this.getY(),
                origin.z - SK3_RECT_LENGTH - SK3_RECT_WIDTH,
                origin.x + SK3_RECT_LENGTH + SK3_RECT_WIDTH,
                this.getY() + ATTACK_HEIGHT,
                origin.z + SK3_RECT_LENGTH + SK3_RECT_WIDTH
        );

        DamageSource source = this.damageSources().mobAttack(this);
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - origin.x, 0.0D, entity.getZ() - origin.z);
            double forwardDistance = toTarget.dot(normalizedForward);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > SK3_RECT_LENGTH || sideDistance > halfWidth) {
                continue;
            }

            if (this.hurtAttackTarget(entity, source, SK3_DAMAGE, AttackGuardType.YELLOW, true)) {
                this.applySk3Knockback(entity, normalizedForward);
            }
        }
    }

    private void spawnNextAttackWarning() {
        if (this.activeAttack == null) {
            return;
        }

        this.clearActiveAttackWarnings();

        int nextHitIndex = this.activeAttack.nextHitIndexAfter(this.activeAttackTick);
        if (nextHitIndex < 0) {
            return;
        }

        int nextHitTick = this.activeAttack.hitTickAt(nextHitIndex);
        if (nextHitTick <= this.activeAttackTick) {
            return;
        }

        int warningTicks = nextHitTick - this.activeAttackTick;
        this.lockAttackSegmentFacing();
        this.syncCombatPosition();
        AttackGuardType guardType = this.guardTypeForAttackHit(this.activeAttack.animation(), nextHitIndex);
        this.spawnAttackWarningForHit(nextHitIndex, warningTicks, guardType);
    }

    private void spawnAttackWarningForHit(int hitIndex, int warningTicks, AttackGuardType guardType) {
        if (this.spawnSpecialAttackWarning(hitIndex, warningTicks, guardType)) {
            return;
        }

        this.spawnAttackWarningRing(guardType, warningTicks);
    }

    private boolean spawnSpecialAttackWarning(int hitIndex, int warningTicks, AttackGuardType guardType) {
        if (this.activeAttack == null) {
            return false;
        }

        String animation = this.activeAttack.animation();
        if (SK2.equals(animation)) {
            this.spawnSk2Warnings(warningTicks);
            return true;
        }

        if (GRAB.equals(animation)) {
            StarFantasyVfx.purpleWarningRing(this, warningTicks,
                    this.attackWarningRingRadius(), this.attackWarningRingHeight());
            return true;
        }

        if (GRAB_FINISHER.equals(animation)) {
            return true;
        }

        if (SPIRAL_SLASH.equals(animation)) {
            if (this.isScriptedSpiralAttack()) {
                this.spawnPhaseSpiralGroundWarning(warningTicks);
            }
            return true;
        }

        if (LION_SLASH.equals(animation)) {
            double radius = hitIndex == 0 ? LION_SLASH_FIRST_RADIUS : LION_SLASH_SECOND_RADIUS;
            StarFantasyVfx.groundWarningCircleTrackingGroundOffset(
                    this, warningTicks, radius, SLAM_FORWARD_OFFSET,
                    guardType == AttackGuardType.RED);
            return true;
        }

        if (LION_SLASH_COMBO.equals(animation)) {
            if (hitIndex == 0 || hitIndex == 1) {
                double radius = hitIndex == 0 ? LION_SLASH_FIRST_RADIUS : LION_SLASH_SECOND_RADIUS;
                StarFantasyVfx.groundWarningCircleTrackingGroundOffset(
                        this, warningTicks, radius, SLAM_FORWARD_OFFSET,
                        guardType == AttackGuardType.RED);
                return true;
            }

            if (hitIndex == 2) {
                this.trackWarningRectangle(StarFantasyVfx.groundRectangleWarning(
                        this,
                        this.lionSlashComboFinalOrigin().add(0.0D, 0.06D, 0.0D),
                        warningTicks,
                        LION_SLASH_COMBO_RECT_WIDTH,
                        LION_SLASH_COMBO_RECT_LENGTH,
                        this.getYRot(),
                        this.isLionSlashComboVoidFinal() ? SK2_WARNING_COLOR : RECTANGLE_WARNING_COLOR,
                        false,
                        false
                ));
                return true;
            }
        }

        return false;
    }

    private void spawnSk2Warnings(int warningTicks) {
        Vec3 origin = this.position().add(0.0D, 0.06D, 0.0D);
        Vec3 primaryForward = this.activeAttackForward();
        for (double yawOffset : this.sk2YawOffsets()) {
            Vec3 forward = this.rotateHorizontal(primaryForward, yawOffset);
            this.trackWarningRectangle(StarFantasyVfx.groundRectangleWarning(
                    this,
                    origin,
                    warningTicks,
                    SK2_RECT_WIDTH,
                    SK2_RECT_LENGTH,
                    this.yawFromForward(forward),
                    SK2_WARNING_COLOR,
                    false,
                    false
            ));
        }
    }

    private double attackWarningRingRadius() {
        return ATTACK_RANGE * ATTACK_WARNING_RING_RADIUS_SCALE;
    }

    private double attackWarningRingHeight() {
        return Mth.clamp(
                this.getBbHeight() * ATTACK_WARNING_HEIGHT_FRACTION,
                MIN_ATTACK_WARNING_HEIGHT,
                MAX_ATTACK_WARNING_HEIGHT
        );
    }

    private void playSlamImpact(Vec3 center, double radius, int shakeTicks, float shakeIntensity, boolean playStomp) {
        StarFantasyVfx.slamShockwave(this, center, radius);
        StarFantasyVfx.areaShake(this, center, Math.max(SLAM_SHAKE_RADIUS, radius * 3.0D), shakeTicks, shakeIntensity);
        if (playStomp) {
            StarFantasyVfx.stomp(this, center, 1.15F, 0.92F + this.random.nextFloat() * 0.12F);
        }
    }

    private void startLineSlamVisuals(Vec3 origin, Vec3 forward, double length, double stepDistance, double radius,
                                      int shakeTicks, float shakeIntensity, float stompVolume) {
        this.lineSlamVisuals.add(new LineSlamVisual(
                origin,
                forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward(),
                Math.max(0.1D, length),
                Math.max(0.1D, stepDistance),
                Math.max(0.1D, radius),
                shakeTicks,
                shakeIntensity,
                stompVolume,
                0,
                Math.max(1, Mth.ceil((float) (length / stepDistance)))
        ));
    }

    private void spawnSk2RageImpact(Vec3 origin, Vec3 forward) {
        this.spawnSk2RageImpact(origin, forward, null);
    }

    private void spawnSk2RageImpact(Vec3 origin, Vec3 forward, Vec3 soundCenter) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (soundCenter == null) {
            CorruptedHeroRageImpactEntity.spawn(level, this, origin, forward,
                    SK2_LINE_SLAM_SHAKE_TICKS, SK2_LINE_SLAM_SHAKE_INTENSITY,
                    SK2_LINE_SLAM_STOMP_VOLUME, 0.96F + this.random.nextFloat() * 0.08F);
        } else {
            CorruptedHeroRageImpactEntity.spawnWithSoundCenter(level, this, origin, forward, soundCenter,
                    SK2_LINE_SLAM_SHAKE_TICKS, SK2_LINE_SLAM_SHAKE_INTENSITY,
                    SK2_LINE_SLAM_STOMP_VOLUME, 0.96F + this.random.nextFloat() * 0.08F);
        }
    }

    private void spawnLionSlashComboRageImpact(Vec3 origin, Vec3 forward) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        CorruptedHeroRageImpactEntity.spawn(level, this, origin, forward,
                LION_SLASH_COMBO_IMPACT_LENGTH, LION_SLASH_COMBO_IMPACT_SCALE,
                LINE_SLAM_SHAKE_TICKS, LINE_SLAM_SHAKE_INTENSITY,
                LINE_SLAM_STOMP_VOLUME, 0.96F + this.random.nextFloat() * 0.08F);
    }

    private void tickLineSlamVisuals() {
        if (this.lineSlamVisuals.isEmpty()) {
            return;
        }

        Iterator<LineSlamVisual> iterator = this.lineSlamVisuals.iterator();
        while (iterator.hasNext()) {
            LineSlamVisual visual = iterator.next();
            double distance = Math.min(visual.length, (visual.stepIndex + 1) * visual.stepDistance);
            Vec3 center = visual.origin.add(visual.forward.scale(distance));
            StarFantasyVfx.slamShockwave(this, center, visual.radius, 8, 1.0D);
            StarFantasyVfx.stomp(this, center, visual.stompVolume, 0.96F + this.random.nextFloat() * 0.08F);
            StarFantasyVfx.areaShake(this, center, Math.max(18.0D, visual.radius * 3.0D),
                    visual.shakeTicks, visual.shakeIntensity);

            visual.stepIndex++;
            visual.stepsRemaining--;
            if (visual.stepsRemaining <= 0) {
                iterator.remove();
            }
        }
    }

    private void clearLineSlamVisuals() {
        this.lineSlamVisuals.clear();
    }

    private void trackWarningRectangle(GroundRectangleWarningEntity warning) {
        if (warning != null) {
            this.activeWarningRectangles.add(warning);
        }
    }

    private void clearActiveAttackWarnings() {
        if (!this.activeWarningRectangles.isEmpty()) {
            Iterator<GroundRectangleWarningEntity> iterator = this.activeWarningRectangles.iterator();
            while (iterator.hasNext()) {
                GroundRectangleWarningEntity warning = iterator.next();
                if (warning != null && warning.isAlive()) {
                    warning.discard();
                }
                iterator.remove();
            }
        }
        StarFantasyVfx.clearWarningsForOwner(this);
    }

    private void lockAttackSegmentFacing() {
        if (this.activeAttack == null || this.isSk3() || this.isScriptedSpiralAttack()) {
            return;
        }

        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.clearLockedAttackForward();
            return;
        }

        Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        Vec3 forward = toTarget.lengthSqr() > 1.0E-6D ? toTarget.normalize() : this.horizontalForward();
        this.lockedAttackForward = forward;
        this.hasLockedAttackForward = true;
        this.setForwardYaw(forward);
    }

    private void clearLockedAttackForward() {
        this.lockedAttackForward = Vec3.ZERO;
        this.hasLockedAttackForward = false;
    }

    private Vec3 activeAttackForward() {
        return this.hasLockedAttackForward ? this.lockedAttackForward : this.horizontalForward();
    }

    private double[] sk2YawOffsets() {
        if (this.arenaFloorStage >= 2) {
            return new double[]{-144.0D, -72.0D, 0.0D, 72.0D, 144.0D};
        }
        if (this.arenaFloorStage >= 1) {
            return new double[]{-72.0D, 0.0D, 72.0D};
        }
        return new double[]{0.0D};
    }

    private Vec3 rotateHorizontal(Vec3 forward, double degrees) {
        Vec3 normalized = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        double radians = Math.toRadians(degrees);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        return new Vec3(
                normalized.x * cos - normalized.z * sin,
                0.0D,
                normalized.x * sin + normalized.z * cos
        ).normalize();
    }

    private Vec3 currentForwardSlamCenter() {
        return this.position().add(this.horizontalForward().scale(SLAM_FORWARD_OFFSET));
    }

    private Vec3 lionSlashComboFinalOrigin() {
        return this.position().add(this.horizontalForward().scale(LION_SLASH_COMBO_FINAL_CHASE_DISTANCE));
    }

    private void lockSk3TeleportTarget(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            this.clearSk3LockedTarget();
            return;
        }

        Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        Vec3 forward = toTarget.lengthSqr() > 1.0E-6D ? toTarget.normalize() : this.horizontalForward();
        this.sk3LockedForward = forward;
        this.sk3HasLockedTarget = true;
        this.setForwardYaw(forward);
    }

    private void performSk3TeleportStrike() {
        if (!this.sk3HasLockedTarget) {
            this.lockSk3TeleportTarget(this.getTarget());
        }
        Vec3 forward = this.sk3HasLockedTarget ? this.sk3LockedForward : this.horizontalForward();
        Vec3 destination = this.remoteTeleportDestination(forward, SK3_TELEPORT_STOP_DISTANCE);
        Vec3 from = this.position();
        this.spawnSk3AfterimageTrail(from, destination);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.setForwardYaw(forward);
        this.sk3PostTeleportSyncTicks = SK3_POST_TELEPORT_SYNC_TICKS;
        this.syncCombatPosition();
        this.playAttackHeavySound();
        this.damageSk3Rectangle(this.position(), forward);
    }

    private void performGrabAttempt() {
        if (!this.sk3HasLockedTarget) {
            this.lockSk3TeleportTarget(this.getTarget());
        }
        Vec3 forward = this.sk3HasLockedTarget ? this.sk3LockedForward : this.horizontalForward();
        Vec3 destination = this.remoteTeleportDestination(forward, GRAB_TELEPORT_STOP_DISTANCE);
        Vec3 from = this.position();
        this.spawnSk3AfterimageTrail(from, destination);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.setForwardYaw(forward);
        this.sk3PostTeleportSyncTicks = SK3_POST_TELEPORT_SYNC_TICKS;
        this.syncCombatPosition();

        ServerPlayer target = this.findGrabTarget(this.position(), forward);
        if (target != null) {
            this.startGrabFinisher(target, forward);
        }
    }

    private Vec3 remoteTeleportDestination(Vec3 forward, double stopDistance) {
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            return this.position();
        }

        Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        double forwardDistance = Math.max(0.0D, toTarget.dot(forward));
        double teleportDistance = Math.max(0.0D, forwardDistance - Math.max(0.0D, stopDistance));
        return this.position().add(forward.scale(teleportDistance));
    }

    private ServerPlayer findGrabTarget(Vec3 origin, Vec3 forward) {
        if (!(this.level() instanceof ServerLevel level)) {
            return null;
        }

        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        Vec3 right = new Vec3(normalizedForward.z, 0.0D, -normalizedForward.x).normalize();
        double halfWidth = GRAB_RECT_WIDTH * 0.5D;
        AABB area = new AABB(
                origin.x - GRAB_RECT_LENGTH - GRAB_RECT_WIDTH,
                this.getY(),
                origin.z - GRAB_RECT_LENGTH - GRAB_RECT_WIDTH,
                origin.x + GRAB_RECT_LENGTH + GRAB_RECT_WIDTH,
                this.getY() + GRAB_RECT_HEIGHT,
                origin.z + GRAB_RECT_LENGTH + GRAB_RECT_WIDTH
        );

        ServerPlayer currentTarget = this.getTarget() instanceof ServerPlayer player ? player : null;
        ServerPlayer nearest = null;
        double nearestDistanceSqr = Double.MAX_VALUE;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, this::canGrabPlayer)) {
            Vec3 toTarget = new Vec3(player.getX() - origin.x, 0.0D, player.getZ() - origin.z);
            double forwardDistance = toTarget.dot(normalizedForward);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > GRAB_RECT_LENGTH || sideDistance > halfWidth) {
                continue;
            }
            if (player == currentTarget) {
                return player;
            }
            double distanceSqr = player.distanceToSqr(origin);
            if (distanceSqr < nearestDistanceSqr) {
                nearest = player;
                nearestDistanceSqr = distanceSqr;
            }
        }
        return nearest;
    }

    private boolean canGrabPlayer(ServerPlayer player) {
        return player != null
                && player.isAlive()
                && !player.isRemoved()
                && player.level() == this.level()
                && !player.isCreative()
                && !player.isSpectator();
    }

    private void startGrabFinisher(ServerPlayer target, Vec3 forward) {
        Vec3 normalizedForward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : this.horizontalForward();
        this.grabbedPlayer = target;
        this.grabFinisherForward = normalizedForward;
        this.grabFinisherReleased = false;
        Vec3 anchorPosition = this.grabFinisherAnchorPosition(0);
        if (!this.grabController.start(this.level(), target, anchorPosition,
                GRAB_FINISHER_ATTACK.durationTicks() + 20)) {
            this.releaseGrabbedTarget();
            return;
        }

        this.hurtAttackTarget(target, this.damageSources().mobAttack(this),
                GRAB_FINISHER_GRAB_DAMAGE, AttackGuardType.PURPLE, false);
        this.activeAttack = GRAB_FINISHER_ATTACK;
        this.activeAttackTick = 0;
        this.clearActiveAttackWarnings();
        this.clearChase();
        this.clearLineSlamVisuals();
        this.clearLockedAttackForward();
        this.clearSk3LockedTarget();
        this.startAttackAnimation(GRAB_FINISHER);
        this.setForwardYaw(normalizedForward);
        this.playGrabFinisherSound();
        this.syncCombatPosition();
    }

    private void tickGrabFinisherAnchor() {
        if (this.grabFinisherReleased || this.grabbedPlayer == null || !this.grabController.isActive()) {
            return;
        }
        if (!this.canGrabPlayer(this.grabbedPlayer)) {
            this.releaseGrabbedTarget();
            return;
        }
        Vec3 anchorPosition = this.grabFinisherAnchorPosition(this.activeAttackTick);
        this.grabController.moveTo(anchorPosition, this.grabbedPlayer);
        if (!this.grabController.ensureRiding(this.grabbedPlayer)) {
            this.releaseGrabbedTarget();
        }
    }

    private Vec3 grabFinisherAnchorPosition(int tick) {
        double[] sample = this.sampleGrabFinisherTrajectory(tick);
        Vec3 forward = this.grabFinisherForward.lengthSqr() > 1.0E-6D
                ? this.grabFinisherForward.normalize()
                : this.horizontalForward();
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x).normalize();
        double yOffset = Math.max(0.0D, sample[1]);
        return this.position()
                .add(right.scale(sample[0]))
                .add(0.0D, yOffset, 0.0D)
                .add(forward.scale(sample[2]));
    }

    private double[] sampleGrabFinisherTrajectory(int tick) {
        double clampedTick = Mth.clamp(tick, 0, 60);
        double[] first = GRAB_FINISHER_CATCH_TRAJECTORY[0];
        if (clampedTick <= first[0]) {
            return new double[]{first[1], first[2], first[3]};
        }
        for (int i = 1; i < GRAB_FINISHER_CATCH_TRAJECTORY.length; i++) {
            double[] previous = GRAB_FINISHER_CATCH_TRAJECTORY[i - 1];
            double[] next = GRAB_FINISHER_CATCH_TRAJECTORY[i];
            if (clampedTick <= next[0]) {
                double progress = (clampedTick - previous[0]) / Math.max(1.0D, next[0] - previous[0]);
                return new double[]{
                        Mth.lerp(progress, previous[1], next[1]),
                        Mth.lerp(progress, previous[2], next[2]),
                        Mth.lerp(progress, previous[3], next[3])
                };
            }
        }
        double[] last = GRAB_FINISHER_CATCH_TRAJECTORY[GRAB_FINISHER_CATCH_TRAJECTORY.length - 1];
        return new double[]{last[1], last[2], last[3]};
    }

    private void performGrabFinisherHit(int hitIndex) {
        if (hitIndex == 0) {
            if (this.grabbedPlayer != null && this.canGrabPlayer(this.grabbedPlayer)) {
                this.hurtAttackTarget(this.grabbedPlayer, this.damageSources().mobAttack(this),
                        GRAB_FINISHER_FIRST_DAMAGE, AttackGuardType.PURPLE, false);
            }
            return;
        }

        if (hitIndex == 1) {
            Vec3 forward = this.grabFinisherForward.lengthSqr() > 1.0E-6D
                    ? this.grabFinisherForward.normalize()
                    : this.horizontalForward();
            this.releaseGrabbedTarget();
            Vec3 center = this.position().add(forward.scale(GRAB_FINISHER_SLAM_FORWARD_OFFSET));
            this.playSlamImpact(center, GRAB_FINISHER_SLAM_RADIUS, SMALL_SLAM_SHAKE_TICKS,
                    SMALL_SLAM_SHAKE_INTENSITY, true);
            this.damageGrabFinisherSlam(center, forward);
        }
    }

    private void damageGrabFinisherSlam(Vec3 center, Vec3 forward) {
        AABB area = new AABB(
                center.x - GRAB_FINISHER_SLAM_RADIUS,
                center.y - 0.5D,
                center.z - GRAB_FINISHER_SLAM_RADIUS,
                center.x + GRAB_FINISHER_SLAM_RADIUS,
                center.y + ATTACK_HEIGHT,
                center.z + GRAB_FINISHER_SLAM_RADIUS
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - center.x, 0.0D, entity.getZ() - center.z);
            if (toTarget.length() > GRAB_FINISHER_SLAM_RADIUS) {
                continue;
            }
            if (this.hurtAttackTarget(entity, this.damageSources().mobAttack(this),
                    GRAB_FINISHER_SLAM_DAMAGE, AttackGuardType.PURPLE, false)) {
                setAttackVelocity(entity, attackVelocity(forward, SK3_KNOCKBACK_HORIZONTAL_SPEED, SK3_KNOCKBACK_UPWARD_SPEED));
            }
        }
    }

    private void releaseGrabbedTarget() {
        this.grabController.release(this.grabbedPlayer);
        this.grabbedPlayer = null;
        this.grabFinisherForward = Vec3.ZERO;
        this.grabFinisherReleased = true;
    }

    private void spawnSk3AfterimageTrail(Vec3 from, Vec3 to) {
        if (from.distanceToSqr(to) <= 1.0E-4D) {
            return;
        }
        StarFantasyVfx.afterimageTrail(this, from, to, SK3_AFTERIMAGE_COUNT,
                SK3_AFTERIMAGE_LIFETIME_TICKS, SK3_AFTERIMAGE_COLOR, SK3_AFTERIMAGE_ALPHA);
    }

    private void clearSk3LockedTarget() {
        this.sk3LockedForward = Vec3.ZERO;
        this.sk3HasLockedTarget = false;
    }

    private void tickSk3PostTeleportSync() {
        if (this.sk3PostTeleportSyncTicks <= 0) {
            return;
        }
        this.syncCombatPosition();
        this.sk3PostTeleportSyncTicks--;
    }

    private void syncSk3TeleportPosition() {
        this.syncCombatPosition();
    }

    private void syncCombatPosition() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            serverLevel.getChunkSource().broadcast(this, new ClientboundSetEntityMotionPacket(this));
        }
    }

    private void ensureArenaThunderstorm() {
        if (this.level() instanceof ServerLevel level) {
            level.setWeatherParameters(0, THUNDER_WEATHER_TICKS, true, true);
        }
    }

    private void clearArenaWeather() {
        if (this.level() instanceof ServerLevel level) {
            level.setWeatherParameters(CLEAR_WEATHER_TICKS, 0, false, false);
        }
    }

    private void prepareSummonIntroTick() {
        super.setNoAi(true);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.getNavigation().stop();
        this.setTarget(null);
        this.setAggressive(false);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.entityData.set(DATA_ACTIVE_ATTACK, WALK_NAME);
    }

    private void tickSummonIntro() {
        this.prepareSummonIntroTick();
        this.summonIntroAge++;
        double progress = Mth.clamp(this.summonIntroAge / (double) SUMMON_INTRO_TICKS, 0.0D, 1.0D);
        Vec3 next = this.summonIntroStartPos.lerp(this.summonIntroTargetPos, progress);
        this.moveSummonIntroTo(next);
        this.spawnSummonIntroSoulFire(progress);
        this.playSummonIntroStepSoundIfDue();
        this.entityData.set(DATA_SUMMON_INTRO_AGE, this.summonIntroAge);
        this.syncCombatPosition();
        if (this.summonIntroAge >= SUMMON_INTRO_TICKS) {
            this.finishSummonIntro();
        }
    }

    private void spawnSummonIntroSoulFire(double progress) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 current = this.position();
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                current.x, current.y + 0.1D, current.z,
                3,
                this.getBbWidth() * 0.35D,
                0.08D,
                this.getBbWidth() * 0.35D,
                0.015D);

        if (this.summonIntroAge % SUMMON_INTRO_SOUL_FIRE_INTERVAL == 0) {
            double ringRadius = SUMMON_INTRO_SOUL_RING_RADIUS * (0.65D + 0.35D * progress);
            double ringY = this.summonIntroTargetPos.y + 0.08D;
            for (int i = 0; i < SUMMON_INTRO_SOUL_RING_COUNT; i++) {
                double angle = (Math.PI * 2.0D * i / SUMMON_INTRO_SOUL_RING_COUNT)
                        + this.summonIntroAge * 0.12D;
                double x = this.summonIntroTargetPos.x + Math.cos(angle) * ringRadius;
                double z = this.summonIntroTargetPos.z + Math.sin(angle) * ringRadius;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        x, ringY, z,
                        1,
                        0.0D,
                        0.0D,
                        0.0D,
                        0.015D);
            }
        }

        if (this.summonIntroAge % SUMMON_INTRO_SOUL_FLARE_INTERVAL == 0) {
            double flareY = this.summonIntroTargetPos.y + 0.45D + progress * 1.7D;
            level.sendParticles(ParticleTypes.SOUL,
                    this.summonIntroTargetPos.x,
                    flareY,
                    this.summonIntroTargetPos.z,
                    10,
                    0.95D,
                    0.35D,
                    0.95D,
                    0.035D);
        }

        if (this.summonIntroAge % SUMMON_INTRO_GATHER_INTERVAL == 0) {
            this.spawnSummonIntroGatheringSoulFire(level, current);
        }
    }

    private void playSummonIntroStepSoundIfDue() {
        if (this.summonIntroAge <= 0 || this.summonIntroAge % SUMMON_INTRO_STEP_SOUND_INTERVAL != 0) {
            return;
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                StarFantasyBossSoundRegistry.CORRUPTED_HERO_STEP.get(),
                SoundSource.HOSTILE, 1.0F, 0.96F + this.random.nextFloat() * 0.08F);
    }

    private void spawnSummonIntroGatheringSoulFire(ServerLevel level, Vec3 current) {
        Vec3 target = current.add(0.0D, this.getBbHeight() * 0.55D, 0.0D);
        for (int i = 0; i < SUMMON_INTRO_GATHER_COUNT; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = SUMMON_INTRO_GATHER_MIN_RADIUS
                    + this.random.nextDouble() * SUMMON_INTRO_GATHER_RADIUS_RANDOM;
            double yOffset = 0.25D + this.random.nextDouble() * (this.getBbHeight() + 0.9D);
            Vec3 origin = new Vec3(
                    current.x + Math.cos(angle) * radius,
                    current.y + yOffset,
                    current.z + Math.sin(angle) * radius
            );
            Vec3 velocity = target.subtract(origin);
            if (velocity.lengthSqr() <= 1.0E-6D) {
                continue;
            }

            velocity = velocity.normalize().scale(0.22D + this.random.nextDouble() * 0.08D);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    origin.x,
                    origin.y,
                    origin.z,
                    0,
                    velocity.x,
                    velocity.y,
                    velocity.z,
                    1.0D);
        }
    }

    private void moveSummonIntroTo(Vec3 position) {
        Vec3 forward = new Vec3(
                this.summonIntroTargetPos.x - position.x,
                0.0D,
                this.summonIntroTargetPos.z - position.z
        );
        float yaw = forward.lengthSqr() > 1.0E-6D ? this.yawFromForward(forward.normalize()) : this.getYRot();
        this.moveTo(position.x, position.y, position.z, yaw, 0.0F);
        this.setYaw(yaw);
    }

    private void finishSummonIntro() {
        this.moveSummonIntroTo(this.summonIntroTargetPos);
        this.summonIntroActive = false;
        this.summonIntroAge = 0;
        this.summonIntroStartPos = Vec3.ZERO;
        this.summonIntroTargetPos = Vec3.ZERO;
        this.entityData.set(DATA_SUMMON_INTRO_AGE, -1);
        this.entityData.set(DATA_ACTIVE_ATTACK, "");
        super.setNoAi(false);
        this.noPhysics = false;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.setDeltaMovement(Vec3.ZERO);
        this.forceNextStrollDirectionUpdate();
        this.syncCombatPosition();
    }

    private void resetSummonIntroState() {
        this.summonIntroActive = false;
        this.summonIntroAge = 0;
        this.summonIntroStartPos = Vec3.ZERO;
        this.summonIntroTargetPos = Vec3.ZERO;
        this.entityData.set(DATA_SUMMON_INTRO_AGE, -1);
    }

    private void cancelSummonIntroAndDiscard() {
        this.resetSummonIntroState();
        super.setNoAi(false);
        this.noPhysics = false;
        this.setNoGravity(false);
        this.discard();
    }

    private void forceNextStrollDirectionUpdate() {
        this.strollPathRecalcTicks = 0;
        this.strollCloseRepositionCheckTicks = 0;
        this.strollCurrentDestination = Vec3.ZERO;
        this.strollLastProgressPosition = this.position();
        this.strollStuckCheckTicks = 0;
        this.strollStuckFailureCount = 0;
        this.strollNavigationFailureCount = 0;
    }

    private boolean isSk3() {
        return this.activeAttack != null && SK3.equals(this.activeAttack.animation());
    }

    private boolean isGrab() {
        return this.activeAttack != null && GRAB.equals(this.activeAttack.animation());
    }

    private boolean isGrabFinisher() {
        return this.activeAttack != null && GRAB_FINISHER.equals(this.activeAttack.animation());
    }

    private boolean isRemoteTeleportAttack() {
        return this.isSk3() || this.isGrab();
    }

    private boolean isA2() {
        return this.activeAttack != null && A2.equals(this.activeAttack.animation());
    }

    private boolean isLionSlashComboVoidFinal() {
        return this.arenaFloorStage >= 1;
    }

    private boolean shouldChainRemoteAttackAfterStrike() {
        if (this.arenaFloorStage < 1 || this.activeAttack == null) {
            return false;
        }
        if (this.isSk3()) {
            return this.activeAttackTick >= SK3_PHASE_CHAIN_TICK;
        }
        return this.isGrab() && this.activeAttackTick >= GRAB_MISS_CHAIN_TICK;
    }

    private boolean tryChainAComboAfter(String completedAnimation) {
        if (!this.isAComboAnimation(completedAnimation)) {
            return false;
        }

        this.activeAComboAnimations.add(completedAnimation);
        int completedCount = this.activeAComboAnimations.size();
        if (completedCount >= 3) {
            return false;
        }

        double chance = this.aComboChainChance(completedCount);
        if (chance <= 0.0D || this.random.nextDouble() >= chance) {
            return false;
        }

        String nextAnimation = this.pickNextAComboAnimation();
        if (nextAnimation.isEmpty()) {
            return false;
        }

        this.resetAttackRuntime(false);
        this.attackCooldownTicks = 0;
        this.startAttack(nextAnimation);
        return true;
    }

    private double aComboChainChance(int completedCount) {
        if (this.arenaFloorStage >= 2) {
            return 1.0D;
        }
        if (this.arenaFloorStage >= 1) {
            return completedCount == 1 ? 1.0D : 0.5D;
        }
        return completedCount == 1 ? 0.5D : 0.0D;
    }

    private String pickNextAComboAnimation() {
        List<String> candidates = new ArrayList<>();
        if (!this.activeAComboAnimations.contains(A1)) {
            candidates.add(A1);
        }
        if (!this.activeAComboAnimations.contains(A2)) {
            candidates.add(A2);
        }
        if (!this.activeAComboAnimations.contains(A3)) {
            candidates.add(A3);
        }
        if (candidates.isEmpty()) {
            return "";
        }
        return candidates.get(this.random.nextInt(candidates.size()));
    }

    private boolean isAComboAnimation(String animation) {
        return A1.equals(animation) || A2.equals(animation) || A3.equals(animation);
    }

    private boolean isDeckControlledAttack(String animation) {
        return this.isAComboAnimation(animation)
                || LION_SLASH.equals(animation)
                || LION_SLASH_COMBO.equals(animation)
                || SK4.equals(animation)
                || SK4_KICK.equals(animation);
    }

    private void clearAComboSequence() {
        this.activeAComboAnimations.clear();
    }

    private void chainCurrentAttackIntoNextAttack() {
        String completedAnimation = this.activeAttack == null ? "" : this.activeAttack.animation();
        this.putAttackMoveOnCooldown(completedAnimation);
        this.resetAttackRuntime();
        this.attackCooldownTicks = 0;
        if (!this.startRandomAttack()) {
            this.startForcedAttackIgnoringDistance();
        }
    }

    private boolean shouldBranchLionSlashIntoSk3() {
        return this.arenaFloorStage >= 1
                && this.activeAttack != null
                && LION_SLASH.equals(this.activeAttack.animation())
                && this.activeAttackTick >= LION_SLASH_PHASE_THREE_SK3_BRANCH_TICK;
    }

    private void branchActiveAttack(String animation) {
        String completedAnimation = this.activeAttack == null ? "" : this.activeAttack.animation();
        boolean shouldTryLionSlashCombo = SK3.equals(animation)
                && LION_SLASH.equals(completedAnimation)
                && this.arenaFloorStage >= 1;
        this.putAttackMoveOnCooldown(completedAnimation);
        this.resetAttackRuntime();
        this.lionSlashSk3ComboPending = shouldTryLionSlashCombo;
        this.attackCooldownTicks = 0;
        this.startAttack(animation);
    }

    private boolean tryChainLionSlashSk3IntoCombo() {
        if (!this.lionSlashSk3ComboPending) {
            return false;
        }

        this.lionSlashSk3ComboPending = false;
        if (!this.isAttackMoveReady(LION_SLASH_COMBO)) {
            return false;
        }

        String completedAnimation = this.activeAttack == null ? "" : this.activeAttack.animation();
        this.putAttackMoveOnCooldown(completedAnimation);
        this.resetAttackRuntime();
        this.attackCooldownTicks = 0;
        this.startAttack(LION_SLASH_COMBO);
        return true;
    }

    private boolean isLionSlashComboFinalHit(int hitIndex) {
        return this.activeAttack != null
                && LION_SLASH_COMBO.equals(this.activeAttack.animation())
                && hitIndex == 2;
    }

    private Vec3 horizontalForward() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() < 1.0E-6D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return forward.normalize();
    }

    private boolean canDamageWithAttack(LivingEntity entity) {
        return entity != this
                && entity.isAlive()
                && !isCreativeOrSpectatorPlayer(entity)
                && !(entity instanceof CorruptedHeroEntity)
                && !this.isAlliedTo(entity)
                && !entity.isAlliedTo(this);
    }

    private static boolean isCreativeOrSpectatorPlayer(LivingEntity entity) {
        return entity instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private boolean canUseCombatTarget(LivingEntity target) {
        return target != null
                && target.isAlive()
                && !target.isRemoved()
                && target.level() == this.level();
    }

    private boolean canRunCombat() {
        return this.isAlive() && !this.isRemoved() && !this.summonIntroActive;
    }

    float scaledDamage(float baseDamage) {
        return (float) Math.max(0.0D, baseDamage * CorruptedHeroConfig.damageMultiplier() * (isFourthPhase() ? 1.5D : 1D));
    }

    Vec3 scaledKnockback(Vec3 velocity) {
        return isFourthPhase() ? velocity.scale(1.25D) : velocity;
    }

    private void updateBossBar() {
        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        this.bossEvent.setProgress(Mth.clamp(this.getHealth() / maxHealth, 0.0F, 1.0F));
        this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        this.bossEvent.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
    }

    private void faceActiveAttackTarget(LivingEntity target) {
        if (this.isRemoteTeleportAttack() && this.sk3HasLockedTarget) {
            this.setForwardYaw(this.sk3LockedForward);
            return;
        }

        if (this.isRemoteTeleportAttack()) {
            this.faceTarget(target);
            return;
        }

        if (this.hasLockedAttackForward) {
            this.setForwardYaw(this.lockedAttackForward);
        }
    }

    private void faceScriptedSpiralCenter() {
        Vec3 toSpawn = this.horizontalVectorToScriptedSpiralCenter();
        if (toSpawn.lengthSqr() > 1.0E-6D) {
            this.setForwardYaw(toSpawn.normalize());
        }
    }

    private Vec3 horizontalVectorToScriptedSpiralCenter() {
        Vec3 center = this.scriptedSpiralCenter();
        return new Vec3(
                center.x - this.getX(),
                0.0D,
                center.z - this.getZ()
        );
    }

    private Vec3 scriptedSpiralCenter() {
        return this.hasRecordedSpawnPoint() ? this.arenaSpawnPos : this.position();
    }

    private void faceTarget(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYaw(yaw);
    }

    private void setForwardYaw(Vec3 forward) {
        if (forward.lengthSqr() <= 1.0E-6D) {
            return;
        }
        this.setYaw(this.yawFromForward(forward));
    }

    private Vec3 forwardFromYaw(double yaw) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, (float) yaw);
        forward = new Vec3(forward.x, 0.0D, forward.z);
        return forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private float yawFromForward(Vec3 forward) {
        if (forward.lengthSqr() <= 1.0E-6D) {
            return this.getYRot();
        }
        return (float) (Mth.atan2(forward.z, forward.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private void setYaw(float yaw) {
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
    }

    private static AttackMove move(String animation, int durationTicks, int... hitTicks) {
        return move(animation, durationTicks, DEFAULT_CHASE, hitTicks);
    }

    private static AttackMove move(String animation, int durationTicks, ChaseConfig chaseConfig, int... hitTicks) {
        return new AttackMove(animation, durationTicks, chaseConfig, hitTicks);
    }

    private record AttackMove(String animation, int durationTicks, ChaseConfig chaseConfig, int[] hitTicks) {
        private boolean hasHitAt(int tick) {
            for (int hitTick : this.hitTicks) {
                if (hitTick == tick) {
                    return true;
                }
            }
            return false;
        }

        private int hitIndexAt(int tick) {
            for (int i = 0; i < this.hitTicks.length; i++) {
                if (this.hitTicks[i] == tick) {
                    return i;
                }
            }
            return -1;
        }

        private int chaseStartHitIndexAt(int tick) {
            if (this.chaseConfig.durationTicks() <= 0 || this.chaseConfig.leadTicks() <= 0) {
                return -1;
            }
            for (int i = 0; i < this.hitTicks.length; i++) {
                if (this.hitTicks[i] - this.chaseConfig.leadTicks() == tick) {
                    return i;
                }
            }
            return -1;
        }

        private int nextHitIndexAfter(int tick) {
            for (int i = 0; i < this.hitTicks.length; i++) {
                if (this.hitTicks[i] > tick) {
                    return i;
                }
            }
            return -1;
        }

        private int hitTickAt(int index) {
            if (index < 0 || index >= this.hitTicks.length) {
                return -1;
            }
            return this.hitTicks[index];
        }
    }

    private record ChaseConfig(int leadTicks, int durationTicks, double closeDistanceRatio, double farForwardDistance) {
    }

    private record ForcedKnockback(double horizontalSpeed, double upwardSpeed) {
    }

    private static final class ScheduledLineAttack {
        private final Vec3 origin;
        private final Vec3 forward;
        private int delayTicks;

        private ScheduledLineAttack(Vec3 origin, Vec3 forward, int delayTicks) {
            this.origin = origin;
            this.forward = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
            this.delayTicks = delayTicks;
        }
    }

    private static final class LineSlamVisual {
        private final Vec3 origin;
        private final Vec3 forward;
        private final double length;
        private final double stepDistance;
        private final double radius;
        private final int shakeTicks;
        private final float shakeIntensity;
        private final float stompVolume;
        private int stepIndex;
        private int stepsRemaining;

        private LineSlamVisual(Vec3 origin, Vec3 forward, double length, double stepDistance, double radius,
                               int shakeTicks, float shakeIntensity, float stompVolume,
                               int stepIndex, int stepsRemaining) {
            this.origin = origin;
            this.forward = forward;
            this.length = length;
            this.stepDistance = stepDistance;
            this.radius = radius;
            this.shakeTicks = shakeTicks;
            this.shakeIntensity = shakeIntensity;
            this.stompVolume = stompVolume;
            this.stepIndex = stepIndex;
            this.stepsRemaining = stepsRemaining;
        }
    }

    private static final class ScheduledExplosion {
        private final Vec3 center;
        private int warningDelayTicks;
        private int explosionDelayTicks;
        private final double radius;
        private final double visualSize;
        private final boolean voidExplosion;
        private boolean warningShown;

        private ScheduledExplosion(Vec3 center, int warningDelayTicks, int explosionDelayTicks,
                                   double radius, double visualSize, boolean voidExplosion) {
            this.center = center;
            this.warningDelayTicks = warningDelayTicks;
            this.explosionDelayTicks = explosionDelayTicks;
            this.radius = radius;
            this.visualSize = visualSize;
            this.voidExplosion = voidExplosion;
        }
    }

    private enum AttackGuardType {
        YELLOW,
        RED,
        PURPLE
    }

    private enum AttackDeckCard {
        A_COMBO,
        LION,
        SK4
    }
}
