package com.starfantasy.bosses.advancement;

import com.google.gson.JsonObject;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.api.PolearmCombatEvent;
import com.starfantasy.bosses.item.WeaponProfiles;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.MinecraftForge;

public final class PolearmComboTrigger extends SimpleCriterionTrigger<PolearmComboTrigger.Instance> {
    private static final PolearmComboTrigger HALBERD_START = new PolearmComboTrigger("halberd_combo_start");
    private static final PolearmComboTrigger SPEAR_START = new PolearmComboTrigger("spear_combo_start");
    private static final PolearmComboTrigger STAFF_START = new PolearmComboTrigger("staff_combo_start");
    private final ResourceLocation id;

    private PolearmComboTrigger(String path) {
        id = StarFantasyBossesMod.id(path);
    }

    public static void register() {
        CriteriaTriggers.register(HALBERD_START);
        CriteriaTriggers.register(SPEAR_START);
        CriteriaTriggers.register(STAFF_START);
        MinecraftForge.EVENT_BUS.addListener(PolearmComboTrigger::onComboStart);
    }

    private static void onComboStart(PolearmCombatEvent.ComboStart event) {
        var type = WeaponProfiles.type(event.getWeapon());
        if (type == null) return;
        var trigger = switch (type) {
            case HALBERD -> HALBERD_START;
            case SPEAR -> SPEAR_START;
            case STAFF -> STAFF_START;
        };
        trigger.trigger(event.getPlayer(), instance -> instance.combo.equals(event.getComboId()));
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        return new Instance(id, player, GsonHelper.getAsString(json, "combo"));
    }

    static final class Instance extends AbstractCriterionTriggerInstance {
        private final String combo;

        Instance(ResourceLocation id, ContextAwarePredicate player, String combo) {
            super(id, player);
            this.combo = combo;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            json.addProperty("combo", combo);
            return json;
        }
    }
}
