package com.starfantasy.bosses.advancement;

import com.google.gson.JsonObject;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.item.WeaponProfiles;
import java.util.function.Predicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class WeaponProfilePredicate extends ItemPredicate {
    private final ResourceLocation id;
    private final Predicate<ItemStack> matches;

    private WeaponProfilePredicate(String path, Predicate<ItemStack> matches) {
        this.id = StarFantasyBossesMod.id(path);
        this.matches = matches;
    }

    public static void registerAll() {
        register("halberd_weapon", PolearmItems::isHalberd);
        register("spear_weapon", PolearmItems::isSpear);
        register("staff_weapon", PolearmItems::isStaff);
        register("guard_weapon", WeaponProfiles::allowsGuard);
    }

    private static void register(String path, Predicate<ItemStack> test) {
        var predicate = new WeaponProfilePredicate(path, test);
        ItemPredicate.register(predicate.id, json -> predicate);
    }

    @Override public boolean matches(ItemStack stack) { return matches.test(stack); }

    @Override public JsonObject serializeToJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", id.toString());
        return json;
    }
}
