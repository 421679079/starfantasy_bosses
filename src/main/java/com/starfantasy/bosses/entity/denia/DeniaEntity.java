package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.library.combat.CombatHealthEntity;
import com.starfantasy.library.combat.CombatHealthProtection;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import com.starfantasy.bosses.config.DeniaConfig;
import com.starfantasy.bosses.effect.DeniaArenaMembership;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.DeniaClawSlashMessage;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.mirrorboss.compat.MirrorBossOrbitalCannonScreenEffects;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossOrbitalCannonTuning;
import com.starfantasy.mirrorboss.network.MirrorBossNetwork;
import com.starfantasy.library.posture.PostureHudSync;
import com.starfantasy.library.registry.StarFantasyLibraryMobEffectRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.entity.GroundRectangleWarningEntity;
import com.starfantasy.library.vfx.particle.WarningColor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ParticleOptions;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class DeniaEntity extends PathfinderMob implements GeoEntity, CombatHealthEntity, com.starfantasy.library.combat.EncounterDeathInventory.Encounter {
    @Override
    public boolean isInventoryProtectedParticipant(ServerPlayer player) {
        return player.level() == this.level() && (this.getTarget() == player
                || this.isArenaActive() && DeniaArenaMembership.isOwnedBy(player, this));
    }

    private final CombatHealthProtection healthProtection = new CombatHealthProtection();
    private DamageSource combatDamageSource;
    private static final ResourceLocation KILLED_BY_DENIA_ADVANCEMENT =
            StarFantasyBossesMod.id("killed_by_denia");
    private static final EntityDataAccessor<String> DATA_ACTIVE_ACTION =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_LONG_HAND_OVERRIDE =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_LONG_HAND_FIXED =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_LONG_HAND_FIXED_X =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LONG_HAND_FIXED_Y =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LONG_HAND_FIXED_Z =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LONG_HAND_FIXED_YAW =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LONG_HAND_FIXED_PITCH =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_LONG_HAND_FULL_SCALE =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LONG_HAND_DOUBLE_SCALE =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_COMBO_5_RENDER_YAW =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_ARENA_ACTIVE =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_HOME_X =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HOME_Y =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HOME_Z =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_ALTAR_SUMMON_HIDDEN =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> DATA_COMBAT_START =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_HUD_POSTURE =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HUD_POSTURE_MAX =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_HUD_POSTURE_VISIBLE =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_HUD_POSTURE_RATIO =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation WALK_REVERSE = RawAnimation.begin().thenLoop("walk_reverse");
    private static final RawAnimation CHANNEL = RawAnimation.begin().thenLoop("channel");
    private static final RawAnimation ATTACK_1 = RawAnimation.begin().thenPlay("attack_1");
    private static final RawAnimation ATTACK_1_SLOW = RawAnimation.begin().thenPlay("attack_1_slow");
    private static final RawAnimation ATTACK_2 = RawAnimation.begin().thenPlay("attack_2");
    private static final RawAnimation ATTACK_3 = RawAnimation.begin().thenPlay("attack_3");
    private static final RawAnimation WINK = RawAnimation.begin().thenPlay("wink");
    private static final RawAnimation HOLD_MAINHAND_BOW =
            RawAnimation.begin().thenPlay("hold_mainhand:bow");
    private static final RawAnimation AERIAL_CLEAVE_LOOP =
            RawAnimation.begin().thenPlay("aerial_cleave_loop");
    private static final RawAnimation ROLL_BACK = RawAnimation.begin().thenPlay("roll_back");
    private static final RawAnimation STUN = RawAnimation.begin().thenPlayAndHold("stun");
    private static final EntityDataAccessor<Boolean> DATA_DEVOUR_DEATH =
            SynchedEntityData.defineId(DeniaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private static final String ACTION_WALK = "walk";
    private static final String ACTION_WALK_REVERSE = "walk_reverse";
    private static final String ACTION_CHANNEL = "channel";
    private static final String ACTION_ATTACK_1 = "attack_1";
    private static final String ACTION_ATTACK_1_FAST = "attack_1_fast";
    private static final String ACTION_ATTACK_2 = "attack_2";
    private static final String ACTION_ATTACK_2_HALF = "attack_2_half";
    private static final String ACTION_ATTACK_3 = "attack_3";
    private static final String ACTION_ATTACK_1_SLOW_HALF = "attack_1_slow_half";
    private static final String ACTION_ATTACK_1_SLOW_QUARTER = "attack_1_slow_quarter";
    private static final String ACTION_COMBO_3 = "combo_3";
    private static final String ACTION_WINK = "wink";
    private static final String ACTION_HOLD_MAINHAND_BOW = "hold_mainhand:bow";
    private static final String ACTION_AERIAL_CLEAVE_LOOP = "aerial_cleave_loop";
    private static final String ACTION_OPENING_SLAM = "opening_aerial_cleave";
    private static final String ACTION_ROLL_BACK = "roll_back";
    private static final String ACTION_STUN = "stun";
    private static final String ACTION_DEATH = "death";
    private static final String ATTACK_KEY_ATTACK_1_DEMO = "attack_1_demo";
    private static final String ATTACK_KEY_COMBO_1 = "combo1";
    private static final String ATTACK_KEY_COMBO_2 = "combo2";
    private static final String ATTACK_KEY_COMBO_3 = "combo3";
    private static final String ATTACK_KEY_COMBO_4 = "combo4";
    private static final String ATTACK_KEY_COMBO_5 = "combo5";
    private static final String ATTACK_KEY_COMBO_ANGRY = "combo_angry";
    private static final String ATTACK_KEY_COMBO_END = "combo_end";
    private static final int OPENING_SLAM_APPEAR_TICK = 20;
    private static final int OPENING_SLAM_LONG_HAND_TICK = 32;
    private static final int OPENING_SLAM_DIVE_TICK = 35;
    private static final int OPENING_SLAM_HIT_TICK = 40;
    private static final int OPENING_SLAM_END_TICK = 60;
    private static final double OPENING_SLAM_HEIGHT = 5.0D;
    private static final double OPENING_SLAM_RADIUS = 4.0D;
    private static final float OPENING_SLAM_DAMAGE = 30.0F;
    private static final double OPENING_SLAM_PUSH_SPEED = 1.6D;
    private static final double OPENING_SLAM_PUSH_LIFT = 0.25D;
    private static final double COMBO_3_OPENING_LATERAL_DISTANCE = 5.0D;
    private static final double COMBO_3_BLACK_HOLE_FORWARD_OFFSET = 3.0D;
    private static final double COMBO_3_BLACK_HOLE_Y_OFFSET = 3.0D;
    private static final int DEFAULT_SLIDE_DURATION_TICKS = 5;
    private static final int COMBO_3_SLAM_WARNING_TICKS = 20;
    private static final int COMBO_3_SLAM_AERIAL_OFFSET_TICKS = 7;
    private static final int COMBO_3_SLAM_DIVE_OFFSET_TICKS = 15;
    private static final int COMBO_3_SLAM_HIT_OFFSET_TICKS = 20;
    private static final double COMBO_3_SLAM_TARGET_OFFSET = 1.0D;
    private static final double COMBO_3_SLAM_AERIAL_DISTANCE = 5.0D;
    private static final double COMBO_3_SLAM_HEIGHT = 5.0D;
    private static final double COMBO_3_SLAM_RADIUS = 4.0D;
    private static final float COMBO_3_SLAM_DAMAGE = 30.0F;
    private static final int COMBO_3_COMMON_WARNING_TICKS = 10;
    private static final double COMBO_3_COMMON_HIT_RADIUS = 6.0D;
    private static final float COMBO_3_PHASE_1_COMMON_DAMAGE = 15.0F;
    private static final int COMBO_3_PHASE_1_SLAM_WARNING_START_TICK = DeniaBlackHoleEntity.CHARGE_TICKS;
    private static final int COMBO_3_PHASE_1_SLAM_AERIAL_TICK =
            COMBO_3_PHASE_1_SLAM_WARNING_START_TICK + COMBO_3_SLAM_AERIAL_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_1_SLAM_DIVE_TICK =
            COMBO_3_PHASE_1_SLAM_WARNING_START_TICK + COMBO_3_SLAM_DIVE_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_1_SLAM_HIT_TICK =
            COMBO_3_PHASE_1_SLAM_WARNING_START_TICK + COMBO_3_SLAM_HIT_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_1_ATTACK_1_WARNING_START_TICK =
            COMBO_3_PHASE_1_SLAM_HIT_TICK + 1;
    private static final int COMBO_3_PHASE_1_ATTACK_1_START_TICK =
            COMBO_3_PHASE_1_ATTACK_1_WARNING_START_TICK + 5;
    private static final int COMBO_3_PHASE_1_ATTACK_1_HIT_TICK =
            COMBO_3_PHASE_1_ATTACK_1_WARNING_START_TICK + COMBO_3_COMMON_WARNING_TICKS;
    private static final int COMBO_3_PHASE_1_ATTACK_2_WARNING_START_TICK =
            COMBO_3_PHASE_1_ATTACK_1_HIT_TICK + 1;
    private static final int COMBO_3_PHASE_1_ATTACK_2_START_TICK =
            COMBO_3_PHASE_1_ATTACK_2_WARNING_START_TICK + 5;
    private static final int COMBO_3_PHASE_1_ATTACK_2_HIT_TICK =
            COMBO_3_PHASE_1_ATTACK_2_WARNING_START_TICK + COMBO_3_COMMON_WARNING_TICKS;
    private static final int COMBO_3_PHASE_1_END_TICK = COMBO_3_PHASE_1_ATTACK_2_START_TICK + 70;
    private static final int COMBO_3_PHASE_1_BLACK_HOLE_COLLAPSE_TICK =
            COMBO_3_PHASE_1_ATTACK_2_HIT_TICK
                    - DeniaBlackHoleEntity.CHARGE_TICKS - DeniaBlackHoleEntity.FLIGHT_TICKS;
    private static final int COMBO_3_PHASE_1_BLACK_HOLE_ACTIVE_TICKS =
            COMBO_3_PHASE_1_BLACK_HOLE_COLLAPSE_TICK + DeniaBlackHoleEntity.EXPLOSION_WARNING_TICKS;
    private static final int COMBO_3_ADVANCED_OPENING_END_TICK = 60;
    private static final int COMBO_3_ADVANCED_BLADE_1_TICK = 65;
    private static final int COMBO_3_ADVANCED_ATTACK_2_START_TICK = 75;
    private static final int COMBO_3_ADVANCED_BLADE_2_TICK = 80;
    private static final int COMBO_3_ADVANCED_BLADE_WARNING_TICKS = 15;
    private static final int COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS = 10;
    private static final double COMBO_3_ADVANCED_AERIAL_THROUGH_DISTANCE = 15.0D;
    private static final double COMBO_3_ADVANCED_AERIAL_HEIGHT = 7.0D;
    private static final float COMBO_3_ADVANCED_ATTACK_1_BLADE_ANGLE = 135.0F;
    private static final float COMBO_3_ADVANCED_ATTACK_2_BLADE_ANGLE = 45.0F;

    private static final int COMBO_3_PHASE_2_BLADE_3_TICK = 90;
    private static final int COMBO_3_PHASE_2_BLADE_4_TICK = 105;
    private static final int COMBO_3_PHASE_2_SLAM_WARNING_START_TICK =
            COMBO_3_PHASE_2_BLADE_4_TICK + 6;
    private static final int COMBO_3_PHASE_2_SLAM_AERIAL_TICK =
            COMBO_3_PHASE_2_SLAM_WARNING_START_TICK + COMBO_3_SLAM_AERIAL_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_2_SLAM_DIVE_TICK =
            COMBO_3_PHASE_2_SLAM_WARNING_START_TICK + COMBO_3_SLAM_DIVE_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_2_SLAM_HIT_TICK =
            COMBO_3_PHASE_2_SLAM_WARNING_START_TICK + COMBO_3_SLAM_HIT_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_2_ATTACK_3_WARNING_START_TICK = COMBO_3_PHASE_2_SLAM_HIT_TICK;
    private static final int COMBO_3_PHASE_2_ATTACK_3_START_TICK =
            COMBO_3_PHASE_2_ATTACK_3_WARNING_START_TICK + 2;
    private static final int COMBO_3_PHASE_2_ATTACK_3_SLIDE_START_TICK =
            COMBO_3_PHASE_2_ATTACK_3_WARNING_START_TICK + 5;
    private static final int COMBO_3_PHASE_2_ATTACK_3_HIT_TICK =
            COMBO_3_PHASE_2_ATTACK_3_WARNING_START_TICK + COMBO_3_COMMON_WARNING_TICKS;
    private static final int COMBO_3_PHASE_2_END_TICK = COMBO_3_PHASE_2_ATTACK_3_START_TICK + 70;
    private static final int COMBO_3_PHASE_2_BLACK_HOLE_COLLAPSE_TICK =
            COMBO_3_PHASE_2_ATTACK_3_HIT_TICK
                    - DeniaBlackHoleEntity.CHARGE_TICKS - DeniaBlackHoleEntity.FLIGHT_TICKS;
    private static final int COMBO_3_PHASE_2_BLACK_HOLE_ACTIVE_TICKS =
            COMBO_3_PHASE_2_BLACK_HOLE_COLLAPSE_TICK + DeniaBlackHoleEntity.EXPLOSION_WARNING_TICKS;
    private static final int COMBO_3_PHASE_2_BLACK_HOLE_EXPLOSION_TICK =
            DeniaBlackHoleEntity.CHARGE_TICKS + DeniaBlackHoleEntity.FLIGHT_TICKS
                    + COMBO_3_PHASE_2_BLACK_HOLE_ACTIVE_TICKS;

    private static final int COMBO_3_PHASE_3_BLADE_3_TICK = 90;
    private static final int COMBO_3_PHASE_3_BLADE_4_TICK = 105;
    private static final int COMBO_3_PHASE_3_SLAM_WARNING_START_TICK =
            COMBO_3_PHASE_3_BLADE_4_TICK + 6;
    private static final int COMBO_3_PHASE_3_SLAM_AERIAL_TICK =
            COMBO_3_PHASE_3_SLAM_WARNING_START_TICK + COMBO_3_SLAM_AERIAL_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_3_SLAM_DIVE_TICK =
            COMBO_3_PHASE_3_SLAM_WARNING_START_TICK + COMBO_3_SLAM_DIVE_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_3_SLAM_HIT_TICK =
            COMBO_3_PHASE_3_SLAM_WARNING_START_TICK + COMBO_3_SLAM_HIT_OFFSET_TICKS;
    private static final int COMBO_3_PHASE_3_LONG_HAND_START_TICK =
            COMBO_3_PHASE_3_SLAM_HIT_TICK + 2;
    private static final int COMBO_3_PHASE_3_ROLL_BACK_START_TICK =
            COMBO_3_PHASE_3_SLAM_HIT_TICK + 10;
    private static final int COMBO_3_PHASE_3_BARRAGE_START_TICK =
            COMBO_3_PHASE_3_ROLL_BACK_START_TICK + 20;
    private static final int COMBO_3_PHASE_3_PROJECTILE_COUNT = 4;
    private static final int COMBO_3_PHASE_3_PROJECTILE_DRIFT_TICKS = 20;
    private static final int COMBO_3_PHASE_3_PROJECTILE_PAUSE_TICKS = 10;
    private static final int COMBO_3_PHASE_3_PROJECTILE_INTERVAL_TICKS = 5;
    private static final int COMBO_3_PHASE_3_PROJECTILE_FLIGHT_TICKS = 10;
    private static final int COMBO_3_PHASE_3_FIRST_PROJECTILE_LAUNCH_TICK =
            COMBO_3_PHASE_3_BARRAGE_START_TICK
                    + COMBO_3_PHASE_3_PROJECTILE_DRIFT_TICKS
                    + COMBO_3_PHASE_3_PROJECTILE_PAUSE_TICKS;
    private static final int COMBO_3_PHASE_3_LAST_PROJECTILE_EXPLOSION_TICK =
            COMBO_3_PHASE_3_FIRST_PROJECTILE_LAUNCH_TICK
                    + (COMBO_3_PHASE_3_PROJECTILE_COUNT - 1)
                    * COMBO_3_PHASE_3_PROJECTILE_INTERVAL_TICKS
                    + COMBO_3_PHASE_3_PROJECTILE_FLIGHT_TICKS;
    private static final int COMBO_3_PHASE_3_FINISHER_WARNING_TICKS = 20;
    private static final int COMBO_3_PHASE_3_FINISHER_WARNING_START_TICK =
            COMBO_3_PHASE_3_LAST_PROJECTILE_EXPLOSION_TICK
                    + 8 - COMBO_3_PHASE_3_FINISHER_WARNING_TICKS;
    private static final int COMBO_3_PHASE_3_FINISHER_START_TICK =
            COMBO_3_PHASE_3_LAST_PROJECTILE_EXPLOSION_TICK;
    private static final int COMBO_3_PHASE_3_FINISHER_SLIDE_START_TICK =
            COMBO_3_PHASE_3_FINISHER_START_TICK + 3;
    private static final int COMBO_3_PHASE_3_FINISHER_HIT_TICK =
            COMBO_3_PHASE_3_FINISHER_START_TICK + 8;
    private static final int COMBO_3_PHASE_3_END_TICK =
            COMBO_3_PHASE_3_FINISHER_START_TICK + 70;
    private static final double COMBO_3_PHASE_3_SIDE_TELEPORT_DISTANCE = 10.0D;
    private static final double COMBO_3_PHASE_3_FINISHER_FRONT_DISTANCE = 3.0D;
    private static final float COMBO_3_PHASE_3_FINISHER_DAMAGE = 30.0F;
    private static final int COMBO_3_PHASE_3_BLACK_HOLE_WARNING_START_TICK =
            COMBO_3_PHASE_3_ROLL_BACK_START_TICK;
    private static final int COMBO_3_PHASE_3_BLACK_HOLE_COLLAPSE_TICK =
            COMBO_3_PHASE_3_BLACK_HOLE_WARNING_START_TICK
                    - DeniaBlackHoleEntity.CHARGE_TICKS - DeniaBlackHoleEntity.FLIGHT_TICKS;
    private static final int COMBO_3_PHASE_3_BLACK_HOLE_ACTIVE_TICKS =
            COMBO_3_PHASE_3_BLACK_HOLE_COLLAPSE_TICK
                    + DeniaBlackHoleEntity.EXPLOSION_WARNING_TICKS;

    private static final int COMBO_ANGRY_REVEAL_TICK = 20;
    private static final int COMBO_ANGRY_OPENING_WARNING_TICKS = 21;
    private static final int COMBO_ANGRY_OPENING_SLIDE_TICK =
            COMBO_ANGRY_REVEAL_TICK + COMBO_ANGRY_OPENING_WARNING_TICKS - DEFAULT_SLIDE_DURATION_TICKS;
    private static final int COMBO_ANGRY_OPENING_HIT_TICK =
            COMBO_ANGRY_REVEAL_TICK + COMBO_ANGRY_OPENING_WARNING_TICKS;
    private static final int COMBO_ANGRY_RETREAT_TICKS = 5;
    private static final int COMBO_ANGRY_SECOND_WARNING_TICK =
            COMBO_ANGRY_OPENING_HIT_TICK + COMBO_ANGRY_RETREAT_TICKS;
    private static final int COMBO_ANGRY_SECOND_WARNING_TICKS = 10;
    private static final int COMBO_ANGRY_ATTACK_2_TICK = COMBO_ANGRY_SECOND_WARNING_TICK + 5;
    private static final int COMBO_ANGRY_SECOND_HIT_TICK =
            COMBO_ANGRY_SECOND_WARNING_TICK + COMBO_ANGRY_SECOND_WARNING_TICKS;
    private static final int COMBO_ANGRY_SLAM_WARNING_DELAY_TICKS = 10;
    private static final int COMBO_ANGRY_SLAM_WARNING_TICKS = 10;
    private static final int COMBO_ANGRY_ASCENT_TICKS = 15;
    private static final int COMBO_ANGRY_SLAM_ASCENT_TICK = COMBO_ANGRY_SECOND_HIT_TICK + 1;
    private static final int COMBO_ANGRY_SLAM_WARNING_TICK =
            COMBO_ANGRY_SLAM_ASCENT_TICK + COMBO_ANGRY_SLAM_WARNING_DELAY_TICKS;
    private static final int COMBO_ANGRY_SLAM_DIVE_TICK =
            COMBO_ANGRY_SLAM_ASCENT_TICK + COMBO_ANGRY_ASCENT_TICKS;
    private static final int COMBO_ANGRY_SLAM_HIT_TICK =
            COMBO_ANGRY_SLAM_WARNING_TICK + COMBO_ANGRY_SLAM_WARNING_TICKS;
    private static final int COMBO_ANGRY_LONG_HAND_TICK = COMBO_ANGRY_SLAM_HIT_TICK + 2;
    private static final int COMBO_ANGRY_POST_SLAM_WARNING_TICKS = 10;
    private static final int COMBO_ANGRY_ROLL_BACK_TICK =
            COMBO_ANGRY_SLAM_HIT_TICK + COMBO_ANGRY_POST_SLAM_WARNING_TICKS;
    private static final int COMBO_ANGRY_ROLL_ACTIVE_TICKS = 20;
    private static final int COMBO_ANGRY_FINISHER_TELEPORT_TICK =
            COMBO_ANGRY_ROLL_BACK_TICK + COMBO_ANGRY_ROLL_ACTIVE_TICKS;
    private static final int COMBO_ANGRY_FINISHER_HIDE_TICKS = 20;
    private static final int COMBO_ANGRY_FINISHER_TICK =
            COMBO_ANGRY_FINISHER_TELEPORT_TICK + COMBO_ANGRY_FINISHER_HIDE_TICKS;
    private static final int COMBO_ANGRY_END_TICK = COMBO_ANGRY_FINISHER_TICK + 100;
    private static final double COMBO_ANGRY_PLAYER_FRONT_DISTANCE = 4.0D;
    private static final double COMBO_ANGRY_OPENING_RADIUS = 8.0D;
    private static final float COMBO_ANGRY_OPENING_DAMAGE = 30.0F;
    private static final float COMBO_ANGRY_SECOND_DAMAGE = 15.0F;
    private static final double COMBO_ANGRY_SIDE_BLACK_HOLE_OFFSET = 3.0D;
    private static final double COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS = 4.0D;
    private static final double COMBO_ANGRY_SIDE_BLACK_HOLE_HEIGHT = 10.0D;
    private static final float COMBO_ANGRY_SIDE_BLACK_HOLE_DAMAGE = 20.0F;
    private static final double COMBO_ANGRY_FINISHER_SIDE_DISTANCE = 10.0D;
    private static final double COMBO_ANGRY_FINISHER_TELEPORT_HEIGHT = 7.0D;
    private static final double COMBO_ANGRY_FINISHER_BODY_WARNING_SCALE = 3.0D;
    private static final SlideTuning COMBO_ANGRY_ATTACK_2_SLIDE = new SlideTuning(
            4.0D, 0.2D, 3.0D, 40.0D, DEFAULT_SLIDE_DURATION_TICKS, true);

    private static final int COMBO_END_POSITION_COUNT = 4;
    private static final double COMBO_END_POSITION_OFFSET = 19.0D;
    private static final double COMBO_END_POSITION_TOLERANCE_SQR = 0.01D;
    private static final int COMBO_END_LANE_COUNT = 5;
    private static final double COMBO_END_LANE_WIDTH = 7.5D;
    private static final double COMBO_END_LANE_SPACING = 8.0D;
    private static final double COMBO_END_LANE_LENGTH = 40.0D;
    private static final double COMBO_END_FIRST_LANE_OFFSET = -16.0D;
    private static final int COMBO_END_FIRST_WARNING_TICK = 0;
    private static final int COMBO_END_WARNING_TICKS = 80;
    private static final int COMBO_END_LANE_INTERVAL_TICKS = 10;
    private static final int COMBO_END_ANIMATION_LEAD_TICKS = 5;
    private static final int COMBO_END_FIRST_LASER_TICK =
            COMBO_END_FIRST_WARNING_TICK + COMBO_END_WARNING_TICKS;
    private static final int COMBO_END_LAST_LASER_TICK =
            COMBO_END_FIRST_LASER_TICK + (COMBO_END_LANE_COUNT - 1) * COMBO_END_LANE_INTERVAL_TICKS;
    private static final int COMBO_END_BLACK_HOLE_WAVE_COUNT = 2;
    private static final int COMBO_END_BLACK_HOLE_INTERVAL_TICKS = 30;
    private static final int COMBO_END_BLACK_HOLE_VISUAL_DELAY_TICKS =
            COMBO_END_BLACK_HOLE_INTERVAL_TICKS - DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS;
    private static final int COMBO_END_LAST_ATTACK_1_TICK =
            COMBO_END_LAST_LASER_TICK - COMBO_END_ANIMATION_LEAD_TICKS;
    private static final int COMBO_END_ITERATION_END_TICK = COMBO_END_LAST_ATTACK_1_TICK + 90;
    private static final int COMBO_END_MAX_REPEAT_COUNT = 10;
    private static final int COMBO_END_BASE_BLACK_HOLE_COUNT = 10;
    private static final int COMBO_END_BLACK_HOLE_COUNT_INCREMENT = 10;
    private static final int COMBO_END_BLACK_HOLE_MAX_COUNT = 30;
    private static final double COMBO_END_BLACK_HOLE_BASE_RADIUS = 3.0D;
    private static final double COMBO_END_BLACK_HOLE_MAX_RADIUS = 10.0D;
    private static final double COMBO_END_BLACK_HOLE_SPAWN_HEIGHT = 10.0D;
    private static final float COMBO_END_DAMAGE = 15.0F;
    private static final int COMBO_END_TRUE_KILL_START_REPEAT_COUNT = 3;
    private static final float COMBO_END_TRUE_KILL_DAMAGE = 1000000.0F;
    private static final double COMBO_END_ATTACK_HEIGHT = 8.0D;
    private static final double COMBO_END_LASER_VISUAL_Y_OFFSET = 2.0D;
    private static final int COMBO_END_WARNING_COLOR = 0x8E1CFF;
    private static final int[][] COMBO_END_LANE_PATTERNS = {
            {0, 3, 2, 1, 4},
            {0, 3, 1, 4, 2},
            {1, 4, 0, 3, 2},
            {4, 1, 2, 3, 0},
            {4, 1, 3, 0, 2},
            {3, 0, 4, 1, 2}
    };

    private static final int COMBO_4_WINK_SWITCH_TICK = 45;
    private static final int COMBO_4_OPENING_WARNING_TICKS = 42;
    private static final double COMBO_4_OPENING_ILLUSION_OFFSET = 4.0D;
    private static final double COMBO_4_PHASE_2_OPENING_ILLUSION_OFFSET = 13.0D;
    private static final double COMBO_4_OPENING_LASER_WIDTH = 6.0D;
    private static final double COMBO_4_OPENING_LASER_LENGTH = 40.0D;
    private static final float COMBO_4_OPENING_DAMAGE = 15.0F;
    private static final int COMBO_4_FIRST_SLASH_START_TICK = COMBO_4_WINK_SWITCH_TICK;
    private static final int COMBO_4_FIRST_WARNING_TICKS = 21;
    private static final int COMBO_4_FIRST_HIT_TICK =
            COMBO_4_FIRST_SLASH_START_TICK + COMBO_4_FIRST_WARNING_TICKS;
    private static final int COMBO_4_FIRST_SLIDE_START_TICK =
            COMBO_4_FIRST_HIT_TICK - DEFAULT_SLIDE_DURATION_TICKS;
    private static final double COMBO_4_PLAYER_FRONT_DISTANCE = 4.0D;
    private static final int COMBO_4_SECOND_WARNING_START_TICK = COMBO_4_FIRST_HIT_TICK + 1;
    private static final int COMBO_4_SECOND_WARNING_TICKS = 10;
    private static final int COMBO_4_ATTACK_2_START_TICK =
            COMBO_4_SECOND_WARNING_START_TICK + 5;
    private static final int COMBO_4_SECOND_HIT_TICK =
            COMBO_4_SECOND_WARNING_START_TICK + COMBO_4_SECOND_WARNING_TICKS;
    private static final double COMBO_4_SLASH_RADIUS = 8.0D;
    private static final float COMBO_4_SLASH_DAMAGE = 20.0F;
    private static final int COMBO_4_SLAM_WARNING_START_TICK = COMBO_4_SECOND_HIT_TICK + 1;
    private static final int COMBO_4_SLAM_WARNING_TICKS = 20;
    private static final int COMBO_4_ASCENT_MOVE_TICKS = 10;
    private static final int COMBO_4_ASCENT_HOLD_TICKS = 5;
    private static final int COMBO_4_ASCENT_TICKS =
            COMBO_4_ASCENT_MOVE_TICKS + COMBO_4_ASCENT_HOLD_TICKS;
    private static final int COMBO_4_AERIAL_CLEAVE_LOOP_START_TICK =
            COMBO_4_SLAM_WARNING_START_TICK + COMBO_4_ASCENT_TICKS;
    private static final int COMBO_4_SLAM_HIT_TICK =
            COMBO_4_SLAM_WARNING_START_TICK + COMBO_4_SLAM_WARNING_TICKS;
    private static final int COMBO_4_POST_SLAM_WARNING_TICKS = 10;
    private static final int COMBO_4_LONG_HAND_START_TICK = COMBO_4_SLAM_HIT_TICK + 2;
    private static final int COMBO_4_ROLL_BACK_START_TICK =
            COMBO_4_SLAM_HIT_TICK + COMBO_4_POST_SLAM_WARNING_TICKS;
    private static final double COMBO_4_SLAM_HEIGHT = 5.0D;
    private static final double COMBO_4_SLAM_RADIUS = 6.0D;
    private static final float COMBO_4_SLAM_DAMAGE = 30.0F;
    private static final int COMBO_4_ROLL_TRAJECTORY_TICKS = 30;
    private static final int COMBO_4_ROLL_ACTIVE_TICKS = 20;
    private static final int COMBO_4_END_TICK =
            COMBO_4_ROLL_BACK_START_TICK + COMBO_4_ROLL_ACTIVE_TICKS;
    private static final double COMBO_4_ROLL_HEIGHT = 7.0D;
    private static final double COMBO_4_ROLL_DISTANCE = 14.0D;
    private static final double COMBO_4_FINAL_RADIUS = 8.0D;
    private static final float COMBO_4_FINAL_DAMAGE = 40.0F;
    private static final double COMBO_4_FINAL_CLAW_VISUAL_SCALE_RATIO = 1.0D / 0.65D;
    private static final double COMBO_4_FINAL_CLAW_FORWARD_OFFSET =
            2.0D * COMBO_4_FINAL_CLAW_VISUAL_SCALE_RATIO;
    private static final double COMBO_4_FINAL_CLAW_VERTICAL_OFFSET =
            1.9D * COMBO_4_FINAL_CLAW_VISUAL_SCALE_RATIO;
    private static final float COMBO_4_FINAL_CLAW_EFFECT_SCALE =
            (float) (2.0D * COMBO_4_FINAL_CLAW_VISUAL_SCALE_RATIO);
    private static final int COMBO_4_PHASE_2_WINK_BLACK_HOLE_START_TICK = 22;
    private static final int COMBO_4_PHASE_2_WINK_BLACK_HOLE_HIT_TICK =
            COMBO_4_PHASE_2_WINK_BLACK_HOLE_START_TICK
                    + DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS;
    private static final double COMBO_4_PHASE_2_WINK_BLACK_HOLE_RADIUS = 4.0D;
    private static final float COMBO_4_PHASE_2_WINK_BLACK_HOLE_DAMAGE = 20.0F;
    private static final double COMBO_4_PHASE_2_WINK_BLACK_HOLE_SPAWN_HEIGHT = 10.0D;
    private static final int COMBO_4_PHASE_2_EXTENSION_START_TICK = COMBO_4_END_TICK;
    private static final int COMBO_4_PHASE_2_WARNING_TICKS = 42;
    private static final int COMBO_4_PHASE_2_HIT_TICK =
            COMBO_4_PHASE_2_EXTENSION_START_TICK + COMBO_4_PHASE_2_WARNING_TICKS;
    private static final int COMBO_4_PHASE_2_SLIDE_START_TICK =
            COMBO_4_PHASE_2_HIT_TICK - DEFAULT_SLIDE_DURATION_TICKS;
    private static final int COMBO_4_PHASE_2_ACTION_END_TICK =
            COMBO_4_PHASE_2_EXTENSION_START_TICK + 70;
    private static final int COMBO_4_PHASE_2_FINISH_TICK = COMBO_4_PHASE_2_ACTION_END_TICK;
    private static final double COMBO_4_PHASE_2_TELEPORT_DISTANCE = 10.0D;
    private static final int COMBO_4_PHASE_2_PROJECTILE_COUNT = 5;
    private static final double COMBO_4_PHASE_2_PROJECTILE_ANGLE_INTERVAL = 72.0D;
    private static final double COMBO_4_PHASE_2_PROJECTILE_TARGET_OFFSET = 2.5D;
    private static final double COMBO_4_PHASE_2_LARGE_SLASH_RADIUS = 8.0D;
    private static final float COMBO_4_PHASE_2_LARGE_SLASH_DAMAGE = 30.0F;
    private static final float COMBO_4_PHASE_2_CLAW_EFFECT_SCALE = 1.5F;
    private static final int COMBO_4_PHASE_3_WINK_BLACK_HOLE_START_TICK = 2;
    private static final int COMBO_4_PHASE_3_PHANTOM_WARNING_TICKS = 20;
    private static final int COMBO_4_PHASE_3_PHANTOM_HIT_TICK =
            COMBO_4_PHASE_2_HIT_TICK + COMBO_4_PHASE_3_PHANTOM_WARNING_TICKS;
    private static final double COMBO_4_PHASE_3_PHANTOM_FORWARD_OFFSET = 3.0D;
    private static final double COMBO_4_PHASE_3_PHANTOM_LATERAL_OFFSET = 2.0D;
    private static final double COMBO_4_PHASE_3_PHANTOM_SPAWN_OFFSET = 4.0D;
    private static final double COMBO_4_PHASE_3_PHANTOM_SPAWN_ANGLE = 90.0D;
    private static final double COMBO_4_PHASE_3_PHANTOM_SPAWN_HEIGHT = 5.0D;
    private static final double COMBO_4_PHASE_3_PHANTOM_SLAM_RADIUS = 4.0D;
    private static final float COMBO_4_PHASE_3_PHANTOM_SLAM_DAMAGE = 20.0F;
    private static final int COMBO_4_PHASE_3_ATTACK_2_WARNING_START_TICK =
            COMBO_4_PHASE_2_EXTENSION_START_TICK + 62;
    private static final int COMBO_4_PHASE_3_ATTACK_2_START_TICK =
            COMBO_4_PHASE_2_EXTENSION_START_TICK + 72;
    private static final int COMBO_4_PHASE_3_ATTACK_2_HIT_TICK =
            COMBO_4_PHASE_3_ATTACK_2_START_TICK + 10;
    private static final int COMBO_4_PHASE_3_ATTACK_2_SLIDE_START_TICK =
            COMBO_4_PHASE_3_ATTACK_2_HIT_TICK - DEFAULT_SLIDE_DURATION_TICKS;
    private static final int COMBO_4_PHASE_3_ATTACK_2_WARNING_TICKS =
            COMBO_4_PHASE_3_ATTACK_2_HIT_TICK - COMBO_4_PHASE_3_ATTACK_2_WARNING_START_TICK;
    private static final int COMBO_4_PHASE_3_BLACK_HOLE_HIT_TICK =
            COMBO_4_PHASE_3_ATTACK_2_HIT_TICK + DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS;
    private static final int COMBO_4_PHASE_3_ATTACK_3_WARNING_START_TICK =
            COMBO_4_PHASE_3_ATTACK_2_START_TICK + 30;
    private static final int COMBO_4_PHASE_3_ATTACK_3_START_TICK =
            COMBO_4_PHASE_3_ATTACK_2_START_TICK + 42;
    private static final int COMBO_4_PHASE_3_ATTACK_3_HIT_TICK =
            COMBO_4_PHASE_3_ATTACK_3_START_TICK + 8;
    private static final int COMBO_4_PHASE_3_ATTACK_3_SLIDE_START_TICK =
            COMBO_4_PHASE_3_ATTACK_3_HIT_TICK - DEFAULT_SLIDE_DURATION_TICKS;
    private static final int COMBO_4_PHASE_3_ATTACK_3_WARNING_TICKS =
            COMBO_4_PHASE_3_ATTACK_3_HIT_TICK - COMBO_4_PHASE_3_ATTACK_3_WARNING_START_TICK;
    private static final int COMBO_4_PHASE_3_FINISH_TICK =
            COMBO_4_PHASE_3_ATTACK_3_START_TICK + 70;
    private static final float COMBO_4_PHASE_3_ATTACK_3_DAMAGE = 50.0F;
    private static final int COMBO_4_PHASE_3_GROUND_LASER_WAVES = 3;
    private static final double COMBO_4_PHASE_3_BODY_WARNING_SCALE = 3.0D;

    private static final int COMBO_GROUND_LASER_WARNING_TICKS = 20;
    private static final int COMBO_GROUND_LASER_WAVE_DELAY_TICKS = 5;

    private static final int COMBO_5_SPACE_CUT_WARNING_TICKS = 20;
    private static final int COMBO_5_SPACE_CUT_HIT_TICK = COMBO_5_SPACE_CUT_WARNING_TICKS;
    private static final double COMBO_5_OPENING_SIDE_DISTANCE = 2.0D;
    private static final double COMBO_5_SPACE_CUT_FORWARD_OFFSET = 2.0D;
    private static final double COMBO_5_SPACE_CUT_LENGTH = 4.0D;
    private static final double COMBO_5_SPACE_CUT_WIDTH = 12.0D;
    private static final double COMBO_5_SPACE_CUT_HEIGHT = 12.0D;
    private static final float COMBO_5_SPACE_CUT_DAMAGE = 15.0F;
    private static final int COMBO_5_WINK_START_TICK = 30;
    private static final double COMBO_5_WINK_FRONT_DISTANCE = 10.0D;
    private static final int COMBO_5_LEFT_PROJECTILE_TICK = 45;
    private static final int COMBO_5_RIGHT_PROJECTILE_TICK = 50;
    private static final double COMBO_5_PROJECTILE_SPAWN_DISTANCE = 2.0D;
    private static final double COMBO_5_PROJECTILE_ENDPOINT_MIN_OFFSET = 1.0D;
    private static final double COMBO_5_PROJECTILE_ENDPOINT_MAX_OFFSET = 2.0D;
    private static final int COMBO_5_FIRST_SLASH_START_TICK = 70;
    private static final double COMBO_5_MELEE_FRONT_DISTANCE = 2.0D;
    private static final int COMBO_5_FIRST_WARNING_TICKS = 21;
    private static final int COMBO_5_FIRST_HIT_TICK =
            COMBO_5_FIRST_SLASH_START_TICK + COMBO_5_FIRST_WARNING_TICKS;
    private static final int COMBO_5_FIRST_SLIDE_START_TICK =
            COMBO_5_FIRST_HIT_TICK - DEFAULT_SLIDE_DURATION_TICKS;
    private static final int COMBO_5_SECOND_WARNING_START_TICK = COMBO_5_FIRST_HIT_TICK + 1;
    private static final int COMBO_5_SECOND_WARNING_TICKS = 10;
    private static final int COMBO_5_ATTACK_2_START_TICK =
            COMBO_5_SECOND_WARNING_START_TICK + 5;
    private static final int COMBO_5_SECOND_HIT_TICK =
            COMBO_5_SECOND_WARNING_START_TICK + COMBO_5_SECOND_WARNING_TICKS;
    private static final double COMBO_5_SLASH_RADIUS = 8.0D;
    private static final float COMBO_5_SLASH_DAMAGE = 20.0F;
    private static final int COMBO_5_SLAM_WARNING_START_TICK = COMBO_5_SECOND_HIT_TICK + 1;
    private static final int COMBO_5_SLAM_WARNING_TICKS = 20;
    private static final int COMBO_5_ASCENT_MOVE_TICKS = 10;
    private static final int COMBO_5_LONG_HAND_START_TICK =
            COMBO_5_SLAM_WARNING_START_TICK + COMBO_5_ASCENT_MOVE_TICKS + 2;
    private static final int COMBO_5_AERIAL_CLEAVE_LOOP_START_TICK =
            COMBO_5_LONG_HAND_START_TICK + 3;
    private static final int COMBO_5_SLAM_HIT_TICK =
            COMBO_5_SLAM_WARNING_START_TICK + COMBO_5_SLAM_WARNING_TICKS;
    private static final int COMBO_5_AERIAL_CLEAVE_LOOP_TICKS = 20;
    private static final int COMBO_5_END_TICK =
            COMBO_5_AERIAL_CLEAVE_LOOP_START_TICK + COMBO_5_AERIAL_CLEAVE_LOOP_TICKS;
    private static final double COMBO_5_SLAM_HEIGHT = 5.0D;
    private static final double COMBO_5_SLAM_RADIUS = 6.0D;
    private static final float COMBO_5_SLAM_DAMAGE = 30.0F;
    private static final float COMBO_5_LONG_HAND_DOWNWARD_PITCH = -90.0F;
    private static final int COMBO_5_PHASE_2_ATTACK_3_WARNING_START_TICK =
            COMBO_5_SLAM_HIT_TICK;
    private static final int COMBO_5_PHASE_2_ATTACK_3_WARNING_TICKS = 10;
    private static final int COMBO_5_PHASE_2_ATTACK_3_START_TICK =
            COMBO_5_PHASE_2_ATTACK_3_WARNING_START_TICK + 2;
    private static final int COMBO_5_PHASE_2_ATTACK_3_HIT_TICK =
            COMBO_5_PHASE_2_ATTACK_3_WARNING_START_TICK
                    + COMBO_5_PHASE_2_ATTACK_3_WARNING_TICKS;
    private static final int COMBO_5_PHASE_2_ATTACK_3_SLIDE_START_TICK =
            COMBO_5_PHASE_2_ATTACK_3_HIT_TICK - DEFAULT_SLIDE_DURATION_TICKS;
    private static final double COMBO_5_PHASE_2_ATTACK_3_RADIUS = 6.0D;
    private static final float COMBO_5_PHASE_2_ATTACK_3_DAMAGE = 30.0F;
    private static final int COMBO_5_PHASE_2_GROUND_LASER_WAVES = 2;
    private static final int COMBO_5_PHASE_3_GROUND_LASER_WAVES = 3;
    private static final int COMBO_5_ATTACK_3_FOLLOW_UP_TICK =
            COMBO_5_PHASE_2_ATTACK_3_START_TICK + 28;
    private static final int COMBO_5_PHASE_2_ATTACK_3_ACTION_TICKS = 70;
    private static final int COMBO_5_PHASE_2_END_TICK =
            COMBO_5_PHASE_2_ATTACK_3_START_TICK + COMBO_5_PHASE_2_ATTACK_3_ACTION_TICKS;
    private static final int COMBO_5_PHASE_3_FORK_START_TICK =
            COMBO_5_ATTACK_3_FOLLOW_UP_TICK;
    private static final double COMBO_5_PHASE_3_FORK_TELEPORT_DISTANCE = 20.0D;
    private static final int COMBO_5_PHASE_3_FORK_WARNING_TICKS = 42;
    private static final int COMBO_5_PHASE_3_FORK_HIT_TICK =
            COMBO_5_PHASE_3_FORK_START_TICK + COMBO_5_PHASE_3_FORK_WARNING_TICKS;
    private static final int COMBO_5_PHASE_3_FORK_ACTION_TICKS = 90;
    private static final int COMBO_5_PHASE_3_END_TICK =
            COMBO_5_PHASE_3_FORK_START_TICK + COMBO_5_PHASE_3_FORK_ACTION_TICKS;
    private static final double COMBO_5_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES = 30.0D;
    private static final double[] COMBO_5_PHASE_3_FORK_ANGLES = {
            -COMBO_5_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES * 2.0D,
            -COMBO_5_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES,
            0.0D,
            COMBO_5_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES,
            COMBO_5_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES * 2.0D
    };
    private static final double COMBO_5_PHASE_3_FORK_WIDTH =
            DeniaIllusionAssistHelper.COMBO_1_SETTINGS.warningWidth();
    private static final double COMBO_5_PHASE_3_FORK_LENGTH =
            DeniaIllusionAssistHelper.COMBO_1_SETTINGS.warningLength();
    private static final double COMBO_5_PHASE_3_FORK_HEIGHT = 6.0D;
    private static final double COMBO_5_PHASE_3_FORK_VISUAL_Y_OFFSET = 2.0D;
    private static final float COMBO_5_PHASE_3_FORK_DAMAGE =
            DeniaIllusionAssistHelper.COMBO_1_SETTINGS.damage();
    private static final int COMBO_5_PHASE_3_FORK_WARNING_COLOR = 0x8E1CFF;

    private static final int COMBO_SCALE_REVEAL_TICK = 20;
    private static final int COMBO_SCALE_FIRST_ROUND_TICK = 100;
    private static final int COMBO_SCALE_COUNTDOWN_TICKS = 120;
    private static final int COMBO_SCALE_COUNT_SOUND_INTERVAL_TICKS = 20;
    private static final int COMBO_SCALE_HOLD_TICKS_PER_DIFFERENCE = 20;
    private static final int COMBO_SCALE_INTER_ROUND_WAIT_TICKS = 40;
    private static final int COMBO_SCALE_FINAL_WAIT_TICKS = 20;
    private static final int COMBO_SCALE_ROUND_COUNT = 3;
    private static final double COMBO_SCALE_BOSS_NORTH_OFFSET = 5.0D;
    private static final double COMBO_SCALE_BOSS_HEIGHT = 5.0D;
    private static final double COMBO_SCALE_ENTITY_HEIGHT = 3.0D;
    private static final double COMBO_SCALE_DIGIT_SIDE_OFFSET = 5.0D;
    private static final double COMBO_SCALE_DIGIT_EFFECT_HEIGHT = 4.5D;
    private static final double COMBO_SCALE_HIDDEN_EFFECT_OFFSET = 64.0D;
    private static final float COMBO_SCALE_TELEPORT_EFFECT_SCALE = 15.0F;
    private static final float COMBO_SCALE_BLINK_VOLUME = 2.0F;
    private static final float COMBO_SCALE_TRUE_KILL_DAMAGE = 1000000.0F;
    private static final int COMBO_SCALE_GRID_SIZE = 4;
    private static final double COMBO_SCALE_CELL_SIZE = 10.0D;
    private static final double COMBO_SCALE_CELL_HALF_SIZE = COMBO_SCALE_CELL_SIZE * 0.5D;
    private static final double COMBO_SCALE_DANGER_WARNING_INSET = 0.2D;
    private static final double COMBO_SCALE_DANGER_WARNING_SIZE =
            COMBO_SCALE_CELL_SIZE - COMBO_SCALE_DANGER_WARNING_INSET * 2.0D;
    private static final double COMBO_SCALE_DANGER_WARNING_Y_OFFSET = 0.06D;
    private static final int COMBO_SCALE_DANGER_WARNING_COLOR = 0x8E1CFF;
    private static final double COMBO_SCALE_DANGER_LASER_RADIUS = 5.0D;
    private static final double COMBO_SCALE_DANGER_LASER_LENGTH = 40.0D;
    private static final String COMBO_SCALE_TIP = "tip.starfantasy_bosses.combo_scale";
    private static final int COMBO_SCALE_TIP_DURATION_TICKS = 100;
    private static final int COMBO_SCALE_TIP_FADE_TICKS = 10;
    private static final int COMBO_SCALE_TIP_Y_OFFSET_PIXELS = 10;

    private static final int COMBO_FINAL_ART_REVEAL_TICK = 20;
    private static final int COMBO_FINAL_ART_BIRTH_TICKS = DeniaFinalArtEntity.SPAWN_TOTAL_TICKS;
    private static final int COMBO_FINAL_ART_CORE_START_TICK =
            COMBO_FINAL_ART_REVEAL_TICK + COMBO_FINAL_ART_BIRTH_TICKS;
    private static final double COMBO_FINAL_ART_BOSS_NORTH_OFFSET = 5.0D;
    private static final double COMBO_FINAL_ART_BOSS_HEIGHT = 10.0D;
    private static final int COMBO_FINAL_ART_PULL_BASE_INTERVAL_TICKS = 80;
    private static final int COMBO_FINAL_ART_PULL_ACCELERATED_START_TICK = 200;
    private static final int COMBO_FINAL_ART_PULL_ACCELERATED_INTERVAL_TICKS = 60;
    private static final int COMBO_FINAL_ART_PULL_DURATION_TICKS = 5;
    private static final double COMBO_FINAL_ART_PULL_DISTANCE_PER_TICK = 1.0D;
    private static final double COMBO_FINAL_ART_PULL_MIN_HOME_DISTANCE = 1.0D;
    private static final int COMBO_FINAL_ART_ARENA_STRIKE_ACCELERATED_START_TICK = 200;
    private static final int COMBO_FINAL_ART_ARENA_STRIKE_ACCELERATED_INTERVAL_TICKS = 40;
    private static final int COMBO_FINAL_ART_ARENA_STRIKE_WARNING_TICKS = 40;
    private static final double COMBO_FINAL_ART_ARENA_STRIKE_RADIUS = 4.0D;
    private static final float COMBO_FINAL_ART_ARENA_STRIKE_DAMAGE = 15.0F;
    private static final double COMBO_FINAL_ART_ARENA_STRIKE_BLACK_HOLE_HEIGHT = 10.0D;
    private static final double COMBO_FINAL_ART_FIXED_DAMAGE_SOURCE_DISTANCE = 2.0D;
    private static final int COMBO_FINAL_ART_SECOND_LONG_HAND_DELAY_TICKS = 21;
    private static final double COMBO_FINAL_ART_FIRST_LONG_HAND_MAX_SPAWN_OFFSET_DEGREES = 30.0D;
    private static final double COMBO_FINAL_ART_SECOND_LONG_HAND_MAX_AIM_OFFSET_DEGREES = 15.0D;
    private static final double COMBO_FINAL_ART_LONG_HAND_EDGE_INSET = 0.5D;
    private static final int COMBO_FINAL_ART_EXECUTION_WARNING_START_TICK = 400;
    private static final int COMBO_FINAL_ART_EXECUTION_TICK = 460;
    private static final int COMBO_FINAL_ART_BURST_END_LEAD_TICKS = 30;
    private static final int COMBO_FINAL_ART_POST_EXPLOSION_WAIT_TICKS = 40;
    private static final int COMBO_FINAL_ART_FADE_OUT_TICKS = 10;
    private static final int COMBO_FINAL_ART_SHAKE_TICKS = 60;
    private static final double COMBO_FINAL_ART_EXECUTION_RADIUS = 26.0D;
    private static final double COMBO_FINAL_ART_CLIENT_SOUND_RADIUS = 60.0D;
    private static final int COMBO_FINAL_ART_EXPLOSION_COLOR = 0x7868FF;
    private static final float COMBO_FINAL_ART_EXPLOSION_ALPHA = 0.76F;
    private static final double COMBO_FINAL_ART_EXPLOSION_SCALE = 1.0D;
    private static final int COMBO_FINAL_ART_EXPLOSION_LIFETIME_TICKS = 50;
    private static final float COMBO_FINAL_ART_TRUE_KILL_DAMAGE = 1000000.0F;
    private static final float COMBO_FINAL_ART_STUN_DAMAGE_RATIO = 0.10F;

    private static final int STROLL_LOCK_TICKS = 20;
    private static final int STROLL_MODE_DURATION_TICKS = 100;
    private static final int STROLL_TELEPORT_RANDOM_ATTEMPTS = 10;
    private static final int STROLL_DISTANCE_CHECK_INTERVAL_TICKS = 20;
    private static final int STROLL_PATH_RECALC_TICKS = 10;
    private static final double ENGAGE_RANGE = 10.0D;
    private static final double COMBAT_FOLLOW_RANGE = 64.0D;
    public static final int ARENA_MEMBERSHIP_CHECK_TICKS = 20;
    public static final double ARENA_SIZE = 40.0D;
    public static final double ARENA_HALF_SIZE = ARENA_SIZE * 0.5D;
    public static final double ARENA_VISUAL_HEIGHT = 4.0D;
    public static final float ARENA_WALL_ALPHA = 0.75F;
    private static final double ARENA_COLLISION_INSET = 0.02D;
    private static final double HOME_RETURN_DISTANCE_SQR = 1.0D;
    private static final double STROLL_APPROACH_SPEED = 1.1D;
    private static final double STROLL_REPOSITION_DISTANCE = 15.0D;
    private static final double STROLL_TOO_CLOSE_DISTANCE = 10.0D;
    private static final double STROLL_TOO_CLOSE_DISTANCE_SQR =
            STROLL_TOO_CLOSE_DISTANCE * STROLL_TOO_CLOSE_DISTANCE;
    private static final double STROLL_TOO_FAR_DISTANCE = 30.0D;
    private static final double STROLL_TOO_FAR_DISTANCE_SQR =
            STROLL_TOO_FAR_DISTANCE * STROLL_TOO_FAR_DISTANCE;
    private static final double ANTI_GRAVITY_STROLL_HEIGHT = 5.0D;
    private static final double ANTI_GRAVITY_STROLL_SPEED = 0.16D;
    private static final double ANTI_GRAVITY_PLATFORM_Y_OFFSET = 1.5D;
    private static final double ANTI_GRAVITY_PLATFORM_RADIUS = 1.15D;
    private static final int ANTI_GRAVITY_PLATFORM_PARTICLE_COUNT = 14;
    private static final double DENIA_VOICE_RADIUS = 40.0D;
    private static final double DENIA_VOICE_RADIUS_SQR = DENIA_VOICE_RADIUS * DENIA_VOICE_RADIUS;
    private static final int PHASE_1_POSTURE_MAX = 6;
    private static final int PHASE_2_POSTURE_MAX = 9;
    private static final int PHASE_3_POSTURE_MAX = 12;
    private static final int POSTURE_STUN_TICKS = 140;
    public static final int DEATH_ANIMATION_TICKS = 100;
    private static final int DEATH_EXPLOSION_PARTICLE_COUNT = 1000;
    private static final double DEATH_EXPLOSION_PARTICLE_SPEED = 1.0D;
    private static final double DEATH_EXPLOSION_SHAKE_RADIUS = 36.0D;
    private static final int DEATH_EXPLOSION_SHAKE_TICKS = 16;
    private static final float DEATH_EXPLOSION_SHAKE_INTENSITY = 1.3F;
    private static final double POSTURE_STUN_DESCENT_PER_TICK = 0.35D;
    private static final double FINAL_ART_STUN_DESCENT_PER_TICK = 1.5D;
    private static final int FINAL_ART_STUN_INVULNERABLE_TICKS = 5;
    private static final int POSTURE_GUARDABLE_WINDOW_TICKS = 2;
    private static final int SHIELD_BREAK_COOLDOWN_TICKS = 200;
    private static final double BODY_WARNING_RING_RADIUS = 1.5D;
    private static final double BODY_WARNING_HEIGHT_FRACTION = 0.55D;
    private static final double MIN_BODY_WARNING_HEIGHT = 0.9D;
    private static final double MAX_BODY_WARNING_HEIGHT = 2.2D;
    private static final double ATTACK_TELEPORT_DISTANCE = 2.0D;
    private static final double ATTACK_TELEPORT_DISTANCE_SQR =
            ATTACK_TELEPORT_DISTANCE * ATTACK_TELEPORT_DISTANCE;
    private static final int ATTACK_TELEPORT_AFTERIMAGE_COUNT = 5;
    private static final int ATTACK_TELEPORT_AFTERIMAGE_LIFETIME_TICKS = 10;
    private static final int ATTACK_TELEPORT_AFTERIMAGE_COLOR = 0xFFFFFF;
    private static final float ATTACK_TELEPORT_AFTERIMAGE_ALPHA = 0.5F;
    private static final int TELEPORT_POSITION_SYNC_TICKS = 5;
    private static final int INSTANT_TELEPORT_CLIENT_SNAP_TICKS = TELEPORT_POSITION_SYNC_TICKS + 2;
    private static final double FORWARD_SECTOR_MIN_DOT = 0.0D;
    private static final double ATTACK_VERTICAL_HEIGHT = 4.0D;
    private static final float CLAW_SOUND_VOLUME = 1.5F;
    private static final float CLAW_PROJECTILE_SOUND_VOLUME = 2.0F;
    private static final float CLAW_SOUND_MIN_PITCH = 0.92F;
    private static final float CLAW_SOUND_PITCH_RANGE = 0.16F;
    private static final double WARNING_CLEAR_RADIUS = 24.0D;
    private static final double POSTURE_STUN_PARTICLE_RADIUS = 1.2D;
    private static final double RENDER_DISTANCE = 128.0D;
    private static final double COMBO_1_GROUND_LASER_DISTANCE = 6.0D;
    private static final double COMBO_1_GROUND_LASER_RADIUS = 4.0D;
    private static final double COMBO_1_GROUND_LASER_LENGTH = 40.0D;
    private static final float COMBO_1_GROUND_LASER_DAMAGE = 15.0F;
    private static final double COMBO_1_POST_ATTACK_3_FRONT_DISTANCE = 3.0D;
    private static final double COMBO_1_GROUND_LASER_SPACING = 8.0D;
    private static final int COMBO_1_PHASE_1_GROUND_LASER_WAVES = 2;
    private static final int COMBO_1_PHASE_2_GROUND_LASER_WAVES = 3;
    private static final int COMBO_1_PHASE_3_GROUND_LASER_WAVES = 4;
    private static final double COMBO_1_PHASE_3_BLACK_HOLE_LATERAL_OFFSET = 3.0D;
    private static final double COMBO_1_PHASE_3_BLACK_HOLE_SPAWN_HEIGHT = 10.0D;
    private static final double COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE_RADIUS = 4.0D;
    private static final float COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE = 20.0F;
    private static final double COMBO_1_ENERGY_WALL_FALLBACK_DISTANCE = 8.0D;
    private static final double COMBO_1_RETREAT_DISTANCE = 5.0D;
    private static final int COMBO_1_RETREAT_TICKS = 5;
    private static final int COMBO_1_ATTACK_2_DELAY_TICKS = 20;
    private static final int COMBO_1_PHASE_3_FORK_TELEPORT_TICK =
            DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS;
    private static final double COMBO_1_PHASE_3_FORK_TELEPORT_DISTANCE = 20.0D;
    private static final int COMBO_1_PHASE_3_FORK_WARNING_TICKS = 42;
    private static final int COMBO_1_PHASE_3_FORK_HIT_TICK =
            COMBO_1_PHASE_3_FORK_TELEPORT_TICK + COMBO_1_PHASE_3_FORK_WARNING_TICKS;
    private static final int COMBO_1_PHASE_3_FORK_ANIMATION_TICKS = 80;
    private static final int COMBO_1_PHASE_3_DERIVED_END_TICK =
            COMBO_1_PHASE_3_FORK_TELEPORT_TICK + COMBO_1_PHASE_3_FORK_ANIMATION_TICKS;
    private static final double COMBO_1_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES = 30.0D;
    private static final double[] COMBO_1_PHASE_3_FORK_ANGLES = {
            -COMBO_1_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES * 2.0D,
            -COMBO_1_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES,
            0.0D,
            COMBO_1_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES,
            COMBO_1_PHASE_3_FORK_ANGLE_INTERVAL_DEGREES * 2.0D
    };
    private static final double COMBO_1_PHASE_3_FORK_WIDTH =
            DeniaIllusionAssistHelper.COMBO_1_SETTINGS.warningWidth();
    private static final double COMBO_1_PHASE_3_FORK_LENGTH =
            DeniaIllusionAssistHelper.COMBO_1_SETTINGS.warningLength();
    private static final double COMBO_1_PHASE_3_FORK_HEIGHT = 6.0D;
    private static final double COMBO_1_PHASE_3_FORK_VISUAL_Y_OFFSET = 2.0D;
    private static final float COMBO_1_PHASE_3_FORK_DAMAGE =
            DeniaIllusionAssistHelper.COMBO_1_SETTINGS.damage();
    private static final int COMBO_1_PHASE_3_FORK_WARNING_COLOR = 0x8E1CFF;
    private static final double LASER_HIT_LISTENER_RADIUS = 40.0D;
    private static final int BROKEN_HEART_DURATION_TICKS = 1200;
    private static final int BROKEN_HEART_MAX_LEVEL = 19;
    private static final float TARGET_MAX_HEALTH_DAMAGE_RATIO = 0.05F;
    private static final double PHASE_2_HEALTH_THRESHOLD = 0.75D;
    private static final double PHASE_3_HEALTH_THRESHOLD = 0.50D;
    private static final double PHASE_4_HEALTH_THRESHOLD = 0.05D;
    private static final double PHASE_4_DAMAGE_REDUCTION = 0.50D;

    private static final SlideTuning DEFAULT_SLIDE = new SlideTuning(
            4.0D, 0.2D, 3.0D, 10.0D, DEFAULT_SLIDE_DURATION_TICKS, true);
    private static final SlideTuning COMBO_1_ATTACK_2_SLIDE = new SlideTuning(
            4.0D, 0.2D, 3.0D, 20.0D, DEFAULT_SLIDE_DURATION_TICKS, true);
    private static final SlideTuning COMBO_4_PHASE_2_SLIDE = new SlideTuning(
            4.0D, 0.2D, 3.0D, 20.0D, DEFAULT_SLIDE_DURATION_TICKS, true);
    private static final AttackStep[] ATTACK_1_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 20, 5, 6.0D, 15.0F, 0.5F, 50, DEFAULT_SLIDE),
            new AttackStep("", 5, ACTION_ATTACK_2, 20, 5, 6.0D, 15.0F, 0.5F, 70, DEFAULT_SLIDE),
            new AttackStep("", 7, ACTION_ATTACK_3, 30, 5, 6.0D, 30.0F, 0.0F, 33, DEFAULT_SLIDE)
    };
    private static final AttackStep[] COMBO_1_PHASE_1_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 21, 5, 8.0D, 30.0F, 1.0F,
                    COMBO_1_ATTACK_2_DELAY_TICKS, DEFAULT_SLIDE, COMBO_1_ATTACK_2_DELAY_TICKS),
            new AttackStep("", 5, ACTION_ATTACK_2, 20, 5, 6.0D, 15.0F, 1.0F, 1,
                    COMBO_1_ATTACK_2_SLIDE),
            new AttackStep("", 8, ACTION_ATTACK_3, 20, 5, 6.0D, 30.0F, 0.0F, 62,
                    DEFAULT_SLIDE, AttackGuardType.RED, 0, true, 0, StepSwitchTeleport.NONE)
    };
    private static final AttackStep[] COMBO_1_PHASE_2_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 21, 5, 8.0D, 30.0F, 1.0F,
                    COMBO_1_ATTACK_2_DELAY_TICKS, DEFAULT_SLIDE, COMBO_1_ATTACK_2_DELAY_TICKS),
            new AttackStep("", 5, ACTION_ATTACK_2, 20, 5, 6.0D, 15.0F, 1.0F, 1,
                    COMBO_1_ATTACK_2_SLIDE),
            new AttackStep("", 8, ACTION_ATTACK_3, 20, 5, 6.0D, 30.0F, 1.0F, 32,
                    DEFAULT_SLIDE, AttackGuardType.RED, 0, true, 0, StepSwitchTeleport.NONE),
            new AttackStep("", 5, ACTION_ATTACK_1_FAST, 24, 5, 6.0D, 15.0F, 1.0F, 1,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0,
                    StepSwitchTeleport.COMBO_1_POST_ATTACK_3_INSTANT),
            new AttackStep("", 5, ACTION_ATTACK_2, 13, 5, 6.0D, 15.0F, 0.0F, 65,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 2, false, 0, StepSwitchTeleport.NONE)
    };
    private static final AttackStep[] COMBO_1_PHASE_3_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 21, 5, 8.0D, 30.0F, 1.0F,
                    COMBO_1_ATTACK_2_DELAY_TICKS, DEFAULT_SLIDE, COMBO_1_ATTACK_2_DELAY_TICKS),
            new AttackStep("", 5, ACTION_ATTACK_2, 20, 5, 6.0D, 15.0F, 1.0F, 1,
                    COMBO_1_ATTACK_2_SLIDE),
            new AttackStep("", 8, ACTION_ATTACK_3, 20, 5, 6.0D, 30.0F, 1.0F, 32,
                    DEFAULT_SLIDE, AttackGuardType.RED, 0, true, 0, StepSwitchTeleport.NONE),
            new AttackStep("", 5, ACTION_ATTACK_1_FAST, 24, 5, 6.0D, 15.0F, 1.0F, 1,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0,
                    StepSwitchTeleport.COMBO_1_POST_ATTACK_3_INSTANT),
            new AttackStep("", 5, ACTION_ATTACK_2, 13, 5, 6.0D, 15.0F, 0.0F,
                    COMBO_1_PHASE_3_DERIVED_END_TICK,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0, StepSwitchTeleport.NONE)
    };
    private static final AttackStep[] COMBO_2_PHASE_1_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 21, 5, 6.0D, 15.0F, 1.0F, 61,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0, StepSwitchTeleport.NONE,
                    true, Combo2LaserNetPattern.PHASE_1_SINGLE, 25),
            new AttackStep("", 5, ACTION_ATTACK_2, 40, 5, 6.0D, 15.0F, 0.0F, 66,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0,
                    StepSwitchTeleport.COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE, true,
                    Combo2LaserNetPattern.PHASE_1_SINGLE, 1)
    };
    private static final AttackStep[] COMBO_2_PHASE_2_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 21, 5, 6.0D, 15.0F, 1.0F, 61,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0, StepSwitchTeleport.NONE,
                    true, Combo2LaserNetPattern.PHASE_2_FIRST, 25),
            new AttackStep("", 5, ACTION_ATTACK_2, 40, 5, 6.0D, 15.0F, 1.0F, 66,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0,
                    StepSwitchTeleport.COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE, true,
                    Combo2LaserNetPattern.PHASE_2_SECOND, 33),
            new AttackStep("", 8, ACTION_ATTACK_3, 40, 5, 6.0D, 30.0F, 0.0F, 62,
                    DEFAULT_SLIDE, AttackGuardType.RED, 0, false, 0,
                    StepSwitchTeleport.COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE, true,
                    Combo2LaserNetPattern.PHASE_2_SECOND, 1)
    };
    private static final AttackStep[] COMBO_2_PHASE_3_STEPS = {
            new AttackStep(ACTION_ATTACK_1, -1, "", 21, 5, 6.0D, 15.0F, 1.0F, 61,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0, StepSwitchTeleport.NONE,
                    true, Combo2LaserNetPattern.PHASE_3_ROUND, 25),
            new AttackStep("", 5, ACTION_ATTACK_2, 40, 5, 6.0D, 15.0F, 1.0F, 66,
                    DEFAULT_SLIDE, AttackGuardType.YELLOW, 0, false, 0,
                    StepSwitchTeleport.COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE, true,
                    Combo2LaserNetPattern.PHASE_3_ROUND, 33),
            new AttackStep("", 8, ACTION_ATTACK_3, 40, 5, 6.0D, 30.0F, 0.0F, 62,
                    DEFAULT_SLIDE, AttackGuardType.RED, 0, false, 0,
                    StepSwitchTeleport.COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE, true,
                    Combo2LaserNetPattern.PHASE_3_ROUND, 1)
    };
    private static final AttackCard[] ATTACK_SEQUENCE = {
            AttackCard.COMBO_2,
            AttackCard.COMBO_1,
            AttackCard.COMBO_3,
            AttackCard.COMBO_4,
            AttackCard.COMBO_5
    };

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private AnimationController<DeniaEntity> bodyAnimationController;
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.starfantasy_bosses.denia"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private int posture = PHASE_1_POSTURE_MAX;
    private com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity dormantPortal;
    private com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity closingDormantPortal;
    private int postureStunTicks;
    private int postureGuardableAttackTick = Integer.MIN_VALUE;
    private int lastPostureGuardTick = Integer.MIN_VALUE;
    private int lastPostureHitTick = Integer.MIN_VALUE;
    private StrollMode strollMode = StrollMode.NONE;
    private int strollLockTicksRemaining;
    private int strollModeTicks;
    private int strollModeSwitchCount;
    private int strollPathRecalcTicks;
    private final List<Integer> strollIdleVoiceDeck = new ArrayList<>();
    private final List<Integer> strollCombatVoiceDeck = new ArrayList<>();
    private Vec3 antiGravityStrollDirection = Vec3.ZERO;
    private double antiGravityStrollY = Double.NaN;
    private StrollMode nextStrollMode = StrollMode.LINE;
    private int activeStepIndex = -1;
    private int activeStepWarningEndTick;
    private int activeStepRecoveryEndTick;
    private int activeStepBranchDecisionTick;
    private boolean activeStepHitDone;
    private boolean activeStepBranchDecisionPending;
    private boolean activeStepAnimationSwitched;
    private boolean activeStepSlideStarted;
    private AttackStep[] activeAttackSteps = ATTACK_1_STEPS;
    private String activeAttackKey = ATTACK_KEY_ATTACK_1_DEMO;
    private Vec3 slideStep = Vec3.ZERO;
    private int slideTicksRemaining;
    private boolean slideFaceTargetDuringMove;
    private Vec3 lockedAttackForward = Vec3.ZERO;
    private boolean hasLockedAttackForward;
    private int forcedPositionSyncTicks;
    private int instantTeleportClientSnapTicks;
    private final List<PendingComboGroundLaserWave> pendingComboGroundLaserWaves = new ArrayList<>();
    private final List<GroundRectangleWarningEntity> combo1Phase3ForkWarnings = new ArrayList<>();
    private final List<Vec3> combo1Phase3BlackHoleCenters = new ArrayList<>();
    private Vec3 pendingComboGroundLaserAnchor = Vec3.ZERO;
    private boolean pendingComboGroundLaserAnchorActive;
    private int combatPhase = 1;
    private int pendingPhaseTransition;
    private int attackSequenceIndex;
    private int combo2LaserRotationIndex;
    private boolean combo1Phase3DerivedActive;
    private int combo1Phase3DerivedStartTick;
    private Vec3 combo1Phase3ForkOrigin = Vec3.ZERO;
    private Vec3 combo1Phase3ForkForward = Vec3.ZERO;
    private boolean combo3Phase2Active;
    private int combo3Phase2StartTick;
    private boolean combo3Phase3Active;
    private int combo3Phase3StartTick;
    private int activePostureGuardCost = 1;
    private boolean combo3Active;
    private int combo3StartTick;
    private Vec3 combo3SlamCenter = Vec3.ZERO;
    private Vec3 combo3SlamApproachDirection = Vec3.ZERO;
    private boolean combo4Active;
    private int combo4StartTick;
    private int combo4Phase = 1;
    private Vec3 combo4WinkBlackHoleCenter = Vec3.ZERO;
    private Vec3 combo4SlamOrigin = Vec3.ZERO;
    private Vec3 combo4SlamCenter = Vec3.ZERO;
    private Vec3 combo4RollOrigin = Vec3.ZERO;
    private Vec3 combo4RollBackward = Vec3.ZERO;
    private final List<Vec3> combo4Phase3PhantomSlamCenters = new ArrayList<>();
    private final List<Vec3> combo4Phase3BlackHoleCenters = new ArrayList<>();
    private boolean combo5Active;
    private int combo5StartTick;
    private int combo5Phase = 1;
    private Vec3 combo5SlamOrigin = Vec3.ZERO;
    private Vec3 combo5SlamCenter = Vec3.ZERO;
    private final List<GroundRectangleWarningEntity> combo5ForkWarnings = new ArrayList<>();
    private Vec3 combo5ForkOrigin = Vec3.ZERO;
    private Vec3 combo5ForkForward = Vec3.ZERO;
    private boolean comboAngryActive;
    private int comboAngryStartTick;
    private Vec3 comboAngrySlamOrigin = Vec3.ZERO;
    private Vec3 comboAngrySlamCenter = Vec3.ZERO;
    private Vec3 comboAngryRollOrigin = Vec3.ZERO;
    private Vec3 comboAngryRollBackward = Vec3.ZERO;
    private final List<Vec3> comboAngrySideBlackHoleCenters = new ArrayList<>();
    private boolean comboEndActive;
    private int comboEndIterationStartTick;
    private int comboEndRepeatCount;
    private int comboEndPositionIndex = -1;
    private int[] comboEndLaneOrder = COMBO_END_LANE_PATTERNS[0].clone();
    private final Vec3[] comboEndLaneCenters = new Vec3[COMBO_END_LANE_COUNT];
    private final GroundRectangleWarningEntity[] comboEndLaneWarnings =
            new GroundRectangleWarningEntity[COMBO_END_LANE_COUNT];
    private final List<PendingComboEndBlackHoleWave> pendingComboEndBlackHoleWaves = new ArrayList<>();
    private boolean comboFinalArtActive;
    private int comboFinalArtStartTick;
    private int comboFinalArtCoreStartTick;
    private boolean comboFinalArtExecutionStarted;
    private boolean comboFinalArtExecutionResolved;
    private DeniaFinalArtEntity comboFinalArtEntity;
    private DeniaFinalArtCoreEntity comboFinalArtCore;
    private final Map<UUID, Mob> comboFinalArtRedirectedMobs = new HashMap<>();
    private DeniaBlackHoleEntity comboFinalArtExecutionBlackHole;
    private int comboFinalArtLastPullStartAge = -1;
    private int comboFinalArtLastArenaStrikeSpawnAge;
    private int comboFinalArtLastLaserHitSoundTick = Integer.MIN_VALUE;
    private final List<PendingFinalArtArenaStrike> pendingFinalArtArenaStrikes = new ArrayList<>();
    private final List<DeniaFinalArtLongHandEntity> comboFinalArtLongHands = new ArrayList<>();
    private final List<Integer> comboFinalArtPendingSecondLongHandTicks = new ArrayList<>();
    private boolean finalArtStunActive;
    private float finalArtStunDamageTaken;
    private boolean finalArtStunExitPending;
    private int finalArtStunInvulnerableTicks;
    private boolean comboScaleActive;
    private int comboScaleStartTick;
    private int comboScalePhaseStartTick;
    private int comboScaleRoundIndex;
    private int comboScaleDifference;
    private boolean comboScaleLargerLeft;
    private ComboScalePhase comboScalePhase = ComboScalePhase.NONE;
    private final List<Integer> comboScaleDifferencePool = new ArrayList<>();
    private final Map<UUID, ComboScaleSlideState> comboScaleSlideStates = new HashMap<>();
    private Vec3 comboScaleSlideDirection = Vec3.ZERO;
    private DeniaGoldenScaleEntity comboScaleEntity;
    private final List<GroundRectangleWarningEntity> comboScaleDangerWarnings = new ArrayList<>();
    private final List<Vec3> comboScaleDangerCenters = new ArrayList<>();
    private int longHandOverrideEndTick;
    private int nextAttackInstanceId;
    private int activeAttackInstanceId;
    private int attackRuntimeRevision;
    private int interruptedAttackInstanceId = Integer.MIN_VALUE;
    private Vec3 arenaHome = Vec3.ZERO;
    private boolean arenaHomeInitialized;
    private boolean altarSummonIntroActive;
    private boolean altarSummonWarningShown;
    private int altarSummonTicksRemaining;
    private BlockPos altarSummonPos = BlockPos.ZERO;
    private UUID altarSummonerUuid;
    private Vec3 openingSlamCenter = Vec3.ZERO;

    public DeniaEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.xpReward = DeniaConfig.deathExperience();
        this.healthProtection.enable();
    }

    @Override
    public CombatHealthProtection combatHealthProtection() {
        return this.healthProtection;
    }

    @Override
    public double combatDamageCap() {
        return DeniaConfig.damageCap();
    }

    @Override
    public int combatHitInvulnerabilityTicks() {
        return DeniaConfig.hitInvulnerabilityTicks();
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
        return !this.isArenaActive() || this.isInvulnerable() || this.altarSummonIntroActive || this.pendingPhaseTransition > 0
                || this.comboScaleActive || this.comboFinalArtActive || this.comboAngryActive
                || this.finalArtStunInvulnerableTicks > 0;
    }

    @Override
    public float absorbCombatHealthLoss(float loss) {
        if (this.finalArtStunActive && this.postureStunTicks > 0) {
            float remaining = Math.max(0.0F,
                    this.getMaxHealth() * COMBO_FINAL_ART_STUN_DAMAGE_RATIO - this.finalArtStunDamageTaken);
            return Math.min(loss, remaining);
        }
        return loss;
    }

    @Override
    public boolean handleCombatHealthLoss(float loss) {
        if (this.combatPhase < 4) {
            int targetPhase = this.combatPhase + 1;
            float threshold = Math.max(1.0F,
                    this.getMaxHealth() * (float) this.healthThresholdForPhase(targetPhase));
            if (this.getHealth() - loss <= threshold) {
                this.setScriptedHealth(Math.min(this.getHealth(), threshold));
                this.startCombatPhaseTransition(targetPhase, this.combatDamageSource);
                this.healthProtection.setInvulnerabilityTicks(this.combatHitInvulnerabilityTicks());
                return true;
            }
        }
        this.recordFinalArtStunDamage(loss);
        return false;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        DamageSource previousSource = this.combatDamageSource;
        this.combatDamageSource = source;
        boolean administrativeKill = this.bypassesDamageRules(source);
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
    }


    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DeniaConfig.bossHealth())
                .add(Attributes.ARMOR, DeniaConfig.armor())
                .add(Attributes.ARMOR_TOUGHNESS, DeniaConfig.armor())
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.14D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, COMBAT_FOLLOW_RANGE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override protected double getFollowDistance() {
                return COMBAT_FOLLOW_RANGE;
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override protected double getFollowDistance() {
                return COMBAT_FOLLOW_RANGE;
            }

            @Override protected void findTarget() {
                boolean fighting = isArenaActive() && canUseCombatTarget(DeniaEntity.this.getTarget());
                this.targetConditions.range(fighting ? COMBAT_FOLLOW_RANGE : ENGAGE_RANGE);
                super.findTarget();
            }
        });
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DEVOUR_DEATH, false);
        this.entityData.define(DATA_ACTIVE_ACTION, "");
        this.entityData.define(DATA_LONG_HAND_OVERRIDE, "");
        this.entityData.define(DATA_LONG_HAND_FIXED, false);
        this.entityData.define(DATA_LONG_HAND_FIXED_X, 0.0F);
        this.entityData.define(DATA_LONG_HAND_FIXED_Y, 0.0F);
        this.entityData.define(DATA_LONG_HAND_FIXED_Z, 0.0F);
        this.entityData.define(DATA_LONG_HAND_FIXED_YAW, 0.0F);
        this.entityData.define(DATA_LONG_HAND_FIXED_PITCH, 0.0F);
        this.entityData.define(DATA_LONG_HAND_FULL_SCALE, false);
        this.entityData.define(DATA_LONG_HAND_DOUBLE_SCALE, false);
        this.entityData.define(DATA_COMBO_5_RENDER_YAW, 0.0F);
        this.entityData.define(DATA_ARENA_ACTIVE, false);
        this.entityData.define(DATA_HOME_X, 0.0F);
        this.entityData.define(DATA_HOME_Y, 0.0F);
        this.entityData.define(DATA_HOME_Z, 0.0F);
        this.entityData.define(DATA_ALTAR_SUMMON_HIDDEN, false);
        this.entityData.define(DATA_COMBAT_START, 0L);
        this.entityData.define(DATA_HUD_POSTURE, PHASE_1_POSTURE_MAX);
        this.entityData.define(DATA_HUD_POSTURE_MAX, PHASE_1_POSTURE_MAX);
        this.entityData.define(DATA_HUD_POSTURE_VISIBLE, true);
        this.entityData.define(DATA_HUD_POSTURE_RATIO, 1.0F);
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double radius = RENDER_DISTANCE;
        return new AABB(
                this.getX() - radius,
                this.getY() - radius,
                this.getZ() - radius,
                this.getX() + radius,
                this.getY() + radius,
                this.getZ() + radius
        );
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
    public void setRemainingFireTicks(int remainingFireTicks) {
        super.setRemainingFireTicks(Math.min(remainingFireTicks, 0));
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnData, CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, dataTag);
        this.setArenaHome(this.position());
        this.applyConfiguredAttributes(true);
        this.combatPhase = 1;
        this.pendingPhaseTransition = 0;
        this.resetAttackSequence();
        this.posture = this.currentPostureMax();
        return result;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.bypassesDamageRules(source)) {
            return super.hurt(source, amount);
        }
        if (!this.isArenaActive()) {
            return false;
        }

        if (source != null && (source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL))) {
            return false;
        }

        if (!this.level().isClientSide && this.altarSummonIntroActive) {
            return false;
        }

        if (!this.level().isClientSide && (this.combatHealthLocked()
                || this.healthProtection.invulnerabilityTicks() > 0)) {
            return false;
        }

        if (!this.level().isClientSide && (this.comboScaleActive || this.comboFinalArtActive
                || this.comboAngryActive
                || this.finalArtStunInvulnerableTicks > 0)) {
            return false;
        }

        if (!this.level().isClientSide && amount > 0.0F && this.isStrolling()) {
            boolean outsideDamageRange = this.isStrollDamageSourceOutsideRange(source);
            Player playerAttacker = this.strollPlayerAttacker(source);
            if (playerAttacker != null && this.strollLockTicksRemaining <= 0) {
                this.setTarget(playerAttacker);
                this.startDeckAttack(playerAttacker);
            }
            if (outsideDamageRange) {
                return false;
            }
        }

        return super.hurt(source, amount);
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
        AttributeInstance followRange = this.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null && followRange.getBaseValue() == 48.0D) {
            followRange.setBaseValue(COMBAT_FOLLOW_RANGE);
        }
        this.clearFire();
        this.applyConfiguredAttributes(false);
        this.combatPhase = Mth.clamp(tag.getInt("DeniaCombatPhase"), 1, 4);
        this.pendingPhaseTransition = 0;
        this.attackSequenceIndex = Mth.clamp(
                tag.getInt("DeniaAttackSequenceIndex"), 0, ATTACK_SEQUENCE.length - 1);
        int postureMax = this.currentPostureMax();
        this.posture = Mth.clamp(tag.getInt("DeniaPosture"), 0, postureMax);
        if (this.posture <= 0) {
            this.posture = postureMax;
        }
        if (tag.contains("DeniaHomeX") && tag.contains("DeniaHomeY") && tag.contains("DeniaHomeZ")) {
            this.setArenaHome(new Vec3(
                    tag.getDouble("DeniaHomeX"),
                    tag.getDouble("DeniaHomeY"),
                    tag.getDouble("DeniaHomeZ")
            ));
        } else {
            this.setArenaHome(this.position());
        }
        this.resetCombatRuntime();
        this.readAltarSummonIntro(tag);
        this.entityData.set(DATA_DEVOUR_DEATH, tag.getBoolean("DeniaDevourDeath"));
        this.healthProtection.setInvulnerabilityTicks(tag.getInt("CombatHitInvulnerabilityTicks"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("CombatHitInvulnerabilityTicks", this.healthProtection.invulnerabilityTicks());
        super.addAdditionalSaveData(tag);
        if (this.isDevourDeath()) tag.putBoolean("DeniaDevourDeath", true);
        tag.putInt("DeniaCombatPhase", Mth.clamp(this.combatPhase, 1, 4));
        tag.putInt("DeniaAttackSequenceIndex",
                Mth.clamp(this.attackSequenceIndex, 0, ATTACK_SEQUENCE.length - 1));
        tag.putInt("DeniaPosture", Mth.clamp(this.posture, 0, this.currentPostureMax()));
        this.ensureArenaHome();
        tag.putDouble("DeniaHomeX", this.arenaHome.x);
        tag.putDouble("DeniaHomeY", this.arenaHome.y);
        tag.putDouble("DeniaHomeZ", this.arenaHome.z);
        if (this.altarSummonIntroActive) {
            tag.putBoolean("DeniaAltarSummonIntro", true);
            tag.putInt("DeniaAltarSummonTicks", this.altarSummonTicksRemaining);
            tag.putLong("DeniaAltarSummonPos", this.altarSummonPos.asLong());
            tag.putInt("DeniaOpeningSlamAge", OPENING_SLAM_END_TICK - this.altarSummonTicksRemaining);
            tag.putDouble("DeniaOpeningSlamX", this.openingSlamCenter.x);
            tag.putDouble("DeniaOpeningSlamY", this.openingSlamCenter.y);
            tag.putDouble("DeniaOpeningSlamZ", this.openingSlamCenter.z);
            if (this.altarSummonerUuid != null) {
                tag.putUUID("DeniaAltarSummoner", this.altarSummonerUuid);
            }
        }
    }

    @Override
    public void aiStep() {
        boolean lockAltarSummonAi = !this.level().isClientSide && this.altarSummonIntroActive;
        if (lockAltarSummonAi) {
            this.prepareAltarSummonIntroTick();
        }
        super.aiStep();
        if (this.level().isClientSide) {
            if (this.instantTeleportClientSnapTicks > 0) {
                this.instantTeleportClientSnapTicks--;
            }
            return;
        }

        this.tickForcedPositionSync();
        this.tickLongHandAnimationOverride();
        if (this.deathTime > 0 || this.getHealth() <= 0.0F) {
            return;
        }
        if (this.altarSummonIntroActive && this.tickAltarSummonIntro()) {
            return;
        }
        this.ensureArenaHome();
        this.tickArenaState();
        if (this.altarSummonIntroActive) {
            return;
        }
        if (!this.isArenaActive()) {
            this.enterDisengagedState();
            this.tickDormantPortal();
            this.updateBossBar();
            return;
        }
        if (this.tickCount % 20 == 0) {
            this.applyConfiguredAttributes(false);
        }
        this.updateBossBar();
        this.syncPostureHudPeriodically();
        this.tickPendingComboGroundLaser();
        if (this.postureStunTicks > 0) {
            this.tickPostureStun();
            return;
        }
        this.updateCombatBehavior();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot,
                       int interpolationSteps, boolean teleport) {
        if (this.level().isClientSide && this.instantTeleportClientSnapTicks > 0) {
            this.snapClientPosition(x, y, z, yRot, xRot);
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, interpolationSteps, teleport);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (this.level().isClientSide && DATA_ACTIVE_ACTION.equals(key)
                && ACTION_OPENING_SLAM.equals(this.getActiveActionName())
                && this.bodyAnimationController != null) {
            this.bodyAnimationController.forceAnimationReset();
        }
    }

    public void applyClientInstantTeleport(Vec3 destination) {
        if (!this.level().isClientSide || destination == null) {
            return;
        }
        this.instantTeleportClientSnapTicks = INSTANT_TELEPORT_CLIENT_SNAP_TICKS;
        this.snapClientPosition(destination.x, destination.y, destination.z,
                this.getYRot(), this.getXRot());
    }

    private void snapClientPosition(double x, double y, double z, float yRot, float xRot) {
        this.lerpSteps = 0;
        this.moveTo(x, y, z, yRot, xRot);
        this.setOldPosAndRot();
    }

    @Override
    public void die(DamageSource damageSource) {
        if (this.dead) return;
        if (!this.level().isClientSide) {
            ServerPlayer killer = damageSource.getEntity() instanceof ServerPlayer player ? player
                    : this.getKillCredit() instanceof ServerPlayer player ? player
                    : this.lastHurtByPlayer instanceof ServerPlayer player ? player : null;
            this.entityData.set(DATA_DEVOUR_DEATH, DeniaDevourEntity.start(this, killer));
            this.discardDormantPortals();
            if (this.postureStunTicks > 0) {
                this.stopDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_STUN.get());
            }
            this.playDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_DEATH.get());
            this.markActiveAttackInterrupted();
            this.setArenaActive(false);
            DeniaArenaMembership.clearOwnedPlayers(this);
            this.resetCombatRuntime();
            this.bossEvent.setVisible(false);
            PostureHudSync.hide(this, this.bossEvent, this.currentPostureMax());
            this.entityData.set(DATA_ACTIVE_ACTION, ACTION_DEATH);
            if (this.isDevourDeath()) {
                this.setNoGravity(true);
                this.setDeltaMovement(Vec3.ZERO);
            }
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        if (!this.level().isClientSide && this.deathTime >= DEATH_ANIMATION_TICKS) {
            this.playDeathExplosion();
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    public boolean isPlayingDeathAnimation() {
        return this.deathTime > 0 || (this.getHealth() <= 0.0F
                && ACTION_DEATH.equals(this.getActiveActionName()));
    }

    public boolean isDevourDeath() { return this.entityData.get(DATA_DEVOUR_DEATH); }

    public int getDeathAnimationTicks() {
        return this.deathTime;
    }

    public int getDeathAnimationDurationTicks() {
        return DEATH_ANIMATION_TICKS;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        StarFantasyBossNetwork.showDeniaBossBar(player, this.bossEvent.getId(), this);
        this.updateBossBar();
        this.bossEvent.addPlayer(player);
        if (this.altarSummonIntroActive) {
            this.bossEvent.setVisible(false);
            PostureHudSync.hide(this, this.bossEvent, this.currentPostureMax());
        } else {
            this.syncPostureHud();
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
        StarFantasyBossNetwork.hideDeniaBossBar(player, this.bossEvent.getId());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) {
            this.discardDormantPortals();
            this.setArenaActive(false);
            DeniaArenaMembership.clearOwnedPlayers(this);
            PostureHudSync.hide(this, this.bossEvent, this.currentPostureMax());
            this.bossEvent.removeAllPlayers();
        }
        super.remove(reason);
    }

    public void beginAltarSummonIntro(ServerPlayer summoner, BlockPos altarPos) {
        if (this.level().isClientSide || altarPos == null) {
            return;
        }
        this.altarSummonPos = altarPos.immutable();
        this.setArenaHome(Vec3.atBottomCenterOf(altarPos.above()));
        if (this.canUseCombatTarget(summoner) && !this.isInsideArena(summoner)) {
            this.teleportArenaTargetHome(summoner);
        }
        this.beginOpeningSlam(summoner, false);
    }

    private void beginOpeningSlam(LivingEntity target, boolean showDeparture) {
        if (this.level().isClientSide || this.altarSummonIntroActive) {
            return;
        }
        this.stopCombatRuntime(true);
        this.closeDormantPortal();
        if (showDeparture) {
            Vec3 departure = this.position();
            StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                    this, departure, departure, this.getBbHeight() * 0.5F);
        }
        this.altarSummonIntroActive = true;
        this.altarSummonWarningShown = false;
        this.altarSummonTicksRemaining = OPENING_SLAM_END_TICK;
        this.altarSummonerUuid = target == null ? null : target.getUUID();
        Vec3 targetPosition = target == null ? this.arenaHomePosition() : target.position();
        if (target != null) {
            double yaw = Math.toRadians(target.getYRot());
            targetPosition = targetPosition.add(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        }
        this.openingSlamCenter = this.groundedPositionNear(targetPosition, targetPosition.y + 8.0D);
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.setTarget(this.canUseCombatTarget(target) ? target : null);
        this.setArenaActive(this.canUseCombatTarget(target));
        if (this.isArenaActive()) {
            this.applyArenaMembership();
        }
        this.updateBossBar();
        this.syncPostureHud();
        this.prepareAltarSummonIntroTick();
        this.syncCombatPosition();
    }

    private void readAltarSummonIntro(CompoundTag tag) {
        if (!tag.getBoolean("DeniaAltarSummonIntro")) {
            this.altarSummonIntroActive = false;
            this.altarSummonWarningShown = false;
            this.altarSummonTicksRemaining = 0;
            this.altarSummonPos = BlockPos.ZERO;
            this.altarSummonerUuid = null;
            this.openingSlamCenter = Vec3.ZERO;
            this.entityData.set(DATA_ALTAR_SUMMON_HIDDEN, false);
            return;
        }
        this.altarSummonIntroActive = true;
        this.altarSummonWarningShown = false;
        int age = tag.contains("DeniaOpeningSlamAge")
                ? Mth.clamp(tag.getInt("DeniaOpeningSlamAge"), 0, OPENING_SLAM_END_TICK - 1) : 0;
        this.altarSummonTicksRemaining = OPENING_SLAM_END_TICK - age;
        this.altarSummonPos = tag.contains("DeniaAltarSummonPos")
                ? BlockPos.of(tag.getLong("DeniaAltarSummonPos")) : this.blockPosition().below();
        this.altarSummonerUuid = tag.hasUUID("DeniaAltarSummoner")
                ? tag.getUUID("DeniaAltarSummoner") : null;
        this.openingSlamCenter = tag.contains("DeniaOpeningSlamX")
                ? new Vec3(tag.getDouble("DeniaOpeningSlamX"), tag.getDouble("DeniaOpeningSlamY"),
                        tag.getDouble("DeniaOpeningSlamZ"))
                : Vec3.atBottomCenterOf(this.altarSummonPos.above());
        this.lockAttackForward(this.horizontalForward());
        this.bossEvent.setVisible(false);
        this.prepareAltarSummonIntroTick();
    }

    private static double openingSlamHeight(int age) {
        return age < OPENING_SLAM_DIVE_TICK ? OPENING_SLAM_HEIGHT : 0.0D;
    }

    private void prepareAltarSummonIntroTick() {
        int age = OPENING_SLAM_END_TICK - this.altarSummonTicksRemaining;
        boolean hidden = age < OPENING_SLAM_APPEAR_TICK;
        this.entityData.set(DATA_ALTAR_SUMMON_HIDDEN, hidden);
        this.setInvisible(hidden);
        this.setInvulnerable(true);
        super.setNoAi(true);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.getNavigation().stop();
        this.setAggressive(false);
        this.setDeltaMovement(Vec3.ZERO);
        Vec3 anchor = this.openingSlamCenter.add(0.0D, openingSlamHeight(age), 0.0D);
        this.moveTo(anchor.x, anchor.y, anchor.z, this.getYRot(), 0.0F);
        if (age < OPENING_SLAM_DIVE_TICK) {
            LivingEntity target = this.openingSlamTarget();
            if (target != null) {
                this.faceTarget(target);
                this.lockAttackFacing(target);
                if (this.isLongHandFixed()) {
                    this.entityData.set(DATA_LONG_HAND_FIXED_YAW, this.getYRot());
                }
            }
        }
        this.hasImpulse = true;
        this.entityData.set(DATA_ACTIVE_ACTION, hidden ? "" : ACTION_OPENING_SLAM);
    }

    private boolean tickAltarSummonIntro() {
        LivingEntity target = this.openingSlamTarget();
        if (target == null) {
            this.finishAltarSummonIntro();
            return true;
        }
        int age = OPENING_SLAM_END_TICK - this.altarSummonTicksRemaining;
        if (!this.altarSummonWarningShown) {
            if (age < OPENING_SLAM_HIT_TICK) {
                StarFantasyVfx.groundWarningCircleOwnedStatic(this,
                        this.openingSlamCenter,
                        OPENING_SLAM_HIT_TICK - age, OPENING_SLAM_RADIUS, WarningColor.RED);
            }
            this.altarSummonWarningShown = true;
        }
        this.setTarget(target);
        this.setArenaActive(true);
        if (this.tickCount % ARENA_MEMBERSHIP_CHECK_TICKS == 0) {
            this.applyArenaMembership();
        }
        this.constrainArenaPlayers();
        this.altarSummonTicksRemaining--;
        age++;
        if (age == OPENING_SLAM_DIVE_TICK) {
            this.teleportWithAfterimage(this.openingSlamCenter);
        }
        this.prepareAltarSummonIntroTick();
        if (age == OPENING_SLAM_APPEAR_TICK) {
            this.teleportInstantly(this.openingSlamCenter.add(0.0D, OPENING_SLAM_HEIGHT, 0.0D));
            this.updateBossBar();
            this.syncPostureHud();
        }
        if (age == OPENING_SLAM_LONG_HAND_TICK) {
            this.playFixedLongHandAnimationOverride("attack_3",
                    OPENING_SLAM_END_TICK - age,
                    this.openingSlamCenter.add(0.0D, OPENING_SLAM_HEIGHT, 0.0D),
                    this.getYRot(), COMBO_5_LONG_HAND_DOWNWARD_PITCH);
        }
        if (age == OPENING_SLAM_HIT_TICK && this.level() instanceof ServerLevel level) {
            this.showOpeningSlamClawEffect();
            StarFantasyVfx.slamShockwave(this, this.openingSlamCenter, OPENING_SLAM_RADIUS * 1.5D);
            DeniaSlamEchoEntity.spawn(this, this.openingSlamCenter, OPENING_SLAM_RADIUS);
            StarFantasyVfx.stomp(this, this.openingSlamCenter, 1.5F, 1.0F);
            this.damageOpeningSlamArea(level);
            this.clearActiveWarnings();
        }
        this.syncCombatPosition();
        if (age >= OPENING_SLAM_END_TICK) {
            this.finishAltarSummonIntro();
        }
        return true;
    }

    private LivingEntity openingSlamTarget() {
        if (this.altarSummonerUuid != null && this.level() instanceof ServerLevel level
                && level.getEntity(this.altarSummonerUuid) instanceof LivingEntity target
                && this.canUseCombatTarget(target)) {
            return target;
        }
        return null;
    }

    private void finishAltarSummonIntro() {
        LivingEntity target = this.openingSlamTarget();
        this.resetAltarSummonIntroState();
        this.setTarget(target);
        if (target != null) {
            this.setArenaActive(true);
            this.strollModeSwitchCount = 0;
            this.startStroll(target);
        } else {
            this.setArenaActive(false);
            this.enterDisengagedState();
            this.teleportSilently(this.arenaHomePosition());
        }
        this.updateBossBar();
        this.syncPostureHud();
        this.syncCombatPosition();
    }

    private void damageOpeningSlamArea(ServerLevel level) {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 center = this.openingSlamCenter;
        AABB area = new AABB(center.x - OPENING_SLAM_RADIUS, center.y - 0.25D,
                center.z - OPENING_SLAM_RADIUS, center.x + OPENING_SLAM_RADIUS,
                center.y + ATTACK_VERTICAL_HEIGHT, center.z + OPENING_SLAM_RADIUS);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            double dx = victim.getX() - center.x, dz = victim.getZ() - center.z;
            if (dx * dx + dz * dz > OPENING_SLAM_RADIUS * OPENING_SLAM_RADIUS) {
                continue;
            }
            DamageSource base = this.damageSources().mobAttack(this);
            DamageSource source = new DamageSource(base.typeHolder(), this, this, center);
            boolean hurt = this.hurtAttackTarget(victim, source, OPENING_SLAM_DAMAGE,
                    AttackGuardType.RED, false);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            if (hurt && !victim.isAlive() && victim instanceof ServerPlayer player) {
                this.awardKilledByDeniaAdvancement(player);
            }
            if (hurt && victim.isAlive()) {
                victim.setDeltaMovement(openingSlamPush(center, victim.position(), this.activeAttackForward()));
                victim.hurtMarked = true;
                victim.hasImpulse = true;
                if (victim instanceof ServerPlayer player) {
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
            }
        }
    }

    private void showOpeningSlamClawEffect() {
        Vec3 forward = this.activeAttackForward();
        Vec3 origin = this.position().add(0.0D, 1.9D, 0.0D).add(forward.scale(2.0D));
        StarFantasyBossNetwork.showDeniaClawSlash(this, origin, forward, 2, 1.0F);
        this.playClawSlashSound(2, CLAW_SOUND_VOLUME);
    }

    private static Vec3 openingSlamPush(Vec3 center, Vec3 position, Vec3 fallback) {
        Vec3 outward = new Vec3(position.x - center.x, 0.0D, position.z - center.z);
        if (outward.lengthSqr() < 1.0E-6D) {
            outward = new Vec3(fallback.x, 0.0D, fallback.z);
        }
        if (outward.lengthSqr() < 1.0E-6D) {
            outward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        return outward.normalize().scale(OPENING_SLAM_PUSH_SPEED).add(0.0D, OPENING_SLAM_PUSH_LIFT, 0.0D);
    }

    private void resetAltarSummonIntroState() {
        this.altarSummonIntroActive = false;
        this.altarSummonWarningShown = false;
        this.altarSummonTicksRemaining = 0;
        this.altarSummonPos = BlockPos.ZERO;
        this.altarSummonerUuid = null;
        this.openingSlamCenter = Vec3.ZERO;
        this.clearLongHandAnimationOverride();
        this.entityData.set(DATA_ALTAR_SUMMON_HIDDEN, false);
        super.setNoAi(false);
        this.noPhysics = false;
        this.setNoGravity(false);
        this.setInvulnerable(false);
        this.setInvisible(false);
        this.fallDistance = 0.0F;
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_ACTIVE_ACTION, "");
    }

    public boolean isAltarSummonHidden() {
        return this.entityData.get(DATA_ALTAR_SUMMON_HIDDEN);
    }

    public boolean isArenaActive() {
        return this.entityData.get(DATA_ARENA_ACTIVE);
    }

    public long combatStartTick() { return this.entityData.get(DATA_COMBAT_START); }
    public int hudPosture() { return this.entityData.get(DATA_HUD_POSTURE); }
    public int hudPostureMax() { return this.entityData.get(DATA_HUD_POSTURE_MAX); }
    public boolean hudPostureVisible() { return this.entityData.get(DATA_HUD_POSTURE_VISIBLE); }
    public float hudPostureRatio() { return this.entityData.get(DATA_HUD_POSTURE_RATIO); }

    public Vec3 arenaHomePosition() {
        return new Vec3(
                this.entityData.get(DATA_HOME_X),
                this.entityData.get(DATA_HOME_Y),
                this.entityData.get(DATA_HOME_Z)
        );
    }

    private void ensureArenaHome() {
        if (!this.arenaHomeInitialized) {
            this.setArenaHome(this.position());
        }
    }

    private void setArenaHome(Vec3 home) {
        this.arenaHome = home == null ? this.position() : home;
        this.arenaHomeInitialized = true;
        this.entityData.set(DATA_HOME_X, (float) this.arenaHome.x);
        this.entityData.set(DATA_HOME_Y, (float) this.arenaHome.y);
        this.entityData.set(DATA_HOME_Z, (float) this.arenaHome.z);
    }

    private void setArenaActive(boolean active) {
        if (this.entityData.get(DATA_ARENA_ACTIVE) == active) {
            return;
        }
        this.entityData.set(DATA_ARENA_ACTIVE, active);
        if (active) this.entityData.set(DATA_COMBAT_START, this.level().getGameTime());
        if (!active) {
            DeniaArenaMembership.clearOwnedPlayers(this);
        }
    }

    private void tickArenaState() {
        LivingEntity target = this.getTarget();
        boolean wasActive = this.isArenaActive();
        boolean active = this.canUseCombatTarget(target)
                && (wasActive || this.distanceToSqr(target) <= ENGAGE_RANGE * ENGAGE_RANGE);
        if (active && !wasActive && !this.isInsideArena(target)) {
            this.teleportArenaTargetHome(target);
        }
        this.setArenaActive(active);
        if (!active) {
            if (this.tickCount % ARENA_MEMBERSHIP_CHECK_TICKS == 0
                    && this.position().distanceToSqr(this.arenaHomePosition()) > HOME_RETURN_DISTANCE_SQR) {
                this.getNavigation().stop();
                this.teleportSilently(this.arenaHomePosition());
            }
            return;
        }

        if (!wasActive || this.tickCount % ARENA_MEMBERSHIP_CHECK_TICKS == 0) {
            this.applyArenaMembership();
        }
        this.constrainArenaPlayers();
        if (!wasActive) {
            this.beginOpeningSlam(target, false);
        }
    }

    private boolean isInsideArena(LivingEntity target) {
        if (target == null) {
            return false;
        }
        Vec3 home = this.arenaHomePosition();
        return Math.abs(target.getX() - home.x) <= ARENA_HALF_SIZE
                && Math.abs(target.getZ() - home.z) <= ARENA_HALF_SIZE;
    }

    boolean canAffectArenaEntity(LivingEntity target) {
        return this.canDamageWithAttack(target)
                && !(target instanceof DeniaFinalArtCoreEntity)
                && this.isInsideArena(target);
    }

    private List<LivingEntity> arenaLivingTargets() {
        Vec3 home = this.arenaHomePosition();
        AABB arena = new AABB(home.x - ARENA_HALF_SIZE, this.level().getMinBuildHeight(),
                home.z - ARENA_HALF_SIZE, home.x + ARENA_HALF_SIZE,
                this.level().getMaxBuildHeight(), home.z + ARENA_HALF_SIZE);
        return this.level().getEntitiesOfClass(LivingEntity.class, arena, this::canAffectArenaEntity);
    }

    private void teleportArenaTargetHome(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || target == null) {
            return;
        }

        Vec3 from = target.position();
        Vec3 home = this.arenaHomePosition();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                target, from, home, target.getBbHeight() * 0.5F);
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                0.9F + this.random.nextFloat() * 0.2F);
        if (target instanceof ServerPlayer player) {
            player.connection.teleport(home.x, home.y, home.z, player.getYRot(), player.getXRot());
        } else {
            target.teleportTo(home.x, home.y, home.z);
        }
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;
        target.hurtMarked = true;
        target.hasImpulse = true;
        level.playSound(null, home.x, home.y, home.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                1.0F + this.random.nextFloat() * 0.15F);
    }

    private void applyArenaMembership() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 home = this.arenaHomePosition();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
                continue;
            }
            if (Math.abs(player.getX() - home.x) <= ARENA_HALF_SIZE
                    && Math.abs(player.getZ() - home.z) <= ARENA_HALF_SIZE) {
                DeniaArenaMembership.apply(this, player);
            }
        }
    }

    private void constrainArenaPlayers() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.comboScaleActive && this.comboScalePhase == ComboScalePhase.SLIDING) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!DeniaArenaMembership.isOwnedBy(player, this)) {
                continue;
            }
            if (player.isCreative() || player.isSpectator()) {
                DeniaArenaMembership.clearFrom(player);
                continue;
            }
            if (player.isAlive() && DeniaArenaMembership.isCagedBy(player, this)) {
                this.constrainArenaPlayer(player);
            }
        }
    }

    private void constrainArenaPlayer(ServerPlayer player) {
        Vec3 home = this.arenaHomePosition();
        double safeHalfSize = Math.max(0.0D,
                ARENA_HALF_SIZE - player.getBbWidth() * 0.5D - ARENA_COLLISION_INSET);
        double offsetX = player.getX() - home.x;
        double offsetZ = player.getZ() - home.z;
        double clampedX = Mth.clamp(offsetX, -safeHalfSize, safeHalfSize);
        double clampedZ = Mth.clamp(offsetZ, -safeHalfSize, safeHalfSize);

        Vec3 velocity = player.getDeltaMovement();
        double velocityX = velocity.x;
        double velocityZ = velocity.z;
        if ((offsetX >= safeHalfSize && velocityX > 0.0D)
                || (offsetX <= -safeHalfSize && velocityX < 0.0D)) {
            velocityX = 0.0D;
        }
        if ((offsetZ >= safeHalfSize && velocityZ > 0.0D)
                || (offsetZ <= -safeHalfSize && velocityZ < 0.0D)) {
            velocityZ = 0.0D;
        }
        Vec3 correctedVelocity = new Vec3(velocityX, velocity.y, velocityZ);
        boolean outside = Math.abs(clampedX - offsetX) > 1.0E-6D
                || Math.abs(clampedZ - offsetZ) > 1.0E-6D;
        if (outside) {
            player.connection.teleport(home.x + clampedX, player.getY(), home.z + clampedZ,
                    player.getYRot(), player.getXRot());
        }
        if (outside || correctedVelocity.distanceToSqr(velocity) > 1.0E-10D) {
            player.setDeltaMovement(correctedVelocity);
            player.hurtMarked = true;
            player.hasImpulse = true;
        }
    }

    public float applyIncomingDamageReductions(DamageSource source, float amount) {
        if (this.level().isClientSide || amount <= 0.0F || this.bypassesDamageRules(source)) {
            return amount;
        }
        if (this.comboScaleActive || this.comboFinalArtActive) {
            return 0.0F;
        }
        if (source != null && source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            double reduction = Mth.clamp(DeniaConfig.magicDamageReduction(), 0.0D, 1.0D);
            amount = (float) (amount * (1.0D - reduction));
        }
        double fixedReduction = Mth.clamp(DeniaConfig.fixedDamageReduction(), 0.0D, 1.0D);
        amount = (float) (amount * (1.0D - fixedReduction));
        if (this.combatPhase >= 4) {
            amount = (float) (amount * (1.0D - PHASE_4_DAMAGE_REDUCTION));
        }
        if (this.postureStunTicks > 0) {
            return amount;
        }
        double multiplier = Mth.clamp(DeniaConfig.damageTakenMultiplier(), 0.0D, 1000.0D);
        return (float) (amount * multiplier);
    }

    public float clampFinalDamage(DamageSource source, float amount) {
        if (amount <= 0.0F || this.bypassesDamageRules(source)) {
            return amount;
        }

        if (this.combatHealthLocked() || this.healthProtection.invulnerabilityTicks() > 0) {
            return 0.0F;
        }

        double cap = DeniaConfig.damageCap();
        float clampedAmount = cap <= 0.0D
                ? amount
                : Math.min(amount, (float) Mth.clamp(cap, 0.0D, 100000.0D));
        if (this.finalArtStunActive && this.finalArtStunInvulnerableTicks <= 0
                && this.postureStunTicks > 0) {
            float threshold = this.getMaxHealth() * COMBO_FINAL_ART_STUN_DAMAGE_RATIO;
            float remaining = Math.max(0.0F, threshold - this.finalArtStunDamageTaken);
            clampedAmount = Math.min(clampedAmount, remaining);
        }
        return clampedAmount;
    }

    private boolean startCombatPhaseTransition(int targetPhase, DamageSource source) {
        int clampedTargetPhase = Mth.clamp(targetPhase, 2, 4);
        if (clampedTargetPhase <= this.combatPhase || this.pendingPhaseTransition > 0) {
            return false;
        }

        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target) && source != null
                && source.getEntity() instanceof LivingEntity attacker
                && this.canUseCombatTarget(attacker)) {
            target = attacker;
            this.setTarget(attacker);
        }
        if (!this.canUseCombatTarget(target)) {
            return false;
        }

        this.pendingPhaseTransition = clampedTargetPhase;
        this.resetPostureForPhaseTransition(clampedTargetPhase);
        if (clampedTargetPhase == 2) {
            this.startComboScale(target);
        } else if (clampedTargetPhase == 3) {
            this.startComboFinalArt(target);
        } else {
            this.startComboAngry(target);
        }
        boolean started = switch (clampedTargetPhase) {
            case 2 -> this.comboScaleActive;
            case 3 -> this.comboFinalArtActive;
            default -> this.comboAngryActive;
        };
        if (!started) {
            this.pendingPhaseTransition = 0;
            this.resetPostureToCurrentPhase();
        }
        return started;
    }

    private double healthThresholdForPhase(int phase) {
        if (phase >= 4) {
            return PHASE_4_HEALTH_THRESHOLD;
        }
        return phase >= 3 ? PHASE_3_HEALTH_THRESHOLD : PHASE_2_HEALTH_THRESHOLD;
    }

    private void recoverCombatPhaseFromHealing() {
        if (this.level().isClientSide || this.pendingPhaseTransition > 0 || this.combatPhase <= 1) {
            return;
        }

        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        float healthRatio = this.getHealth() / maxHealth;
        int healthPhase;
        if (healthRatio > PHASE_2_HEALTH_THRESHOLD) {
            healthPhase = 1;
        } else if (healthRatio > PHASE_3_HEALTH_THRESHOLD) {
            healthPhase = 2;
        } else if (healthRatio > PHASE_4_HEALTH_THRESHOLD) {
            healthPhase = 3;
        } else {
            healthPhase = 4;
        }
        if (healthPhase >= this.combatPhase) {
            return;
        }

        this.combatPhase = healthPhase;
        this.resetAttackSequence();
        this.resetPostureToCurrentPhase();
    }

    private boolean tryRestartHealthLockedPhaseTransition(LivingEntity target) {
        if (this.pendingPhaseTransition > 0 || this.combatPhase >= 4
                || !this.canUseCombatTarget(target)) {
            return false;
        }
        int targetPhase = this.combatPhase + 1;
        float thresholdHealth = this.getMaxHealth() * (float) this.healthThresholdForPhase(targetPhase);
        if (this.getHealth() > thresholdHealth + 1.0E-3F) {
            return false;
        }
        return this.startCombatPhaseTransition(targetPhase, null);
    }

    public void recordPosturePerfectGuard(ServerPlayer player) {
        if (this.level().isClientSide || player == null || this.comboScaleActive || this.comboFinalArtActive
                || this.comboAngryActive
                || this.isStrolling() || !this.canRewardPostureGuardNow()) {
            return;
        }
        this.reducePostureFromGuard(player, this.activePostureGuardCost);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        this.bodyAnimationController = new AnimationController<>(this, "body", 0, state -> {
            String activeAction = this.getActiveActionName();
            this.bodyAnimationController.setAnimationSpeed(
                    ACTION_ATTACK_1_SLOW_QUARTER.equals(activeAction)
                            ? 0.25D
                            : ACTION_AERIAL_CLEAVE_LOOP.equals(activeAction)
                            ? 2.0D
                            : ACTION_COMBO_3.equals(activeAction)
                            || ACTION_ATTACK_1_SLOW_HALF.equals(activeAction)
                            || ACTION_ATTACK_2_HALF.equals(activeAction)
                            || ACTION_OPENING_SLAM.equals(activeAction)
                            ? 0.5D
                            : 1.0D);
            if (!activeAction.isEmpty()) {
                state.setAnimation(this.animationForAction(activeAction));
            } else {
                state.setAnimation(state.isMoving() ? WALK : IDLE);
            }
            return PlayState.CONTINUE;
        });
        controllers.add(this.bodyAnimationController);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    private void updateCombatBehavior() {
        if (!this.hasActiveAttackRuntime()) {
            this.recoverCombatPhaseFromHealing();
        }
        if (this.comboFinalArtActive) {
            this.tickComboFinalArt();
            return;
        }
        if (this.comboScaleActive) {
            this.tickComboScale();
            return;
        }
        if (this.comboEndActive) {
            this.tickComboEnd();
            return;
        }
        if (this.comboAngryActive) {
            this.tickComboAngry();
            return;
        }
        if (this.combo5Active) {
            this.tickCombo5();
            return;
        }
        if (this.combo4Active) {
            this.tickCombo4();
            return;
        }
        if (this.combo3Phase2Active) {
            this.tickCombo3Phase2();
            return;
        }
        if (this.combo3Phase3Active) {
            this.tickCombo3Phase3();
            return;
        }
        if (this.combo3Active) {
            this.tickCombo3();
            return;
        }
        if (this.isAttackActive()) {
            this.tickActiveAttack();
            return;
        }

        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.enterDisengagedState();
            return;
        }

        if (this.tryRestartHealthLockedPhaseTransition(target)) {
            return;
        }

        if (this.combatPhase >= 4) {
            this.setAggressive(true);
            this.startComboEnd(target);
            return;
        }

        this.setAggressive(true);
        if (!this.isStrolling()) {
            this.startStroll(target);
            return;
        }

        this.tickStrollMovement(target);
    }

    private void startStroll(LivingEntity target) {
        this.clearAttackRuntime(true);
        this.getNavigation().stop();
        this.setAggressive(true);
        this.strollLockTicksRemaining = STROLL_LOCK_TICKS;
        this.beginStrollMode(this.nextStrollMode, target, true);
        if (this.currentComboPhase() >= 2) {
            this.playNextStrollCombatVoice();
        }
    }

    private void tickStrollMovement(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            return;
        }

        this.strollModeTicks++;
        if (this.strollLockTicksRemaining > 0) {
            this.strollLockTicksRemaining--;
        }

        if (this.strollLockTicksRemaining <= 0
                && this.strollModeTicks % STROLL_DISTANCE_CHECK_INTERVAL_TICKS == 0
                && this.isOutsideStrollAttackDistance(target)) {
            this.startDeckAttack(target);
            return;
        }

        if (this.strollModeTicks >= STROLL_MODE_DURATION_TICKS) {
            this.handleStrollModeTimeout(target);
            return;
        }

        switch (this.strollMode) {
            case LINE -> this.tickLineStroll(target);
            case ANTI_GRAVITY -> this.tickAntiGravityStroll(target);
            case REST -> this.tickRestStroll(target);
            default -> this.beginStrollMode(StrollMode.LINE, target, true);
        }
    }

    private void beginStrollMode(StrollMode mode, LivingEntity target, boolean teleport) {
        if (!this.canUseCombatTarget(target)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.clearAttackRuntime(true);
        this.strollMode = mode == StrollMode.NONE ? StrollMode.LINE : mode;
        this.strollModeTicks = 0;
        this.strollPathRecalcTicks = 0;
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(this.strollMode == StrollMode.ANTI_GRAVITY);
        if (teleport) {
            Vec3 destination = this.randomStrollTeleportDestination(target, this.strollMode);
            this.teleportInstantly(destination);
        }
        if (this.strollMode == StrollMode.ANTI_GRAVITY) {
            this.antiGravityStrollY = this.getY();
            this.antiGravityStrollDirection = this.initialAntiGravityStrollDirection(target);
            this.entityData.set(DATA_ACTIVE_ACTION, ACTION_WALK_REVERSE);
            this.faceMovementDirection(this.antiGravityStrollDirection);
        } else if (this.strollMode == StrollMode.REST) {
            this.antiGravityStrollY = Double.NaN;
            this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);
            this.faceTarget(target);
        } else {
            this.antiGravityStrollY = Double.NaN;
            this.entityData.set(DATA_ACTIVE_ACTION, ACTION_WALK);
            this.faceTarget(target);
        }
        this.syncCombatPosition();
        this.strollModeSwitchCount++;
        if (this.currentComboPhase() == 1 && this.strollModeSwitchCount % 2 == 0) {
            this.playNextStrollIdleVoice();
        }
    }

    private void tickLineStroll(LivingEntity target) {
        this.setNoGravity(false);
        this.faceTarget(target);
        if (this.strollPathRecalcTicks <= 0) {
            this.getNavigation().moveTo(target, STROLL_APPROACH_SPEED);
            this.strollPathRecalcTicks = STROLL_PATH_RECALC_TICKS;
        } else {
            this.strollPathRecalcTicks--;
        }
    }

    private void tickAntiGravityStroll(LivingEntity target) {
        this.getNavigation().stop();
        this.setNoGravity(true);
        if (this.antiGravityStrollDirection.lengthSqr() <= 1.0E-6D) {
            this.antiGravityStrollDirection = this.initialAntiGravityStrollDirection(target);
        }
        if (!Double.isFinite(this.antiGravityStrollY)) {
            this.antiGravityStrollY = this.getY();
        }
        Vec3 step = this.antiGravityStrollDirection.scale(ANTI_GRAVITY_STROLL_SPEED);
        Vec3 desired = new Vec3(this.getX() + step.x, this.antiGravityStrollY, this.getZ() + step.z);
        this.moveToAntiGravityStrollPosition(desired);
        this.spawnAntiGravityPlatformParticles();
    }

    private void tickRestStroll(LivingEntity target) {
        this.setNoGravity(false);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.faceTarget(target);
    }

    private void handleStrollModeTimeout(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            return;
        }

        StrollMode followingMode = this.followingStrollMode(this.strollMode);
        this.nextStrollMode = followingMode;
        if (this.currentComboPhase() >= 2) {
            this.startDeckAttack(target);
            return;
        }
        this.beginStrollMode(followingMode, target, true);
    }

    private boolean isOutsideStrollAttackDistance(LivingEntity target) {
        double distanceSqr = this.horizontalDistanceToSqr(target);
        return distanceSqr < STROLL_TOO_CLOSE_DISTANCE_SQR
                || distanceSqr > STROLL_TOO_FAR_DISTANCE_SQR;
    }

    private double horizontalDistanceToSqr(LivingEntity target) {
        double dx = this.getX() - target.getX();
        double dz = this.getZ() - target.getZ();
        return dx * dx + dz * dz;
    }

    private StrollMode followingStrollMode(StrollMode mode) {
        return switch (mode) {
            case LINE -> StrollMode.ANTI_GRAVITY;
            case ANTI_GRAVITY -> StrollMode.REST;
            case REST, NONE -> StrollMode.LINE;
        };
    }

    private void playNextStrollIdleVoice() {
        int card = this.drawVoiceCard(this.strollIdleVoiceDeck);
        SoundEvent sound = switch (card) {
            case 1 -> StarFantasyBossSoundRegistry.DENIA_VOICE_IDLE_2.get();
            case 2 -> StarFantasyBossSoundRegistry.DENIA_VOICE_IDLE_3.get();
            default -> StarFantasyBossSoundRegistry.DENIA_VOICE_IDLE_1.get();
        };
        this.playDeniaVoice(sound);
    }

    private void playNextStrollCombatVoice() {
        int card = this.drawVoiceCard(this.strollCombatVoiceDeck);
        SoundEvent sound = switch (card) {
            case 1 -> StarFantasyBossSoundRegistry.DENIA_VOICE_2.get();
            case 2 -> StarFantasyBossSoundRegistry.DENIA_VOICE_3.get();
            default -> StarFantasyBossSoundRegistry.DENIA_VOICE_1.get();
        };
        this.playDeniaVoice(sound);
    }

    private int drawVoiceCard(List<Integer> deck) {
        if (deck.isEmpty()) {
            deck.add(0);
            deck.add(1);
            deck.add(2);
        }
        return deck.remove(this.random.nextInt(deck.size()));
    }

    private void playDeniaVoice(SoundEvent sound) {
        if (!(this.level() instanceof ServerLevel level) || sound == null) {
            return;
        }
        boolean skillVoice = sound == StarFantasyBossSoundRegistry.DENIA_VOICE_SKILL_1.get()
                || sound == StarFantasyBossSoundRegistry.DENIA_VOICE_SKILL_2.get();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && (skillVoice || !player.isSpectator())
                    && player.distanceToSqr(this) <= DENIA_VOICE_RADIUS_SQR) {
                player.playNotifySound(sound, SoundSource.VOICE, 1.0F, 1.0F);
            }
        }
    }

    private void stopDeniaVoice(SoundEvent sound) {
        if (!(this.level() instanceof ServerLevel level) || sound == null) {
            return;
        }
        ClientboundStopSoundPacket packet =
                new ClientboundStopSoundPacket(sound.getLocation(), SoundSource.VOICE);
        for (ServerPlayer player : level.players()) {
            player.connection.send(packet);
        }
    }

    private void startAttack1(LivingEntity target) {
        this.startAttackSequence(target, ATTACK_1_STEPS, ATTACK_KEY_ATTACK_1_DEMO,
                false, TeleportStyle.NORMAL);
    }

    private void startCombo1(LivingEntity target) {
        this.startAttackSequence(target, this.combo1StepsForCurrentPhase(), ATTACK_KEY_COMBO_1,
                true, TeleportStyle.AFTERIMAGE);
    }

    private void startCombo2(LivingEntity target) {
        this.startAttackSequence(target, this.combo2StepsForCurrentPhase(), ATTACK_KEY_COMBO_2,
                true, TeleportStyle.INSTANT);
    }

    private void startCombo3Phase2(LivingEntity target) {
        if (!this.beginAdvancedCombo3(target, COMBO_3_PHASE_2_BLACK_HOLE_COLLAPSE_TICK,
                COMBO_3_PHASE_2_BLACK_HOLE_ACTIVE_TICKS)) {
            return;
        }
        this.combo3Phase2Active = true;
        this.combo3Phase2StartTick = this.tickCount;
    }

    private void startCombo3Phase3(LivingEntity target) {
        if (!this.beginAdvancedCombo3(target, COMBO_3_PHASE_3_BLACK_HOLE_COLLAPSE_TICK,
                COMBO_3_PHASE_3_BLACK_HOLE_ACTIVE_TICKS)) {
            return;
        }
        this.combo3Phase3Active = true;
        this.combo3Phase3StartTick = this.tickCount;
    }

    private boolean beginAdvancedCombo3(LivingEntity target, int blackHoleCollapseTick,
                                        int blackHoleActiveTicks) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel level)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return false;
        }

        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = ATTACK_KEY_COMBO_3;
        this.teleportWithAfterimage(this.combo3OpeningLateralDestination(target));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_COMBO_3);

        Vec3 forward = this.horizontalForward();
        Vec3 blackHolePosition = this.position()
                .add(forward.scale(COMBO_3_BLACK_HOLE_FORWARD_OFFSET))
                .add(0.0D, COMBO_3_BLACK_HOLE_Y_OFFSET, 0.0D);
        DeniaBlackHoleEntity.spawnCharging(level, this, target, blackHolePosition,
                blackHoleCollapseTick, blackHoleActiveTicks);
        this.syncCombatPosition();
        return true;
    }

    private void tickCombo3Phase2() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        int age = this.tickCount - this.combo3Phase2StartTick;
        this.maintainAdvancedCombo3Position(target, age, COMBO_3_PHASE_2_SLAM_DIVE_TICK);
        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        }
        switch (age) {
            case COMBO_3_ADVANCED_BLADE_1_TICK - COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS ->
                    this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            case COMBO_3_ADVANCED_OPENING_END_TICK -> this.startAdvancedCombo3AerialVolley(target);
            case COMBO_3_ADVANCED_BLADE_1_TICK ->
                    this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_1_BLADE_ANGLE, true);
            case COMBO_3_ADVANCED_BLADE_2_TICK - COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS ->
                    this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            case COMBO_3_ADVANCED_ATTACK_2_START_TICK ->
                    this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
            case COMBO_3_ADVANCED_BLADE_2_TICK -> {
                this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_2_BLADE_ANGLE, true);
                this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            }
            case COMBO_3_PHASE_2_BLADE_3_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_FAST);
                this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_1_BLADE_ANGLE, true);
            }
            case COMBO_3_PHASE_2_BLADE_4_TICK - COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS ->
                    this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            case COMBO_3_PHASE_2_BLADE_4_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
                this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_2_BLADE_ANGLE, true);
            }
            case COMBO_3_PHASE_2_SLAM_WARNING_START_TICK -> this.startCombo3SlamWarning(target);
            case COMBO_3_PHASE_2_SLAM_AERIAL_TICK -> this.startCombo3SlamAerialInPlace(target);
            case COMBO_3_PHASE_2_SLAM_DIVE_TICK -> this.startCombo3SlamDive(target);
            case COMBO_3_PHASE_2_SLAM_HIT_TICK -> {
                this.performCombo3SlamHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                this.startCombo3CommonWarning(AttackGuardType.RED);
            }
            case COMBO_3_PHASE_2_ATTACK_3_START_TICK ->
                    this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_3);
            case COMBO_3_PHASE_2_ATTACK_3_SLIDE_START_TICK ->
                    this.startSlideChase(target, DEFAULT_SLIDE);
            case COMBO_3_PHASE_2_ATTACK_3_HIT_TICK -> {
                this.performCombo3CommonHit(30.0F, AttackGuardType.RED);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_3_PHASE_2_BLACK_HOLE_EXPLOSION_TICK ->
                    this.spawnIllusionAssist(target);
            default -> {
            }
        }

        if (age >= COMBO_3_PHASE_2_END_TICK) {
            this.finishAttack();
        }
    }

    private void tickCombo3Phase3() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        int age = this.tickCount - this.combo3Phase3StartTick;
        this.maintainAdvancedCombo3Position(target, age, COMBO_3_PHASE_3_SLAM_DIVE_TICK);
        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        } else if (age > COMBO_3_PHASE_3_ROLL_BACK_START_TICK
                && age < COMBO_3_PHASE_3_BARRAGE_START_TICK) {
            this.tickCombo4RollBack(age - COMBO_3_PHASE_3_ROLL_BACK_START_TICK);
        } else if (age >= COMBO_3_PHASE_3_BARRAGE_START_TICK
                && age < COMBO_3_PHASE_3_FINISHER_START_TICK) {
            this.setDeltaMovement(Vec3.ZERO);
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }

        switch (age) {
            case COMBO_3_ADVANCED_BLADE_1_TICK - COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS ->
                    this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            case COMBO_3_ADVANCED_OPENING_END_TICK -> this.startAdvancedCombo3AerialVolley(target);
            case COMBO_3_ADVANCED_BLADE_1_TICK ->
                    this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_1_BLADE_ANGLE, true);
            case COMBO_3_ADVANCED_BLADE_2_TICK - COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS ->
                    this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            case COMBO_3_ADVANCED_ATTACK_2_START_TICK ->
                    this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
            case COMBO_3_ADVANCED_BLADE_2_TICK -> {
                this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_2_BLADE_ANGLE, true);
                this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            }
            case COMBO_3_PHASE_3_BLADE_3_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_FAST);
                this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_1_BLADE_ANGLE, true);
            }
            case COMBO_3_PHASE_3_BLADE_4_TICK - COMBO_3_ADVANCED_BLADE_WARNING_LEAD_TICKS ->
                    this.spawnCombo3BladeWarning(AttackGuardType.YELLOW);
            case COMBO_3_PHASE_3_BLADE_4_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
                this.fireCombo3Blade(target, COMBO_3_ADVANCED_ATTACK_2_BLADE_ANGLE, true);
            }
            case COMBO_3_PHASE_3_SLAM_WARNING_START_TICK -> this.startCombo3SlamWarning(target);
            case COMBO_3_PHASE_3_SLAM_AERIAL_TICK -> this.startCombo3SlamAerialInPlace(target);
            case COMBO_3_PHASE_3_SLAM_DIVE_TICK -> this.startCombo3SlamDive(target);
            case COMBO_3_PHASE_3_SLAM_HIT_TICK -> {
                this.performCombo3SlamHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                this.startCombo3CommonWarning(AttackGuardType.RED);
            }
            case COMBO_3_PHASE_3_LONG_HAND_START_TICK -> this.startCombo3Phase3FinalLongHand();
            case COMBO_3_PHASE_3_ROLL_BACK_START_TICK -> {
                this.startCombo4RollBack(target);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                this.tickCombo4RollBack(0);
            }
            case COMBO_3_PHASE_3_BARRAGE_START_TICK -> this.startCombo3Phase3Barrage(target);
            case COMBO_3_PHASE_3_FINISHER_WARNING_START_TICK ->
                    this.startCombo3Phase3FinisherWarning();
            case COMBO_3_PHASE_3_FINISHER_START_TICK -> this.startCombo3Phase3Finisher(target);
            case COMBO_3_PHASE_3_FINISHER_SLIDE_START_TICK ->
                    this.startSlideChase(target, DEFAULT_SLIDE);
            case COMBO_3_PHASE_3_FINISHER_HIT_TICK -> {
                this.performCombo3Phase3FinisherHit(target);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            default -> {
            }
        }

        if (age >= COMBO_3_PHASE_3_END_TICK) {
            this.finishAttack();
        }
    }

    private void maintainAdvancedCombo3Position(LivingEntity target, int age, int aerialEndTick) {
        this.getNavigation().stop();
        if (age < COMBO_3_ADVANCED_OPENING_END_TICK) {
            this.setDeltaMovement(Vec3.ZERO);
            this.faceTarget(target);
            this.lockAttackFacing(target);
        } else if (age < aerialEndTick) {
            this.setNoGravity(true);
            this.fallDistance = 0.0F;
            this.setDeltaMovement(Vec3.ZERO);
            this.setFacingDirection(this.activeAttackForward());
        }
    }

    private void startAdvancedCombo3AerialVolley(LivingEntity target) {
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.teleportWithAfterimage(this.destinationThroughTargetAerial(target,
                COMBO_3_ADVANCED_AERIAL_THROUGH_DISTANCE, COMBO_3_ADVANCED_AERIAL_HEIGHT));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_FAST);
        this.syncCombatPosition();
    }

    private void spawnCombo3BladeWarning(AttackGuardType guardType) {
        this.spawnAttackWarningRing(guardType, COMBO_3_ADVANCED_BLADE_WARNING_TICKS);
    }

    private void fireCombo3Blade(LivingEntity target, float slashAngleDegrees,
                                 boolean postureGuardable) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }
        this.showClawSlashEffect(CLAW_PROJECTILE_SOUND_VOLUME);
        Vec3 origin = this.position().add(0.0D, 1.55D, 0.0D)
                .add(this.activeAttackForward().scale(0.85D));
        DeniaArcBladeEntity.spawn(level, this, origin, target, slashAngleDegrees, postureGuardable);
    }

    private void startCombo3Phase3FinisherWarning() {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(AttackGuardType.RED,
                COMBO_3_PHASE_3_FINISHER_WARNING_TICKS, 2.0D);
    }

    private void startCombo3Phase3FinalLongHand() {
        this.playFixedLongHandAnimationOverride(
                "attack_3",
                COMBO_3_PHASE_3_BARRAGE_START_TICK - COMBO_3_PHASE_3_LONG_HAND_START_TICK,
                this.position(),
                this.getYRot());
    }

    private void startCombo3Phase3Barrage(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 teleportOrigin = this.position();
        Vec3 forward = new Vec3(
                target.getX() - teleportOrigin.x, 0.0D, target.getZ() - teleportOrigin.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.horizontalForward();
        }
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 projectileOrigin = teleportOrigin.add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        for (int i = 0; i < COMBO_3_PHASE_3_PROJECTILE_COUNT; i++) {
            Vec3 initialDirection = rotateHorizontal(forward, 45.0D + i * 90.0D);
            int launchTick = COMBO_3_PHASE_3_PROJECTILE_DRIFT_TICKS
                    + COMBO_3_PHASE_3_PROJECTILE_PAUSE_TICKS
                    + i * COMBO_3_PHASE_3_PROJECTILE_INTERVAL_TICKS;
            DeniaMiniBlackHoleProjectileEntity.spawnStaged(
                    level, this, projectileOrigin, initialDirection, launchTick);
        }
        this.playSwordShotSound(projectileOrigin);

        Vec3 teleportDirection = rotateHorizontal(forward, 90.0D);
        Vec3 destination = this.groundedPositionNear(
                target.position().add(
                        teleportDirection.scale(COMBO_3_PHASE_3_SIDE_TELEPORT_DISTANCE)),
                target.getY() + 8.0D);
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.teleportInstantly(destination);
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);
        this.syncCombatPosition();
    }

    private void startCombo3Phase3Finisher(LivingEntity target) {
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.teleportInstantly(this.destinationInFrontOfTargetFacing(
                target, COMBO_3_PHASE_3_FINISHER_FRONT_DISTANCE));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_3);
        this.syncCombatPosition();
    }

    private void performCombo3Phase3FinisherHit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        this.performCombo3CommonHit(COMBO_3_PHASE_3_FINISHER_DAMAGE, AttackGuardType.RED);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.spawnIllusionAssist(target);
    }

    private void startCombo3(LivingEntity target) {
        int phase = this.currentComboPhase();
        if (phase >= 3) {
            this.startCombo3Phase3(target);
            return;
        }
        if (phase == 2) {
            this.startCombo3Phase2(target);
            return;
        }
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel level)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = ATTACK_KEY_COMBO_3;
        this.teleportWithAfterimage(this.combo3OpeningLateralDestination(target));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_COMBO_3);
        this.combo3Active = true;
        this.combo3StartTick = this.tickCount;
        this.combo3SlamCenter = Vec3.ZERO;
        this.combo3SlamApproachDirection = Vec3.ZERO;

        Vec3 forward = this.horizontalForward();
        Vec3 blackHolePosition = this.position()
                .add(forward.scale(COMBO_3_BLACK_HOLE_FORWARD_OFFSET))
                .add(0.0D, COMBO_3_BLACK_HOLE_Y_OFFSET, 0.0D);
        DeniaBlackHoleEntity.spawnCharging(level, this, target, blackHolePosition,
                COMBO_3_PHASE_1_BLACK_HOLE_COLLAPSE_TICK,
                COMBO_3_PHASE_1_BLACK_HOLE_ACTIVE_TICKS);
        this.syncCombatPosition();
    }

    private void startCombo4(LivingEntity target) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = ATTACK_KEY_COMBO_4;
        this.combo4Active = true;
        this.combo4StartTick = this.tickCount;
        this.combo4Phase = this.currentComboPhase();
        this.combo4WinkBlackHoleCenter = Vec3.ZERO;
        this.combo4Phase3PhantomSlamCenters.clear();
        this.combo4Phase3BlackHoleCenters.clear();
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.onGround()) {
            Vec3 groundPosition = this.groundedPositionNear(this.position(), this.getY() + 8.0D);
            this.teleportInstantly(groundPosition);
        }
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_WINK);

        this.spawnCombo4OpeningIllusions(target);
        this.syncCombatPosition();
    }

    private void startCombo5(LivingEntity target) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = ATTACK_KEY_COMBO_5;
        this.combo5Active = true;
        this.combo5StartTick = this.tickCount;
        this.combo5Phase = this.currentComboPhase();
        this.combo5SlamOrigin = Vec3.ZERO;
        this.combo5SlamCenter = Vec3.ZERO;
        this.combo5ForkOrigin = Vec3.ZERO;
        this.combo5ForkForward = Vec3.ZERO;
        this.clearCombo5ForkWarnings();
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.teleportInstantly(this.combo5OpeningDestination(target));
        this.updateCombo5OpeningFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_HOLD_MAINHAND_BOW);
        StarFantasyVfx.purpleWarningRing(
                this,
                COMBO_5_SPACE_CUT_WARNING_TICKS,
                this.attackWarningRingRadius() * 2.0D,
                this.attackWarningRingHeight());
        this.syncCombatPosition();
    }

    private void tickCombo5() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        int age = this.tickCount - this.combo5StartTick;
        if (age <= COMBO_5_SPACE_CUT_HIT_TICK) {
            this.updateCombo5OpeningFacing(target);
            this.syncCombatPosition();
        } else if (this.combo5Phase < 3 || age < COMBO_5_PHASE_3_FORK_START_TICK) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }

        switch (age) {
            case COMBO_5_SPACE_CUT_HIT_TICK -> {
                this.performCombo5SpaceCut();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_5_WINK_START_TICK -> this.startCombo5Wink(target);
            case COMBO_5_LEFT_PROJECTILE_TICK -> this.spawnCombo5ProjectileWave(target, -90.0D);
            case COMBO_5_RIGHT_PROJECTILE_TICK -> this.spawnCombo5ProjectileWave(target, 90.0D);
            case COMBO_5_FIRST_SLASH_START_TICK -> this.startCombo5FirstSlash(target);
            case COMBO_5_FIRST_SLIDE_START_TICK -> this.startSlideChase(target, DEFAULT_SLIDE);
            case COMBO_5_FIRST_HIT_TICK -> {
                this.performCombo5YellowHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_5_SECOND_WARNING_START_TICK ->
                    this.startCombo5YellowWarning(COMBO_5_SECOND_WARNING_TICKS);
            case COMBO_5_ATTACK_2_START_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
                this.startSlideChase(target, DEFAULT_SLIDE);
                this.syncCombatPosition();
            }
            case COMBO_5_SECOND_HIT_TICK -> {
                this.performCombo5YellowHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_5_SLAM_WARNING_START_TICK -> this.startCombo5Slam(target);
            case COMBO_5_LONG_HAND_START_TICK -> this.startCombo5SlamLongHand();
            case COMBO_5_AERIAL_CLEAVE_LOOP_START_TICK -> this.startCombo5AerialCleaveLoop(target);
            case COMBO_5_SLAM_HIT_TICK -> {
                this.performCombo5SlamHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_5_PHASE_2_ATTACK_3_START_TICK -> {
                if (this.combo5Phase >= 2) {
                    this.startCombo5Phase2Attack3(target);
                }
            }
            case COMBO_5_PHASE_2_ATTACK_3_SLIDE_START_TICK -> {
                if (this.combo5Phase >= 2) {
                    this.startSlideChase(target, DEFAULT_SLIDE);
                }
            }
            case COMBO_5_PHASE_2_ATTACK_3_HIT_TICK -> {
                if (this.combo5Phase >= 2) {
                    this.performCombo5Phase2Attack3Hit(target);
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
            }
            case COMBO_5_ATTACK_3_FOLLOW_UP_TICK -> {
                if (this.combo5Phase >= 3) {
                    this.startCombo5Phase3ForkLaser(target);
                } else if (this.combo5Phase == 2) {
                    this.spawnIllusionAssist(target);
                }
            }
            case COMBO_5_PHASE_3_FORK_HIT_TICK -> {
                if (this.combo5Phase >= 3) {
                    this.performCombo5Phase3ForkLaserHit(target);
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
            }
            default -> {
            }
        }

        if (!this.combo5Active || this.postureStunTicks > 0) {
            return;
        }
        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        } else if (age >= COMBO_5_SLAM_WARNING_START_TICK
                && age < COMBO_5_SLAM_WARNING_START_TICK + COMBO_5_ASCENT_MOVE_TICKS) {
            this.tickCombo5Ascent(age - COMBO_5_SLAM_WARNING_START_TICK);
        }
        if (this.combo5Phase < 2 && age >= COMBO_5_END_TICK) {
            this.finishAttack();
        } else if (this.combo5Phase == 2 && age >= COMBO_5_PHASE_2_END_TICK) {
            this.finishAttack();
        } else if (this.combo5Phase >= 3 && age >= COMBO_5_PHASE_3_END_TICK) {
            this.finishAttack();
        }
    }

    private Vec3 combo5OpeningDestination(LivingEntity target) {
        Vec3 bossToTarget = new Vec3(
                target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (bossToTarget.lengthSqr() <= 1.0E-6D) {
            bossToTarget = this.horizontalForward();
        }
        Vec3 left = rotateHorizontal(bossToTarget.normalize(), -90.0D);
        Vec3 desired = target.position().add(left.scale(COMBO_5_OPENING_SIDE_DISTANCE));
        return this.groundedPositionNear(desired, Math.max(target.getY(), this.getY()) + 8.0D);
    }

    private void updateCombo5OpeningFacing(LivingEntity target) {
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_COMBO_5_RENDER_YAW, this.getYRot());
    }

    private void performCombo5SpaceCut() {
        int runtimeRevision = this.attackRuntimeRevision;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 forward = this.activeAttackForward();
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.horizontalForward();
        }
        forward = forward.normalize();
        this.damageCombo5SpaceCutRectangle(forward);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        Vec3 desiredCenter = this.position().add(forward.scale(COMBO_5_SPACE_CUT_FORWARD_OFFSET));
        Vec3 groundCenter = this.groundedPositionNear(desiredCenter, this.getY() + 8.0D);
        DeniaSpaceRiftEntity.spawn(level, groundCenter, this.yawFromHorizontalDirection(forward));
        level.playSound(null, groundCenter.x, groundCenter.y + DeniaSpaceRiftEntity.CENTER_HEIGHT,
                groundCenter.z, StarFantasyBossSoundRegistry.DENIA_ATTACK_CLAW.get(),
                SoundSource.HOSTILE, 2.0F, 1.0F);
        this.clearActiveWarnings();
    }

    private void damageCombo5SpaceCutRectangle(Vec3 forward) {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x);
        Vec3 origin = this.position();
        double halfWidth = COMBO_5_SPACE_CUT_WIDTH * 0.5D;
        double halfHeight = COMBO_5_SPACE_CUT_HEIGHT * 0.5D;
        AABB searchArea = new AABB(
                origin.x - COMBO_5_SPACE_CUT_WIDTH,
                origin.y - halfHeight,
                origin.z - COMBO_5_SPACE_CUT_WIDTH,
                origin.x + COMBO_5_SPACE_CUT_WIDTH,
                origin.y + halfHeight,
                origin.z + COMBO_5_SPACE_CUT_WIDTH).inflate(COMBO_5_SPACE_CUT_LENGTH);
        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, searchArea, this::canDamageWithAttack)) {
            AABB bounds = entity.getBoundingBox();
            Vec3 center = bounds.getCenter();
            Vec3 offset = center.subtract(origin);
            double halfX = bounds.getXsize() * 0.5D;
            double halfZ = bounds.getZsize() * 0.5D;
            double forwardRadius = Math.abs(forward.x) * halfX + Math.abs(forward.z) * halfZ;
            double forwardCenter = forward.dot(new Vec3(offset.x, 0.0D, offset.z));
            if (forwardCenter + forwardRadius < 0.0D
                    || forwardCenter - forwardRadius > COMBO_5_SPACE_CUT_LENGTH) {
                continue;
            }
            double rightRadius = Math.abs(right.x) * halfX + Math.abs(right.z) * halfZ;
            double rightCenter = right.dot(new Vec3(offset.x, 0.0D, offset.z));
            if (Math.abs(rightCenter) - rightRadius > halfWidth
                    || bounds.maxY < origin.y - halfHeight
                    || bounds.minY > origin.y + halfHeight) {
                continue;
            }
            entity.invulnerableTime = 0;
            this.hurtTargetAndStackBrokenHeart(entity, this.damageSources().fellOutOfWorld(),
                    this.scaledDamage(COMBO_5_SPACE_CUT_DAMAGE));
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private void startCombo5Wink(LivingEntity target) {
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.teleportWithAfterimage(this.destinationInFrontOfTargetFacing(
                target, COMBO_5_WINK_FRONT_DISTANCE));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_WINK);
        this.syncCombatPosition();
    }

    private void spawnCombo5ProjectileWave(LivingEntity target, double sideAngleDegrees) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }
        Vec3 towardTarget = this.horizontalDirectionTo(target);
        if (towardTarget.lengthSqr() <= 1.0E-6D) {
            towardTarget = this.activeAttackForward();
        }
        Vec3 horizontalOutward = rotateHorizontal(towardTarget.normalize(), sideAngleDegrees);
        double[] elevations = this.combo5Phase >= 3
                ? new double[]{80.0D, 0.0D, 40.0D}
                : this.combo5Phase == 2
                ? new double[]{80.0D, 0.0D}
                : new double[]{80.0D};
        Vec3 bodyCenter = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        for (double elevation : elevations) {
            double radians = Math.toRadians(elevation);
            Vec3 initialDirection = horizontalOutward.scale(Math.cos(radians))
                    .add(0.0D, Math.sin(radians), 0.0D).normalize();
            Vec3 spawnPosition = bodyCenter.add(
                    initialDirection.scale(COMBO_5_PROJECTILE_SPAWN_DISTANCE));
            double endpointAngle = this.random.nextDouble() * Math.PI * 2.0D;
            double endpointDistance = Mth.lerp(
                    this.random.nextDouble(),
                    COMBO_5_PROJECTILE_ENDPOINT_MIN_OFFSET,
                    COMBO_5_PROJECTILE_ENDPOINT_MAX_OFFSET);
            Vec3 endpointOffset = new Vec3(
                    Math.cos(endpointAngle) * endpointDistance,
                    0.0D,
                    Math.sin(endpointAngle) * endpointDistance);
            Vec3 targetGround = this.groundedPositionNear(target.position(), target.getY() + 8.0D);
            Vec3 endpoint = targetGround.add(endpointOffset).add(0.0D, 0.8D, 0.0D);
            Vec3 warningCenter = targetGround.add(endpointOffset);
            DeniaMiniBlackHoleProjectileEntity.spawn(
                    level, this, spawnPosition, initialDirection, endpoint, warningCenter);
        }
        this.playSwordShotSound(bodyCenter);
    }

    private void startCombo5FirstSlash(LivingEntity target) {
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.teleportInstantly(this.destinationInFrontOfTargetFacing(
                target, COMBO_5_MELEE_FRONT_DISTANCE));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1);
        this.startCombo5YellowWarning(COMBO_5_FIRST_WARNING_TICKS);
        this.syncCombatPosition();
    }

    private void startCombo5YellowWarning(int warningTicks) {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(AttackGuardType.YELLOW, warningTicks);
    }

    private void performCombo5YellowHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showClawSlashEffect();
        this.damageForwardSector(
                COMBO_5_SLASH_RADIUS, COMBO_5_SLASH_DAMAGE, AttackGuardType.YELLOW, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
    }

    private void startCombo5Slam(LivingEntity target) {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_5_SLAM_WARNING_TICKS);
        this.combo5SlamCenter = this.groundedPositionNear(
                target.position(), Math.max(target.getY(), this.getY()) + 8.0D);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this,
                this.combo5SlamCenter,
                COMBO_5_SLAM_WARNING_TICKS,
                COMBO_5_SLAM_RADIUS,
                WarningColor.RED);
        this.combo5SlamOrigin = this.position();
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
    }

    private void tickCombo5Ascent(int movementTick) {
        double progress = Mth.clamp(
                (double) (movementTick + 1) / COMBO_5_ASCENT_MOVE_TICKS, 0.0D, 1.0D);
        double easedHeight = COMBO_5_SLAM_HEIGHT
                * (1.0D - (1.0D - progress) * (1.0D - progress));
        Vec3 desired = this.combo5SlamOrigin.add(0.0D, easedHeight, 0.0D);
        this.move(MoverType.SELF, desired.subtract(this.position()));
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
        this.syncCombatPosition();
    }

    private void startCombo5SlamLongHand() {
        this.playFixedLongHandAnimationOverride(
                "attack_3",
                COMBO_5_END_TICK - COMBO_5_LONG_HAND_START_TICK,
                this.position(),
                this.getYRot(),
                COMBO_5_LONG_HAND_DOWNWARD_PITCH);
    }

    private void startCombo5AerialCleaveLoop(LivingEntity target) {
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_AERIAL_CLEAVE_LOOP);
        this.teleportWithAfterimage(this.combo5SlamCenter);
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.syncCombatPosition();
    }

    private void performCombo5SlamHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.showCombo5SlamClawEffect();
        this.damageCombo5SlamCircle();
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
        if (this.combo5Phase >= 2) {
            this.clearLongHandAnimationOverride();
            this.spawnAttackWarningRing(
                    AttackGuardType.RED, COMBO_5_PHASE_2_ATTACK_3_WARNING_TICKS);
        }
        this.syncCombatPosition();
    }

    private void startCombo5Phase2Attack3(LivingEntity target) {
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_3);
        this.syncCombatPosition();
    }

    private void performCombo5Phase2Attack3Hit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showClawSlashEffect();
        this.damageForwardSector(
                COMBO_5_PHASE_2_ATTACK_3_RADIUS,
                COMBO_5_PHASE_2_ATTACK_3_DAMAGE,
                AttackGuardType.RED,
                1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
        int waveCount = this.combo5Phase >= 3
                ? COMBO_5_PHASE_3_GROUND_LASER_WAVES
                : COMBO_5_PHASE_2_GROUND_LASER_WAVES;
        this.scheduleGroundLaserWaves(target, waveCount);
    }

    private void startCombo5Phase3ForkLaser(LivingEntity target) {
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_SLOW_HALF);
        this.teleportInstantly(this.destinationFromHomeTowardCurrentPosition(
                COMBO_5_PHASE_3_FORK_TELEPORT_DISTANCE));
        this.faceTarget(target);
        this.lockAttackFacing(target);

        this.combo5ForkOrigin = this.position().add(0.0D, 0.06D, 0.0D);
        this.combo5ForkForward = this.horizontalDirectionTo(target);
        if (this.combo5ForkForward.lengthSqr() <= 1.0E-6D) {
            this.combo5ForkForward = this.horizontalForward();
        }
        this.combo5ForkForward = this.combo5ForkForward.normalize();

        this.clearCombo5ForkWarnings();
        this.spawnForkLaserWarnings(
                this.combo5ForkOrigin,
                this.combo5ForkForward,
                COMBO_5_PHASE_3_FORK_ANGLES,
                COMBO_5_PHASE_3_FORK_WARNING_TICKS,
                COMBO_5_PHASE_3_FORK_WIDTH,
                COMBO_5_PHASE_3_FORK_LENGTH,
                COMBO_5_PHASE_3_FORK_WARNING_COLOR,
                this.combo5ForkWarnings);
        this.playLaserSummonSound(this.combo5ForkOrigin);
        this.syncCombatPosition();
    }

    private void performCombo5Phase3ForkLaserHit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.combo5ForkForward.lengthSqr() <= 1.0E-6D) {
            return;
        }
        this.performForkLaserHit(
                this.combo5ForkOrigin,
                this.combo5ForkForward,
                COMBO_5_PHASE_3_FORK_ANGLES,
                COMBO_5_PHASE_3_FORK_WIDTH,
                COMBO_5_PHASE_3_FORK_LENGTH,
                COMBO_5_PHASE_3_FORK_HEIGHT,
                COMBO_5_PHASE_3_FORK_VISUAL_Y_OFFSET,
                COMBO_5_PHASE_3_FORK_DAMAGE);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.spawnIllusionAssist(target);
    }

    private void clearCombo5ForkWarnings() {
        for (GroundRectangleWarningEntity warning : this.combo5ForkWarnings) {
            if (warning != null && warning.isAlive()) {
                warning.discard();
            }
        }
        this.combo5ForkWarnings.clear();
    }

    private void showCombo5SlamClawEffect() {
        if (this.level().isClientSide) {
            return;
        }
        Vec3 forward = this.activeAttackForward();
        Vec3 origin = this.position().add(0.0D, 1.9D, 0.0D).add(forward.scale(2.0D));
        StarFantasyBossNetwork.showDeniaClawSlash(this, origin, forward, 2, 2.0F);
        this.playClawSlashSound(2, CLAW_SOUND_VOLUME);
    }

    private void damageCombo5SlamCircle() {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 center = this.combo5SlamCenter;
        AABB area = new AABB(
                center.x - COMBO_5_SLAM_RADIUS,
                center.y - 0.25D,
                center.z - COMBO_5_SLAM_RADIUS,
                center.x + COMBO_5_SLAM_RADIUS,
                center.y + ATTACK_VERTICAL_HEIGHT,
                center.z + COMBO_5_SLAM_RADIUS);
        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 offset = new Vec3(entity.getX() - center.x, 0.0D, entity.getZ() - center.z);
            if (offset.lengthSqr() <= COMBO_5_SLAM_RADIUS * COMBO_5_SLAM_RADIUS) {
                this.hurtAttackTarget(entity, this.damageSources().mobAttack(this),
                        COMBO_5_SLAM_DAMAGE, AttackGuardType.RED, false);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
    }

    private void startComboAngry(LivingEntity target) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = ATTACK_KEY_COMBO_ANGRY;
        this.comboAngryActive = true;
        this.comboAngryStartTick = this.tickCount;
        this.comboAngrySlamOrigin = Vec3.ZERO;
        this.comboAngrySlamCenter = Vec3.ZERO;
        this.comboAngryRollOrigin = Vec3.ZERO;
        this.comboAngryRollBackward = Vec3.ZERO;
        this.comboAngrySideBlackHoleCenters.clear();

        Vec3 effectOrigin = this.position();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                target,
                effectOrigin,
                effectOrigin.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                this.getBbHeight() * 0.5F);
        this.setInvisible(true);
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);
        this.syncCombatPosition();
    }

    private void tickComboAngry() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.getNavigation().stop();
        this.fallDistance = 0.0F;
        int age = this.tickCount - this.comboAngryStartTick;
        if (age < COMBO_ANGRY_REVEAL_TICK) {
            this.setInvisible(true);
            this.setNoGravity(true);
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (age > COMBO_ANGRY_FINISHER_TELEPORT_TICK && age < COMBO_ANGRY_FINISHER_TICK) {
            this.setInvisible(true);
            this.setNoGravity(true);
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (age < COMBO_ANGRY_FINISHER_TELEPORT_TICK || age > COMBO_ANGRY_FINISHER_TICK) {
            this.setInvisible(false);
        }
        if (age >= COMBO_ANGRY_FINISHER_TICK) {
            this.faceComboAngryFinisherHome();
        } else {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        }

        switch (age) {
            case COMBO_ANGRY_REVEAL_TICK -> this.revealComboAngry(target);
            case COMBO_ANGRY_OPENING_SLIDE_TICK -> this.startSlideChase(target, DEFAULT_SLIDE);
            case COMBO_ANGRY_OPENING_HIT_TICK -> {
                this.performComboAngryOpeningHit(target);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_ANGRY_SECOND_WARNING_TICK -> this.startComboAngrySecondWarning();
            case COMBO_ANGRY_ATTACK_2_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
                this.startSlideChase(target, COMBO_ANGRY_ATTACK_2_SLIDE);
                this.syncCombatPosition();
            }
            case COMBO_ANGRY_SECOND_HIT_TICK -> {
                this.performComboAngrySecondHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_ANGRY_SLAM_ASCENT_TICK -> this.startComboAngrySlamAscent();
            case COMBO_ANGRY_SLAM_WARNING_TICK -> this.startComboAngrySlamWarning(target);
            case COMBO_ANGRY_SLAM_DIVE_TICK -> this.startComboAngrySlamDive(target);
            case COMBO_ANGRY_SLAM_HIT_TICK -> {
                this.performComboAngrySlamHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_ANGRY_LONG_HAND_TICK -> this.startComboAngryLongHand();
            case COMBO_ANGRY_ROLL_BACK_TICK -> {
                this.startComboAngryRollBack(target);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_ANGRY_FINISHER_TELEPORT_TICK -> {
                this.performComboAngrySideBlackHoleHits();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                this.startComboAngryFinisherTeleport(target);
            }
            case COMBO_ANGRY_FINISHER_TICK -> this.revealComboAngryFinisher(target);
            default -> {
            }
        }

        if (!this.comboAngryActive) {
            return;
        }
        if (age >= COMBO_ANGRY_SLAM_ASCENT_TICK && age < COMBO_ANGRY_SLAM_DIVE_TICK) {
            this.tickComboAngryAscent(age - COMBO_ANGRY_SLAM_ASCENT_TICK);
        } else if (age >= COMBO_ANGRY_ROLL_BACK_TICK && age < COMBO_ANGRY_FINISHER_TELEPORT_TICK) {
            this.tickComboAngryRollBack(age - COMBO_ANGRY_ROLL_BACK_TICK);
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }

        if (age >= COMBO_ANGRY_END_TICK) {
            this.finishComboAngry();
        }
    }

    private void finishComboAngry() {
        if (this.pendingPhaseTransition != 4) {
            this.finishAttack();
            return;
        }

        LivingEntity target = this.getTarget();
        this.completeCombatPhaseTransition(4);
        if (this.canUseCombatTarget(target)) {
            this.startComboEnd(target);
        } else {
            this.enterDisengagedState();
        }
    }

    private void revealComboAngry(LivingEntity target) {
        this.teleportInstantly(this.destinationInFrontOfTargetFacing(
                target, COMBO_ANGRY_PLAYER_FRONT_DISTANCE));
        this.playDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_ANGRY.get());
        this.setInvisible(false);
        this.setNoGravity(false);
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1);
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, true);
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_ANGRY_OPENING_WARNING_TICKS, 2.0D);
        this.syncCombatPosition();
    }

    private void performComboAngryOpeningHit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 forward = this.activeAttackForward();
        Vec3 wallCenter = this.combo1EnergyWallCenter(target, COMBO_ANGRY_OPENING_RADIUS, forward);
        this.showClawSlashEffect();
        this.damageForwardSector(
                COMBO_ANGRY_OPENING_RADIUS, COMBO_ANGRY_OPENING_DAMAGE, AttackGuardType.RED, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        if (this.level() instanceof ServerLevel level) {
            DeniaEnergyWallEntity.spawn(
                    level, this, wallCenter, this.yawFromHorizontalDirection(forward) + 180.0F);
        }
        this.startCombo1Retreat(forward);
    }

    private void startComboAngrySecondWarning() {
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, false);
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_ANGRY_SECOND_WARNING_TICKS);
    }

    private void performComboAngrySecondHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        this.showClawSlashEffect();
        this.damageForwardSector(
                COMBO_3_COMMON_HIT_RADIUS, COMBO_ANGRY_SECOND_DAMAGE, AttackGuardType.RED, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
    }

    private void startComboAngrySlamAscent() {
        this.comboAngrySlamOrigin = this.position();
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
    }

    private void startComboAngrySlamWarning(LivingEntity target) {
        this.comboAngrySlamCenter = this.groundedPositionNear(
                target.position(), Math.max(target.getY(), this.getY()) + 8.0D);
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_ANGRY_SLAM_WARNING_TICKS);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this,
                this.comboAngrySlamCenter,
                COMBO_ANGRY_SLAM_WARNING_TICKS,
                COMBO_4_SLAM_RADIUS,
                WarningColor.RED);
    }

    private void tickComboAngryAscent(int movementTick) {
        double progress = Mth.clamp(
                (double) (movementTick + 1) / COMBO_4_ASCENT_MOVE_TICKS, 0.0D, 1.0D);
        double easedHeight = COMBO_4_SLAM_HEIGHT * (1.0D - (1.0D - progress) * (1.0D - progress));
        Vec3 desired = this.comboAngrySlamOrigin.add(0.0D, easedHeight, 0.0D);
        this.move(MoverType.SELF, desired.subtract(this.position()));
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
        this.syncCombatPosition();
    }

    private void startComboAngrySlamDive(LivingEntity target) {
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_AERIAL_CLEAVE_LOOP);
        this.teleportWithAfterimage(this.comboAngrySlamCenter);
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.syncCombatPosition();
    }

    private void performComboAngrySlamHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.damageCombo4Circle(
                this.comboAngrySlamCenter, COMBO_4_SLAM_RADIUS, COMBO_4_SLAM_DAMAGE, AttackGuardType.RED);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        StarFantasyVfx.slamShockwave(this, this.comboAngrySlamCenter, COMBO_4_SLAM_RADIUS * 1.5D);
        DeniaSlamEchoEntity.spawn(this, this.comboAngrySlamCenter, COMBO_4_SLAM_RADIUS);
        StarFantasyVfx.stomp(this, this.comboAngrySlamCenter, 1.5F,
                0.94F + this.random.nextFloat() * 0.12F);
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_ANGRY_POST_SLAM_WARNING_TICKS);
        this.syncCombatPosition();
    }

    private void startComboAngryLongHand() {
        this.playFixedLongHandAnimationOverride(
                "attack_3",
                COMBO_ANGRY_FINISHER_TELEPORT_TICK - COMBO_ANGRY_LONG_HAND_TICK,
                this.position(),
                this.getYRot());
    }

    private void startComboAngryRollBack(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ROLL_BACK);
        this.comboAngryRollOrigin = this.position();
        this.comboAngryRollBackward = this.activeAttackForward().reverse();
        if (this.comboAngryRollBackward.lengthSqr() <= 1.0E-6D) {
            this.comboAngryRollBackward = new Vec3(0.0D, 0.0D, -1.0D);
        } else {
            this.comboAngryRollBackward = this.comboAngryRollBackward.normalize();
        }
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.showCombo4CrossClawSlashEffect();
        this.damageForwardSector(COMBO_4_FINAL_RADIUS, COMBO_4_FINAL_DAMAGE, AttackGuardType.RED, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.startComboAngrySideBlackHoles(target);
        this.syncCombatPosition();
    }

    private void tickComboAngryRollBack(int movementTick) {
        double progress = Mth.clamp(
                (double) (movementTick + 1) / COMBO_4_ROLL_TRAJECTORY_TICKS, 0.0D, 1.0D);
        double horizontalDistance = COMBO_4_ROLL_DISTANCE * progress;
        double verticalOffset = 4.0D * COMBO_4_ROLL_HEIGHT * progress * (1.0D - progress);
        Vec3 desired = this.comboAngryRollOrigin
                .add(this.comboAngryRollBackward.scale(horizontalDistance))
                .add(0.0D, verticalOffset, 0.0D);
        this.move(MoverType.SELF, desired.subtract(this.position()));
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
        this.syncCombatPosition();
    }

    private void startComboAngrySideBlackHoles(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        this.comboAngrySideBlackHoleCenters.clear();
        Vec3 forward = this.horizontalDirectionTo(target);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.activeAttackForward();
        }
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }
        Vec3 lateral = rotateHorizontal(forward, 90.0D);
        for (double side : new double[]{-1.0D, 1.0D}) {
            Vec3 center = this.groundedPositionNear(
                    target.position().add(lateral.scale(COMBO_ANGRY_SIDE_BLACK_HOLE_OFFSET * side)),
                    target.getY() + 8.0D);
            this.comboAngrySideBlackHoleCenters.add(center);
            StarFantasyVfx.groundWarningCircleOwnedStatic(
                    this,
                    center,
                    DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS,
                    COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS,
                    WarningColor.RED);
            DeniaBlackHoleEntity.spawnFallingStrike(
                    level, this, center, COMBO_ANGRY_SIDE_BLACK_HOLE_HEIGHT);
        }
    }

    private void performComboAngrySideBlackHoleHits() {
        int runtimeRevision = this.attackRuntimeRevision;
        double radiusSqr = COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS * COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS;
        for (Vec3 center : List.copyOf(this.comboAngrySideBlackHoleCenters)) {
            AABB area = new AABB(
                    center.x - COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS,
                    center.y - 0.25D,
                    center.z - COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS,
                    center.x + COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS,
                    center.y + ATTACK_VERTICAL_HEIGHT,
                    center.z + COMBO_ANGRY_SIDE_BLACK_HOLE_RADIUS);
            for (LivingEntity entity : this.level().getEntitiesOfClass(
                    LivingEntity.class, area, this::canDamageWithAttack)) {
                double dx = entity.getX() - center.x;
                double dz = entity.getZ() - center.z;
                if (dx * dx + dz * dz > radiusSqr) {
                    continue;
                }
                entity.invulnerableTime = 0;
                this.hurtTargetAndStackBrokenHeart(
                        entity, this.damageSources().indirectMagic(this, this),
                        this.scaledDamage(COMBO_ANGRY_SIDE_BLACK_HOLE_DAMAGE));
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
        this.comboAngrySideBlackHoleCenters.clear();
    }

    private void startComboAngryFinisherTeleport(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 teleportOrigin = this.position();
        Vec3 forward = new Vec3(
                target.getX() - teleportOrigin.x, 0.0D, target.getZ() - teleportOrigin.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.horizontalForward();
        }
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 projectileOrigin = teleportOrigin.add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        for (int i = 0; i < COMBO_3_PHASE_3_PROJECTILE_COUNT; i++) {
            Vec3 initialDirection = rotateHorizontal(forward, 45.0D + i * 90.0D);
            int launchTick = COMBO_3_PHASE_3_PROJECTILE_DRIFT_TICKS
                    + COMBO_3_PHASE_3_PROJECTILE_PAUSE_TICKS
                    + i * COMBO_3_PHASE_3_PROJECTILE_INTERVAL_TICKS;
            DeniaMiniBlackHoleProjectileEntity.spawnStaged(
                    level, this, projectileOrigin, initialDirection, launchTick);
        }
        this.playSwordShotSound(projectileOrigin);

        Vec3 left = rotateHorizontal(forward, 90.0D);
        Vec3 destination = this.groundedPositionNear(
                        target.position().add(left.scale(COMBO_ANGRY_FINISHER_SIDE_DISTANCE)),
                        target.getY() + 8.0D)
                .add(0.0D, COMBO_ANGRY_FINISHER_TELEPORT_HEIGHT, 0.0D);
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                target,
                teleportOrigin,
                teleportOrigin.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                this.getBbHeight() * 0.5F);
        level.playSound(null, teleportOrigin.x, teleportOrigin.y, teleportOrigin.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                0.9F + this.random.nextFloat() * 0.2F);
        this.setNoGravity(true);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        this.setInvisible(true);
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);
        this.syncCombatPosition();
        this.forcedPositionSyncTicks = Math.max(this.forcedPositionSyncTicks, TELEPORT_POSITION_SYNC_TICKS);
    }

    private void revealComboAngryFinisher(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 destination = this.position();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                target,
                destination.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                destination,
                this.getBbHeight() * 0.5F);
        level.playSound(null, destination.x, destination.y, destination.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                1.0F + this.random.nextFloat() * 0.15F);
        this.setInvisible(false);
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.faceComboAngryFinisherHome();
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_SLOW_HALF);
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, false);
        this.spawnAttackWarningRing(
                AttackGuardType.RED,
                DeniaBlackHoleEntity.ANGRY_IMPACT_TICKS,
                COMBO_ANGRY_FINISHER_BODY_WARNING_SCALE);

        Vec3 blackHolePosition = this.position()
                .add(this.activeAttackForward().scale(COMBO_3_BLACK_HOLE_FORWARD_OFFSET))
                .add(0.0D, COMBO_3_BLACK_HOLE_Y_OFFSET, 0.0D);
        DeniaBlackHoleEntity.spawnAngryFinisher(level, this, target, blackHolePosition);
        this.syncCombatPosition();
    }

    private void faceComboAngryFinisherHome() {
        Vec3 towardHome = this.arenaHomePosition().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
        if (towardHome.lengthSqr() <= 1.0E-6D) {
            towardHome = this.horizontalForward();
        }
        this.setFacingDirection(towardHome);
        this.lockAttackForward(towardHome);
    }

    private void startComboEnd(LivingEntity target) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = ATTACK_KEY_COMBO_END;
        this.comboEndActive = true;
        this.comboEndRepeatCount = 0;
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        this.startComboEndIteration(target);
    }

    private void startComboEndIteration(LivingEntity target) {
        if (!this.comboEndActive || !this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.clearComboEndLaneWarnings();
        this.pendingComboEndBlackHoleWaves.clear();
        this.comboEndIterationStartTick = this.tickCount;
        this.comboEndLaneOrder = COMBO_END_LANE_PATTERNS[
                this.random.nextInt(COMBO_END_LANE_PATTERNS.length)].clone();
        if (target instanceof ServerPlayer player) {
            player.playNotifySound(
                    StarFantasyBossSoundRegistry.BURST_START.get(),
                    SoundSource.HOSTILE,
                    1.0F,
                    1.0F);
        }

        Vec3 destination;
        if (this.comboEndRepeatCount == 0) {
            this.comboEndPositionIndex = 0;
            destination = this.comboEndDestination(this.comboEndPositionIndex);
        } else {
            destination = this.nextComboEndDestination();
        }
        this.teleportInstantly(destination);

        this.getNavigation().stop();
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.setDeltaMovement(Vec3.ZERO);
        this.faceComboEndHome();
        this.prepareComboEndLaneCenters();
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, true);
        this.entityData.set(DATA_LONG_HAND_DOUBLE_SCALE, true);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_SLOW_QUARTER);
        this.spawnComboEndLaneWarning(0);
        this.syncCombatPosition();
    }

    private void tickComboEnd() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.getNavigation().stop();
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.setDeltaMovement(Vec3.ZERO);
        this.faceComboEndHome();

        int age = this.tickCount - this.comboEndIterationStartTick;
        this.tickPendingComboEndBlackHoleHits();
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;

        int lastWarningTick = COMBO_END_FIRST_WARNING_TICK
                + (COMBO_END_LANE_COUNT - 1) * COMBO_END_LANE_INTERVAL_TICKS;
        if (age >= COMBO_END_FIRST_WARNING_TICK && age <= lastWarningTick
                && (age - COMBO_END_FIRST_WARNING_TICK) % COMBO_END_LANE_INTERVAL_TICKS == 0) {
            int orderIndex = (age - COMBO_END_FIRST_WARNING_TICK) / COMBO_END_LANE_INTERVAL_TICKS;
            this.spawnComboEndLaneWarning(orderIndex);
        }

        int firstAnimationTick = COMBO_END_FIRST_LASER_TICK
                + COMBO_END_LANE_INTERVAL_TICKS - COMBO_END_ANIMATION_LEAD_TICKS;
        int lastAnimationTick = COMBO_END_LAST_LASER_TICK - COMBO_END_ANIMATION_LEAD_TICKS;
        if (age >= firstAnimationTick && age <= lastAnimationTick
                && (age - firstAnimationTick) % COMBO_END_LANE_INTERVAL_TICKS == 0) {
            int orderIndex = 1
                    + (age - firstAnimationTick) / COMBO_END_LANE_INTERVAL_TICKS;
            this.startComboEndLaserAnimation(orderIndex);
        }

        if (age >= COMBO_END_FIRST_LASER_TICK && age <= COMBO_END_LAST_LASER_TICK
                && (age - COMBO_END_FIRST_LASER_TICK) % COMBO_END_LANE_INTERVAL_TICKS == 0) {
            int orderIndex = (age - COMBO_END_FIRST_LASER_TICK) / COMBO_END_LANE_INTERVAL_TICKS;
            this.performComboEndLaneHit(orderIndex);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }

        for (int waveIndex = 0; waveIndex < COMBO_END_BLACK_HOLE_WAVE_COUNT; waveIndex++) {
            int waveTick = COMBO_END_LAST_LASER_TICK
                    + waveIndex * COMBO_END_BLACK_HOLE_INTERVAL_TICKS;
            if (age == waveTick) {
                this.spawnComboEndBlackHoleWave(target, waveIndex);
            }
        }

        if (age >= COMBO_END_ITERATION_END_TICK) {
            this.comboEndRepeatCount = Math.min(
                    COMBO_END_MAX_REPEAT_COUNT, this.comboEndRepeatCount + 1);
            this.startComboEndIteration(target);
        }
    }

    private void prepareComboEndLaneCenters() {
        Vec3 home = this.arenaHomePosition();
        Vec3 forward = this.comboEndForward();
        Vec3 lateral = new Vec3(forward.z, 0.0D, -forward.x);
        for (int laneIndex = 0; laneIndex < COMBO_END_LANE_COUNT; laneIndex++) {
            double lateralOffset = COMBO_END_FIRST_LANE_OFFSET + laneIndex * COMBO_END_LANE_SPACING;
            Vec3 desired = home.add(lateral.scale(lateralOffset));
            this.comboEndLaneCenters[laneIndex] = this.groundedPositionNear(desired, home.y + 8.0D)
                    .add(0.0D, 0.06D, 0.0D);
        }
    }

    private Vec3 comboEndDestination(int positionIndex) {
        Vec3 home = this.arenaHomePosition();
        Vec3 offset = switch (Math.floorMod(positionIndex, COMBO_END_POSITION_COUNT)) {
            case 1 -> new Vec3(COMBO_END_POSITION_OFFSET, 0.0D, 0.0D);
            case 2 -> new Vec3(0.0D, 0.0D, COMBO_END_POSITION_OFFSET);
            case 3 -> new Vec3(-COMBO_END_POSITION_OFFSET, 0.0D, 0.0D);
            default -> new Vec3(0.0D, 0.0D, -COMBO_END_POSITION_OFFSET);
        };
        return this.groundedPositionNear(home.add(offset), home.y + 8.0D);
    }

    private Vec3 nextComboEndDestination() {
        Vec3[] destinations = new Vec3[COMBO_END_POSITION_COUNT];
        for (int index = 0; index < destinations.length; index++) {
            destinations[index] = this.comboEndDestination(index);
        }

        int excludedIndex = this.comboEndPositionIndex;
        for (int index = 0; index < destinations.length; index++) {
            if (this.position().distanceToSqr(destinations[index]) <= COMBO_END_POSITION_TOLERANCE_SQR) {
                excludedIndex = index;
                break;
            }
        }

        int nextIndex;
        if (excludedIndex >= 0 && excludedIndex < destinations.length) {
            nextIndex = this.random.nextInt(destinations.length - 1);
            if (nextIndex >= excludedIndex) {
                nextIndex++;
            }
        } else {
            nextIndex = this.random.nextInt(destinations.length);
        }
        this.comboEndPositionIndex = nextIndex;
        return destinations[nextIndex];
    }

    private void spawnComboEndLaneWarning(int orderIndex) {
        if (orderIndex < 0 || orderIndex >= this.comboEndLaneOrder.length) {
            return;
        }
        int laneIndex = this.comboEndLaneOrder[orderIndex];
        Vec3 center = this.comboEndLaneCenters[laneIndex];
        if (center == null) {
            return;
        }

        GroundRectangleWarningEntity oldWarning = this.comboEndLaneWarnings[laneIndex];
        if (oldWarning != null && oldWarning.isAlive()) {
            oldWarning.discard();
        }
        Vec3 forward = this.comboEndForward();
        Vec3 warningOrigin = center.subtract(forward.scale(COMBO_END_LANE_LENGTH * 0.5D));
        this.comboEndLaneWarnings[laneIndex] = StarFantasyVfx.groundRectangleWarning(
                this,
                warningOrigin,
                COMBO_END_WARNING_TICKS,
                COMBO_END_LANE_WIDTH,
                COMBO_END_LANE_LENGTH,
                this.yawFromHorizontalDirection(forward),
                COMBO_END_WARNING_COLOR,
                false,
                true);
    }

    private void startComboEndLaserAnimation(int orderIndex) {
        if (orderIndex < 0 || orderIndex >= COMBO_END_LANE_COUNT) {
            return;
        }
        this.entityData.set(DATA_ACTIVE_ACTION,
                orderIndex % 2 == 0 ? ACTION_ATTACK_1_FAST : ACTION_ATTACK_2);
        this.syncCombatPosition();
    }

    private void performComboEndLaneHit(int orderIndex) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (!(this.level() instanceof ServerLevel level)
                || orderIndex < 0 || orderIndex >= this.comboEndLaneOrder.length) {
            return;
        }

        int laneIndex = this.comboEndLaneOrder[orderIndex];
        GroundRectangleWarningEntity warning = this.comboEndLaneWarnings[laneIndex];
        if (warning != null && warning.isAlive()) {
            warning.discard();
        }
        this.comboEndLaneWarnings[laneIndex] = null;

        Vec3 center = this.comboEndLaneCenters[laneIndex];
        if (center == null) {
            return;
        }
        this.damageComboEndLane(center);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;

        Vec3 forward = this.comboEndForward();
        Vec3 laserOrigin = center
                .subtract(forward.scale(COMBO_END_LANE_LENGTH * 0.5D))
                .add(0.0D, COMBO_END_LASER_VISUAL_Y_OFFSET - 0.06D, 0.0D);
        DeniaLaserEntity.spawn(
                level,
                this,
                laserOrigin,
                forward,
                COMBO_END_LANE_WIDTH,
                COMBO_END_LANE_LENGTH,
                DeniaLaserEntity.DEFAULT_DURATION_TICKS);
        this.playLaserHitSoundForNearbyPlayers(center);
    }

    private void damageComboEndLane(Vec3 center) {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 forward = this.comboEndForward();
        Vec3 lateral = new Vec3(forward.z, 0.0D, -forward.x);
        double halfWidth = COMBO_END_LANE_WIDTH * 0.5D;
        double halfLength = COMBO_END_LANE_LENGTH * 0.5D;
        double halfX = Math.abs(lateral.x) * halfWidth + Math.abs(forward.x) * halfLength;
        double halfZ = Math.abs(lateral.z) * halfWidth + Math.abs(forward.z) * halfLength;
        AABB area = new AABB(
                center.x - halfX,
                center.y - 0.25D,
                center.z - halfZ,
                center.x + halfX,
                center.y + COMBO_END_ATTACK_HEIGHT,
                center.z + halfZ);
        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            if (!entity.getBoundingBox().intersects(area)) {
                continue;
            }
            this.damageComboEndTarget(entity);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private void spawnComboEndBlackHoleWave(LivingEntity target, int waveIndex) {
        if (!(this.level() instanceof ServerLevel)
                || waveIndex < 0 || waveIndex >= COMBO_END_BLACK_HOLE_WAVE_COUNT) {
            return;
        }

        int totalCount = Math.min(
                COMBO_END_BLACK_HOLE_MAX_COUNT,
                COMBO_END_BASE_BLACK_HOLE_COUNT
                        + this.comboEndRepeatCount * COMBO_END_BLACK_HOLE_COUNT_INCREMENT);
        double radius = this.comboEndBlackHoleRadius();
        List<Vec3> centers = new ArrayList<>(totalCount);
        Vec3 targetCenter = this.groundedPositionNear(target.position(), target.getY() + 8.0D)
                .add(0.0D, 0.06D, 0.0D);
        centers.add(targetCenter);

        Vec3 home = this.arenaHomePosition();
        double randomHalfSize = ARENA_HALF_SIZE - radius;
        for (int index = 1; index < totalCount; index++) {
            Vec3 desired = home.add(
                    (this.random.nextDouble() * 2.0D - 1.0D) * randomHalfSize,
                    0.0D,
                    (this.random.nextDouble() * 2.0D - 1.0D) * randomHalfSize);
            centers.add(this.groundedPositionNear(desired, home.y + 8.0D)
                    .add(0.0D, 0.06D, 0.0D));
        }

        for (Vec3 center : centers) {
            StarFantasyVfx.groundWarningCircleOwnedStatic(
                    this,
                    center.subtract(0.0D, 0.06D, 0.0D),
                    COMBO_END_BLACK_HOLE_INTERVAL_TICKS,
                    radius,
                    WarningColor.PURPLE);
        }
        this.pendingComboEndBlackHoleWaves.add(new PendingComboEndBlackHoleWave(
                this.tickCount + COMBO_END_BLACK_HOLE_VISUAL_DELAY_TICKS,
                this.tickCount + COMBO_END_BLACK_HOLE_INTERVAL_TICKS,
                new ArrayList<>(centers),
                radius));
    }

    private double comboEndBlackHoleRadius() {
        int repeatsUntilMaxCount = Mth.ceil(
                (COMBO_END_BLACK_HOLE_MAX_COUNT - COMBO_END_BASE_BLACK_HOLE_COUNT)
                        / (double) COMBO_END_BLACK_HOLE_COUNT_INCREMENT);
        int radiusGrowth = Math.max(0, this.comboEndRepeatCount - repeatsUntilMaxCount);
        return Math.min(
                COMBO_END_BLACK_HOLE_MAX_RADIUS,
                COMBO_END_BLACK_HOLE_BASE_RADIUS + radiusGrowth);
    }

    private void tickPendingComboEndBlackHoleHits() {
        int runtimeRevision = this.attackRuntimeRevision;
        for (int index = this.pendingComboEndBlackHoleWaves.size() - 1; index >= 0; index--) {
            PendingComboEndBlackHoleWave wave = this.pendingComboEndBlackHoleWaves.get(index);
            if (!wave.blackHolesSpawned && this.tickCount >= wave.blackHoleSpawnTick) {
                wave.blackHolesSpawned = true;
                this.spawnComboEndBlackHoleVisuals(wave.centers);
            }
            if (this.tickCount < wave.hitTick) {
                continue;
            }
            for (Vec3 center : wave.centers) {
                this.damageComboEndBlackHole(center, wave.radius);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            this.pendingComboEndBlackHoleWaves.remove(index);
        }
    }

    private void spawnComboEndBlackHoleVisuals(List<Vec3> centers) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (Vec3 center : centers) {
            DeniaBlackHoleEntity.spawnFallingStrike(
                    level, this, center, COMBO_END_BLACK_HOLE_SPAWN_HEIGHT);
        }
    }

    private void damageComboEndBlackHole(Vec3 center, double radius) {
        int runtimeRevision = this.attackRuntimeRevision;
        double radiusSqr = radius * radius;
        AABB area = new AABB(
                center.x - radius,
                center.y - 0.25D,
                center.z - radius,
                center.x + radius,
                center.y + ATTACK_VERTICAL_HEIGHT,
                center.z + radius);
        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            if (dx * dx + dz * dz > radiusSqr) {
                continue;
            }
            this.damageComboEndTarget(entity);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private void damageComboEndTarget(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.comboEndRepeatCount >= COMBO_END_TRUE_KILL_START_REPEAT_COUNT) {
            this.executeAttackTarget(target, COMBO_END_TRUE_KILL_DAMAGE, "denia_combo_end");
            return;
        }
        target.invulnerableTime = 0;
        this.hurtTargetAndStackBrokenHeart(
                target, this.damageSources().fellOutOfWorld(), this.scaledDamage(COMBO_END_DAMAGE));
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
    }

    private void faceComboEndHome() {
        Vec3 towardHome = this.arenaHomePosition().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
        if (towardHome.lengthSqr() <= 1.0E-6D) {
            towardHome = new Vec3(0.0D, 0.0D, 1.0D);
        }
        this.setFacingDirection(towardHome);
        this.lockAttackForward(towardHome);
    }

    private Vec3 comboEndForward() {
        Vec3 towardHome = this.arenaHomePosition().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
        if (towardHome.lengthSqr() <= 1.0E-6D) {
            return switch (Math.floorMod(this.comboEndPositionIndex, COMBO_END_POSITION_COUNT)) {
                case 1 -> new Vec3(-1.0D, 0.0D, 0.0D);
                case 2 -> new Vec3(0.0D, 0.0D, -1.0D);
                case 3 -> new Vec3(1.0D, 0.0D, 0.0D);
                default -> new Vec3(0.0D, 0.0D, 1.0D);
            };
        }
        return towardHome.normalize();
    }

    private void clearComboEndLaneWarnings() {
        for (int laneIndex = 0; laneIndex < this.comboEndLaneWarnings.length; laneIndex++) {
            GroundRectangleWarningEntity warning = this.comboEndLaneWarnings[laneIndex];
            if (warning != null && warning.isAlive()) {
                warning.discard();
            }
            this.comboEndLaneWarnings[laneIndex] = null;
        }
    }

    private void clearComboEndRuntime() {
        this.comboEndActive = false;
        this.comboEndIterationStartTick = 0;
        this.comboEndRepeatCount = 0;
        this.comboEndPositionIndex = -1;
        this.comboEndLaneOrder = COMBO_END_LANE_PATTERNS[0].clone();
        this.clearComboEndLaneWarnings();
        for (int laneIndex = 0; laneIndex < this.comboEndLaneCenters.length; laneIndex++) {
            this.comboEndLaneCenters[laneIndex] = null;
        }
        this.pendingComboEndBlackHoleWaves.clear();
        this.entityData.set(DATA_LONG_HAND_DOUBLE_SCALE, false);
    }

    private void startComboScale(LivingEntity target) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.playDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_SKILL_1.get());
        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.comboScaleActive = true;
        this.comboScaleStartTick = this.tickCount;
        this.comboScalePhaseStartTick = this.tickCount;
        this.comboScaleRoundIndex = 0;
        this.comboScaleDifference = 0;
        this.comboScaleLargerLeft = this.random.nextBoolean();
        this.comboScalePhase = ComboScalePhase.INTRO;
        this.comboScaleDifferencePool.clear();
        this.comboScaleDifferencePool.add(1);
        this.comboScaleDifferencePool.add(2);
        this.comboScaleDifferencePool.add(3);
        this.comboScaleSlideStates.clear();
        this.comboScaleSlideDirection = Vec3.ZERO;

        Vec3 effectOrigin = this.position();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                target,
                effectOrigin,
                effectOrigin.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                this.getBbHeight() * 0.5F);
        this.setInvisible(true);
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        Vec3 home = this.arenaHomePosition();
        Vec3 destination = home.add(0.0D, COMBO_SCALE_BOSS_HEIGHT, -COMBO_SCALE_BOSS_NORTH_OFFSET);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        this.setFacingDirection(home.subtract(destination));
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);
        this.syncCombatPosition();
        this.forcedPositionSyncTicks = Math.max(this.forcedPositionSyncTicks, TELEPORT_POSITION_SYNC_TICKS);
    }

    private void tickComboScale() {
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.getNavigation().stop();
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        this.setFacingDirection(this.arenaHomePosition().subtract(this.position()));
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);

        int skillAge = this.tickCount - this.comboScaleStartTick;
        if (skillAge == COMBO_SCALE_REVEAL_TICK) {
            this.revealComboScale(target);
        }
        if (skillAge == COMBO_SCALE_FIRST_ROUND_TICK && this.comboScalePhase == ComboScalePhase.INTRO) {
            this.beginComboScaleRound(target);
        }

        if (this.comboScalePhase == ComboScalePhase.COUNTDOWN) {
            this.tickComboScaleCountdown(target);
        } else if (this.comboScalePhase == ComboScalePhase.SLIDING) {
            this.tickComboScaleSliding(target);
        } else if (this.comboScalePhase == ComboScalePhase.WAITING) {
            this.tickComboScaleWaiting(target);
        } else if (this.comboScalePhase == ComboScalePhase.FINISHING) {
            this.tickComboScaleFinishing();
        }
    }

    private void revealComboScale(LivingEntity effectSource) {
        if (!(this.level() instanceof ServerLevel level) || this.comboScaleEntity != null) {
            return;
        }

        Vec3 bossPosition = this.position();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                effectSource,
                bossPosition.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                bossPosition,
                this.getBbHeight() * 0.5F);
        this.setInvisible(false);

        Vec3 scalePosition = this.arenaHomePosition().add(0.0D, COMBO_SCALE_ENTITY_HEIGHT, 0.0D);
        this.comboScaleEntity = DeniaGoldenScaleEntity.spawn(
                level, this, scalePosition, this.getYRot());
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                effectSource,
                scalePosition.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                scalePosition,
                0.0F,
                COMBO_SCALE_TELEPORT_EFFECT_SCALE,
                COMBO_SCALE_BLINK_VOLUME);
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()
                    && DeniaArenaMembership.isCagedBy(player, this)) {
                player.playNotifySound(
                        StarFantasyBossSoundRegistry.BURST_START.get(),
                        SoundSource.HOSTILE,
                        1.0F,
                        1.0F);
            }
        }
        this.showComboScaleTip();
    }

    private void showComboScaleTip() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()
                    && DeniaArenaMembership.isCagedBy(player, this)) {
                MirrorBossNetwork.sendFutureTip(player, COMBO_SCALE_TIP,
                        COMBO_SCALE_TIP_DURATION_TICKS, COMBO_SCALE_TIP_FADE_TICKS,
                        COMBO_SCALE_TIP_Y_OFFSET_PIXELS,
                        com.starfantasy.bosses.config.DeniaHudTuning.TIP_MIN_TOP_PIXELS);
            }
        }
    }

    private void beginComboScaleRound(LivingEntity effectSource) {
        if (this.comboScaleEntity == null || this.comboScaleEntity.isRemoved()
                || this.comboScaleDifferencePool.isEmpty()) {
            this.stopCombatRuntime(true);
            return;
        }

        int poolIndex = this.random.nextInt(this.comboScaleDifferencePool.size());
        this.comboScaleDifference = this.comboScaleDifferencePool.remove(poolIndex);
        int leftMinimum = 1 + this.comboScaleDifference;
        int leftMaximum = 9 - this.comboScaleDifference;
        int leftDigit = leftMinimum + this.random.nextInt(leftMaximum - leftMinimum + 1);
        int rightDigit = this.comboScaleLargerLeft
                ? leftDigit - this.comboScaleDifference
                : leftDigit + this.comboScaleDifference;
        this.comboScaleEntity.finishTilt();
        this.comboScaleEntity.showDigits(leftDigit, rightDigit);

        Vec3 leftPosition = this.comboScaleDigitEffectPosition(true);
        Vec3 rightPosition = this.comboScaleDigitEffectPosition(false);
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                effectSource,
                leftPosition.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                leftPosition,
                0.0F,
                COMBO_SCALE_TELEPORT_EFFECT_SCALE,
                COMBO_SCALE_BLINK_VOLUME);
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                effectSource,
                rightPosition.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                rightPosition,
                0.0F,
                COMBO_SCALE_TELEPORT_EFFECT_SCALE,
                COMBO_SCALE_BLINK_VOLUME);
        this.spawnComboScaleDangerWarnings();
        this.comboScalePhase = ComboScalePhase.COUNTDOWN;
        this.comboScalePhaseStartTick = this.tickCount;
    }

    private void tickComboScaleCountdown(LivingEntity effectSource) {
        int age = this.tickCount - this.comboScalePhaseStartTick;
        if (age > 0 && age < COMBO_SCALE_COUNTDOWN_TICKS
                && age % COMBO_SCALE_COUNT_SOUND_INTERVAL_TICKS == 0) {
            this.playComboScaleClientSound(StarFantasyBossSoundRegistry.DENIA_TIME_COUNT.get(), 1.0F);
            int seconds = (COMBO_SCALE_COUNTDOWN_TICKS - age)
                    / COMBO_SCALE_COUNT_SOUND_INTERVAL_TICKS;
            this.showComboScaleCountdownMessage(seconds);
        }
        if (age < COMBO_SCALE_COUNTDOWN_TICKS) {
            return;
        }

        this.playComboScaleClientSound(StarFantasyBossSoundRegistry.DENIA_SCALE_MOVING.get(), 1.0F);
        this.comboScaleEntity.showResult(this.comboScaleLargerLeft, this.comboScaleDifference);
        this.showComboScaleDigitForwardEffect(effectSource, this.comboScaleLargerLeft);
        int holdTicks = this.comboScaleDifference * COMBO_SCALE_HOLD_TICKS_PER_DIFFERENCE;
        float tiltDegrees = 15.0F + 5.0F * this.comboScaleDifference;
        this.comboScaleEntity.startTilt(this.comboScaleLargerLeft, holdTicks, tiltDegrees);
        this.comboScaleSlideDirection = this.comboScaleDirectionTowardSide(this.comboScaleLargerLeft);
        this.captureComboScaleSlidePlayers();
        this.comboScalePhase = ComboScalePhase.SLIDING;
        this.comboScalePhaseStartTick = this.tickCount;
    }

    private void tickComboScaleSliding(LivingEntity effectSource) {
        int age = this.tickCount - this.comboScalePhaseStartTick;
        int holdTicks = this.comboScaleDifference * COMBO_SCALE_HOLD_TICKS_PER_DIFFERENCE;
        int totalTicks = DeniaGoldenScaleEntity.TILT_TICKS
                + holdTicks + DeniaGoldenScaleEntity.RECOVER_TICKS;
        if (age == DeniaGoldenScaleEntity.TILT_TICKS) {
            this.comboScaleEntity.startHold();
        }
        if (age == DeniaGoldenScaleEntity.TILT_TICKS + holdTicks) {
            this.comboScaleEntity.startRecover();
        }

        int runtimeRevision = this.attackRuntimeRevision;
        this.applyComboScaleSlide(age, holdTicks);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        if (age < totalTicks) {
            return;
        }

        this.triggerComboScaleDangerCells();
        this.releaseComboScaleSlidePlayers();
        this.comboScaleEntity.finishTilt();
        this.comboScaleEntity.hideDigits();
        this.showComboScaleDigitForwardEffect(effectSource, this.comboScaleLargerLeft);
        if (this.comboScaleRoundIndex >= COMBO_SCALE_ROUND_COUNT - 1) {
            this.comboScalePhase = ComboScalePhase.FINISHING;
            this.comboScalePhaseStartTick = this.tickCount;
            return;
        }
        this.comboScalePhase = ComboScalePhase.WAITING;
        this.comboScalePhaseStartTick = this.tickCount;
    }

    private void tickComboScaleWaiting(LivingEntity effectSource) {
        int age = this.tickCount - this.comboScalePhaseStartTick;
        if (age < COMBO_SCALE_INTER_ROUND_WAIT_TICKS) {
            return;
        }

        this.comboScaleRoundIndex++;
        if (this.comboScaleRoundIndex >= COMBO_SCALE_ROUND_COUNT) {
            this.finishComboScale();
            return;
        }
        this.comboScaleLargerLeft = !this.comboScaleLargerLeft;
        this.beginComboScaleRound(effectSource);
    }

    private void tickComboScaleFinishing() {
        int age = this.tickCount - this.comboScalePhaseStartTick;
        if (age >= COMBO_SCALE_FINAL_WAIT_TICKS) {
            this.finishComboScale();
        }
    }

    private void captureComboScaleSlidePlayers() {
        this.comboScaleSlideStates.clear();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator()
                    && DeniaArenaMembership.isCagedBy(player, this)) {
                this.comboScaleSlideStates.put(player.getUUID(),
                        new ComboScaleSlideState(player.position()));
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                player.hasImpulse = true;
            }
        }
        this.comboScaleEntity.setSlidePlayers(this.comboScaleSlideStates.keySet());
    }

    private void applyComboScaleSlide(int age, int holdTicks) {
        if (!(this.level() instanceof ServerLevel level) || this.comboScaleSlideStates.isEmpty()) {
            return;
        }

        int runtimeRevision = this.attackRuntimeRevision;
        double speed = this.comboScaleEntity.slideSpeedForAge(age);
        Vec3 movement = this.comboScaleSlideDirection.scale(speed);
        Vec3 home = this.arenaHomePosition();
        List<UUID> finishedPlayers = new ArrayList<>();
        for (Map.Entry<UUID, ComboScaleSlideState> entry : this.comboScaleSlideStates.entrySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.isRemoved() || !player.isAlive() || player.level() != level
                    || player.isCreative() || player.isSpectator()
                    || !DeniaArenaMembership.isCagedBy(player, this)) {
                finishedPlayers.add(entry.getKey());
                continue;
            }
            AABB nextBounds = player.getBoundingBox().move(movement.x, 0.0D, movement.z);
            if (this.comboScaleTouchesBoundary(player.position(), player.getBbWidth(), home)
                    || this.comboScaleTouchesBoundary(nextBounds, home)) {
                this.trueKillPlayerAndAwardAdvancement(
                        player, COMBO_SCALE_TRUE_KILL_DAMAGE, "combo_scale_boundary");
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                finishedPlayers.add(entry.getKey());
                continue;
            }
            Vec3 currentMovement = player.getDeltaMovement();
            player.setDeltaMovement(movement.x, currentMovement.y, movement.z);
            player.fallDistance = 0.0F;
            player.hurtMarked = true;
            player.hasImpulse = true;
        }
        if (!finishedPlayers.isEmpty()) {
            finishedPlayers.forEach(this.comboScaleSlideStates::remove);
            this.comboScaleEntity.setSlidePlayers(this.comboScaleSlideStates.keySet());
        }
    }

    private boolean comboScaleTouchesBoundary(Vec3 position, float playerWidth, Vec3 home) {
        double halfWidth = playerWidth * 0.5D;
        return Math.abs(position.x - home.x) + halfWidth >= ARENA_HALF_SIZE - 1.0E-6D
                || Math.abs(position.z - home.z) + halfWidth >= ARENA_HALF_SIZE - 1.0E-6D;
    }

    private boolean comboScaleTouchesBoundary(AABB bounds, Vec3 home) {
        return bounds.minX <= home.x - ARENA_HALF_SIZE
                || bounds.maxX >= home.x + ARENA_HALF_SIZE
                || bounds.minZ <= home.z - ARENA_HALF_SIZE
                || bounds.maxZ >= home.z + ARENA_HALF_SIZE;
    }

    private void releaseComboScaleSlidePlayers() {
        if (this.level() instanceof ServerLevel level) {
            for (UUID playerId : this.comboScaleSlideStates.keySet()) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
                if (player != null) {
                    Vec3 movement = player.getDeltaMovement();
                    player.setDeltaMovement(0.0D, movement.y, 0.0D);
                    player.hurtMarked = true;
                    player.hasImpulse = true;
                }
            }
        }
        this.comboScaleSlideStates.clear();
        if (this.comboScaleEntity != null) {
            this.comboScaleEntity.setSlidePlayers(this.comboScaleSlideStates.keySet());
        }
    }

    private void spawnComboScaleDangerWarnings() {
        this.clearComboScaleDangerCells();
        int[] safeColumnByRow = {0, 1, 2, 3};
        for (int index = safeColumnByRow.length - 1; index > 0; index--) {
            int swapIndex = this.random.nextInt(index + 1);
            int value = safeColumnByRow[index];
            safeColumnByRow[index] = safeColumnByRow[swapIndex];
            safeColumnByRow[swapIndex] = value;
        }

        int[] shuffledRows = {0, 1, 2, 3};
        for (int index = shuffledRows.length - 1; index > 0; index--) {
            int swapIndex = this.random.nextInt(index + 1);
            int value = shuffledRows[index];
            shuffledRows[index] = shuffledRows[swapIndex];
            shuffledRows[swapIndex] = value;
        }
        boolean[] safeRow = new boolean[COMBO_SCALE_GRID_SIZE];
        int safeCellCount = this.comboScaleDifference + 1;
        for (int index = 0; index < safeCellCount; index++) {
            safeRow[shuffledRows[index]] = true;
        }

        int warningTicks = COMBO_SCALE_COUNTDOWN_TICKS
                + DeniaGoldenScaleEntity.TILT_TICKS
                + this.comboScaleDifference * COMBO_SCALE_HOLD_TICKS_PER_DIFFERENCE
                + DeniaGoldenScaleEntity.RECOVER_TICKS;
        Vec3 home = this.arenaHomePosition();
        double firstOffset = -ARENA_HALF_SIZE + COMBO_SCALE_CELL_HALF_SIZE;
        for (int row = 0; row < COMBO_SCALE_GRID_SIZE; row++) {
            for (int column = 0; column < COMBO_SCALE_GRID_SIZE; column++) {
                if (safeRow[row] && column == safeColumnByRow[row]) {
                    continue;
                }
                Vec3 center = home.add(
                        firstOffset + column * COMBO_SCALE_CELL_SIZE,
                        COMBO_SCALE_DANGER_WARNING_Y_OFFSET,
                        firstOffset + row * COMBO_SCALE_CELL_SIZE);
                this.comboScaleDangerCenters.add(center);
                GroundRectangleWarningEntity warning = StarFantasyVfx.groundRectangleWarning(
                        this,
                        center,
                        warningTicks,
                        COMBO_SCALE_DANGER_WARNING_SIZE,
                        COMBO_SCALE_DANGER_WARNING_SIZE,
                        0.0F,
                        COMBO_SCALE_DANGER_WARNING_COLOR,
                        true,
                        false);
                if (warning != null) {
                    this.comboScaleDangerWarnings.add(warning);
                }
            }
        }
    }

    private void triggerComboScaleDangerCells() {
        if (!(this.level() instanceof ServerLevel level) || this.comboScaleDangerCenters.isEmpty()) {
            this.clearComboScaleDangerCells();
            return;
        }

        for (GroundRectangleWarningEntity warning : this.comboScaleDangerWarnings) {
            if (warning != null && warning.isAlive()) {
                warning.discard();
            }
        }
        this.comboScaleDangerWarnings.clear();

        for (Vec3 center : this.comboScaleDangerCenters) {
            DeniaLaserEntity.spawn(
                    level,
                    this,
                    center.add(0.0D, 0.02D, 0.0D),
                    new Vec3(0.0D, 1.0D, 0.0D),
                    COMBO_SCALE_DANGER_LASER_RADIUS * 2.0D,
                    COMBO_SCALE_DANGER_LASER_LENGTH,
                    DeniaLaserEntity.DEFAULT_DURATION_TICKS);
        }
        this.playLaserHitSoundForNearbyPlayers(this.arenaHomePosition());

        for (LivingEntity target : this.arenaLivingTargets()) {
            if (target instanceof ServerPlayer player && !DeniaArenaMembership.isCagedBy(player, this)) {
                continue;
            }
            for (Vec3 center : this.comboScaleDangerCenters) {
                AABB dangerCell = new AABB(
                        center.x - COMBO_SCALE_CELL_HALF_SIZE,
                        center.y - 1.0D,
                        center.z - COMBO_SCALE_CELL_HALF_SIZE,
                        center.x + COMBO_SCALE_CELL_HALF_SIZE,
                        center.y + COMBO_SCALE_DANGER_LASER_LENGTH,
                        center.z + COMBO_SCALE_CELL_HALF_SIZE);
                if (target.getBoundingBox().intersects(dangerCell)) {
                    this.executeAttackTarget(
                            target, COMBO_SCALE_TRUE_KILL_DAMAGE, "combo_scale_boundary");
                    break;
                }
            }
        }
        this.comboScaleDangerCenters.clear();
    }

    private void clearComboScaleDangerCells() {
        for (GroundRectangleWarningEntity warning : this.comboScaleDangerWarnings) {
            if (warning != null && warning.isAlive()) {
                warning.discard();
            }
        }
        this.comboScaleDangerWarnings.clear();
        this.comboScaleDangerCenters.clear();
    }

    private void playComboScaleClientSound(net.minecraft.sounds.SoundEvent sound, float volume) {
        if (!(this.level() instanceof ServerLevel level) || sound == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()
                    && DeniaArenaMembership.isCagedBy(player, this)) {
                player.playNotifySound(sound, SoundSource.HOSTILE, volume, 1.0F);
            }
        }
    }

    private void showComboScaleCountdownMessage(int seconds) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Component message = Component.translatable(
                "message.starfantasy_bosses.denia.combo_scale_countdown",
                Math.max(0, seconds)).withStyle(ChatFormatting.RED);
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()
                    && DeniaArenaMembership.isCagedBy(player, this)) {
                player.displayClientMessage(message, true);
                player.sendSystemMessage(message);
            }
        }
    }

    private void showComboScaleDigitForwardEffect(Entity effectSource, boolean left) {
        if (effectSource == null) {
            return;
        }
        Vec3 position = this.comboScaleDigitEffectPosition(left);
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                effectSource,
                position,
                position.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                0.0F,
                COMBO_SCALE_TELEPORT_EFFECT_SCALE,
                COMBO_SCALE_BLINK_VOLUME);
    }

    private Vec3 comboScaleDigitEffectPosition(boolean left) {
        Vec3 center = this.comboScaleEntity == null
                ? this.arenaHomePosition().add(0.0D, COMBO_SCALE_ENTITY_HEIGHT, 0.0D)
                : this.comboScaleEntity.position();
        double side = left ? -COMBO_SCALE_DIGIT_SIDE_OFFSET : COMBO_SCALE_DIGIT_SIDE_OFFSET;
        return center.add(this.comboScaleLocalRightDirection().scale(side))
                .add(0.0D, COMBO_SCALE_DIGIT_EFFECT_HEIGHT, 0.0D);
    }

    private Vec3 comboScaleLocalRightDirection() {
        Vec3 forward = this.horizontalForward();
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x);
        return right.lengthSqr() <= 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    private Vec3 comboScaleDirectionTowardSide(boolean left) {
        Vec3 center = this.comboScaleEntity == null
                ? this.arenaHomePosition().add(0.0D, COMBO_SCALE_ENTITY_HEIGHT, 0.0D)
                : this.comboScaleEntity.position();
        Vec3 sidePosition = this.comboScaleDigitEffectPosition(left);
        Vec3 direction = new Vec3(
                sidePosition.x - center.x,
                0.0D,
                sidePosition.z - center.z);
        return direction.lengthSqr() <= 1.0E-6D
                ? this.comboScaleLocalRightDirection().scale(left ? -1.0D : 1.0D)
                : direction.normalize();
    }

    private void finishComboScale() {
        if (this.comboScaleEntity != null && !this.comboScaleEntity.isRemoved()) {
            Vec3 position = this.comboScaleEntity.position();
            StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                    this,
                    position,
                    position.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                    0.0F,
                    COMBO_SCALE_TELEPORT_EFFECT_SCALE,
                    COMBO_SCALE_BLINK_VOLUME);
        }
        this.completeCombatPhaseTransition(2);
        this.finishAttack();
    }

    public boolean isComboScaleActive() {
        return this.comboScaleActive;
    }

    private void clearComboScaleRuntime() {
        this.releaseComboScaleSlidePlayers();
        this.clearComboScaleDangerCells();
        if (this.comboScaleEntity != null && !this.comboScaleEntity.isRemoved()) {
            this.comboScaleEntity.discard();
        }
        this.comboScaleEntity = null;
        this.comboScaleActive = false;
        this.comboScaleStartTick = 0;
        this.comboScalePhaseStartTick = 0;
        this.comboScaleRoundIndex = 0;
        this.comboScaleDifference = 0;
        this.comboScaleLargerLeft = false;
        this.comboScalePhase = ComboScalePhase.NONE;
        this.comboScaleDifferencePool.clear();
        this.comboScaleSlideDirection = Vec3.ZERO;
        this.setInvisible(false);
    }

    private void startComboFinalArt(LivingEntity target) {
        if (!this.canUseCombatTarget(target) || !(this.level() instanceof ServerLevel)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.playDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_SKILL_2.get());
        this.beginAttackInstance();
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.activeAttackKey = "combo_final_art";
        this.comboFinalArtActive = true;
        this.comboFinalArtStartTick = this.tickCount;
        this.comboFinalArtCoreStartTick = 0;
        this.comboFinalArtExecutionStarted = false;
        this.comboFinalArtExecutionResolved = false;
        this.comboFinalArtLastPullStartAge = -1;
        this.comboFinalArtLastArenaStrikeSpawnAge = 0;
        this.comboFinalArtLastLaserHitSoundTick = Integer.MIN_VALUE;
        this.comboFinalArtPendingSecondLongHandTicks.clear();

        Vec3 effectOrigin = this.position();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                target,
                effectOrigin,
                effectOrigin.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                this.getBbHeight() * 0.5F);
        this.setInvisible(true);
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        Vec3 home = this.arenaHomePosition();
        Vec3 destination = home.add(
                0.0D, COMBO_FINAL_ART_BOSS_HEIGHT, -COMBO_FINAL_ART_BOSS_NORTH_OFFSET);
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        this.setFacingDirection(home.subtract(destination));
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);
        this.syncCombatPosition();
        this.forcedPositionSyncTicks = Math.max(
                this.forcedPositionSyncTicks, TELEPORT_POSITION_SYNC_TICKS);
    }

    private void tickComboFinalArt() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.comboFinalArtExecutionResolved && !this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.getNavigation().stop();
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        this.setFacingDirection(this.arenaHomePosition().subtract(this.position()));
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_CHANNEL);

        int skillAge = this.tickCount - this.comboFinalArtStartTick;
        if (skillAge == COMBO_FINAL_ART_REVEAL_TICK) {
            this.revealComboFinalArt(target);
        }
        if (skillAge == COMBO_FINAL_ART_CORE_START_TICK) {
            this.spawnComboFinalArtCore();
        }
        if (this.comboFinalArtCoreStartTick <= 0) {
            return;
        }

        int coreAge = this.tickCount - this.comboFinalArtCoreStartTick;
        if (this.comboFinalArtExecutionResolved) {
            if (coreAge >= COMBO_FINAL_ART_EXECUTION_TICK
                    + COMBO_FINAL_ART_POST_EXPLOSION_WAIT_TICKS) {
                this.finishAttack();
            }
            return;
        }
        if (this.comboFinalArtCore == null || this.comboFinalArtCore.isRemoved()) {
            this.stopCombatRuntime(true);
            return;
        }

        if (this.tickCount % 10 == 0) {
            this.redirectFinalArtMobTargets();
        }

        this.tickComboFinalArtArenaStrikes(coreAge);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        if (coreAge >= 0 && coreAge < COMBO_FINAL_ART_EXECUTION_WARNING_START_TICK) {
            int pullInterval = coreAge >= COMBO_FINAL_ART_PULL_ACCELERATED_START_TICK
                    ? COMBO_FINAL_ART_PULL_ACCELERATED_INTERVAL_TICKS
                    : COMBO_FINAL_ART_PULL_BASE_INTERVAL_TICKS;
            if (this.comboFinalArtLastPullStartAge < 0
                    || coreAge >= this.comboFinalArtLastPullStartAge + pullInterval) {
                this.comboFinalArtLastPullStartAge = coreAge;
            }
            int pullAge = coreAge - this.comboFinalArtLastPullStartAge;
            if (pullAge == 0 && this.comboFinalArtEntity != null
                    && !this.comboFinalArtEntity.isRemoved()) {
                this.comboFinalArtEntity.triggerPullShockwave();
                this.playComboFinalArtWorldSound(
                        StarFantasyLibrarySoundRegistry.FINAL_ART_LOOP.get(), 3.0F);
            }
            if (pullAge >= 0 && pullAge < COMBO_FINAL_ART_PULL_DURATION_TICKS) {
                this.pullFinalArtEntities();
            }
            if (pullAge == COMBO_FINAL_ART_PULL_DURATION_TICKS) {
                this.startComboFinalArtLongHandSequence(target);
            }
        }
        this.tickComboFinalArtPendingSecondLongHands(target);

        if (coreAge >= COMBO_FINAL_ART_EXECUTION_WARNING_START_TICK
                && !this.comboFinalArtExecutionStarted) {
            this.beginComboFinalArtExecutionWarning();
        }
        if (coreAge == COMBO_FINAL_ART_EXECUTION_TICK - COMBO_FINAL_ART_BURST_END_LEAD_TICKS) {
            this.playComboFinalArtClientSound(
                    StarFantasyBossSoundRegistry.BURST_END.get(), 1.0F);
        }
        if (coreAge >= COMBO_FINAL_ART_EXECUTION_TICK
                && !this.comboFinalArtExecutionResolved) {
            this.resolveComboFinalArtExecution();
        }
    }

    private void revealComboFinalArt(LivingEntity effectSource) {
        if (!(this.level() instanceof ServerLevel level) || this.comboFinalArtEntity != null) {
            return;
        }
        Vec3 bossPosition = this.position();
        StarFantasyBossNetwork.showDeniaInstantTeleportEffect(
                effectSource,
                bossPosition.add(0.0D, -COMBO_SCALE_HIDDEN_EFFECT_OFFSET, 0.0D),
                bossPosition,
                this.getBbHeight() * 0.5F);
        this.setInvisible(false);
        this.comboFinalArtEntity = DeniaFinalArtEntity.spawn(
                level, this, this.arenaHomePosition());
        this.playComboFinalArtClientSound(
                StarFantasyLibrarySoundRegistry.FINAL_ART_START.get(), 3.0F);
    }

    private void playComboFinalArtClientSound(net.minecraft.sounds.SoundEvent sound, float volume) {
        if (!(this.level() instanceof ServerLevel level) || sound == null) {
            return;
        }
        Vec3 home = this.arenaHomePosition();
        double radiusSqr = COMBO_FINAL_ART_CLIENT_SOUND_RADIUS * COMBO_FINAL_ART_CLIENT_SOUND_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator()
                    && player.distanceToSqr(home) <= radiusSqr) {
                player.playNotifySound(sound, SoundSource.HOSTILE, volume, 1.0F);
            }
        }
    }

    private void playComboFinalArtWorldSound(net.minecraft.sounds.SoundEvent sound, float volume) {
        if (!(this.level() instanceof ServerLevel level) || sound == null) {
            return;
        }
        Vec3 home = this.arenaHomePosition();
        level.playSound(null, home.x, home.y, home.z,
                sound, SoundSource.HOSTILE, volume, 1.0F);
    }

    private void spawnComboFinalArtCore() {
        if (!(this.level() instanceof ServerLevel level) || this.comboFinalArtEntity == null
                || this.comboFinalArtEntity.isRemoved() || this.comboFinalArtCore != null) {
            this.stopCombatRuntime(true);
            return;
        }
        this.comboFinalArtCore = DeniaFinalArtCoreEntity.spawn(
                level, this, this.arenaHomePosition());
        this.comboFinalArtCoreStartTick = this.tickCount;
        this.redirectFinalArtMobTargets();
    }

    public LivingEntity finalArtTargetFor(Mob attacker) {
        if (!this.level().isClientSide && this.isAlive() && this.comboFinalArtActive
                && !this.comboFinalArtExecutionResolved && this.comboFinalArtCore != null
                && this.comboFinalArtCore.isAlive() && !this.comboFinalArtCore.isRemoved()
                && this.canAffectArenaEntity(attacker)) {
            this.comboFinalArtRedirectedMobs.put(attacker.getUUID(), attacker);
            return this.comboFinalArtCore;
        }
        return this;
    }

    private void redirectFinalArtMobTargets() {
        for (LivingEntity target : this.arenaLivingTargets()) {
            if (target instanceof Mob mob && (mob.getTarget() == this || finalArtBrainTarget(mob) == this)) {
                LivingEntity redirected = this.finalArtTargetFor(mob);
                if (redirected != this) {
                    if (mob.getTarget() == this) {
                        mob.setTarget(redirected);
                    }
                    if (finalArtBrainTarget(mob) == this) {
                        mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, redirected);
                    }
                    mob.getNavigation().stop();
                }
            }
        }
    }

    private static LivingEntity finalArtBrainTarget(Mob mob) {
        return mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                ? mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : null;
    }

    private void releaseFinalArtCore() {
        DeniaFinalArtCoreEntity core = this.comboFinalArtCore;
        this.comboFinalArtCore = null;
        List<Mob> attackers = new ArrayList<>(this.comboFinalArtRedirectedMobs.values());
        this.comboFinalArtRedirectedMobs.clear();
        for (Mob mob : attackers) {
            if (!mob.isAlive() || mob.isRemoved() || mob.level() != this.level()) {
                continue;
            }
            LivingEntity restored = this.isAlive() && this.isArenaActive() ? this : null;
            LivingEntity brainTarget = finalArtBrainTarget(mob);
            boolean changed = false;
            if (mob.getTarget() == core || (mob.getTarget() == null && brainTarget == null)) {
                mob.setTarget(restored);
                changed = true;
            }
            if (brainTarget == core && core != null) {
                if (restored == null) {
                    mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                } else {
                    mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, restored);
                }
                changed = true;
            }
            if (changed) {
                mob.getNavigation().stop();
            }
        }
        if (core != null && !core.isRemoved()) {
            core.discard();
        }
    }

    private void pullFinalArtEntities() {
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        Vec3 home = this.arenaHomePosition();
        for (LivingEntity target : this.arenaLivingTargets()) {
            Vec3 toHome = new Vec3(home.x - target.getX(), 0.0D, home.z - target.getZ());
            double distance = toHome.length();
            Vec3 horizontalMotion;
            if (distance <= 1.0E-4D) {
                Vec3 fallback = target.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
                if (fallback.lengthSqr() <= 1.0E-6D) {
                    fallback = new Vec3(0.0D, 0.0D, 1.0D);
                }
                horizontalMotion = fallback.normalize().scale(COMBO_FINAL_ART_PULL_MIN_HOME_DISTANCE);
            } else if (distance < COMBO_FINAL_ART_PULL_MIN_HOME_DISTANCE) {
                double pushDistance = COMBO_FINAL_ART_PULL_MIN_HOME_DISTANCE - distance;
                horizontalMotion = toHome.scale(-pushDistance / distance);
            } else {
                double pullDistance = Math.min(
                        distance - COMBO_FINAL_ART_PULL_MIN_HOME_DISTANCE,
                        COMBO_FINAL_ART_PULL_DISTANCE_PER_TICK);
                horizontalMotion = toHome.scale(pullDistance / distance);
            }
            Vec3 velocity = new Vec3(
                    horizontalMotion.x, target.getDeltaMovement().y, horizontalMotion.z);
            target.setDeltaMovement(velocity);
            target.hurtMarked = true;
            target.hasImpulse = true;
            if (target instanceof ServerPlayer player) {
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
        }
    }

    private void tickComboFinalArtArenaStrikes(int coreAge) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (coreAge >= COMBO_FINAL_ART_ARENA_STRIKE_ACCELERATED_START_TICK
                && coreAge + COMBO_FINAL_ART_ARENA_STRIKE_WARNING_TICKS
                <= COMBO_FINAL_ART_EXECUTION_TICK
                && this.shouldSpawnComboFinalArtArenaStrike(coreAge)) {
            this.spawnComboFinalArtArenaStrike();
            this.comboFinalArtLastArenaStrikeSpawnAge = coreAge;
        }
        for (int index = this.pendingFinalArtArenaStrikes.size() - 1; index >= 0; index--) {
            PendingFinalArtArenaStrike pending = this.pendingFinalArtArenaStrikes.get(index);
            if (pending.blackHole == null && this.tickCount >= pending.blackHoleSpawnTick) {
                pending.blackHole = DeniaBlackHoleEntity.spawnFallingStrike(
                        (ServerLevel) this.level(), this, pending.center,
                        COMBO_FINAL_ART_ARENA_STRIKE_BLACK_HOLE_HEIGHT);
            }
            if (this.tickCount < pending.hitTick) {
                continue;
            }
            this.performComboFinalArtArenaStrikeHit(pending.center);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            pending.blackHole = null;
            this.pendingFinalArtArenaStrikes.remove(index);
        }
        this.comboFinalArtLongHands.removeIf(
                longHand -> longHand == null || longHand.isRemoved());
    }

    private boolean shouldSpawnComboFinalArtArenaStrike(int coreAge) {
        return coreAge >= this.comboFinalArtLastArenaStrikeSpawnAge
                + COMBO_FINAL_ART_ARENA_STRIKE_ACCELERATED_INTERVAL_TICKS;
    }

    private void spawnComboFinalArtArenaStrike() {
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        Vec3 home = this.arenaHomePosition();
        double safeHalfSize = ARENA_HALF_SIZE - COMBO_FINAL_ART_ARENA_STRIKE_RADIUS;
        Vec3 desired = home.add(
                (this.random.nextDouble() * 2.0D - 1.0D) * safeHalfSize,
                0.0D,
                (this.random.nextDouble() * 2.0D - 1.0D) * safeHalfSize);
        Vec3 center = this.groundedPositionNear(desired, home.y + 8.0D)
                .add(0.0D, 0.06D, 0.0D);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this, center.subtract(0.0D, 0.06D, 0.0D), COMBO_FINAL_ART_ARENA_STRIKE_WARNING_TICKS,
                COMBO_FINAL_ART_ARENA_STRIKE_RADIUS, WarningColor.PURPLE);
        int hitTick = this.tickCount + COMBO_FINAL_ART_ARENA_STRIKE_WARNING_TICKS;
        this.pendingFinalArtArenaStrikes.add(new PendingFinalArtArenaStrike(
                center,
                hitTick - DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS,
                hitTick));
    }

    private void performComboFinalArtArenaStrikeHit(Vec3 center) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        double radius = COMBO_FINAL_ART_ARENA_STRIKE_RADIUS;
        double radiusSqr = radius * radius;
        AABB area = new AABB(
                center.x - radius, center.y - 0.25D, center.z - radius,
                center.x + radius, center.y + radius * 2.0D, center.z + radius);
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            double offsetX = target.getX() - center.x;
            double offsetZ = target.getZ() - center.z;
            if (offsetX * offsetX + offsetZ * offsetZ > radiusSqr) {
                continue;
            }
            target.invulnerableTime = 0;
            this.hurtTargetAndStackBrokenHeart(target, this.finalArtFixedVoidDamageSource(target),
                    this.scaledDamage(COMBO_FINAL_ART_ARENA_STRIKE_DAMAGE));
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private void startComboFinalArtLongHandSequence(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }
        Vec3 firstStart = this.comboFinalArtPlayerRayEdgePosition(target);
        DeniaFinalArtLongHandEntity first = DeniaFinalArtLongHandEntity.spawn(
                level, this, firstStart, target.position(), true);
        if (first != null) {
            this.comboFinalArtLongHands.add(first);
        }
        this.comboFinalArtPendingSecondLongHandTicks.add(
                this.tickCount + COMBO_FINAL_ART_SECOND_LONG_HAND_DELAY_TICKS);
    }

    private void tickComboFinalArtPendingSecondLongHands(LivingEntity target) {
        for (int index = this.comboFinalArtPendingSecondLongHandTicks.size() - 1;
             index >= 0; index--) {
            if (this.tickCount < this.comboFinalArtPendingSecondLongHandTicks.get(index)) {
                continue;
            }
            this.spawnComboFinalArtRandomLongHand(target);
            this.comboFinalArtPendingSecondLongHandTicks.remove(index);
        }
    }

    private void spawnComboFinalArtRandomLongHand(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }
        Vec3 start = this.randomComboFinalArtEdgePosition();
        Vec3 direction = this.arenaHomePosition().subtract(start).multiply(1.0D, 0.0D, 1.0D);
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            direction = direction.normalize();
        }
        double aimOffset = (this.random.nextDouble() * 2.0D - 1.0D)
                * COMBO_FINAL_ART_SECOND_LONG_HAND_MAX_AIM_OFFSET_DEGREES;
        Vec3 aimPosition = start.add(rotateHorizontal(direction, aimOffset));
        DeniaFinalArtLongHandEntity second = DeniaFinalArtLongHandEntity.spawn(
                level, this, start, aimPosition, false);
        if (second != null) {
            this.comboFinalArtLongHands.add(second);
        }
    }

    private Vec3 comboFinalArtPlayerRayEdgePosition(LivingEntity target) {
        Vec3 home = this.arenaHomePosition();
        Vec3 direction = home.subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            direction = direction.normalize();
        }
        double spawnOffset = (this.random.nextDouble() * 2.0D - 1.0D)
                * COMBO_FINAL_ART_FIRST_LONG_HAND_MAX_SPAWN_OFFSET_DEGREES;
        direction = rotateHorizontal(direction, spawnOffset);
        double edge = ARENA_HALF_SIZE - COMBO_FINAL_ART_LONG_HAND_EDGE_INSET;
        double xDistance = Math.abs(direction.x) > 1.0E-6D
                ? edge / Math.abs(direction.x) : Double.POSITIVE_INFINITY;
        double zDistance = Math.abs(direction.z) > 1.0E-6D
                ? edge / Math.abs(direction.z) : Double.POSITIVE_INFINITY;
        return home.add(direction.scale(Math.min(xDistance, zDistance)));
    }

    private Vec3 randomComboFinalArtEdgePosition() {
        Vec3 home = this.arenaHomePosition();
        double edge = ARENA_HALF_SIZE - COMBO_FINAL_ART_LONG_HAND_EDGE_INSET;
        double lateral = (this.random.nextDouble() * 2.0D - 1.0D) * edge;
        int wall = this.random.nextInt(4);
        return switch (wall) {
            case 0 -> home.add(-edge, 0.0D, lateral);
            case 1 -> home.add(edge, 0.0D, lateral);
            case 2 -> home.add(lateral, 0.0D, -edge);
            default -> home.add(lateral, 0.0D, edge);
        };
    }

    private void beginComboFinalArtExecutionWarning() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.comboFinalArtExecutionStarted = true;
        Vec3 cubeCenter = this.comboFinalArtEntity != null && !this.comboFinalArtEntity.isRemoved()
                ? this.comboFinalArtEntity.restingCubeCenter()
                : this.arenaHomePosition().add(0.0D, DeniaFinalArtEntity.RESTING_CUBE_HEIGHT, 0.0D);
        this.comboFinalArtExecutionBlackHole = DeniaBlackHoleEntity.spawnFinalArtExecution(
                level, this, cubeCenter);
        StarFantasyVfx.purpleGroundWarningCircleOwnedStatic(
                this,
                this.arenaHomePosition(),
                COMBO_FINAL_ART_EXECUTION_TICK - COMBO_FINAL_ART_EXECUTION_WARNING_START_TICK,
                COMBO_FINAL_ART_EXECUTION_RADIUS);
    }

    private void resolveComboFinalArtExecution() {
        int runtimeRevision = this.attackRuntimeRevision;
        this.comboFinalArtExecutionResolved = true;
        this.completeCombatPhaseTransition(3);
        if (this.comboFinalArtEntity != null && !this.comboFinalArtEntity.isRemoved()) {
            this.comboFinalArtEntity.beginFadeOut(COMBO_FINAL_ART_FADE_OUT_TICKS);
        }
        this.releaseFinalArtCore();
        if (this.comboFinalArtExecutionBlackHole != null
                && !this.comboFinalArtExecutionBlackHole.isRemoved()) {
            this.comboFinalArtExecutionBlackHole.beginFinalArtExplosion();
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 home = this.arenaHomePosition();
        StarFantasyVfx.finalExplosion(
                level,
                home,
                COMBO_FINAL_ART_EXPLOSION_COLOR,
                COMBO_FINAL_ART_EXPLOSION_ALPHA,
                COMBO_FINAL_ART_EXPLOSION_SCALE,
                true,
                COMBO_FINAL_ART_EXPLOSION_LIFETIME_TICKS);
        MirrorBossOrbitalCannonTuning.Snapshot shake = MirrorBossOrbitalCannonTuning.current();
        MirrorBossOrbitalCannonScreenEffects.playImpact(
                level,
                home,
                shake.effectRange());
        int shakeHoldTicks = Math.min(40, COMBO_FINAL_ART_SHAKE_TICKS);
        int shakeFadeTicks = COMBO_FINAL_ART_SHAKE_TICKS - shakeHoldTicks;
        StarFantasyVfx.areaImpactShake(this, home, shake.effectRange(), 0, shakeHoldTicks,
                shakeFadeTicks, (float) (shake.shakeAmplitude() * 0.5D));
        double radiusSqr = COMBO_FINAL_ART_EXECUTION_RADIUS * COMBO_FINAL_ART_EXECUTION_RADIUS;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.level() != level || player.isRemoved() || !player.isAlive()
                    || player.isCreative() || player.isSpectator()
                    || !DeniaArenaMembership.isOwnedBy(player, this)) {
                continue;
            }
            double offsetX = player.getX() - home.x;
            double offsetZ = player.getZ() - home.z;
            if (offsetX * offsetX + offsetZ * offsetZ <= radiusSqr) {
                this.trueKillPlayerAndAwardAdvancement(
                        player, COMBO_FINAL_ART_TRUE_KILL_DAMAGE, "combo_scale_boundary");
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
        AABB executionArea = new AABB(home.x - COMBO_FINAL_ART_EXECUTION_RADIUS,
                level.getMinBuildHeight(), home.z - COMBO_FINAL_ART_EXECUTION_RADIUS,
                home.x + COMBO_FINAL_ART_EXECUTION_RADIUS, level.getMaxBuildHeight(),
                home.z + COMBO_FINAL_ART_EXECUTION_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, executionArea, this::canDamageWithAttack)) {
            if (target instanceof Player) {
                continue;
            }
            double offsetX = target.getX() - home.x;
            double offsetZ = target.getZ() - home.z;
            if (offsetX * offsetX + offsetZ * offsetZ <= radiusSqr) {
                this.executeAttackTarget(target, COMBO_FINAL_ART_TRUE_KILL_DAMAGE, "combo_scale_boundary");
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
    }

    void executeAttackTarget(LivingEntity target, float damage, String reason) {
        if (!this.canDamageWithAttack(target) || target instanceof DeniaFinalArtCoreEntity) {
            return;
        }
        if (target instanceof ServerPlayer player) {
            this.trueKillPlayerAndAwardAdvancement(player, damage, reason);
        } else if (!(target instanceof Player)) {
            target.kill();
        }
    }

    void trueKillPlayerAndAwardAdvancement(ServerPlayer player, float damage, String reason) {
        StarFantasyTrueKillHelper.trueKillPlayer(player, damage, reason, this::awardKilledByDeniaAdvancement);
    }

    private void awardKilledByDeniaAdvancement(ServerPlayer player) {
        Advancement advancement = player.server.getAdvancements().getAdvancement(KILLED_BY_DENIA_ADVANCEMENT);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "denia");
        }
    }

    public boolean isComboFinalArtActive() {
        return this.comboFinalArtActive;
    }

    Vec3 comboFinalArtHomePosition() {
        return this.arenaHomePosition();
    }

    DamageSource finalArtFixedDamageSource(LivingEntity target, boolean magic) {
        DamageSource base = magic ? this.damageSources().magic() : this.damageSources().mobAttack(this);
        return this.finalArtFixedDamageSource(target, base);
    }

    private DamageSource finalArtFixedVoidDamageSource(LivingEntity target) {
        return this.finalArtFixedDamageSource(target, this.damageSources().fellOutOfWorld());
    }

    private DamageSource finalArtFixedDamageSource(LivingEntity target, DamageSource base) {
        Vec3 look = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (look.lengthSqr() <= 1.0E-6D) {
            float yaw = target.getYRot() * Mth.DEG_TO_RAD;
            look = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        } else {
            look = look.normalize();
        }
        Vec3 sourcePosition = target.position()
                .add(look.scale(COMBO_FINAL_ART_FIXED_DAMAGE_SOURCE_DISTANCE))
                .add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        return new DamageSource(base.typeHolder(), this, this, sourcePosition);
    }

    void playFinalArtLaserHitSoundOnce() {
        if (!(this.level() instanceof ServerLevel level)
                || this.comboFinalArtLastLaserHitSoundTick == this.tickCount) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            return;
        }
        this.comboFinalArtLastLaserHitSoundTick = this.tickCount;
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get(),
                SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    public void onFinalArtCoreDestroyed(DeniaFinalArtCoreEntity core) {
        if (this.level().isClientSide || !this.comboFinalArtActive
                || this.comboFinalArtExecutionResolved || core == null
                || core != this.comboFinalArtCore) {
            return;
        }
        this.spawnFinalArtCoreDestroyedExplosion();
        this.completeCombatPhaseTransition(3);
        this.startFinalArtStun();
    }

    private void spawnFinalArtCoreDestroyedExplosion() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 cubeCenter = this.comboFinalArtEntity != null && !this.comboFinalArtEntity.isRemoved()
                ? this.comboFinalArtEntity.restingCubeCenter()
                : this.arenaHomePosition().add(0.0D, DeniaFinalArtEntity.RESTING_CUBE_HEIGHT, 0.0D);
        DeniaBlackHoleEntity.spawnFinalArtExplosionVisual(level, this, cubeCenter);
    }

    private void clearComboFinalArtRuntime() {
        for (PendingFinalArtArenaStrike pending : this.pendingFinalArtArenaStrikes) {
            if (pending.blackHole != null && !pending.blackHole.isRemoved()) {
                pending.blackHole.discard();
            }
        }
        this.pendingFinalArtArenaStrikes.clear();
        for (DeniaFinalArtLongHandEntity longHand : this.comboFinalArtLongHands) {
            if (longHand != null && !longHand.isRemoved()) {
                longHand.discardForSkillEnd();
            }
        }
        this.comboFinalArtLongHands.clear();
        this.comboFinalArtPendingSecondLongHandTicks.clear();
        this.releaseFinalArtCore();
        if (this.comboFinalArtEntity != null && !this.comboFinalArtEntity.isRemoved()) {
            this.comboFinalArtEntity.discard();
        }
        if (this.comboFinalArtExecutionBlackHole != null
                && !this.comboFinalArtExecutionBlackHole.isRemoved()) {
            this.comboFinalArtExecutionBlackHole.discard();
        }
        this.comboFinalArtCore = null;
        this.comboFinalArtEntity = null;
        this.comboFinalArtExecutionBlackHole = null;
        this.comboFinalArtActive = false;
        this.comboFinalArtStartTick = 0;
        this.comboFinalArtCoreStartTick = 0;
        this.comboFinalArtExecutionStarted = false;
        this.comboFinalArtExecutionResolved = false;
        this.comboFinalArtLastPullStartAge = -1;
        this.comboFinalArtLastArenaStrikeSpawnAge = 0;
        this.comboFinalArtLastLaserHitSoundTick = Integer.MIN_VALUE;
        this.setInvisible(false);
    }

    private void tickCombo4() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);

        int age = this.tickCount - this.combo4StartTick;
        this.faceTarget(target);
        this.lockAttackFacing(target);

        switch (age) {
            case COMBO_4_PHASE_3_WINK_BLACK_HOLE_START_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.startCombo4WinkBlackHole(target);
                }
            }
            case COMBO_4_PHASE_2_WINK_BLACK_HOLE_START_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.performCombo4WinkBlackHoleHit();
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
                if (this.combo4Phase >= 2) {
                    this.startCombo4WinkBlackHole(target);
                }
            }
            case COMBO_4_PHASE_2_WINK_BLACK_HOLE_HIT_TICK -> {
                if (this.combo4Phase >= 2) {
                    this.performCombo4WinkBlackHoleHit();
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
            }
            case COMBO_4_FIRST_SLASH_START_TICK -> {
                this.startCombo4FirstSlash(target);
            }
            case COMBO_4_FIRST_SLIDE_START_TICK -> this.startSlideChase(target, DEFAULT_SLIDE);
            case COMBO_4_FIRST_HIT_TICK -> {
                this.performCombo4YellowHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_4_SECOND_WARNING_START_TICK -> this.startCombo4YellowWarning(1.0D,
                    COMBO_4_SECOND_WARNING_TICKS, true);
            case COMBO_4_ATTACK_2_START_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
                this.startSlideChase(target, DEFAULT_SLIDE);
                this.syncCombatPosition();
            }
            case COMBO_4_SECOND_HIT_TICK -> {
                this.performCombo4YellowHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_4_SLAM_WARNING_START_TICK -> this.startCombo4Slam(target);
            case COMBO_4_AERIAL_CLEAVE_LOOP_START_TICK -> this.startCombo4AerialCleaveLoop(target);
            case COMBO_4_SLAM_HIT_TICK -> {
                this.performCombo4SlamHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_4_LONG_HAND_START_TICK -> this.startCombo4FinalLongHand();
            case COMBO_4_ROLL_BACK_START_TICK -> {
                this.startCombo4RollBack(target);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_4_PHASE_2_EXTENSION_START_TICK -> {
                if (this.combo4Phase >= 2) {
                    this.startCombo4Phase2Extension(target);
                }
            }
            case COMBO_4_PHASE_2_SLIDE_START_TICK -> {
                if (this.combo4Phase >= 2) {
                    this.startSlideChase(target, COMBO_4_PHASE_2_SLIDE);
                }
            }
            case COMBO_4_PHASE_2_HIT_TICK -> {
                if (this.combo4Phase >= 2) {
                    this.performCombo4Phase2Hit(target);
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
            }
            case COMBO_4_PHASE_3_PHANTOM_HIT_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.performCombo4Phase3PhantomSlamHits();
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                    this.startCombo4YellowWarning(3.0D,
                            COMBO_4_PHASE_3_ATTACK_2_WARNING_TICKS, true);
                }
            }
            case COMBO_4_PHASE_3_ATTACK_2_START_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.startCombo4Phase3Attack2(target);
                }
            }
            case COMBO_4_PHASE_3_ATTACK_2_SLIDE_START_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.startSlideChase(target, COMBO_4_PHASE_2_SLIDE);
                }
            }
            case COMBO_4_PHASE_3_ATTACK_2_HIT_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.performCombo4Phase3Attack2Hit(target);
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
            }
            case COMBO_4_PHASE_3_BLACK_HOLE_HIT_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.performCombo4Phase3BlackHoleHits();
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                    this.startCombo4Phase3Attack3Warning();
                }
            }
            case COMBO_4_PHASE_3_ATTACK_3_START_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.startCombo4Phase3Attack3(target);
                }
            }
            case COMBO_4_PHASE_3_ATTACK_3_SLIDE_START_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.startSlideChase(target, COMBO_4_PHASE_2_SLIDE);
                }
            }
            case COMBO_4_PHASE_3_ATTACK_3_HIT_TICK -> {
                if (this.combo4Phase >= 3) {
                    this.performCombo4Phase3Attack3Hit(target);
                    if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
                }
            }
            default -> {
            }
        }

        if (!this.combo4Active || this.postureStunTicks > 0) {
            return;
        }

        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        } else if (age >= COMBO_4_SLAM_WARNING_START_TICK
                && age < COMBO_4_AERIAL_CLEAVE_LOOP_START_TICK) {
            this.tickCombo4Ascent(age - COMBO_4_SLAM_WARNING_START_TICK);
        } else if (age >= COMBO_4_ROLL_BACK_START_TICK && age < COMBO_4_END_TICK) {
            this.tickCombo4RollBack(age - COMBO_4_ROLL_BACK_START_TICK);
        }

        if (this.combo4Phase < 2 && age >= COMBO_4_END_TICK) {
            this.finishAttack();
        } else if (this.combo4Phase == 2 && age >= COMBO_4_PHASE_2_FINISH_TICK) {
            this.finishAttack();
        } else if (this.combo4Phase >= 3 && age >= COMBO_4_PHASE_3_FINISH_TICK) {
            this.finishAttack();
        }
    }

    private void startCombo4FirstSlash(LivingEntity target) {
        this.setNoGravity(false);
        this.teleportInstantly(this.destinationInFrontOfTargetFacing(
                target, COMBO_4_PLAYER_FRONT_DISTANCE));
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1);
        this.startCombo4YellowWarning(1.0D, COMBO_4_FIRST_WARNING_TICKS, false);
        this.syncCombatPosition();
    }

    private void startCombo4YellowWarning(double radiusScale, int warningTicks, boolean clearExistingWarnings) {
        if (clearExistingWarnings) {
            this.clearActiveWarnings();
        }
        this.spawnAttackWarningRing(AttackGuardType.YELLOW, warningTicks, radiusScale);
    }

    private void performCombo4YellowHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showClawSlashEffect();
        this.damageForwardSector(COMBO_4_SLASH_RADIUS, COMBO_4_SLASH_DAMAGE,
                AttackGuardType.YELLOW, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
    }

    private void spawnCombo4OpeningIllusions(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 origin = this.position();
        Vec3 forward = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.horizontalForward();
        } else {
            forward = forward.normalize();
        }
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x);

        this.playLaserSummonSound(origin);
        Vec3 laneOrigin = new Vec3(origin.x, this.arenaHomePosition().y, origin.z);
        double[] offsets = this.combo4Phase >= 2
                ? new double[]{COMBO_4_OPENING_ILLUSION_OFFSET,
                COMBO_4_PHASE_2_OPENING_ILLUSION_OFFSET}
                : new double[]{COMBO_4_OPENING_ILLUSION_OFFSET};
        for (double offset : offsets) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 position = laneOrigin.add(right.scale(offset * side));
                DeniaIllusionEntity.spawn(
                        level,
                        this,
                        position,
                        origin,
                        forward,
                        COMBO_4_OPENING_WARNING_TICKS,
                        COMBO_4_OPENING_LASER_WIDTH,
                        COMBO_4_OPENING_LASER_LENGTH,
                        COMBO_4_OPENING_DAMAGE,
                        side < 0
                );
            }
        }
    }

    private void startCombo4WinkBlackHole(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        this.combo4WinkBlackHoleCenter = this.groundedPositionNear(
                target.position(), target.getY() + 8.0D);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this,
                this.combo4WinkBlackHoleCenter,
                DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS,
                COMBO_4_PHASE_2_WINK_BLACK_HOLE_RADIUS,
                WarningColor.RED);
        DeniaBlackHoleEntity.spawnFallingStrike(
                level,
                this,
                this.combo4WinkBlackHoleCenter,
                COMBO_4_PHASE_2_WINK_BLACK_HOLE_SPAWN_HEIGHT);
    }

    private void performCombo4WinkBlackHoleHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.combo4WinkBlackHoleCenter.equals(Vec3.ZERO)) {
            return;
        }

        Vec3 center = this.combo4WinkBlackHoleCenter;
        double radius = COMBO_4_PHASE_2_WINK_BLACK_HOLE_RADIUS;
        double radiusSqr = radius * radius;
        AABB area = new AABB(
                center.x - radius, center.y - 0.25D, center.z - radius,
                center.x + radius, center.y + ATTACK_VERTICAL_HEIGHT, center.z + radius);
        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            if (dx * dx + dz * dz > radiusSqr) {
                continue;
            }
            entity.invulnerableTime = 0;
            this.hurtTargetAndStackBrokenHeart(
                    entity, this.damageSources().indirectMagic(this, this),
                    this.scaledDamage(COMBO_4_PHASE_2_WINK_BLACK_HOLE_DAMAGE));
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
        this.combo4WinkBlackHoleCenter = Vec3.ZERO;
    }

    private void startCombo4Phase2Extension(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        this.clearActiveWarnings();
        Vec3 teleportOrigin = this.position();
        Vec3 forward = new Vec3(
                target.getX() - teleportOrigin.x, 0.0D, target.getZ() - teleportOrigin.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.horizontalForward();
        }
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 projectileOrigin = teleportOrigin.add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        Vec3 targetGround = this.groundedPositionNear(target.position(), target.getY() + 8.0D);
        for (int i = 0; i < COMBO_4_PHASE_2_PROJECTILE_COUNT; i++) {
            double initialAngle = i * COMBO_4_PHASE_2_PROJECTILE_ANGLE_INTERVAL;
            Vec3 initialDirection = rotateHorizontal(forward, initialAngle);
            Vec3 endpointOffset = rotateHorizontal(forward, initialAngle + 180.0D)
                    .scale(COMBO_4_PHASE_2_PROJECTILE_TARGET_OFFSET);
            Vec3 endpoint = targetGround.add(endpointOffset).add(0.0D, 0.8D, 0.0D);
            Vec3 warningCenter = targetGround.add(endpointOffset);
            DeniaMiniBlackHoleProjectileEntity.spawn(
                    level, this, projectileOrigin, initialDirection, endpoint, warningCenter);
        }

        Vec3 teleportDirection = rotateHorizontal(forward, 90.0D);
        Vec3 desiredDestination = target.position().add(
                teleportDirection.scale(COMBO_4_PHASE_2_TELEPORT_DISTANCE));
        Vec3 destination = this.groundedPositionNear(
                desiredDestination, target.getY() + 8.0D);
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.teleportInstantly(destination);
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_SLOW_HALF);
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, true);
        this.startCombo4YellowWarning(3.0D, COMBO_4_PHASE_2_WARNING_TICKS, true);
        this.playSwordShotSound(projectileOrigin);
        this.syncCombatPosition();
    }

    private void performCombo4Phase2Hit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showCombo4Phase2ClawSlashEffect();
        this.damageForwardSector(
                COMBO_4_PHASE_2_LARGE_SLASH_RADIUS,
                COMBO_4_PHASE_2_LARGE_SLASH_DAMAGE,
                AttackGuardType.YELLOW,
                1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
        if (this.combo4Phase >= 3) {
            this.startCombo4Phase3PhantomSlams();
        } else {
            this.scheduleGroundLaserWaves(target, COMBO_1_PHASE_1_GROUND_LASER_WAVES);
        }
    }

    private void startCombo4Phase3PhantomSlams() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        this.combo4Phase3PhantomSlamCenters.clear();
        Vec3 forward = this.activeAttackForward();
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.horizontalForward();
        }
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 warningBase = this.position().add(forward.scale(COMBO_4_PHASE_3_PHANTOM_FORWARD_OFFSET));
        Vec3 spawnBase = this.position().add(0.0D, COMBO_4_PHASE_3_PHANTOM_SPAWN_HEIGHT, 0.0D);
        for (double side : new double[]{-1.0D, 1.0D}) {
            Vec3 lateral = rotateHorizontal(forward, 90.0D * side)
                    .scale(COMBO_4_PHASE_3_PHANTOM_LATERAL_OFFSET);
            Vec3 slamCenter = this.groundedPositionNear(
                    warningBase.add(lateral), this.getY() + 8.0D);
            this.combo4Phase3PhantomSlamCenters.add(slamCenter);
            StarFantasyVfx.groundWarningCircleOwnedStatic(
                    this,
                    slamCenter,
                    COMBO_4_PHASE_3_PHANTOM_WARNING_TICKS,
                    COMBO_4_PHASE_3_PHANTOM_SLAM_RADIUS,
                    WarningColor.RED);

            Vec3 spawnPosition = spawnBase.add(
                    rotateHorizontal(forward, COMBO_4_PHASE_3_PHANTOM_SPAWN_ANGLE * side)
                            .scale(COMBO_4_PHASE_3_PHANTOM_SPAWN_OFFSET));
            DeniaIllusionEntity.spawnPhase3Slam(
                    level, this, spawnPosition, slamCenter, forward);
        }
    }

    private void performCombo4Phase3PhantomSlamHits() {
        int runtimeRevision = this.attackRuntimeRevision;
        for (Vec3 center : List.copyOf(this.combo4Phase3PhantomSlamCenters)) {
            this.damageCombo4Circle(
                    center,
                    COMBO_4_PHASE_3_PHANTOM_SLAM_RADIUS,
                    COMBO_4_PHASE_3_PHANTOM_SLAM_DAMAGE,
                    AttackGuardType.RED);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
        this.combo4Phase3PhantomSlamCenters.clear();
        this.clearActiveWarnings();
    }

    private void startCombo4Phase3Attack2(LivingEntity target) {
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2_HALF);
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, true);
        this.syncCombatPosition();
    }

    private void performCombo4Phase3Attack2Hit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showCombo4Phase2ClawSlashEffect();
        this.damageForwardSector(
                COMBO_4_PHASE_2_LARGE_SLASH_RADIUS,
                COMBO_4_PHASE_2_LARGE_SLASH_DAMAGE,
                AttackGuardType.YELLOW,
                1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
        this.startCombo4Phase3BlackHoles(target);
    }

    private void startCombo4Phase3BlackHoles(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        this.combo4Phase3BlackHoleCenters.clear();
        Vec3 forward = this.horizontalDirectionTo(target);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = this.activeAttackForward();
        }
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        for (double side : new double[]{-1.0D, 1.0D}) {
            Vec3 desired = target.position().add(
                    rotateHorizontal(forward, 90.0D * side)
                            .scale(COMBO_1_PHASE_3_BLACK_HOLE_LATERAL_OFFSET));
            Vec3 center = this.groundedPositionNear(desired, target.getY() + 8.0D);
            this.combo4Phase3BlackHoleCenters.add(center);
            StarFantasyVfx.groundWarningCircleOwnedStatic(
                    this,
                    center,
                    DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS,
                    COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE_RADIUS,
                    WarningColor.RED);
            DeniaBlackHoleEntity.spawnFallingStrike(
                    level, this, center, COMBO_1_PHASE_3_BLACK_HOLE_SPAWN_HEIGHT);
        }
    }

    private void performCombo4Phase3BlackHoleHits() {
        int runtimeRevision = this.attackRuntimeRevision;
        double radius = COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE_RADIUS;
        double radiusSqr = radius * radius;
        for (Vec3 center : List.copyOf(this.combo4Phase3BlackHoleCenters)) {
            AABB area = new AABB(
                    center.x - radius,
                    center.y - 0.25D,
                    center.z - radius,
                    center.x + radius,
                    center.y + ATTACK_VERTICAL_HEIGHT,
                    center.z + radius);
            for (LivingEntity entity : this.level().getEntitiesOfClass(
                    LivingEntity.class, area, this::canDamageWithAttack)) {
                double dx = entity.getX() - center.x;
                double dz = entity.getZ() - center.z;
                if (dx * dx + dz * dz > radiusSqr) {
                    continue;
                }
                entity.invulnerableTime = 0;
                this.hurtTargetAndStackBrokenHeart(
                        entity, this.damageSources().indirectMagic(this, this),
                        this.scaledDamage(COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE));
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
        this.combo4Phase3BlackHoleCenters.clear();
    }

    private void startCombo4Phase3Attack3Warning() {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(
                AttackGuardType.RED,
                COMBO_4_PHASE_3_ATTACK_3_WARNING_TICKS,
                COMBO_4_PHASE_3_BODY_WARNING_SCALE);
    }

    private void startCombo4Phase3Attack3(LivingEntity target) {
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_3);
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, true);
        this.syncCombatPosition();
    }

    private void performCombo4Phase3Attack3Hit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showCombo4Phase2ClawSlashEffect();
        this.damageForwardSector(
                COMBO_4_PHASE_2_LARGE_SLASH_RADIUS,
                COMBO_4_PHASE_3_ATTACK_3_DAMAGE,
                AttackGuardType.RED,
                1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
        this.scheduleGroundLaserWaves(target, COMBO_4_PHASE_3_GROUND_LASER_WAVES);
    }

    private void startCombo4Slam(LivingEntity target) {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_4_SLAM_WARNING_TICKS);
        this.combo4SlamCenter = this.groundedPositionNear(
                target.position(), Math.max(target.getY(), this.getY()) + 8.0D);
        StarFantasyVfx.groundWarningCircleOwnedStatic(this,
                this.combo4SlamCenter,
                COMBO_4_SLAM_WARNING_TICKS, COMBO_4_SLAM_RADIUS, WarningColor.RED);
        this.combo4SlamOrigin = this.position();
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
    }

    private void startCombo4AerialCleaveLoop(LivingEntity target) {
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_AERIAL_CLEAVE_LOOP);
        this.teleportWithAfterimage(this.combo4SlamCenter);
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.syncCombatPosition();
    }

    private void performCombo4SlamHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.damageCombo4Circle(this.combo4SlamCenter,
                COMBO_4_SLAM_RADIUS, COMBO_4_SLAM_DAMAGE, AttackGuardType.RED);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        StarFantasyVfx.slamShockwave(this, this.combo4SlamCenter, COMBO_4_SLAM_RADIUS * 1.5D);
        DeniaSlamEchoEntity.spawn(this, this.combo4SlamCenter, COMBO_4_SLAM_RADIUS);
        StarFantasyVfx.stomp(this, this.combo4SlamCenter, 1.5F,
                0.94F + this.random.nextFloat() * 0.12F);
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_4_POST_SLAM_WARNING_TICKS);
        this.syncCombatPosition();
    }

    private void startCombo4RollBack(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        this.clearActiveWarnings();
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ROLL_BACK);
        this.combo4RollOrigin = this.position();
        this.combo4RollBackward = this.activeAttackForward().reverse();
        if (this.combo4RollBackward.lengthSqr() <= 1.0E-6D) {
            this.combo4RollBackward = new Vec3(0.0D, 0.0D, -1.0D);
        } else {
            this.combo4RollBackward = this.combo4RollBackward.normalize();
        }
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.showCombo4CrossClawSlashEffect();
        this.damageForwardSector(COMBO_4_FINAL_RADIUS, COMBO_4_FINAL_DAMAGE,
                AttackGuardType.RED, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.syncCombatPosition();
    }

    private void startCombo4FinalLongHand() {
        this.playFixedLongHandAnimationOverride(
                "attack_3",
                COMBO_4_END_TICK - COMBO_4_LONG_HAND_START_TICK,
                this.position(),
                this.getYRot()
        );
    }

    private void tickCombo4Ascent(int movementTick) {
        double progress = Mth.clamp(
                (double) (movementTick + 1) / COMBO_4_ASCENT_MOVE_TICKS, 0.0D, 1.0D);
        double easedHeight = COMBO_4_SLAM_HEIGHT * (1.0D - (1.0D - progress) * (1.0D - progress));
        Vec3 desired = this.combo4SlamOrigin.add(0.0D, easedHeight, 0.0D);
        this.move(MoverType.SELF, desired.subtract(this.position()));
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
        this.syncCombatPosition();
    }

    private void tickCombo4RollBack(int movementTick) {
        double progress = Mth.clamp(
                (double) (movementTick + 1) / COMBO_4_ROLL_TRAJECTORY_TICKS, 0.0D, 1.0D);
        double horizontalDistance = COMBO_4_ROLL_DISTANCE * progress;
        double verticalOffset = 4.0D * COMBO_4_ROLL_HEIGHT * progress * (1.0D - progress);
        Vec3 desired = this.combo4RollOrigin
                .add(this.combo4RollBackward.scale(horizontalDistance))
                .add(0.0D, verticalOffset, 0.0D);
        this.move(MoverType.SELF, desired.subtract(this.position()));
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
        this.syncCombatPosition();
    }

    private void damageCombo4Circle(Vec3 center, double radius, float damage, AttackGuardType guardType) {
        int runtimeRevision = this.attackRuntimeRevision;
        AABB area = new AABB(
                center.x - radius,
                center.y - 0.25D,
                center.z - radius,
                center.x + radius,
                center.y + ATTACK_VERTICAL_HEIGHT,
                center.z + radius
        );
        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 offset = new Vec3(entity.getX() - center.x, 0.0D, entity.getZ() - center.z);
            if (offset.lengthSqr() <= radius * radius) {
                this.hurtAttackTarget(entity, this.damageSources().mobAttack(this),
                        damage, guardType, false);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
    }

    private Vec3 destinationInFrontOfTargetFacing(LivingEntity target, double distance) {
        Vec3 look = target.getLookAngle();
        Vec3 horizontalLook = new Vec3(look.x, 0.0D, look.z);
        if (horizontalLook.lengthSqr() <= 1.0E-6D) {
            horizontalLook = new Vec3(target.getX() - this.getX(), 0.0D,
                    target.getZ() - this.getZ());
        }
        if (horizontalLook.lengthSqr() <= 1.0E-6D) {
            horizontalLook = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 desired = target.position().add(horizontalLook.normalize().scale(distance));
        return this.groundedPositionNear(desired, Math.max(target.getY(), this.getY()) + 8.0D);
    }

    private Vec3 combo3OpeningLateralDestination(LivingEntity target) {
        Vec3 bossPosition = this.position();
        Vec3 bossToTarget = new Vec3(
                target.getX() - bossPosition.x, 0.0D, target.getZ() - bossPosition.z);
        if (bossToTarget.lengthSqr() <= 1.0E-6D) {
            bossToTarget = this.horizontalForward();
        }
        if (bossToTarget.lengthSqr() <= 1.0E-6D) {
            bossToTarget = new Vec3(0.0D, 0.0D, 1.0D);
        }
        bossToTarget = bossToTarget.normalize();
        double side = this.random.nextBoolean() ? 1.0D : -1.0D;
        Vec3 lateral = new Vec3(-bossToTarget.z * side, 0.0D, bossToTarget.x * side);
        Vec3 desired = bossPosition.add(lateral.scale(COMBO_3_OPENING_LATERAL_DISTANCE));
        return this.groundedPositionNear(desired, Math.max(target.getY(), this.getY()) + 8.0D);
    }

    private void tickCombo3() {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        int age = this.tickCount - this.combo3StartTick;
        if (age < COMBO_3_PHASE_1_SLAM_AERIAL_TICK
                || age >= COMBO_3_PHASE_1_SLAM_HIT_TICK) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        }
        switch (age) {
            case COMBO_3_PHASE_1_SLAM_WARNING_START_TICK -> this.startCombo3SlamWarning(target);
            case COMBO_3_PHASE_1_SLAM_AERIAL_TICK -> this.startCombo3SlamAerial(target);
            case COMBO_3_PHASE_1_SLAM_DIVE_TICK -> this.startCombo3SlamDive(target);
            case COMBO_3_PHASE_1_SLAM_HIT_TICK -> {
                this.performCombo3SlamHit();
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_3_PHASE_1_ATTACK_1_WARNING_START_TICK ->
                    this.startCombo3CommonWarning(AttackGuardType.YELLOW);
            case COMBO_3_PHASE_1_ATTACK_1_START_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_FAST);
                this.startSlideChase(target, DEFAULT_SLIDE);
            }
            case COMBO_3_PHASE_1_ATTACK_1_HIT_TICK -> {
                this.performCombo3CommonHit(COMBO_3_PHASE_1_COMMON_DAMAGE, AttackGuardType.YELLOW);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            case COMBO_3_PHASE_1_ATTACK_2_WARNING_START_TICK ->
                    this.startCombo3CommonWarning(AttackGuardType.YELLOW);
            case COMBO_3_PHASE_1_ATTACK_2_START_TICK -> {
                this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_2);
                this.startSlideChase(target, DEFAULT_SLIDE);
            }
            case COMBO_3_PHASE_1_ATTACK_2_HIT_TICK -> {
                this.performCombo3CommonHit(COMBO_3_PHASE_1_COMMON_DAMAGE, AttackGuardType.YELLOW);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
            default -> {
            }
        }
        if (age >= COMBO_3_PHASE_1_END_TICK) {
            this.finishAttack();
        }
    }

    private void startCombo3SlamWarning(LivingEntity target) {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(AttackGuardType.RED, COMBO_3_SLAM_WARNING_TICKS);
        Vec3 playerToBoss = new Vec3(this.getX() - target.getX(), 0.0D, this.getZ() - target.getZ());
        if (playerToBoss.lengthSqr() <= 1.0E-6D) {
            playerToBoss = this.horizontalForward().reverse();
        }
        playerToBoss = playerToBoss.normalize();
        Vec3 desiredCenter = target.position().add(playerToBoss.scale(COMBO_3_SLAM_TARGET_OFFSET));
        this.combo3SlamCenter = this.groundedPositionNear(
                desiredCenter, Math.max(target.getY(), this.getY()) + 8.0D);
        this.combo3SlamApproachDirection = new Vec3(
                this.getX() - this.combo3SlamCenter.x,
                0.0D,
                this.getZ() - this.combo3SlamCenter.z);
        if (this.combo3SlamApproachDirection.lengthSqr() <= 1.0E-6D) {
            this.combo3SlamApproachDirection = playerToBoss;
        } else {
            this.combo3SlamApproachDirection = this.combo3SlamApproachDirection.normalize();
        }
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this,
                this.combo3SlamCenter,
                COMBO_3_SLAM_WARNING_TICKS,
                COMBO_3_SLAM_RADIUS,
                WarningColor.RED);
    }

    private void startCombo3SlamAerial(LivingEntity target) {
        Vec3 destination = this.combo3SlamCenter
                .add(this.combo3SlamApproachDirection.scale(COMBO_3_SLAM_AERIAL_DISTANCE))
                .add(0.0D, COMBO_3_SLAM_HEIGHT, 0.0D);
        this.teleportInstantly(destination);
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_AERIAL_CLEAVE_LOOP);
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.syncCombatPosition();
    }

    private void startCombo3SlamAerialInPlace(LivingEntity target) {
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_AERIAL_CLEAVE_LOOP);
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        this.setDeltaMovement(Vec3.ZERO);
        this.syncCombatPosition();
    }

    private void startCombo3SlamDive(LivingEntity target) {
        this.teleportWithAfterimage(this.combo3SlamCenter);
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.faceTarget(target);
        this.lockAttackFacing(target);
        this.syncCombatPosition();
    }

    private void performCombo3SlamHit() {
        int runtimeRevision = this.attackRuntimeRevision;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        this.damageCombo4Circle(
                this.combo3SlamCenter, COMBO_3_SLAM_RADIUS, COMBO_3_SLAM_DAMAGE, AttackGuardType.RED);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        StarFantasyVfx.slamShockwave(this, this.combo3SlamCenter, COMBO_3_SLAM_RADIUS * 1.5D);
        DeniaSlamEchoEntity.spawn(this, this.combo3SlamCenter, COMBO_3_SLAM_RADIUS);
        StarFantasyVfx.stomp(this, this.combo3SlamCenter, 1.5F,
                0.94F + this.random.nextFloat() * 0.12F);
        this.clearActiveWarnings();
        this.syncCombatPosition();
    }

    private void startCombo3CommonWarning(AttackGuardType guardType) {
        this.clearActiveWarnings();
        this.spawnAttackWarningRing(guardType, COMBO_3_COMMON_WARNING_TICKS);
    }

    private void performCombo3CommonHit(float damage, AttackGuardType guardType) {
        int runtimeRevision = this.attackRuntimeRevision;
        LivingEntity target = this.getTarget();
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        this.showClawSlashEffect();
        this.damageForwardSector(COMBO_3_COMMON_HIT_RADIUS, damage, guardType, 1);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.clearActiveWarnings();
    }

    private void startDeckAttack(LivingEntity target) {
        if (this.isStrolling()) {
            this.nextStrollMode = this.followingStrollMode(this.strollMode);
        }
        AttackCard card = this.drawAttackCard();
        if (card == AttackCard.COMBO_1) {
            this.startCombo1(target);
        } else if (card == AttackCard.COMBO_2) {
            this.startCombo2(target);
        } else if (card == AttackCard.COMBO_3) {
            this.startCombo3(target);
        } else if (card == AttackCard.COMBO_4) {
            this.startCombo4(target);
        } else if (card == AttackCard.COMBO_5) {
            this.startCombo5(target);
        } else if (card == AttackCard.COMBO_ANGRY) {
            this.startComboAngry(target);
        } else if (card == AttackCard.COMBO_END) {
            this.startComboEnd(target);
        }
    }

    private AttackCard drawAttackCard() {
        AttackCard card = ATTACK_SEQUENCE[this.attackSequenceIndex];
        this.attackSequenceIndex = (this.attackSequenceIndex + 1) % ATTACK_SEQUENCE.length;
        return card;
    }

    private void resetAttackSequence() {
        this.attackSequenceIndex = 0;
    }

    private AttackStep[] combo1StepsForCurrentPhase() {
        int phase = this.currentComboPhase();
        if (phase >= 3) {
            return COMBO_1_PHASE_3_STEPS;
        }
        return phase == 2 ? COMBO_1_PHASE_2_STEPS : COMBO_1_PHASE_1_STEPS;
    }

    private AttackStep[] combo2StepsForCurrentPhase() {
        int phase = this.currentComboPhase();
        if (phase >= 3) {
            return COMBO_2_PHASE_3_STEPS;
        }
        return phase == 2 ? COMBO_2_PHASE_2_STEPS : COMBO_2_PHASE_1_STEPS;
    }

    private int currentComboPhase() {
        return Mth.clamp(this.combatPhase, 1, 4);
    }

    private void startAttackSequence(LivingEntity target, AttackStep[] steps, String attackKey,
                                     boolean forceOpeningTeleport, TeleportStyle openingTeleportStyle) {
        if (!this.canUseCombatTarget(target)) {
            this.clearStrollState();
            this.entityData.set(DATA_ACTIVE_ACTION, "");
            return;
        }

        this.clearStrollState();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.beginAttackInstance();
        this.activeAttackSteps = steps;
        this.activeAttackKey = attackKey;
        if (forceOpeningTeleport || this.distanceToSqr(target) > ATTACK_TELEPORT_DISTANCE_SQR) {
            this.teleport(this.destinationNearTarget(target, ATTACK_TELEPORT_DISTANCE), openingTeleportStyle);
        }
        this.faceTarget(target);
        this.startAttackStep(0, target);
    }

    private void startAttackStep(int stepIndex, LivingEntity target) {
        AttackStep[] steps = this.currentAttackSteps();
        if (stepIndex < 0 || stepIndex >= steps.length) {
            this.finishAttack();
            return;
        }
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        AttackStep step = steps[stepIndex];
        this.activeStepIndex = stepIndex;
        this.activeStepWarningEndTick = this.tickCount + step.warningTicks();
        this.activeStepRecoveryEndTick = 0;
        this.activeStepBranchDecisionTick = 0;
        this.activeStepHitDone = false;
        this.activeStepBranchDecisionPending = false;
        this.activeStepAnimationSwitched = false;
        this.activeStepSlideStarted = false;
        this.slideStep = Vec3.ZERO;
        this.slideTicksRemaining = 0;
        if (!step.startAction().isEmpty()) {
            this.entityData.set(DATA_ACTIVE_ACTION, step.startAction());
        }
        if (ATTACK_KEY_COMBO_1.equals(this.activeAttackKey)) {
            this.entityData.set(DATA_LONG_HAND_FULL_SCALE, stepIndex == 0);
        }
        this.lockAttackFacing(target);
        this.clearActiveWarnings();
        AttackGuardType guardType = step.guardType();
        this.spawnAttackWarningRing(guardType, step.warningTicks());
        this.syncCombatPosition();
    }

    private void tickActiveAttack() {
        LivingEntity target = this.getTarget();
        if (!this.canUseCombatTarget(target)) {
            this.stopCombatRuntime(true);
            return;
        }

        if (this.slideTicksRemaining > 0) {
            this.tickSlideMovement(target);
        }

        if (!this.isAttackActive()) {
            return;
        }

        AttackStep[] steps = this.currentAttackSteps();
        AttackStep step = steps[this.activeStepIndex];
        if (this.activeStepHitDone) {
            if (this.combo1Phase3DerivedActive) {
                this.tickCombo1Phase3DerivedAttack(target);
                return;
            }
            if (this.activeStepBranchDecisionPending && this.tickCount >= this.activeStepBranchDecisionTick) {
                this.resolvePendingBranchDecision(step, target);
                if (!this.isAttackActive() || !this.activeStepHitDone) {
                    return;
                }
            }
            if (this.tickCount >= this.activeStepRecoveryEndTick) {
                this.finishAttack();
            }
            return;
        }

        int remainingTicks = this.activeStepWarningEndTick - this.tickCount;
        if (remainingTicks <= 0) {
            this.performAttackStepHit(step, target);
            return;
        }

        this.faceTarget(target);
        if (!this.activeStepAnimationSwitched
                && step.switchActionRemainingTicks() > 0
                && remainingTicks <= step.switchActionRemainingTicks()) {
            this.activeStepAnimationSwitched = true;
            this.performStepSwitchTeleport(step, target);
            this.entityData.set(DATA_ACTIVE_ACTION, step.switchAction());
            this.syncCombatPosition();
        }

        if (!this.activeStepSlideStarted
                && step.slideStartRemainingTicks() > 0
                && remainingTicks <= step.slideStartRemainingTicks()) {
            this.activeStepSlideStarted = true;
            this.startSlideChase(target, step.slideTuning());
        }
    }

    private void performAttackStepHit(AttackStep step, LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        boolean combo1Opening = this.isCombo1OpeningStep();
        Vec3 wallForward = combo1Opening ? this.activeAttackForward() : Vec3.ZERO;
        Vec3 wallCenter = combo1Opening
                ? this.combo1EnergyWallCenter(target, step.hitRadius(), wallForward)
                : Vec3.ZERO;
        this.showClawSlashEffect();
        AttackGuardType guardType = step.guardType();
        this.damageForwardSector(step, guardType);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        if (combo1Opening && this.level() instanceof ServerLevel level) {
            DeniaEnergyWallEntity.spawn(
                    level, this, wallCenter,
                    this.yawFromHorizontalDirection(wallForward) + 180.0F);
            this.startCombo1Retreat(wallForward);
        }

        if (this.postureStunTicks > 0 || !this.isAttackActive()) {
            return;
        }

        if (step.illusionAssistCount() > 0) {
            this.spawnIllusionAssist(target);
        }
        if (step.schedulesGroundLaserBeforeIllusion()) {
            this.scheduleCombo1GroundLaser(target, step.groundLaserIllusionCount());
        }
        if (step.schedulesCombo2LaserNet()) {
            this.spawnCombo2LaserNet(target, step.combo2LaserNetPattern());
        }
        if (this.isCombo1Phase3FinalStep(step)) {
            this.startCombo1Phase3DerivedAttack(target);
        }

        this.activeStepHitDone = true;
        this.activeStepRecoveryEndTick = this.tickCount + step.recoveryTicks();
        this.activeStepBranchDecisionPending =
                step.branchChance() > 0.0F && this.activeStepIndex + 1 < this.currentAttackSteps().length;
        this.activeStepBranchDecisionTick = this.activeStepBranchDecisionPending
                ? this.tickCount + Math.max(1, step.branchDecisionDelayTicks())
                : 0;
    }

    private boolean isCombo1OpeningStep() {
        return ATTACK_KEY_COMBO_1.equals(this.activeAttackKey) && this.activeStepIndex == 0;
    }

    private Vec3 combo1EnergyWallCenter(LivingEntity target, double hitRadius, Vec3 forward) {
        Vec3 desired = this.isWithinForwardAttackSector(target, hitRadius, forward)
                ? target.position()
                : this.position().add(forward.scale(COMBO_1_ENERGY_WALL_FALLBACK_DISTANCE));
        return this.groundedPositionNear(
                desired, Math.max(this.getY(), desired.y) + 8.0D);
    }

    private boolean isWithinForwardAttackSector(LivingEntity target, double hitRadius, Vec3 forward) {
        if (!this.canUseCombatTarget(target)) {
            return false;
        }
        Vec3 offset = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        double distance = offset.length();
        return distance <= hitRadius
                && (distance <= 0.001D || forward.dot(offset.normalize()) >= FORWARD_SECTOR_MIN_DOT);
    }

    private void startCombo1Retreat(Vec3 wallForward) {
        Vec3 backward = wallForward.multiply(-1.0D, 0.0D, -1.0D);
        if (backward.lengthSqr() <= 1.0E-6D) {
            return;
        }
        this.slideStep = backward.normalize().scale(COMBO_1_RETREAT_DISTANCE / COMBO_1_RETREAT_TICKS);
        this.slideTicksRemaining = COMBO_1_RETREAT_TICKS;
        this.slideFaceTargetDuringMove = false;
    }

    private void showClawSlashEffect() {
        this.showClawSlashEffect(CLAW_SOUND_VOLUME);
    }

    private void showClawSlashEffect(float soundVolume) {
        if (this.level().isClientSide) {
            return;
        }

        Vec3 forward = this.activeAttackForward();
        String action = this.getActiveActionName();
        int style = ACTION_ATTACK_2.equals(action) ? 1 : ACTION_ATTACK_3.equals(action) ? 2 : 0;
        Vec3 origin = this.position().add(0.0D, 1.9D, 0.0D).add(forward.scale(2.0D));
        StarFantasyBossNetwork.showDeniaClawSlash(this, origin, forward, style, 2.0F);
        this.playClawSlashSound(style, soundVolume);
    }

    private void showCombo4CrossClawSlashEffect() {
        if (this.level().isClientSide) {
            return;
        }

        Vec3 forward = this.activeAttackForward();
        Vec3 origin = this.position().add(0.0D, COMBO_4_FINAL_CLAW_VERTICAL_OFFSET, 0.0D)
                .add(forward.scale(COMBO_4_FINAL_CLAW_FORWARD_OFFSET));
        StarFantasyBossNetwork.showDeniaClawSlash(
                this, origin, forward, 2, COMBO_4_FINAL_CLAW_EFFECT_SCALE);
        this.playClawSlashSound(2, CLAW_SOUND_VOLUME);
    }

    private void showCombo4Phase2ClawSlashEffect() {
        if (this.level().isClientSide) {
            return;
        }

        Vec3 forward = this.activeAttackForward();
        String action = this.getActiveActionName();
        int style = ACTION_ATTACK_2_HALF.equals(action) ? 1 : ACTION_ATTACK_3.equals(action) ? 2 : 0;
        Vec3 origin = this.position().add(0.0D, 1.9D, 0.0D).add(forward.scale(2.0D));
        StarFantasyBossNetwork.showDeniaClawSlash(
                this, origin, forward, style, COMBO_4_PHASE_2_CLAW_EFFECT_SCALE);
        this.playClawSlashSound(style, CLAW_SOUND_VOLUME);
    }

    private void playClawSlashSound(int style, float volume) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 soundPosition = this.position().add(0.0D, 1.5D, 0.0D);
        float pitch = CLAW_SOUND_MIN_PITCH + this.random.nextFloat() * CLAW_SOUND_PITCH_RANGE;
        level.playSound(null, soundPosition.x, soundPosition.y, soundPosition.z,
                DeniaClawSlashMessage.attackForStyle(style).sound(), SoundSource.HOSTILE, volume, pitch);
    }

    private void resolvePendingBranchDecision(AttackStep step, LivingEntity target) {
        this.activeStepBranchDecisionPending = false;
        this.activeStepBranchDecisionTick = 0;
        if (this.random.nextFloat() < step.branchChance()
                && this.activeStepIndex + 1 < this.currentAttackSteps().length
                && this.canUseCombatTarget(target)) {
            this.startAttackStep(this.activeStepIndex + 1, target);
        }
    }

    private void damageForwardSector(AttackStep step, AttackGuardType guardType) {
        this.damageForwardSector(step.hitRadius(), step.damage(), guardType, 1);
    }

    private void damageForwardSector(double hitRadius, float damage, AttackGuardType guardType,
                                     int postureGuardCost) {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 forward = this.activeAttackForward();
        AABB area = new AABB(
                this.getX() - hitRadius,
                this.getY() - 0.25D,
                this.getZ() - hitRadius,
                this.getX() + hitRadius,
                this.getY() + ATTACK_VERTICAL_HEIGHT,
                this.getZ() + hitRadius
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            if (this.postureStunTicks > 0) {
                return;
            }

            Vec3 toTarget = new Vec3(entity.getX() - this.getX(), 0.0D, entity.getZ() - this.getZ());
            double horizontalDistance = toTarget.length();
            if (horizontalDistance > hitRadius) {
                continue;
            }
            if (horizontalDistance > 0.001D && forward.dot(toTarget.normalize()) < FORWARD_SECTOR_MIN_DOT) {
                continue;
            }
            this.hurtAttackTarget(entity, this.damageSources().mobAttack(this),
                    damage, guardType, true, postureGuardCost);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private void spawnIllusionAssist(LivingEntity target) {
        if (this.level().isClientSide || !this.canUseCombatTarget(target)) {
            return;
        }
        DeniaIllusionAssistHelper.spawnForPhase(
                this,
                this.arenaHomePosition(),
                this.currentComboPhase(),
                DeniaIllusionAssistHelper.COMBO_1_SETTINGS);
    }

    private boolean isCombo1Phase3FinalStep(AttackStep step) {
        return ATTACK_KEY_COMBO_1.equals(this.activeAttackKey)
                && this.activeAttackSteps == COMBO_1_PHASE_3_STEPS
                && this.activeStepIndex == COMBO_1_PHASE_3_STEPS.length - 1
                && step == COMBO_1_PHASE_3_STEPS[COMBO_1_PHASE_3_STEPS.length - 1];
    }

    private void startCombo1Phase3DerivedAttack(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        this.combo1Phase3DerivedActive = true;
        this.combo1Phase3DerivedStartTick = this.tickCount;
        this.combo1Phase3ForkOrigin = Vec3.ZERO;
        this.combo1Phase3ForkForward = Vec3.ZERO;
        this.combo1Phase3BlackHoleCenters.clear();
        this.clearCombo1Phase3ForkWarnings();
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);

        Vec3 playerToBoss = new Vec3(this.getX() - target.getX(), 0.0D, this.getZ() - target.getZ());
        if (playerToBoss.lengthSqr() <= 1.0E-6D) {
            playerToBoss = this.horizontalForward().reverse();
        }
        playerToBoss = playerToBoss.normalize();
        Vec3 lateral = new Vec3(-playerToBoss.z, 0.0D, playerToBoss.x);
        for (double sign : new double[]{-1.0D, 1.0D}) {
            Vec3 desired = target.position().add(lateral.scale(
                    COMBO_1_PHASE_3_BLACK_HOLE_LATERAL_OFFSET * sign));
            Vec3 ground = this.groundedPositionNear(desired, target.getY() + 8.0D);
            this.combo1Phase3BlackHoleCenters.add(ground);
            StarFantasyVfx.groundWarningCircleOwnedStatic(
                    this,
                    ground,
                    DeniaBlackHoleEntity.FALLING_STRIKE_FLIGHT_TICKS,
                    COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE_RADIUS,
                    WarningColor.RED
            );
            DeniaBlackHoleEntity.spawnFallingStrike(
                    level, this, ground, COMBO_1_PHASE_3_BLACK_HOLE_SPAWN_HEIGHT);
        }
    }

    private void tickCombo1Phase3DerivedAttack(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        int age = this.tickCount - this.combo1Phase3DerivedStartTick;
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);

        if (age < COMBO_1_PHASE_3_FORK_TELEPORT_TICK) {
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
        if (age == COMBO_1_PHASE_3_FORK_TELEPORT_TICK) {
            this.performCombo1Phase3BlackHoleCircleHits();
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            this.startCombo1Phase3ForkLaser(target);
        } else if (age == COMBO_1_PHASE_3_FORK_HIT_TICK) {
            this.performCombo1Phase3ForkLaserHit(target);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }

        if (age >= COMBO_1_PHASE_3_DERIVED_END_TICK) {
            this.finishAttack();
        }
    }

    private void performCombo1Phase3BlackHoleCircleHits() {
        int runtimeRevision = this.attackRuntimeRevision;
        double radius = COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE_RADIUS;
        double radiusSqr = radius * radius;
        for (Vec3 center : List.copyOf(this.combo1Phase3BlackHoleCenters)) {
            AABB area = new AABB(
                    center.x - radius,
                    center.y - 0.25D,
                    center.z - radius,
                    center.x + radius,
                    center.y + ATTACK_VERTICAL_HEIGHT,
                    center.z + radius
            );
            for (LivingEntity entity : this.level().getEntitiesOfClass(
                    LivingEntity.class, area, this::canDamageWithAttack)) {
                double dx = entity.getX() - center.x;
                double dz = entity.getZ() - center.z;
                if (dx * dx + dz * dz > radiusSqr) {
                    continue;
                }
                entity.invulnerableTime = 0;
                this.hurtTargetAndStackBrokenHeart(
                        entity, this.damageSources().indirectMagic(this, this),
                        this.scaledDamage(COMBO_1_PHASE_3_BLACK_HOLE_DAMAGE));
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
        this.combo1Phase3BlackHoleCenters.clear();
    }

    private void startCombo1Phase3ForkLaser(LivingEntity target) {
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_ATTACK_1_SLOW_HALF);
        this.teleportInstantly(
                this.destinationFromHomeTowardCurrentPosition(COMBO_1_PHASE_3_FORK_TELEPORT_DISTANCE));
        this.faceTarget(target);
        this.lockAttackFacing(target);

        this.combo1Phase3ForkOrigin = this.position().add(0.0D, 0.06D, 0.0D);
        this.combo1Phase3ForkForward = this.horizontalDirectionTo(target);
        if (this.combo1Phase3ForkForward.lengthSqr() <= 1.0E-6D) {
            this.combo1Phase3ForkForward = this.horizontalForward();
        }
        this.combo1Phase3ForkForward = this.combo1Phase3ForkForward.normalize();

        this.clearCombo1Phase3ForkWarnings();
        this.spawnForkLaserWarnings(
                this.combo1Phase3ForkOrigin,
                this.combo1Phase3ForkForward,
                COMBO_1_PHASE_3_FORK_ANGLES,
                COMBO_1_PHASE_3_FORK_WARNING_TICKS,
                COMBO_1_PHASE_3_FORK_WIDTH,
                COMBO_1_PHASE_3_FORK_LENGTH,
                COMBO_1_PHASE_3_FORK_WARNING_COLOR,
                this.combo1Phase3ForkWarnings);
        this.playLaserSummonSound(this.combo1Phase3ForkOrigin);
        this.syncCombatPosition();
    }

    private void performCombo1Phase3ForkLaserHit(LivingEntity target) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (this.combo1Phase3ForkForward.lengthSqr() <= 1.0E-6D) {
            return;
        }

        this.performForkLaserHit(
                this.combo1Phase3ForkOrigin,
                this.combo1Phase3ForkForward,
                COMBO_1_PHASE_3_FORK_ANGLES,
                COMBO_1_PHASE_3_FORK_WIDTH,
                COMBO_1_PHASE_3_FORK_LENGTH,
                COMBO_1_PHASE_3_FORK_HEIGHT,
                COMBO_1_PHASE_3_FORK_VISUAL_Y_OFFSET,
                COMBO_1_PHASE_3_FORK_DAMAGE);
        if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        this.spawnIllusionAssist(target);
    }

    private void spawnForkLaserWarnings(
            Vec3 origin,
            Vec3 baseForward,
            double[] angles,
            int warningTicks,
            double width,
            double length,
            int color,
            List<GroundRectangleWarningEntity> warnings) {
        for (double angle : angles) {
            Vec3 direction = rotateHorizontal(baseForward, angle);
            GroundRectangleWarningEntity warning = StarFantasyVfx.groundRectangleWarning(
                    this,
                    origin,
                    warningTicks,
                    width,
                    length,
                    this.yawFromHorizontalDirection(direction),
                    color,
                    false,
                    false);
            if (warning != null) {
                warnings.add(warning);
            }
        }
    }

    private void performForkLaserHit(
            Vec3 origin,
            Vec3 baseForward,
            double[] angles,
            double width,
            double length,
            double height,
            double visualYOffset,
            float damage) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (double angle : angles) {
            Vec3 direction = rotateHorizontal(baseForward, angle);
            this.damageForkLaserRectangle(origin, direction, width, length, height, damage);
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            DeniaLaserEntity.spawn(
                    level,
                    this,
                    origin.add(0.0D, visualYOffset, 0.0D),
                    direction,
                    width,
                    length,
                    DeniaLaserEntity.DEFAULT_DURATION_TICKS);
        }
        this.playLaserHitSoundForNearbyPlayers(origin);
    }

    private void damageForkLaserRectangle(
            Vec3 origin,
            Vec3 forward,
            double width,
            double length,
            double height,
            float damage) {
        int runtimeRevision = this.attackRuntimeRevision;
        Vec3 direction = forward.normalize();
        Vec3 right = new Vec3(direction.z, 0.0D, -direction.x);
        double halfWidth = width * 0.5D;
        AABB area = new AABB(
                origin.x - length - width,
                origin.y - 0.25D,
                origin.z - length - width,
                origin.x + length + width,
                origin.y + height,
                origin.z + length + width
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(
                LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - origin.x, 0.0D, entity.getZ() - origin.z);
            double forwardDistance = toTarget.dot(direction);
            double sideDistance = Math.abs(toTarget.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > length
                    || sideDistance > halfWidth) {
                continue;
            }
            entity.invulnerableTime = 0;
            this.hurtTargetAndStackBrokenHeart(
                    entity, this.damageSources().fellOutOfWorld(), this.scaledDamage(damage));
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private void clearCombo1Phase3ForkWarnings() {
        for (GroundRectangleWarningEntity warning : this.combo1Phase3ForkWarnings) {
            if (warning != null && warning.isAlive()) {
                warning.discard();
            }
        }
        this.combo1Phase3ForkWarnings.clear();
    }

    private static Vec3 rotateHorizontal(Vec3 direction, double angleDegrees) {
        double radians = Math.toRadians(angleDegrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(
                direction.x * cos - direction.z * sin,
                0.0D,
                direction.x * sin + direction.z * cos
        ).normalize();
    }

    private void spawnCombo2LaserNet(LivingEntity target, Combo2LaserNetPattern pattern) {
        if (!(this.level() instanceof ServerLevel level) || !this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 center = this.randomizedCombo2LaserCenter();
        float yaw = this.nextCombo2LaserYaw();
        switch (pattern) {
            case PHASE_2_FIRST -> DeniaLaserNetEntity.spawnPhase2First(level, this, target, center, yaw);
            case PHASE_2_SECOND -> DeniaLaserNetEntity.spawnPhase2Second(level, this, target, center, yaw);
            case PHASE_3_ROUND -> DeniaLaserNetEntity.spawnPhase3Round(level, this, target, center, yaw);
            default -> DeniaLaserNetEntity.spawnPhase1(level, this, target, center, yaw);
        }
    }

    private float nextCombo2LaserYaw() {
        float yaw = (this.combo2LaserRotationIndex % 7 + 1) * 45.0F;
        this.combo2LaserRotationIndex++;
        return yaw;
    }

    private Vec3 randomizedCombo2LaserCenter() {
        Vec3 home = this.arenaHomePosition();
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double distance = 1.0D + this.random.nextDouble();
        return home.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
    }

    private void scheduleCombo1GroundLaser(LivingEntity target, int illusionCount) {
        if (this.level().isClientSide) {
            return;
        }

        this.clearPendingComboGroundLaser();
        Vec3 forward = this.activeAttackForward();
        Vec3 desired = this.position().add(
                forward.x * COMBO_1_GROUND_LASER_DISTANCE,
                0.0D,
                forward.z * COMBO_1_GROUND_LASER_DISTANCE
        );
        double startY = this.canUseCombatTarget(target) ? target.getY() + 8.0D : this.getY() + 8.0D;
        this.pendingComboGroundLaserAnchor = this.groundedPositionNear(desired, startY).add(0.0D, 0.06D, 0.0D);
        this.pendingComboGroundLaserAnchorActive = true;

        int comboPhase = this.currentComboPhase();
        int waveCount = switch (comboPhase) {
            case 3 -> COMBO_1_PHASE_3_GROUND_LASER_WAVES;
            case 2 -> COMBO_1_PHASE_2_GROUND_LASER_WAVES;
            default -> COMBO_1_PHASE_1_GROUND_LASER_WAVES;
        };
        Vec3 baseDirection = this.horizontalDirectionTo(target);
        if (baseDirection.lengthSqr() <= 1.0E-6D) {
            baseDirection = forward;
        }
        if (baseDirection.lengthSqr() <= 1.0E-6D) {
            baseDirection = new Vec3(1.0D, 0.0D, 0.0D);
        }

        if (ATTACK_KEY_COMBO_1.equals(this.activeAttackKey)) {
            for (int wave = 0; wave < waveCount; wave++) {
                int delay = wave * COMBO_GROUND_LASER_WAVE_DELAY_TICKS;
                PendingComboGroundLaserWave pendingWave = new PendingComboGroundLaserWave(
                        this.tickCount + COMBO_GROUND_LASER_WARNING_TICKS + delay,
                        this.combo1GroundLaserOffsets(baseDirection, wave),
                        false,
                        0,
                        COMBO_1_GROUND_LASER_RADIUS
                );
                this.pendingComboGroundLaserWaves.add(pendingWave);
                this.spawnCombo1GroundLaserWarnings(pendingWave, COMBO_GROUND_LASER_WARNING_TICKS + delay);
            }
        } else {
            PendingComboGroundLaserWave pendingWave = new PendingComboGroundLaserWave(
                    this.tickCount + COMBO_GROUND_LASER_WARNING_TICKS,
                    new Vec3[]{Vec3.ZERO},
                    illusionCount > 0,
                    Math.max(0, illusionCount),
                    COMBO_1_GROUND_LASER_RADIUS
            );
            this.pendingComboGroundLaserWaves.add(pendingWave);
            this.spawnCombo1GroundLaserWarnings(pendingWave, COMBO_GROUND_LASER_WARNING_TICKS);
        }
    }

    private void scheduleGroundLaserWaves(LivingEntity target, int waveCount) {
        if (this.level().isClientSide) {
            return;
        }

        this.clearPendingComboGroundLaser();
        Vec3 forward = this.activeAttackForward();
        Vec3 desired = this.position().add(
                forward.x * COMBO_1_GROUND_LASER_DISTANCE,
                0.0D,
                forward.z * COMBO_1_GROUND_LASER_DISTANCE);
        double startY = this.canUseCombatTarget(target)
                ? target.getY() + 8.0D
                : this.getY() + 8.0D;
        this.pendingComboGroundLaserAnchor = this.groundedPositionNear(desired, startY)
                .add(0.0D, 0.06D, 0.0D);
        this.pendingComboGroundLaserAnchorActive = true;

        Vec3 baseDirection = this.horizontalDirectionTo(target);
        if (baseDirection.lengthSqr() <= 1.0E-6D) {
            baseDirection = forward;
        }
        if (baseDirection.lengthSqr() <= 1.0E-6D) {
            baseDirection = new Vec3(1.0D, 0.0D, 0.0D);
        }

        for (int wave = 0; wave < Math.max(1, waveCount); wave++) {
            int delay = wave * COMBO_GROUND_LASER_WAVE_DELAY_TICKS;
            PendingComboGroundLaserWave pendingWave = new PendingComboGroundLaserWave(
                    this.tickCount + COMBO_GROUND_LASER_WARNING_TICKS + delay,
                    this.combo1GroundLaserOffsets(baseDirection, wave),
                    false,
                    0,
                    COMBO_1_GROUND_LASER_RADIUS);
            this.pendingComboGroundLaserWaves.add(pendingWave);
            this.spawnCombo1GroundLaserWarnings(
                    pendingWave, COMBO_GROUND_LASER_WARNING_TICKS + delay);
        }
    }

    private void tickPendingComboGroundLaser() {
        int runtimeRevision = this.attackRuntimeRevision;
        if (!this.pendingComboGroundLaserAnchorActive || this.pendingComboGroundLaserWaves.isEmpty()) {
            return;
        }

        for (int i = this.pendingComboGroundLaserWaves.size() - 1; i >= 0; i--) {
            PendingComboGroundLaserWave wave = this.pendingComboGroundLaserWaves.get(i);
            if (this.tickCount < wave.hitTick) {
                continue;
            }

            this.playLaserHitSoundForNearbyPlayers(this.pendingComboGroundLaserAnchor);
            for (Vec3 center : this.combo1GroundLaserCenters(wave)) {
                this.performCombo1GroundLaserHit(center, wave.radius);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }

            LivingEntity target = this.getTarget();
            if (wave.spawnsIllusions && this.canUseCombatTarget(target)) {
                this.spawnIllusionAssist(target);
            }
            this.pendingComboGroundLaserWaves.remove(i);
        }

        if (this.pendingComboGroundLaserWaves.isEmpty()) {
            this.clearPendingComboGroundLaser();
        }
    }

    private void performCombo1GroundLaserHit(Vec3 center, double radius) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        DeniaLaserEntity.spawn(level, this, center.add(0.0D, 0.08D, 0.0D),
                new Vec3(0.0D, 1.0D, 0.0D),
                radius * 2.0D, COMBO_1_GROUND_LASER_LENGTH, DeniaLaserEntity.DEFAULT_DURATION_TICKS);

        AABB area = new AABB(
                center.x - radius,
                center.y - 0.25D,
                center.z - radius,
                center.x + radius,
                center.y + COMBO_1_GROUND_LASER_LENGTH,
                center.z + radius
        );
        double radiusSqr = radius * radius;
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::canDamageWithAttack)) {
            Vec3 toTarget = new Vec3(entity.getX() - center.x, 0.0D, entity.getZ() - center.z);
            if (toTarget.lengthSqr() > radiusSqr) {
                continue;
            }

            entity.invulnerableTime = 0;
            this.hurtTargetAndStackBrokenHeart(entity, this.damageSources().fellOutOfWorld(),
                    this.scaledDamage(COMBO_1_GROUND_LASER_DAMAGE));
            if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
        }
    }

    private Vec3 horizontalDirectionTo(LivingEntity target) {
        if (!this.canUseCombatTarget(target)) {
            return Vec3.ZERO;
        }
        Vec3 direction = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        return direction.lengthSqr() > 1.0E-6D ? direction.normalize() : Vec3.ZERO;
    }

    private Vec3[] combo1GroundLaserOffsets(Vec3 baseDirection, int wave) {
        if (wave <= 0) {
            return new Vec3[]{Vec3.ZERO};
        }

        Vec3 forward = baseDirection.lengthSqr() > 1.0E-6D ? baseDirection.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        double distance = COMBO_1_GROUND_LASER_SPACING * wave;
        return new Vec3[]{
                forward.scale(distance),
                right.scale(distance),
                forward.scale(-distance),
                right.scale(-distance)
        };
    }

    private void spawnCombo1GroundLaserWarnings(PendingComboGroundLaserWave wave, int warningTicks) {
        for (Vec3 center : this.combo1GroundLaserCenters(wave)) {
            StarFantasyVfx.purpleGroundWarningCircle(this, center.subtract(0.0D, 0.06D, 0.0D),
                    warningTicks, wave.radius);
        }
    }

    private Vec3[] combo1GroundLaserCenters(PendingComboGroundLaserWave wave) {
        Vec3[] centers = new Vec3[wave.offsets.length];
        for (int i = 0; i < wave.offsets.length; i++) {
            Vec3 desired = this.pendingComboGroundLaserAnchor.add(wave.offsets[i]);
            centers[i] = this.groundedPositionNear(desired, this.pendingComboGroundLaserAnchor.y + 8.0D)
                    .add(0.0D, 0.06D, 0.0D);
        }
        return centers;
    }

    private void playLaserSummonSound(Vec3 center) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get(),
                SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    private void playSwordShotSound(Vec3 center) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.SWORD_SHOT.get(),
                SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    private void playLaserHitSoundForNearbyPlayers(Vec3 center) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        double maxDistanceSqr = LASER_HIT_LISTENER_RADIUS * LASER_HIT_LISTENER_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= maxDistanceSqr) {
                player.playNotifySound(StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get(),
                        SoundSource.HOSTILE, 1.0F, 1.0F);
            }
        }
    }

    private void clearPendingComboGroundLaser() {
        this.pendingComboGroundLaserWaves.clear();
        this.pendingComboGroundLaserAnchor = Vec3.ZERO;
        this.pendingComboGroundLaserAnchorActive = false;
    }

    private boolean hurtAttackTarget(LivingEntity target, DamageSource source, float damage,
                                     AttackGuardType guardType, boolean recoverPostureOnHit) {
        return this.hurtAttackTarget(target, source, damage, guardType, recoverPostureOnHit, 1);
    }

    boolean hurtArcBladeTarget(LivingEntity target, DeniaArcBladeEntity blade,
                               boolean postureGuardable) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (target == null || blade == null) {
            return false;
        }
        if (postureGuardable) {
            target.invulnerableTime = 0;
            boolean hurt = this.hurtTargetAndStackBrokenHeart(
                    target, this.damageSources().mobProjectile(blade, this),
                    this.scaledDamage(DeniaArcBladeEntity.DAMAGE));
            if (hurt && this.isAttackRuntimeCurrent(runtimeRevision) && target instanceof Player) {
                this.recoverPostureFromYellowHit();
            }
            return hurt;
        }
        return this.hurtAttackTarget(target, this.damageSources().mobProjectile(blade, this),
                DeniaArcBladeEntity.DAMAGE, AttackGuardType.RED, false);
    }

    void receiveReflectedArcBlade(ServerPlayer player) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (player != null && player.isAlive() && this.isAlive()) {
            float reflectedDamage = (float) Math.max(0.0D,
                    player.getAttributeValue(Attributes.ATTACK_DAMAGE));
            if (reflectedDamage > 0.0F) {
                this.invulnerableTime = 0;
                this.hurt(this.damageSources().playerAttack(player), reflectedDamage);
                if (!this.isAttackRuntimeCurrent(runtimeRevision)) return;
            }
        }
        this.reducePostureFromGuard(player, 1);
    }

    private boolean hurtAttackTarget(LivingEntity target, DamageSource source, float damage,
                                     AttackGuardType guardType, boolean recoverPostureOnHit,
                                     int postureGuardCost) {
        int runtimeRevision = this.attackRuntimeRevision;
        if (target == null || source == null || damage <= 0.0F) {
            return false;
        }

        if (guardType == AttackGuardType.YELLOW) {
            this.markPostureGuardableAttackWindow();
        } else if (guardType == AttackGuardType.RED) {
            this.breakShieldIfBlocking(target);
        }

        target.invulnerableTime = 0;
        int previousPostureGuardCost = this.activePostureGuardCost;
        this.activePostureGuardCost = Math.max(1, postureGuardCost);
        boolean hurt;
        try {
            hurt = this.hurtTargetAndStackBrokenHeart(target, source, this.scaledDamage(damage));
        } finally {
            if (this.isAttackRuntimeCurrent(runtimeRevision)) {
                this.activePostureGuardCost = previousPostureGuardCost;
            }
        }
        if (hurt && this.isAttackRuntimeCurrent(runtimeRevision)
                && recoverPostureOnHit && guardType == AttackGuardType.YELLOW) {
            this.recoverPostureFromYellowHit();
        }
        return hurt;
    }

    boolean hurtTargetAndStackBrokenHeart(LivingEntity target, DamageSource source, float damage) {
        if (target == null || source == null || damage < 0.0F) {
            return false;
        }
        float totalDamage = damage + Math.max(0.0F, target.getMaxHealth()) * TARGET_MAX_HEALTH_DAMAGE_RATIO;
        boolean hurt = target.hurt(source, totalDamage);
        if (hurt) {
            this.stackBrokenHeart(target);
        }
        return hurt;
    }

    private void stackBrokenHeart(LivingEntity target) {
        if (this.level().isClientSide) {
            return;
        }
        MobEffect effect = StarFantasyLibraryMobEffectRegistry.BROKEN_HEART.get();
        MobEffectInstance current = target.getEffect(effect);
        int nextAmplifier = current == null
                ? 0
                : Math.min(BROKEN_HEART_MAX_LEVEL - 1, current.getAmplifier() + 1);
        target.addEffect(new MobEffectInstance(
                effect, BROKEN_HEART_DURATION_TICKS, nextAmplifier, true, true));
    }

    float scaledDamage(float baseDamage) {
        if (baseDamage <= 0.0F) {
            return baseDamage;
        }

        double multiplier = Mth.clamp(DeniaConfig.damageMultiplier(), 0.0D, 1000.0D);
        return (float) (baseDamage * multiplier);
    }

    private void startSlideChase(LivingEntity target, SlideTuning tuning) {
        if (!this.canUseCombatTarget(target)) {
            return;
        }

        Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        double distance = toTarget.length();
        if (distance <= 1.0E-4D) {
            return;
        }

        double slideDistance = distance <= tuning.closeRange()
                ? distance * tuning.closeDistanceRatio()
                : distance - tuning.farStopDistance();
        slideDistance = Mth.clamp(slideDistance, 0.0D, tuning.maxDistance());
        if (slideDistance <= 1.0E-4D) {
            return;
        }

        Vec3 direction = toTarget.normalize();
        int duration = Math.max(1, tuning.durationTicks());
        this.slideStep = direction.scale(slideDistance / duration);
        this.slideTicksRemaining = duration;
        this.slideFaceTargetDuringMove = tuning.faceTargetDuringMove();
        this.setFacingDirection(direction);
        this.lockAttackForward(direction);
    }

    private void performStepSwitchTeleport(AttackStep step, LivingEntity target) {
        if (step.switchTeleport() == StepSwitchTeleport.COMBO_1_POST_ATTACK_3_INSTANT
                && this.canUseCombatTarget(target)) {
            Vec3 destination = this.destinationInFrontOfTargetFacing(
                    target, COMBO_1_POST_ATTACK_3_FRONT_DISTANCE);
            this.teleportInstantly(destination);
            this.faceTarget(target);
            this.lockAttackFacing(target);
        } else if (step.switchTeleport() == StepSwitchTeleport.COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE
                && this.canUseCombatTarget(target)) {
            Vec3 destination = this.destinationNearTarget(target, ATTACK_TELEPORT_DISTANCE);
            this.teleportWithAfterimage(destination);
            this.faceTarget(target);
            this.lockAttackFacing(target);
        }
    }

    private void tickSlideMovement(LivingEntity target) {
        if (this.slideTicksRemaining <= 0 || this.slideStep.lengthSqr() <= 1.0E-8D) {
            this.slideTicksRemaining = 0;
            this.slideStep = Vec3.ZERO;
            this.slideFaceTargetDuringMove = false;
            return;
        }

        this.move(MoverType.SELF, this.slideStep);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        if (this.slideFaceTargetDuringMove && this.canUseCombatTarget(target)) {
            this.lockAttackFacing(target);
            this.syncCombatPosition();
        }
        this.slideTicksRemaining--;
        if (this.slideTicksRemaining <= 0) {
            this.slideStep = Vec3.ZERO;
            this.slideFaceTargetDuringMove = false;
            this.syncCombatPosition();
        }
    }

    private void tickPostureStun() {
        this.getNavigation().stop();
        this.setAggressive(false);
        this.setNoGravity(true);
        this.descendDuringPostureStun();
        if (!ACTION_STUN.equals(this.getActiveActionName())) {
            this.entityData.set(DATA_ACTIVE_ACTION, ACTION_STUN);
        }
        this.spawnPostureStunParticles();
        if (this.finalArtStunInvulnerableTicks > 0) {
            this.finalArtStunInvulnerableTicks--;
        }
        if (this.finalArtStunActive && this.finalArtStunExitPending) {
            this.finishPostureStun();
            return;
        }
        this.postureStunTicks--;
        if (this.postureStunTicks <= 0) {
            this.finishPostureStun();
        }
    }

    private void startPostureStun(ServerPlayer player) {
        this.playDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_STUN.get());
        this.finalArtStunActive = false;
        this.finalArtStunDamageTaken = 0.0F;
        this.finalArtStunExitPending = false;
        this.finalArtStunInvulnerableTicks = 0;
        this.posture = 0;
        this.postureStunTicks = POSTURE_STUN_TICKS;
        this.markActiveAttackInterrupted();
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        this.resetCombatRuntime();
        this.clearStrollState();
        this.getNavigation().stop();
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        super.setNoAi(true);
        this.setAggressive(false);
        this.setDeltaMovement(Vec3.ZERO);
        if (player != null) {
            this.faceTarget(player);
        }
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_STUN);
        this.playPostureBreakBurst();
        this.syncCombatPosition();
        this.syncPostureHud();
    }

    private void finishPostureStun() {
        this.stopDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_STUN.get());
        LivingEntity target = this.getTarget();
        this.postureStunTicks = 0;
        this.finalArtStunActive = false;
        this.finalArtStunDamageTaken = 0.0F;
        this.finalArtStunExitPending = false;
        this.finalArtStunInvulnerableTicks = 0;
        super.setNoAi(false);
        this.setNoGravity(false);
        this.posture = this.currentPostureMax();
        this.syncPostureHud();
        if (this.canUseCombatTarget(target)) {
            this.startStroll(target);
        } else {
            this.entityData.set(DATA_ACTIVE_ACTION, "");
        }
    }

    private void startFinalArtStun() {
        this.playDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_STUN.get());
        LivingEntity target = this.getTarget();
        this.markActiveAttackInterrupted();
        this.resetCombatRuntime();
        this.clearStrollState();
        this.posture = 0;
        this.postureStunTicks = POSTURE_STUN_TICKS;
        this.finalArtStunActive = true;
        this.finalArtStunDamageTaken = 0.0F;
        this.finalArtStunExitPending = false;
        this.finalArtStunInvulnerableTicks = FINAL_ART_STUN_INVULNERABLE_TICKS;
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        this.getNavigation().stop();
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        super.setNoAi(true);
        this.setAggressive(false);
        this.setDeltaMovement(Vec3.ZERO);
        if (this.canUseCombatTarget(target)) {
            this.faceTarget(target);
        }
        this.entityData.set(DATA_ACTIVE_ACTION, ACTION_STUN);
        this.playPostureBreakBurst();
        this.syncCombatPosition();
        this.syncPostureHud();
    }

    public void recordFinalArtStunDamage(float finalDamage) {
        if (this.level().isClientSide || !this.finalArtStunActive
                || this.finalArtStunInvulnerableTicks > 0
                || this.postureStunTicks <= 0 || finalDamage <= 0.0F) {
            return;
        }
        float threshold = this.getMaxHealth() * COMBO_FINAL_ART_STUN_DAMAGE_RATIO;
        this.finalArtStunDamageTaken = Math.min(
                threshold, this.finalArtStunDamageTaken + finalDamage);
        if (this.finalArtStunDamageTaken + 1.0E-4F >= threshold) {
            this.finalArtStunExitPending = true;
        }
    }

    private void descendDuringPostureStun() {
        double groundDistance = this.postureStunGroundDistance();
        double descentPerTick = this.finalArtStunActive
                ? FINAL_ART_STUN_DESCENT_PER_TICK
                : POSTURE_STUN_DESCENT_PER_TICK;
        double descent = Double.isFinite(groundDistance)
                ? Math.min(descentPerTick, groundDistance)
                : descentPerTick;
        if (descent > 1.0E-4D) {
            this.move(MoverType.SELF, new Vec3(0.0D, -descent, 0.0D));
            this.hasImpulse = true;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
    }

    private double postureStunGroundDistance() {
        if (this.onGround()) {
            return 0.0D;
        }

        AABB box = this.getBoundingBox();
        double inset = Math.min(0.1D, Math.max(0.01D, box.getXsize() * 0.2D));
        double centerX = (box.minX + box.maxX) * 0.5D;
        double centerZ = (box.minZ + box.maxZ) * 0.5D;
        double[] sampleX = {centerX, box.minX + inset, box.maxX - inset,
                box.minX + inset, box.maxX - inset};
        double[] sampleZ = {centerZ, box.minZ + inset, box.minZ + inset,
                box.maxZ - inset, box.maxZ - inset};
        double startY = this.getY() + 0.05D;
        double endY = this.level().getMinBuildHeight() - 1.0D;
        double closest = Double.POSITIVE_INFINITY;
        for (int index = 0; index < sampleX.length; index++) {
            BlockHitResult hit = this.level().clip(new ClipContext(
                    new Vec3(sampleX[index], startY, sampleZ[index]),
                    new Vec3(sampleX[index], endY, sampleZ[index]),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.MISS) {
                continue;
            }
            double distance = this.getY() - hit.getLocation().y;
            if (distance >= -0.05D) {
                closest = Math.min(closest, Math.max(0.0D, distance));
            }
        }
        return closest;
    }

    private void reducePostureFromGuard(ServerPlayer player, int postureCost) {
        if (this.level().isClientSide || !this.isAlive() || this.postureStunTicks > 0
                || this.comboAngryActive) {
            return;
        }
        if (this.tickCount == this.lastPostureGuardTick) {
            return;
        }

        this.lastPostureGuardTick = this.tickCount;
        this.posture = Math.max(0, this.posture - Math.max(1, postureCost));
        if (this.posture <= 0) {
            this.startPostureStun(player);
        } else {
            this.syncPostureHud();
        }
    }

    private void recoverPostureFromYellowHit() {
        if (this.level().isClientSide || this.postureStunTicks > 0) {
            return;
        }
        int postureMax = this.currentPostureMax();
        if (this.tickCount == this.lastPostureHitTick || this.posture >= postureMax) {
            return;
        }

        this.lastPostureHitTick = this.tickCount;
        this.posture = Math.min(postureMax, this.posture + 1);
        this.syncPostureHud();
    }

    private int currentPostureMax() {
        int phase = this.pendingPhaseTransition > 0
                ? this.pendingPhaseTransition
                : this.combatPhase;
        return this.maxPostureForPhase(phase);
    }

    private int maxPostureForPhase(int phase) {
        if (phase >= 3) {
            return PHASE_3_POSTURE_MAX;
        }
        return phase >= 2 ? PHASE_2_POSTURE_MAX : PHASE_1_POSTURE_MAX;
    }

    private void resetPostureToCurrentPhase() {
        this.posture = this.maxPostureForPhase(this.combatPhase);
        this.syncPostureHud();
    }

    private void resetPostureForPhaseTransition(int targetPhase) {
        if (this.postureStunTicks > 0) {
            this.stopDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_STUN.get());
        }
        this.posture = this.maxPostureForPhase(targetPhase);
        this.postureStunTicks = 0;
        this.finalArtStunActive = false;
        this.finalArtStunDamageTaken = 0.0F;
        this.finalArtStunExitPending = false;
        this.finalArtStunInvulnerableTicks = 0;
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        super.setNoAi(false);
        this.syncPostureHud();
    }

    private boolean canRewardPostureGuardNow() {
        return this.isAlive()
                && this.postureStunTicks <= 0
                && this.postureGuardableAttackTick != Integer.MIN_VALUE
                && this.tickCount - this.postureGuardableAttackTick <= POSTURE_GUARDABLE_WINDOW_TICKS;
    }

    private void spawnAttackWarningRing(AttackGuardType guardType, int warningTicks) {
        this.spawnAttackWarningRing(guardType, warningTicks, 1.0D);
    }

    private void spawnAttackWarningRing(AttackGuardType guardType, int warningTicks,
                                        double radiusScale) {
        double radius = this.attackWarningRingRadius() * Math.max(0.1D, radiusScale);
        double height = this.attackWarningRingHeight();
        if (guardType == AttackGuardType.RED) {
            StarFantasyVfx.redWarningRing(this, warningTicks, radius, height);
        } else {
            StarFantasyVfx.warningRing(this, warningTicks, radius, height);
        }
    }

    private void clearActiveWarnings() {
        StarFantasyVfx.clearWarningsForOwner(this);
    }

    private double attackWarningRingRadius() {
        if (ATTACK_KEY_COMBO_1.equals(this.activeAttackKey)) {
            if (this.activeStepIndex == 0) {
                return BODY_WARNING_RING_RADIUS * 2.0D;
            }
            if (this.activeStepIndex == 1) {
                return BODY_WARNING_RING_RADIUS * 1.5D;
            }
        }
        if (ATTACK_KEY_COMBO_2.equals(this.activeAttackKey) && this.activeStepIndex >= 1) {
            return BODY_WARNING_RING_RADIUS * 2.0D;
        }
        return BODY_WARNING_RING_RADIUS;
    }

    private double attackWarningRingHeight() {
        return Mth.clamp(
                this.getBbHeight() * BODY_WARNING_HEIGHT_FRACTION,
                MIN_BODY_WARNING_HEIGHT,
                MAX_BODY_WARNING_HEIGHT
        );
    }

    private void markPostureGuardableAttackWindow() {
        this.postureGuardableAttackTick = this.tickCount;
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

    private void playPostureBreakBurst() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.55D, 0.0D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.12F);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z,
                6, 1.0D, 0.8D, 1.0D, 0.04D);
    }

    private void spawnPostureStunParticles() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double radius = this.random.nextDouble() * POSTURE_STUN_PARTICLE_RADIUS;
        double x = this.getX() + Math.cos(angle) * radius;
        double y = this.getY() + this.getBbHeight() + 0.25D + this.random.nextDouble() * 0.25D;
        double z = this.getZ() + Math.sin(angle) * radius;
        level.sendParticles(ParticleTypes.CRIT, x, y, z,
                2, 0.12D, 0.1D, 0.12D, 0.02D);
        if (this.tickCount % 5 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, x, y, z,
                    1, 0.08D, 0.08D, 0.08D, 0.01D);
        }
    }

    private void playDeathExplosion() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 center = this.position().add(0.0D, 1.0D, 0.0D);
        level.playSound(null, BlockPos.containing(center),
                StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        spawnDeathExplosionSphere(level, center, ParticleTypes.SOUL_FIRE_FLAME);
        StarFantasyVfx.areaShake(this, center, DEATH_EXPLOSION_SHAKE_RADIUS,
                DEATH_EXPLOSION_SHAKE_TICKS, DEATH_EXPLOSION_SHAKE_INTENSITY);
        if (!this.isDevourDeath() && this.getRandom().nextInt(5) == 0) {
            YayaEntity.spawnWild(level, this.position(), this.getYRot());
        }
    }

    private static void spawnDeathExplosionSphere(
            ServerLevel level, Vec3 center, ParticleOptions particle) {
        double phi = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < DEATH_EXPLOSION_PARTICLE_COUNT; i++) {
            double velocityY = 1.0D - i / (DEATH_EXPLOSION_PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - velocityY * velocityY);
            double theta = phi * i;
            double velocityX = Math.cos(theta) * radius * DEATH_EXPLOSION_PARTICLE_SPEED;
            double velocityZ = Math.sin(theta) * radius * DEATH_EXPLOSION_PARTICLE_SPEED;
            level.sendParticles(particle, center.x, center.y, center.z,
                    0, velocityX, velocityY * DEATH_EXPLOSION_PARTICLE_SPEED, velocityZ, 1.0D);
        }
    }

    private void spawnAntiGravityPlatformParticles() {
        if (!(this.level() instanceof ServerLevel level) || this.tickCount % 2 != 0) {
            return;
        }

        double y = this.getY() + ANTI_GRAVITY_PLATFORM_Y_OFFSET;
        double phase = this.tickCount * 0.18D;
        for (int i = 0; i < ANTI_GRAVITY_PLATFORM_PARTICLE_COUNT; i++) {
            double angle = phase + Math.PI * 2.0D * i / ANTI_GRAVITY_PLATFORM_PARTICLE_COUNT;
            double x = this.getX() + Math.cos(angle) * ANTI_GRAVITY_PLATFORM_RADIUS;
            double z = this.getZ() + Math.sin(angle) * ANTI_GRAVITY_PLATFORM_RADIUS;
            level.sendParticles(ParticleTypes.PORTAL, x, y, z,
                    1, 0.02D, 0.005D, 0.02D, 0.0D);
        }
        level.sendParticles(ParticleTypes.PORTAL, this.getX(), y, this.getZ(),
                4, ANTI_GRAVITY_PLATFORM_RADIUS * 0.28D, 0.01D,
                ANTI_GRAVITY_PLATFORM_RADIUS * 0.28D, 0.02D);
    }

    private void teleportNormally(Vec3 destination) {
        this.teleport(destination, TeleportStyle.NORMAL);
    }

    private void teleportWithAfterimage(Vec3 destination) {
        this.teleport(destination, TeleportStyle.AFTERIMAGE);
    }

    private void teleportInstantly(Vec3 destination) {
        this.teleport(destination, TeleportStyle.INSTANT);
    }

    private void teleportSilently(Vec3 destination) {
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.syncCombatPosition();
        this.forcedPositionSyncTicks = Math.max(this.forcedPositionSyncTicks, TELEPORT_POSITION_SYNC_TICKS);
    }

    private void tickDormantPortal() {
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) return;
        if (dormantPortal == null || dormantPortal.isRemoved()) {
            Vec3 point = this.position();
            if (!this.isInvisible()) {
                StarFantasyBossNetwork.showDeniaInstantTeleportEffect(this, point, point, this.getBbHeight() * .5F);
            }
            dormantPortal = com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry.VOID_WORMHOLE.get().create(level);
            if (dormantPortal != null) {
                dormantPortal.initialize(this, this.arenaHomePosition().add(0, 1, 0), new Vec3(0, 0, 1));
                dormantPortal.setPortalRadius(1);
                dormantPortal.setPortalGrowthTicks(10);
                dormantPortal.setPortalClosingTicks(10);
                level.addFreshEntity(dormantPortal);
            }
        }
        this.setInvisible(true);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
    }

    private void closeDormantPortal() {
        if (closingDormantPortal != null) closingDormantPortal.discard();
        closingDormantPortal = dormantPortal;
        if (dormantPortal != null && !dormantPortal.isRemoved()) dormantPortal.startClosing();
        dormantPortal = null;
        this.setInvisible(false);
        this.setNoGravity(false);
    }

    private void discardDormantPortals() {
        if (dormantPortal != null) dormantPortal.discard();
        if (closingDormantPortal != null) closingDormantPortal.discard();
        dormantPortal = null;
        closingDormantPortal = null;
    }

    private void teleport(Vec3 destination, TeleportStyle style) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 from = this.position();
        if (style == TeleportStyle.AFTERIMAGE) {
            StarFantasyVfx.afterimageTrail(this, from, destination,
                    ATTACK_TELEPORT_AFTERIMAGE_COUNT, ATTACK_TELEPORT_AFTERIMAGE_LIFETIME_TICKS,
                    ATTACK_TELEPORT_AFTERIMAGE_COLOR, ATTACK_TELEPORT_AFTERIMAGE_ALPHA);
        } else if (style == TeleportStyle.INSTANT) {
            StarFantasyBossNetwork.showDeniaInstantTeleport(this, from, destination);
        }
        level.playSound(null, from.x, from.y, from.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                0.9F + this.random.nextFloat() * 0.2F);
        if (style == TeleportStyle.NORMAL) {
            level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + this.getBbHeight() * 0.5D, from.z,
                    32, 0.45D, 0.7D, 0.45D, 0.07D);
        }
        this.teleportTo(destination.x, destination.y, destination.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.syncCombatPosition();
        this.forcedPositionSyncTicks = Math.max(this.forcedPositionSyncTicks, TELEPORT_POSITION_SYNC_TICKS);
        level.playSound(null, destination.x, destination.y, destination.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F,
                1.0F + this.random.nextFloat() * 0.15F);
        if (style == TeleportStyle.NORMAL) {
            level.sendParticles(ParticleTypes.PORTAL, destination.x, destination.y + this.getBbHeight() * 0.5D,
                    destination.z, 32, 0.45D, 0.7D, 0.45D, 0.07D);
        }
    }

    private Vec3 randomStrollTeleportDestination(LivingEntity target, StrollMode mode) {
        for (int attempt = 0; attempt < STROLL_TELEPORT_RANDOM_ATTEMPTS; attempt++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            Vec3 direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            Vec3 candidate = this.strollTeleportCandidate(target, mode, direction);
            if (!this.isSelfPositionInsideArena(candidate)) {
                continue;
            }
            boolean canOccupy = mode == StrollMode.ANTI_GRAVITY
                    ? this.canOccupyAirPosition(candidate)
                    : this.canOccupyPosition(candidate);
            if (canOccupy) {
                return candidate;
            }
        }
        return this.inwardStrollTeleportFallback(target, mode);
    }

    private Vec3 strollTeleportCandidate(LivingEntity target, StrollMode mode, Vec3 direction) {
        Vec3 desired = new Vec3(
                target.getX() + direction.x * STROLL_REPOSITION_DISTANCE,
                target.getY(),
                target.getZ() + direction.z * STROLL_REPOSITION_DISTANCE
        );
        return mode == StrollMode.ANTI_GRAVITY
                ? this.clampedEntityPosition(new Vec3(desired.x,
                target.getY() + ANTI_GRAVITY_STROLL_HEIGHT, desired.z))
                : this.groundedPositionNear(desired, target.getY() + 8.0D);
    }

    private Vec3 inwardStrollTeleportFallback(LivingEntity target, StrollMode mode) {
        Vec3 home = this.arenaHomePosition();
        Vec3 direction = new Vec3(home.x - target.getX(), 0.0D, home.z - target.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            direction = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        } else {
            direction = direction.normalize();
        }
        return this.strollTeleportCandidate(target, mode, direction);
    }

    private void moveToAntiGravityStrollPosition(Vec3 position) {
        Vec3 clamped = this.clampedEntityPosition(position);
        Vec3 movement = clamped.subtract(this.position());
        this.move(MoverType.SELF, movement);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        this.setOnGround(false);
        this.faceMovementDirection(this.antiGravityStrollDirection.lengthSqr() > 1.0E-6D
                ? this.antiGravityStrollDirection
                : movement);
        this.syncCombatPosition();
    }

    private Vec3 initialAntiGravityStrollDirection(LivingEntity target) {
        Vec3 rayDirection = new Vec3(
                this.getX() - target.getX(), 0.0D, this.getZ() - target.getZ());
        if (rayDirection.lengthSqr() <= 1.0E-6D) {
            rayDirection = this.position().subtract(this.arenaHomePosition()).multiply(1.0D, 0.0D, 1.0D);
        }
        if (rayDirection.lengthSqr() <= 1.0E-6D) {
            rayDirection = new Vec3(1.0D, 0.0D, 0.0D);
        }

        Vec3 home = this.arenaHomePosition();
        double hitXTime = this.rayArenaWallHitTime(
                target.getX(), rayDirection.x, home.x - ARENA_HALF_SIZE, home.x + ARENA_HALF_SIZE);
        double hitZTime = this.rayArenaWallHitTime(
                target.getZ(), rayDirection.z, home.z - ARENA_HALF_SIZE, home.z + ARENA_HALF_SIZE);
        Vec3 wallTangent = hitXTime <= hitZTime
                ? new Vec3(0.0D, 0.0D, 1.0D)
                : new Vec3(1.0D, 0.0D, 0.0D);
        double sign = this.random.nextBoolean() ? 1.0D : -1.0D;
        Vec3 direction = wallTangent.scale(sign);
        double plannedDistance = STROLL_MODE_DURATION_TICKS * ANTI_GRAVITY_STROLL_SPEED;
        if (!this.isSelfPositionInsideArena(this.position().add(direction.scale(plannedDistance)))) {
            direction = direction.scale(-1.0D);
        }
        return direction;
    }

    private double rayArenaWallHitTime(double origin, double direction, double min, double max) {
        if (Math.abs(direction) <= 1.0E-6D) {
            return Double.POSITIVE_INFINITY;
        }
        double wall = direction > 0.0D ? max : min;
        double time = (wall - origin) / direction;
        return time >= 0.0D ? time : Double.POSITIVE_INFINITY;
    }

    private boolean isSelfPositionInsideArena(Vec3 position) {
        Vec3 home = this.arenaHomePosition();
        double safeHalfSize = Math.max(0.0D,
                ARENA_HALF_SIZE - this.getBbWidth() * 0.5D - ARENA_COLLISION_INSET);
        return Math.abs(position.x - home.x) <= safeHalfSize
                && Math.abs(position.z - home.z) <= safeHalfSize;
    }

    private Vec3 destinationNearTarget(LivingEntity target, double distance) {
        Vec3 direction = new Vec3(this.getX() - target.getX(), 0.0D, this.getZ() - target.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(-target.getLookAngle().x, 0.0D, -target.getLookAngle().z);
        }
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = this.horizontalForward();
        }

        direction = direction.normalize();
        double[] candidateDistances = {distance, distance + 0.5D, distance + 1.0D, distance + 1.5D};
        Vec3 fallback = this.position();
        for (double candidateDistance : candidateDistances) {
            Vec3 candidate = this.groundedPositionNear(
                    new Vec3(
                            target.getX() + direction.x * candidateDistance,
                            target.getY(),
                            target.getZ() + direction.z * candidateDistance
                    ),
                    target.getY() + 4.0D
            );
            if (candidateDistance == distance) {
                fallback = candidate;
            }
            if (this.canOccupyPosition(candidate)) {
                return candidate;
            }
        }
        return fallback;
    }

    private Vec3 destinationFromHomeTowardCurrentPosition(double distance) {
        Vec3 home = this.arenaHomePosition();
        Vec3 direction = new Vec3(this.getX() - home.x, 0.0D, this.getZ() - home.z);
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = this.horizontalForward();
        }
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }

        Vec3 desired = home.add(direction.normalize().scale(distance));
        return this.groundedPositionNear(desired, Math.max(home.y, this.getY()) + 8.0D);
    }

    private Vec3 destinationThroughTargetFarSide(LivingEntity target, double distance) {
        Vec3 direction = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        }
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = this.horizontalForward();
        }

        direction = direction.normalize();
        double[] candidateDistances = {distance, distance + 0.5D, distance + 1.0D, Math.max(0.5D, distance - 0.5D)};
        Vec3 fallback = this.position();
        for (double candidateDistance : candidateDistances) {
            Vec3 candidate = this.groundedPositionNear(
                    new Vec3(
                            target.getX() + direction.x * candidateDistance,
                            target.getY(),
                            target.getZ() + direction.z * candidateDistance
                    ),
                    target.getY() + 4.0D
            );
            if (candidateDistance == distance) {
                fallback = candidate;
            }
            if (this.canOccupyPosition(candidate)) {
                return candidate;
            }
        }
        return fallback;
    }

    private Vec3 destinationThroughTargetAerial(LivingEntity target, double distance, double height) {
        Vec3 direction = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        }
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = this.horizontalForward();
        }
        direction = direction.normalize();

        double[] candidateDistances = {distance, distance + 0.5D, distance - 0.5D, distance + 1.0D};
        Vec3 fallback = this.clampedEntityPosition(new Vec3(
                target.getX() + direction.x * distance,
                target.getY() + height,
                target.getZ() + direction.z * distance));
        for (double candidateDistance : candidateDistances) {
            Vec3 candidate = this.clampedEntityPosition(new Vec3(
                    target.getX() + direction.x * candidateDistance,
                    target.getY() + height,
                    target.getZ() + direction.z * candidateDistance));
            if (this.canOccupyAirPosition(candidate)) {
                return candidate;
            }
        }
        return fallback;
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
        return new Vec3(desired.x, Math.max(minY, Math.min(startY,
                this.level().getMaxBuildHeight() - 2.0D)), desired.z);
    }

    private boolean canOccupyPosition(Vec3 position) {
        if (!this.hasSolidGroundAt(position)) {
            return false;
        }

        AABB movedBox = this.getBoundingBox().move(position.subtract(this.position()));
        return this.level().noCollision(this, movedBox) && !this.level().containsAnyLiquid(movedBox);
    }

    private boolean canOccupyAirPosition(Vec3 position) {
        AABB movedBox = this.getBoundingBox().move(position.subtract(this.position()));
        return this.level().noCollision(this, movedBox) && !this.level().containsAnyLiquid(movedBox);
    }

    private boolean hasSolidGroundAt(Vec3 position) {
        BlockPos feet = new BlockPos(Mth.floor(position.x), Mth.floor(position.y), Mth.floor(position.z));
        BlockPos below = feet.below();
        return this.level().getBlockState(below).isFaceSturdy(this.level(), below, Direction.UP);
    }

    private Vec3 clampedEntityPosition(Vec3 position) {
        double minY = this.level().getMinBuildHeight() + 0.5D;
        double maxY = this.level().getMaxBuildHeight() - this.getBbHeight() - 1.0D;
        return new Vec3(position.x, Mth.clamp(position.y, minY, maxY), position.z);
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
        double configuredHealth = Mth.clamp(DeniaConfig.bossHealth(), 1.0D, 100000.0D);
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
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

        double configuredArmor = Mth.clamp(DeniaConfig.armor(), 0.0D, 1000.0D);
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null && Math.abs(armor.getBaseValue() - configuredArmor) > 1.0E-4D) {
            armor.setBaseValue(configuredArmor);
        }

        AttributeInstance armorToughness = this.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (armorToughness != null && Math.abs(armorToughness.getBaseValue() - configuredArmor) > 1.0E-4D) {
            armorToughness.setBaseValue(configuredArmor);
        }

        AttributeInstance movementSpeed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movementSpeed != null && Math.abs(movementSpeed.getBaseValue() - 0.14D) > 1.0E-4D) {
            movementSpeed.setBaseValue(0.14D);
        }

        AttributeInstance knockbackResistance = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockbackResistance != null && Math.abs(knockbackResistance.getBaseValue() - 1.0D) > 1.0E-4D) {
            knockbackResistance.setBaseValue(1.0D);
        }
        this.xpReward = DeniaConfig.deathExperience();
    }

    private void updateBossBar() {
        this.syncPostureHudValues();
        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        this.bossEvent.setProgress(Mth.clamp(this.getHealth() / maxHealth, 0.0F, 1.0F));
        this.bossEvent.setColor(BossEvent.BossBarColor.BLUE);
        this.bossEvent.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
        this.bossEvent.setVisible(this.isArenaActive() && this.isAlive() && !this.isRemoved());
        Component name = this.getDisplayName();
        if (!this.bossEvent.getName().equals(name)) {
            this.bossEvent.setName(name);
        }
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
        this.syncPostureHudValues();
        PostureHudSync.sync(this, this.bossEvent, Math.max(0, this.posture), this.currentPostureMax(),
                this.isArenaActive() && this.isAlive() && !this.isRemoved() && !this.comboScaleActive);
    }

    private void syncPostureHudValues() {
        if (this.level().isClientSide) {
            return;
        }
        int maximum = this.currentPostureMax();
        float ratio = this.posture / (float) Math.max(1, maximum);
        if (this.comboFinalArtActive) {
            ratio = this.comboFinalArtCore == null
                    ? (this.comboFinalArtExecutionResolved ? 0.0F : 1.0F)
                    : this.comboFinalArtCore.getHealth() / Math.max(1.0F, this.comboFinalArtCore.getMaxHealth());
        }
        this.entityData.set(DATA_HUD_POSTURE, Math.max(0, this.posture));
        this.entityData.set(DATA_HUD_POSTURE_MAX, maximum);
        this.entityData.set(DATA_HUD_POSTURE_VISIBLE, !this.comboScaleActive);
        this.entityData.set(DATA_HUD_POSTURE_RATIO, Mth.clamp(ratio, 0.0F, 1.0F));
    }

    private void resetCombatRuntime() {
        this.clearAttackRuntime(true);
        this.clearStrollState();
        this.clearLongHandAnimationOverride();
        this.postureGuardableAttackTick = Integer.MIN_VALUE;
        this.slideStep = Vec3.ZERO;
        this.slideTicksRemaining = 0;
        this.slideFaceTargetDuringMove = false;
        this.hasLockedAttackForward = false;
        this.lockedAttackForward = Vec3.ZERO;
    }

    private void stopCombatRuntime(boolean clearAnimation) {
        this.markActiveAttackInterrupted();
        this.resetCombatRuntime();
        this.cancelCombatPhaseTransition();
        this.getNavigation().stop();
        if (clearAnimation) {
            this.entityData.set(DATA_ACTIVE_ACTION, "");
        }
    }

    private void enterDisengagedState() {
        boolean needsReset = this.isAggressive()
                || this.getTarget() != null
                || this.hasActiveAttackRuntime()
                || this.isStrolling()
                || this.strollModeSwitchCount != 0
                || this.posture != this.currentPostureMax();
        this.stopCombatRuntime(true);
        this.setTarget(null);
        this.setAggressive(false);
        if (this.postureStunTicks > 0) {
            this.finishPostureStun();
        }
        if (!needsReset) {
            return;
        }
        this.strollModeSwitchCount = 0;
        this.resetPostureToCurrentPhase();
    }

    private void finishAttack() {
        LivingEntity target = this.getTarget();
        this.strollModeSwitchCount = 0;
        this.clearAttackRuntime(true);
        if (this.canUseCombatTarget(target)) {
            this.startStroll(target);
        } else {
            this.entityData.set(DATA_ACTIVE_ACTION, "");
        }
    }

    private void completeCombatPhaseTransition(int completedPhase) {
        if (this.pendingPhaseTransition != completedPhase) {
            return;
        }
        this.combatPhase = Mth.clamp(completedPhase, 1, 4);
        this.pendingPhaseTransition = 0;
        this.resetAttackSequence();
        this.resetPostureToCurrentPhase();
    }

    private void cancelCombatPhaseTransition() {
        if (this.pendingPhaseTransition <= 0) {
            return;
        }
        this.pendingPhaseTransition = 0;
        this.resetPostureToCurrentPhase();
    }

    int currentAttackInstanceId() {
        return this.activeAttackInstanceId;
    }

    private boolean isAttackRuntimeCurrent(int revision) {
        return revision == this.attackRuntimeRevision && this.isAlive() && !this.isRemoved();
    }

    boolean isAttackInstanceInterrupted(int attackInstanceId) {
        return attackInstanceId != 0 && attackInstanceId == this.interruptedAttackInstanceId;
    }

    private void beginAttackInstance() {
        this.markActiveAttackInterrupted();
        this.nextAttackInstanceId++;
        if (this.nextAttackInstanceId <= 0) {
            this.nextAttackInstanceId = 1;
        }
        this.activeAttackInstanceId = this.nextAttackInstanceId;
    }

    private void markActiveAttackInterrupted() {
        if (this.comboAngryActive) {
            this.stopDeniaVoice(StarFantasyBossSoundRegistry.DENIA_VOICE_ANGRY.get());
        }
        if (this.hasActiveAttackRuntime()) {
            this.interruptedAttackInstanceId = this.activeAttackInstanceId;
        }
    }

    private boolean hasActiveAttackRuntime() {
        return this.combo3Phase2Active || this.combo3Phase3Active
                || this.combo3Active || this.combo4Active || this.combo5Active || this.comboScaleActive
                || this.comboAngryActive || this.comboEndActive
                || this.comboFinalArtActive || this.isAttackActive();
    }

    private void clearAttackRuntime(boolean clearWarnings) {
        this.attackRuntimeRevision++;
        boolean wasComboAngryActive = this.comboAngryActive;
        if (this.combo4Active || this.combo5Active || this.comboAngryActive || this.comboEndActive
                || this.combo3Phase3Active
                || ATTACK_KEY_COMBO_1.equals(this.activeAttackKey)) {
            this.clearLongHandAnimationOverride();
        }
        this.clearComboFinalArtRuntime();
        this.clearComboScaleRuntime();
        this.combo1Phase3DerivedActive = false;
        this.combo1Phase3DerivedStartTick = 0;
        this.combo1Phase3ForkOrigin = Vec3.ZERO;
        this.combo1Phase3ForkForward = Vec3.ZERO;
        this.combo1Phase3BlackHoleCenters.clear();
        this.clearCombo1Phase3ForkWarnings();
        this.combo3Phase2Active = false;
        this.combo3Phase2StartTick = 0;
        this.combo3Phase3Active = false;
        this.combo3Phase3StartTick = 0;
        this.activePostureGuardCost = 1;
        this.combo3Active = false;
        this.combo3StartTick = 0;
        this.combo3SlamCenter = Vec3.ZERO;
        this.combo3SlamApproachDirection = Vec3.ZERO;
        this.combo4Active = false;
        this.combo4StartTick = 0;
        this.combo4Phase = 1;
        this.combo4WinkBlackHoleCenter = Vec3.ZERO;
        this.combo4SlamOrigin = Vec3.ZERO;
        this.combo4SlamCenter = Vec3.ZERO;
        this.combo4RollOrigin = Vec3.ZERO;
        this.combo4RollBackward = Vec3.ZERO;
        this.combo4Phase3PhantomSlamCenters.clear();
        this.combo4Phase3BlackHoleCenters.clear();
        this.combo5Active = false;
        this.combo5StartTick = 0;
        this.combo5Phase = 1;
        this.combo5SlamOrigin = Vec3.ZERO;
        this.combo5SlamCenter = Vec3.ZERO;
        this.combo5ForkOrigin = Vec3.ZERO;
        this.combo5ForkForward = Vec3.ZERO;
        this.clearCombo5ForkWarnings();
        this.comboAngryActive = false;
        this.comboAngryStartTick = 0;
        this.comboAngrySlamOrigin = Vec3.ZERO;
        this.comboAngrySlamCenter = Vec3.ZERO;
        this.comboAngryRollOrigin = Vec3.ZERO;
        this.comboAngryRollBackward = Vec3.ZERO;
        this.comboAngrySideBlackHoleCenters.clear();
        this.clearComboEndRuntime();
        if (wasComboAngryActive) {
            this.setInvisible(false);
        }
        this.activeStepIndex = -1;
        this.activeStepWarningEndTick = 0;
        this.activeStepRecoveryEndTick = 0;
        this.activeStepBranchDecisionTick = 0;
        this.activeStepHitDone = false;
        this.activeStepBranchDecisionPending = false;
        this.activeStepAnimationSwitched = false;
        this.activeStepSlideStarted = false;
        this.activeAttackSteps = ATTACK_1_STEPS;
        this.activeAttackKey = ATTACK_KEY_ATTACK_1_DEMO;
        this.slideStep = Vec3.ZERO;
        this.slideTicksRemaining = 0;
        this.slideFaceTargetDuringMove = false;
        this.hasLockedAttackForward = false;
        this.lockedAttackForward = Vec3.ZERO;
        this.clearPendingComboGroundLaser();
        this.combo2LaserRotationIndex = 0;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
        if (clearWarnings) {
            this.clearActiveWarnings();
        }
    }

    private void clearStrollState() {
        this.strollMode = StrollMode.NONE;
        this.strollLockTicksRemaining = 0;
        this.strollModeTicks = 0;
        this.strollPathRecalcTicks = 0;
        this.antiGravityStrollDirection = Vec3.ZERO;
        this.antiGravityStrollY = Double.NaN;
        this.setNoGravity(false);
        this.fallDistance = 0.0F;
    }

    private boolean isStrolling() {
        return this.strollMode != StrollMode.NONE;
    }

    private Player strollPlayerAttacker(DamageSource source) {
        if (source == null || !(source.getEntity() instanceof Player player)
                || this.isCreativeOrSpectatorPlayer(player) || !this.canUseCombatTarget(player)) {
            return null;
        }
        return player;
    }

    private boolean isStrollDamageSourceOutsideRange(DamageSource source) {
        if (source == null) {
            return false;
        }
        Entity sourceEntity = source.getEntity();
        Vec3 sourcePosition = sourceEntity != null ? sourceEntity.position() : source.getSourcePosition();
        if (sourcePosition == null && source.getDirectEntity() != null) {
            sourcePosition = source.getDirectEntity().position();
        }
        return sourcePosition != null && this.position().distanceToSqr(sourcePosition)
                > STROLL_TOO_CLOSE_DISTANCE_SQR;
    }

    private boolean isAttackActive() {
        return this.activeStepIndex >= 0 && this.activeStepIndex < this.currentAttackSteps().length;
    }

    private AttackStep[] currentAttackSteps() {
        return this.activeAttackSteps == null || this.activeAttackSteps.length == 0
                ? ATTACK_1_STEPS
                : this.activeAttackSteps;
    }

    boolean canDamageWithAttack(LivingEntity entity) {
        return entity != this
                && entity.isAlive()
                && !this.isCreativeOrSpectatorPlayer(entity)
                && !(entity instanceof DeniaEntity)
                && !this.isAlliedTo(entity)
                && !entity.isAlliedTo(this);
    }

    private boolean isCreativeOrSpectatorPlayer(LivingEntity entity) {
        return entity instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private boolean canUseCombatTarget(LivingEntity target) {
        return target != null
                && target.isAlive()
                && !target.isRemoved()
                && target.level() == this.level()
                && this.distanceToSqr(target) <= COMBAT_FOLLOW_RANGE * COMBAT_FOLLOW_RANGE
                && !this.isCreativeOrSpectatorPlayer(target);
    }

    private void faceTarget(LivingEntity target) {
        if (target == null) {
            return;
        }

        Vec3 direction = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            return;
        }

        this.setFacingDirection(direction.normalize());
    }

    private void faceMovementDirection(Vec3 movement) {
        Vec3 direction = new Vec3(movement.x, 0.0D, movement.z);
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = this.antiGravityStrollDirection;
        }
        if (direction.lengthSqr() > 1.0E-6D) {
            this.setFacingDirection(direction.normalize());
        }
    }

    private void lockAttackFacing(LivingEntity target) {
        if (target == null) {
            this.lockAttackForward(this.horizontalForward());
            return;
        }

        Vec3 direction = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = this.horizontalForward();
        }
        this.lockAttackForward(direction.normalize());
        this.setFacingDirection(direction.normalize());
    }

    private void lockAttackForward(Vec3 direction) {
        if (direction.lengthSqr() <= 1.0E-6D) {
            this.hasLockedAttackForward = false;
            this.lockedAttackForward = Vec3.ZERO;
            return;
        }
        this.lockedAttackForward = direction.normalize();
        this.hasLockedAttackForward = true;
    }

    private Vec3 activeAttackForward() {
        if (this.hasLockedAttackForward && this.lockedAttackForward.lengthSqr() > 1.0E-6D) {
            return this.lockedAttackForward.normalize();
        }
        return this.horizontalForward();
    }

    private Vec3 horizontalForward() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return forward.normalize();
    }

    private void setFacingDirection(Vec3 direction) {
        if (direction.lengthSqr() <= 1.0E-6D) {
            return;
        }

        Vec3 normalized = direction.normalize();
        float yaw = this.yawFromHorizontalDirection(normalized);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
    }

    private float yawFromHorizontalDirection(Vec3 direction) {
        return (float) (Mth.atan2(direction.z, direction.x) * (180.0D / Math.PI)) - 90.0F;
    }

    private void syncCombatPosition() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            serverLevel.getChunkSource().broadcast(this, new ClientboundSetEntityMotionPacket(this));
        }
    }

    private void tickForcedPositionSync() {
        if (this.forcedPositionSyncTicks <= 0) {
            return;
        }

        this.syncCombatPosition();
        this.forcedPositionSyncTicks--;
    }

    private RawAnimation animationForAction(String action) {
        return switch (action) {
            case ACTION_WALK -> WALK;
            case ACTION_WALK_REVERSE -> WALK_REVERSE;
            case ACTION_CHANNEL -> CHANNEL;
            case ACTION_ATTACK_1_FAST -> ATTACK_1;
            case ACTION_ATTACK_1 -> ATTACK_1_SLOW;
            case ACTION_ATTACK_1_SLOW_HALF -> ATTACK_1_SLOW;
            case ACTION_ATTACK_1_SLOW_QUARTER -> ATTACK_1_SLOW;
            case ACTION_COMBO_3 -> ATTACK_1_SLOW;
            case ACTION_ATTACK_2 -> ATTACK_2;
            case ACTION_ATTACK_2_HALF -> ATTACK_2;
            case ACTION_ATTACK_3 -> ATTACK_3;
            case ACTION_WINK -> WINK;
            case ACTION_HOLD_MAINHAND_BOW -> HOLD_MAINHAND_BOW;
            case ACTION_AERIAL_CLEAVE_LOOP, ACTION_OPENING_SLAM -> AERIAL_CLEAVE_LOOP;
            case ACTION_ROLL_BACK -> ROLL_BACK;
            case ACTION_STUN -> STUN;
            case ACTION_DEATH -> DEATH;
            default -> IDLE;
        };
    }

    private String getActiveActionName() {
        return this.entityData.get(DATA_ACTIVE_ACTION);
    }

    public boolean shouldUseExactRenderYaw() {
        return ACTION_HOLD_MAINHAND_BOW.equals(this.getActiveActionName());
    }

    public float exactRenderYaw() {
        return this.entityData.get(DATA_COMBO_5_RENDER_YAW);
    }

    public boolean shouldRenderLongHand() {
        return !this.longHandAnimationName().isEmpty();
    }

    public String longHandAnimationName() {
        String override = this.entityData.get(DATA_LONG_HAND_OVERRIDE);
        if (!override.isEmpty()) {
            return override;
        }
        return switch (this.getActiveActionName()) {
            case ACTION_ATTACK_1_FAST -> "attack_1";
            case ACTION_ATTACK_1 -> "attack_1_slow";
            case ACTION_ATTACK_1_SLOW_HALF -> "attack_1_slow_half";
            case ACTION_ATTACK_1_SLOW_QUARTER -> "attack_1_slow_quarter";
            case ACTION_ATTACK_2 -> "attack_2";
            case ACTION_ATTACK_2_HALF -> "attack_2_half";
            case ACTION_ATTACK_3 -> "attack_3";
            case ACTION_COMBO_3 -> "attack_1_slow_half";
            default -> "";
        };
    }

    public boolean isOpeningSlamAnimation() {
        return ACTION_OPENING_SLAM.equals(this.getActiveActionName());
    }

    public boolean isLongHandFixed() {
        return this.entityData.get(DATA_LONG_HAND_FIXED);
    }

    public boolean isLongHandFullScale() {
        return this.entityData.get(DATA_LONG_HAND_FULL_SCALE);
    }

    public boolean isLongHandDoubleScale() {
        return this.entityData.get(DATA_LONG_HAND_DOUBLE_SCALE);
    }

    public Vec3 fixedLongHandPosition() {
        return new Vec3(
                this.entityData.get(DATA_LONG_HAND_FIXED_X),
                this.entityData.get(DATA_LONG_HAND_FIXED_Y),
                this.entityData.get(DATA_LONG_HAND_FIXED_Z)
        );
    }

    public float fixedLongHandYaw() {
        return this.entityData.get(DATA_LONG_HAND_FIXED_YAW);
    }

    public float fixedLongHandPitch() {
        return this.entityData.get(DATA_LONG_HAND_FIXED_PITCH);
    }

    private void playLongHandAnimationOverride(String animationName, int durationTicks) {
        if (this.level().isClientSide || !this.isAlive() || this.isRemoved()) {
            return;
        }
        this.entityData.set(DATA_LONG_HAND_OVERRIDE, animationName == null ? "" : animationName);
        this.entityData.set(DATA_LONG_HAND_FIXED, false);
        this.entityData.set(DATA_LONG_HAND_FULL_SCALE, false);
        this.entityData.set(DATA_LONG_HAND_DOUBLE_SCALE, false);
        this.longHandOverrideEndTick = this.tickCount + Math.max(1, durationTicks);
    }

    private void playFixedLongHandAnimationOverride(String animationName, int durationTicks,
                                                    Vec3 position, float yaw) {
        this.playFixedLongHandAnimationOverride(animationName, durationTicks, position, yaw, 0.0F);
    }

    private void playFixedLongHandAnimationOverride(String animationName, int durationTicks,
                                                    Vec3 position, float yaw, float pitch) {
        this.playLongHandAnimationOverride(animationName, durationTicks);
        if (this.level().isClientSide || position == null || !this.shouldRenderLongHand()) {
            return;
        }
        this.entityData.set(DATA_LONG_HAND_FIXED_X, (float) position.x);
        this.entityData.set(DATA_LONG_HAND_FIXED_Y, (float) position.y);
        this.entityData.set(DATA_LONG_HAND_FIXED_Z, (float) position.z);
        this.entityData.set(DATA_LONG_HAND_FIXED_YAW, yaw);
        this.entityData.set(DATA_LONG_HAND_FIXED_PITCH, pitch);
        this.entityData.set(DATA_LONG_HAND_FIXED, true);
    }

    public void clearLongHandAnimationOverride() {
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_LONG_HAND_OVERRIDE, "");
            this.entityData.set(DATA_LONG_HAND_FIXED, false);
            this.entityData.set(DATA_LONG_HAND_FIXED_PITCH, 0.0F);
            this.entityData.set(DATA_LONG_HAND_FULL_SCALE, false);
            this.entityData.set(DATA_LONG_HAND_DOUBLE_SCALE, false);
        }
        this.longHandOverrideEndTick = 0;
    }

    private void tickLongHandAnimationOverride() {
        if (this.longHandOverrideEndTick > 0 && this.tickCount >= this.longHandOverrideEndTick) {
            this.clearLongHandAnimationOverride();
        }
    }

    private boolean bypassesDamageRules(DamageSource source) {
        return source != null && source.is(DamageTypes.GENERIC_KILL);
    }

    private record AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                              int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                              float branchChance, int recoveryTicks, SlideTuning slideTuning,
                              AttackGuardType guardType, int illusionAssistCount,
                              boolean schedulesGroundLaserBeforeIllusion, int groundLaserIllusionCount,
                              StepSwitchTeleport switchTeleport, boolean schedulesCombo2LaserNet,
                              Combo2LaserNetPattern combo2LaserNetPattern, int branchDecisionDelayTicks) {
        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning,
                           AttackGuardType guardType, int illusionAssistCount,
                           boolean schedulesGroundLaserBeforeIllusion, int groundLaserIllusionCount,
                           StepSwitchTeleport switchTeleport, boolean schedulesCombo2LaserNet) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    guardType, illusionAssistCount, schedulesGroundLaserBeforeIllusion, groundLaserIllusionCount,
                    switchTeleport, schedulesCombo2LaserNet, Combo2LaserNetPattern.PHASE_1_SINGLE, 1);
        }

        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning,
                           AttackGuardType guardType, int illusionAssistCount,
                           boolean schedulesGroundLaserBeforeIllusion, int groundLaserIllusionCount,
                           StepSwitchTeleport switchTeleport, boolean schedulesCombo2LaserNet,
                           int branchDecisionDelayTicks) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    guardType, illusionAssistCount, schedulesGroundLaserBeforeIllusion, groundLaserIllusionCount,
                    switchTeleport, schedulesCombo2LaserNet, Combo2LaserNetPattern.PHASE_1_SINGLE,
                    branchDecisionDelayTicks);
        }

        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning,
                           AttackGuardType guardType, int illusionAssistCount,
                           boolean schedulesGroundLaserBeforeIllusion, int groundLaserIllusionCount,
                           StepSwitchTeleport switchTeleport) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    guardType, illusionAssistCount, schedulesGroundLaserBeforeIllusion, groundLaserIllusionCount,
                    switchTeleport, false);
        }

        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning,
                           AttackGuardType guardType, boolean triggersIllusionAssist,
                           boolean schedulesGroundLaserBeforeIllusion) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    guardType, triggersIllusionAssist ? 1 : 0,
                    schedulesGroundLaserBeforeIllusion,
                    schedulesGroundLaserBeforeIllusion ? 1 : 0,
                    StepSwitchTeleport.NONE);
        }

        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning,
                           boolean triggersIllusionAssist) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    AttackGuardType.YELLOW, triggersIllusionAssist, false);
        }

        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning,
                           int branchDecisionDelayTicks) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    AttackGuardType.YELLOW, 0, false, 0, StepSwitchTeleport.NONE,
                    false, Combo2LaserNetPattern.PHASE_1_SINGLE, branchDecisionDelayTicks);
        }

        private AttackStep(String startAction, int switchActionRemainingTicks, String switchAction,
                           int warningTicks, int slideStartRemainingTicks, double hitRadius, float damage,
                           float branchChance, int recoveryTicks, SlideTuning slideTuning) {
            this(startAction, switchActionRemainingTicks, switchAction, warningTicks,
                    slideStartRemainingTicks, hitRadius, damage, branchChance, recoveryTicks, slideTuning,
                    AttackGuardType.YELLOW, false, false);
        }
    }

    private record SlideTuning(double closeRange, double closeDistanceRatio, double farStopDistance,
                               double maxDistance, int durationTicks, boolean faceTargetDuringMove) {
    }

    private enum AttackGuardType {
        YELLOW,
        RED
    }

    private enum StepSwitchTeleport {
        NONE,
        COMBO_1_POST_ATTACK_3_INSTANT,
        COMBO_2_TARGET_TO_BOSS_NEAR_SIDE_AFTERIMAGE
    }

    private enum Combo2LaserNetPattern {
        PHASE_1_SINGLE,
        PHASE_2_FIRST,
        PHASE_2_SECOND,
        PHASE_3_ROUND
    }

    private enum AttackCard {
        COMBO_1,
        COMBO_2,
        COMBO_3,
        COMBO_4,
        COMBO_5,
        COMBO_ANGRY,
        COMBO_END
    }

    private enum ComboScalePhase {
        NONE,
        INTRO,
        COUNTDOWN,
        SLIDING,
        WAITING,
        FINISHING
    }

    private record ComboScaleSlideState(Vec3 startPosition) {
    }

    private static final class PendingFinalArtArenaStrike {
        private final Vec3 center;
        private final int blackHoleSpawnTick;
        private final int hitTick;
        private DeniaBlackHoleEntity blackHole;

        private PendingFinalArtArenaStrike(Vec3 center, int blackHoleSpawnTick, int hitTick) {
            this.center = center;
            this.blackHoleSpawnTick = blackHoleSpawnTick;
            this.hitTick = hitTick;
        }
    }

    private static final class PendingComboGroundLaserWave {
        private final int hitTick;
        private final Vec3[] offsets;
        private final boolean spawnsIllusions;
        private final int illusionCount;
        private final double radius;

        private PendingComboGroundLaserWave(int hitTick, Vec3[] offsets, boolean spawnsIllusions,
                                            int illusionCount, double radius) {
            this.hitTick = hitTick;
            this.offsets = offsets;
            this.spawnsIllusions = spawnsIllusions;
            this.illusionCount = illusionCount;
            this.radius = radius;
        }
    }

    private static final class PendingComboEndBlackHoleWave {
        private final int blackHoleSpawnTick;
        private final int hitTick;
        private final List<Vec3> centers;
        private final double radius;
        private boolean blackHolesSpawned;

        private PendingComboEndBlackHoleWave(int blackHoleSpawnTick, int hitTick,
                                             List<Vec3> centers, double radius) {
            this.blackHoleSpawnTick = blackHoleSpawnTick;
            this.hitTick = hitTick;
            this.centers = centers;
            this.radius = radius;
        }
    }

    private enum StrollMode {
        NONE,
        LINE,
        ANTI_GRAVITY,
        REST
    }

    private enum TeleportStyle {
        NORMAL,
        AFTERIMAGE,
        INSTANT
    }
}
