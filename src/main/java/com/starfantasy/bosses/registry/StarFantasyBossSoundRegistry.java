package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossSoundRegistry {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, StarFantasyBossesMod.MODID);

    public static final RegistryObject<SoundEvent> GRADER_BROKEN_END = grader("broken_end");
    public static final RegistryObject<SoundEvent> GRADER_BROKEN_START = grader("broken_start");
    public static final RegistryObject<SoundEvent> GRADER_COMBO_ARM = grader("combo_arm");
    public static final RegistryObject<SoundEvent> GRADER_COMBO_ENERGYBALL = grader("combo_energyball");
    public static final RegistryObject<SoundEvent> GRADER_COMBO_LEG = grader("combo_leg");
    public static final RegistryObject<SoundEvent> GRADER_COMBO_STOMP = grader("combo_stomp");
    public static final RegistryObject<SoundEvent> GRADER_COMBO_SWIPE = grader("combo_swipe");
    public static final RegistryObject<SoundEvent> GRADER_DASH_END = grader("dash_end");
    public static final RegistryObject<SoundEvent> GRADER_DASH_START = grader("dash_start");
    public static final RegistryObject<SoundEvent> GRADER_DEATH = grader("death");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_DASH_END = grader("destroy_dash_end");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_DASH_START = grader("destroy_dash_start");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_ENHANCE_END = grader("destroy_enhance_end");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_ENHANCE_LOOP = grader("destroy_enhance_loop");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_ENHANCE_START = grader("destroy_enhance_start");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_MOVE_END = grader("destroy_move_end");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_MOVE_START = grader("destroy_move_start");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_MOVEATK_END = grader("destroy_moveatk_end");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_MOVEATK_LOOP = grader("destroy_moveatk_loop");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_MOVEATK_START = grader("destroy_moveatk_start");
    public static final RegistryObject<SoundEvent> GRADER_DESTROY_STOMP = grader("destroy_stomp");
    public static final RegistryObject<SoundEvent> GRADER_ENERGYBALL_SHOOT = grader("energyball_shoot");
    public static final RegistryObject<SoundEvent> GRADER_LASER_LOOP = grader("laser_loop");
    public static final RegistryObject<SoundEvent> GRADER_LASER_START = grader("laser_start");
    public static final RegistryObject<SoundEvent> GRADER_SPIN_END = grader("spin_end");
    public static final RegistryObject<SoundEvent> GRADER_SPIN_LOOP = grader("spin_loop");
    public static final RegistryObject<SoundEvent> GRADER_SPIN_START = grader("spin_start");
    public static final RegistryObject<SoundEvent> GRADER_STEP = grader("step");

    private static RegistryObject<SoundEvent> grader(String name) {
        String id="ruin_grader."+name;
        return SOUND_EVENTS.register(id,()->SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id(id)));
    }

    public static final RegistryObject<SoundEvent> OUT_WORLD_MUSIC = SOUND_EVENTS.register("music.out_world",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("music.out_world")));

    public static final RegistryObject<SoundEvent> CREATION_REALM_CAST = SOUND_EVENTS.register("creation_realm_cast",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("creation_realm_cast")));
    public static final RegistryObject<SoundEvent> LIFE_RAY_CAST = SOUND_EVENTS.register("life_ray_cast",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("life_ray_cast")));
    public static final RegistryObject<SoundEvent> LIFE_RAY_BURST = SOUND_EVENTS.register("life_ray_burst",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("life_ray_burst")));
    public static final RegistryObject<SoundEvent> LIFE_RAY_SHOT = SOUND_EVENTS.register("life_ray_shot",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("life_ray_shot")));
    public static final RegistryObject<SoundEvent> SHIELD_OPEN = SOUND_EVENTS.register("shield_open",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("shield_open")));
    public static final RegistryObject<SoundEvent> SHIELD_DEATH = SOUND_EVENTS.register("shield_death",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("shield_death")));

    public static final RegistryObject<SoundEvent> CREATION_TRANSFER = SOUND_EVENTS.register("creation_transfer",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("creation_transfer")));

    public static final RegistryObject<SoundEvent> EXOSTRIDER_SUMMON = SOUND_EVENTS.register("exostrider_summon",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("exostrider_summon")));
    public static final RegistryObject<SoundEvent> EXOSTRIDER_CAST = SOUND_EVENTS.register("exostrider_cast",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("exostrider_cast")));
    public static final RegistryObject<SoundEvent> FLEURDELYS_BURST_START = SOUND_EVENTS.register("fleurdelys_burst_start",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("fleurdelys_burst_start")));
    public static final RegistryObject<SoundEvent> FLEURDELYS_BURST_EXPLOSION = SOUND_EVENTS.register("fleurdelys_burst_explosion",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("fleurdelys_burst_explosion")));

    public static final RegistryObject<SoundEvent> STAFF_ATK_01 = SOUND_EVENTS.register("staff_atk_01",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_atk_01")));
    public static final RegistryObject<SoundEvent> STAFF_ATK_02 = SOUND_EVENTS.register("staff_atk_02",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_atk_02")));
    public static final RegistryObject<SoundEvent> STAFF_ATK_03 = SOUND_EVENTS.register("staff_atk_03",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_atk_03")));

    public static final RegistryObject<SoundEvent> STAFF_DASH = SOUND_EVENTS.register("staff_dash",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_dash")));
    public static final RegistryObject<SoundEvent> STAFF_SLAM = SOUND_EVENTS.register("staff_slam",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_slam")));
    public static final RegistryObject<SoundEvent> STAFF_COMBO_B_LOOP = SOUND_EVENTS.register("staff_combo_b_loop",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_combo_b_loop")));
    public static final RegistryObject<SoundEvent> STAFF_COMBO_B_END = SOUND_EVENTS.register("staff_combo_b_end",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("staff_combo_b_end")));

    public static final RegistryObject<SoundEvent> ATTACK_HEAVY = SOUND_EVENTS.register(
            "attack_heavy",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("attack_heavy"))
    );

    public static final RegistryObject<SoundEvent> CORRUPTED_HERO_DEATH = SOUND_EVENTS.register(
            "corrupted_hero_death",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("corrupted_hero_death"))
    );

    public static final RegistryObject<SoundEvent> SWORD_SUMMON = SOUND_EVENTS.register(
            "sword_summon",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("sword_summon"))
    );

    public static final RegistryObject<SoundEvent> SWORD_SHOT = SOUND_EVENTS.register(
            "sword_shot",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("sword_shot"))
    );

    public static final RegistryObject<SoundEvent> LIGHTNING_BOLT = SOUND_EVENTS.register(
            "lightning_bolt",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("lightning_bolt"))
    );

    public static final RegistryObject<SoundEvent> CORRUPTED_HERO_STEP = SOUND_EVENTS.register(
            "corrupted_hero_step",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("corrupted_hero_step"))
    );

    public static final RegistryObject<SoundEvent> CORRUPTED_TRANSITION = SOUND_EVENTS.register(
            "corrupted_transition",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("corrupted_transition"))
    );

    public static final RegistryObject<SoundEvent> CORRUPTED_HERO_GRABFINISHER = SOUND_EVENTS.register(
            "corrupted_hero_grabfinisher",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("corrupted_hero_grabfinisher"))
    );

    public static final RegistryObject<SoundEvent> CORRUPTED_HERO_BGM = SOUND_EVENTS.register(
            "corrupted_hero_bgm",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("corrupted_hero_bgm"))
    );

    public static final RegistryObject<SoundEvent> DENIA_BGM = SOUND_EVENTS.register(
            "denia_bgm",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_bgm"))
    );

    public static final RegistryObject<SoundEvent> DENIA_ATTACK_CLAW = SOUND_EVENTS.register(
            "denia_attack_claw",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_attack_claw"))
    );

    public static final RegistryObject<SoundEvent> DENIA_LASER_SUMMON = SOUND_EVENTS.register(
            "denia_laser_summon",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_laser_summon"))
    );

    public static final RegistryObject<SoundEvent> DENIA_LASER_HIT = SOUND_EVENTS.register(
            "denia_laser_hit",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_laser_hit"))
    );

    public static final RegistryObject<SoundEvent> DENIA_BLACK_HOLE_LOOP = SOUND_EVENTS.register(
            "denia_black_hole_loop",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_black_hole_loop"))
    );

    public static final RegistryObject<SoundEvent> DENIA_BLACK_HOLE_SUMMON = SOUND_EVENTS.register(
            "denia_black_hole_summon",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_black_hole_summon"))
    );

    public static final RegistryObject<SoundEvent> DENIA_BLACK_HOLE_HIT = SOUND_EVENTS.register(
            "denia_black_hole_hit",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_black_hole_hit"))
    );

    public static final RegistryObject<SoundEvent> DENIA_BLINK = SOUND_EVENTS.register(
            "denia_blink",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_blink"))
    );

    public static final RegistryObject<SoundEvent> DENIA_TIME_COUNT = SOUND_EVENTS.register(
            "denia_time_count",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_time_count"))
    );

    public static final RegistryObject<SoundEvent> DENIA_SCALE_MOVING = SOUND_EVENTS.register(
            "denia_scale_moving",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_scale_moving"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_IDLE_1 = SOUND_EVENTS.register(
            "denia_voice_idle_1",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_idle_1"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_IDLE_2 = SOUND_EVENTS.register(
            "denia_voice_idle_2",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_idle_2"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_IDLE_3 = SOUND_EVENTS.register(
            "denia_voice_idle_3",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_idle_3"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_1 = SOUND_EVENTS.register(
            "denia_voice_1",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_1"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_2 = SOUND_EVENTS.register(
            "denia_voice_2",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_2"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_3 = SOUND_EVENTS.register(
            "denia_voice_3",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_3"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_STUN = SOUND_EVENTS.register(
            "denia_voice_stun",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_stun"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_DEATH = SOUND_EVENTS.register(
            "denia_voice_death",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_death"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_SKILL_1 = SOUND_EVENTS.register(
            "denia_voice_skill_1",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_skill_1"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_SKILL_2 = SOUND_EVENTS.register(
            "denia_voice_skill_2",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_skill_2"))
    );

    public static final RegistryObject<SoundEvent> DENIA_VOICE_ANGRY = SOUND_EVENTS.register(
            "denia_voice_angry",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("denia_voice_angry"))
    );

    public static final RegistryObject<SoundEvent> MIRROR_BOSS_PHASE1_BGM = SOUND_EVENTS.register(
            "mirror_boss_phase1_bgm",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("mirror_boss_phase1_bgm"))
    );

    public static final RegistryObject<SoundEvent> DIMENSIONAL_SLASH_1 = SOUND_EVENTS.register(
            "dimensionalslash_1",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("dimensionalslash_1"))
    );

    public static final RegistryObject<SoundEvent> DIMENSIONAL_SLASH_2 = SOUND_EVENTS.register(
            "dimensionalslash_2",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("dimensionalslash_2"))
    );

    public static final RegistryObject<SoundEvent> MIRROR_BOSS_END_1 = SOUND_EVENTS.register(
            "mirror_boss_end_1",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("mirror_boss_end_1"))
    );

    public static final RegistryObject<SoundEvent> MIRROR_BOSS_END_2 = SOUND_EVENTS.register(
            "mirror_boss_end_2",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("mirror_boss_end_2"))
    );

    public static final RegistryObject<SoundEvent> MIRROR_BOSS_SUMMON = SOUND_EVENTS.register(
            "mirror_boss_summon",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("mirror_boss_summon"))
    );

    public static final RegistryObject<SoundEvent> VOID_WORM_HURT = SOUND_EVENTS.register(
            "void_worm_hurt", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_hurt")));
    public static final RegistryObject<SoundEvent> VOID_WORM_ROAR = SOUND_EVENTS.register(
            "void_worm_roar",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_roar"))
    );

    public static final RegistryObject<SoundEvent> VOID_WORM_DASH_START = SOUND_EVENTS.register(
            "void_worm_dash_start", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_dash_start")));
    public static final RegistryObject<SoundEvent> VOID_WORM_WEB_START = SOUND_EVENTS.register(
            "void_worm_web_start", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_web_start")));
    public static final RegistryObject<SoundEvent> VOID_WORM_DASH_READY = SOUND_EVENTS.register(
            "void_worm_dash_ready", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_dash_ready")));
    public static final RegistryObject<SoundEvent> VOID_WORM_LANSER_START = SOUND_EVENTS.register(
            "void_worm_lanser_start", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_lanser_start")));

    public static final RegistryObject<SoundEvent> VOID_WORM_SHOT = SOUND_EVENTS.register(
            "void_worm_shot", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_shot")));
    public static final RegistryObject<SoundEvent> VOID_WORM_SHOT_END = SOUND_EVENTS.register(
            "void_worm_shot_end", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_shot_end")));
    public static final RegistryObject<SoundEvent> VOID_WORM_TIME_STOP_START = SOUND_EVENTS.register(
            "void_worm_time_stop_start", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_time_stop_start")));
    public static final RegistryObject<SoundEvent> VOID_WORM_FATE_END = SOUND_EVENTS.register(
            "void_worm_fate_end", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_fate_end")));

    public static final RegistryObject<SoundEvent> VOID_WORM_END = SOUND_EVENTS.register(
            "void_worm_end", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_SLASH = SOUND_EVENTS.register(
            "void_worm_end_slash", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_slash")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_DENIA_VOICE_1 = SOUND_EVENTS.register(
            "void_worm_end_denia_voice_1", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_denia_voice_1")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_DENIA_VOICE_2 = SOUND_EVENTS.register(
            "void_worm_end_denia_voice_2", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_denia_voice_2")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_SHIELD = SOUND_EVENTS.register(
            "void_worm_end_shield", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_shield")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_SHIELD_BURST = SOUND_EVENTS.register(
            "void_worm_end_shield_burst", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_shield_burst")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_1 = SOUND_EVENTS.register(
            "void_worm_end_voice_1", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_1")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_2 = SOUND_EVENTS.register(
            "void_worm_end_voice_2", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_2")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_3 = SOUND_EVENTS.register(
            "void_worm_end_voice_3", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_3")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_4 = SOUND_EVENTS.register(
            "void_worm_end_voice_4", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_4")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_5 = SOUND_EVENTS.register(
            "void_worm_end_voice_5", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_5")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_6 = SOUND_EVENTS.register(
            "void_worm_end_voice_6", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_6")));
    public static final RegistryObject<SoundEvent> VOID_WORM_END_VOICE_7 = SOUND_EVENTS.register(
            "void_worm_end_voice_7", () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_end_voice_7")));

    public static final RegistryObject<SoundEvent> VOID_WORM_BGM = SOUND_EVENTS.register(
            "void_worm_bgm",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("void_worm_bgm"))
    );

    public static final RegistryObject<SoundEvent> BURST_START = SOUND_EVENTS.register(
            "burst_start",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("burst_start"))
    );

    public static final RegistryObject<SoundEvent> BURST_LOOP = SOUND_EVENTS.register(
            "burst_loop",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("burst_loop"))
    );

    public static final RegistryObject<SoundEvent> BURST_END = SOUND_EVENTS.register(
            "burst_end",
            () -> SoundEvent.createVariableRangeEvent(StarFantasyBossesMod.id("burst_end"))
    );

    private StarFantasyBossSoundRegistry() {
    }
}
