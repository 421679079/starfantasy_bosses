package com.starfantasy.bosses.registry;

import com.starfantasy.bosses.effect.CagedBirdMobEffect;
import com.starfantasy.bosses.effect.FallingIntoAbyssMobEffect;
import com.starfantasy.bosses.effect.DivineShacklesMobEffect;
import com.starfantasy.bosses.effect.TranscendPowerMobEffect;
import com.starfantasy.bosses.effect.WorldBlessingMobEffect;
import com.starfantasy.bosses.effect.MoonBlessingEffect;
import com.starfantasy.library.combat.StarFantasyCombatAttributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class StarFantasyBossMobEffectRegistry {
    public static final String EFFECT_NAMESPACE = "star_fantasy";

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, EFFECT_NAMESPACE);
    public static final RegistryObject<MobEffect> BLUE_MOON_BLESSING = MOB_EFFECTS.register("blue_moon_blessing",
            () -> new MoonBlessingEffect(0x54AAEC).addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    "8b93a142-878c-4cb7-ada8-e9b21a5870b8", .1, AttributeModifier.Operation.MULTIPLY_BASE));
    public static final RegistryObject<MobEffect> RED_MOON_WITNESS = MOB_EFFECTS.register("red_moon_witness",
            () -> new MoonBlessingEffect(0xE64B61)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, "c1d46af2-5235-4cdf-9e68-6d6b41530a3c", .1, AttributeModifier.Operation.MULTIPLY_BASE)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "cba3b773-e6be-4ea0-9e01-57881b64fb73", .1, AttributeModifier.Operation.MULTIPLY_BASE));
    public static final RegistryObject<MobEffect> YELLOW_MOON_GUARD = MOB_EFFECTS.register("yellow_moon_guard",
            () -> new MoonBlessingEffect(0xF5CF52).addAttributeModifier(StarFantasyCombatAttributes.RESISTANCE.get(),
                    "e81fc1a4-7754-4cb7-a5d8-554794d575a6", .07, AttributeModifier.Operation.MULTIPLY_BASE));
    public static final RegistryObject<MobEffect> GRAVITY_ANOMALY = MOB_EFFECTS.register("gravity_anomaly",
            com.starfantasy.bosses.effect.GravityAnomalyEffect::new);
    public static final RegistryObject<MobEffect> GRAVITY_REVERSAL = MOB_EFFECTS.register("gravity_reversal",
            com.starfantasy.bosses.effect.GravityReversalEffect::new);

    public static final RegistryObject<MobEffect> FALLING_INTO_ABYSS =
            MOB_EFFECTS.register("falling_into_abyss", FallingIntoAbyssMobEffect::new);

    public static final RegistryObject<MobEffect> WORLD_BLESSING =
            MOB_EFFECTS.register("world_blessing", WorldBlessingMobEffect::new);

    public static final RegistryObject<MobEffect> THREE_REALMS_UNITY =
            MOB_EFFECTS.register("three_realms_unity", com.starfantasy.bosses.effect.ThreeRealmsUnityEffect::new);
    public static final RegistryObject<MobEffect> DISTANT_IDEAL_CITY =
            MOB_EFFECTS.register("distant_ideal_city", com.starfantasy.bosses.effect.DistantIdealCityEffect::new);
    public static final RegistryObject<MobEffect> OPPRESSION =
            MOB_EFFECTS.register("oppression", com.starfantasy.bosses.effect.OppressionMobEffect::new);

    public static final RegistryObject<MobEffect> TRANSCEND_POWER =
            MOB_EFFECTS.register("transcend_power", TranscendPowerMobEffect::new);

    public static final RegistryObject<MobEffect> DIVINE_SHACKLES =
            MOB_EFFECTS.register("divine_shackles", DivineShacklesMobEffect::new);

    public static final RegistryObject<MobEffect> CAGED_BIRD =
            MOB_EFFECTS.register("caged_bird", CagedBirdMobEffect::new);

    private StarFantasyBossMobEffectRegistry() {
    }
}
