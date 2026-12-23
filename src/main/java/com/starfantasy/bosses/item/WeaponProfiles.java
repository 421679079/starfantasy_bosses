package com.starfantasy.bosses.item;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.WeaponProfilesMessage;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.thread.EffectiveSide;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class WeaponProfiles extends SimplePreparableReloadListener<Map<ResourceLocation, WeaponProfiles.Profile>> {
    public enum Type {
        STAFF("staff"), SPEAR("spear"), HALBERD("halberd");

        final ResourceLocation id;
        Type(String path) { id = StarFantasyBossesMod.id(path); }

        static Type parse(String name) {
            for (Type type : values()) if (type.id.toString().equals(name)) return type;
            throw new JsonParseException("Unknown weapon type " + name);
        }
    }

    public record Profile(Type type, Integer color, Boolean guard) {
        private static final Profile EMPTY = new Profile(null, null, null);

        private Profile inherit(Profile parent) {
            return new Profile(type != null ? type : parent.type, color != null ? color : parent.color,
                    guard != null ? guard : parent.guard);
        }
    }

    private record Entry(ResourceLocation parent, Profile fields) {}

    private static final FileToIdConverter WEAPONS = FileToIdConverter.json("starfantasy_weapons");
    private static final FileToIdConverter DEFAULTS = FileToIdConverter.json("starfantasy_weapon_defaults");
    private static final Map<RecipeManager, Map<ResourceLocation, Profile>> LOADED = new WeakHashMap<>();
    private static volatile Map<ResourceLocation, Profile> server = Map.of();
    private static volatile Map<ResourceLocation, Profile> client = Map.of();

    private final RecipeManager recipes;

    private WeaponProfiles(RecipeManager recipes) {
        this.recipes = recipes;
    }

    private static Profile item(ItemStack stack) {
        if (stack.isEmpty()) return Profile.EMPTY;
        var table = EffectiveSide.get().isServer() ? server : client;
        return table.getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()), Profile.EMPTY);
    }

    public static Type type(ItemStack stack) {
        return item(stack).type;
    }

    public static boolean allowsGuard(ItemStack stack) {
        return Boolean.TRUE.equals(item(stack).guard);
    }

    static int effectColor(ItemStack stack) {
        Integer color = item(stack).color;
        return color != null ? color : 0xFFBB23;
    }

    @SubscribeEvent public static void register(AddReloadListenerEvent event) {
        event.addListener(new WeaponProfiles(event.getServerResources().getRecipeManager()));
    }

    @Override protected Map<ResourceLocation, Profile> prepare(ResourceManager manager, ProfilerFiller profiler) {
        var defaults = resolveDefaults(readEntries(manager, DEFAULTS));
        Map<ResourceLocation, Profile> weapons = new HashMap<>();
        readEntries(manager, WEAPONS).forEach((id, entry) -> {
            Profile profile = entry.fields;
            if (entry.parent != null) {
                Profile parent = defaults.get(entry.parent);
                if (parent == null) throw new JsonParseException("Unknown weapon default " + entry.parent + " referenced by item " + id);
                profile = profile.inherit(parent);
            }
            if (profile.guard == null && profile.type != null) {
                Boolean guard = defaults.getOrDefault(profile.type.id, Profile.EMPTY).guard;
                profile = new Profile(profile.type, profile.color, guard);
            }
            weapons.put(id, profile);
        });
        return Map.copyOf(weapons);
    }

    private static Map<ResourceLocation, Entry> readEntries(ResourceManager manager, FileToIdConverter files) {
        Map<ResourceLocation, Entry> entries = new HashMap<>();
        files.listMatchingResources(manager).forEach((file, resource) -> {
            try (var reader = resource.openAsReader()) {
                entries.put(files.fileToId(file), parse(GsonHelper.parse(reader)));
            } catch (RuntimeException | IOException e) {
                throw new JsonParseException("Invalid weapon profile " + file + " in " + resource.sourcePackId(), e);
            }
        });
        return entries;
    }

    private static Map<ResourceLocation, Profile> resolveDefaults(Map<ResourceLocation, Entry> entries) {
        Map<ResourceLocation, Profile> resolved = new HashMap<>();
        for (var id : entries.keySet()) {
            var chain = new ArrayDeque<ResourceLocation>();
            var seen = new HashSet<ResourceLocation>();
            var next = id;
            while (next != null && !resolved.containsKey(next)) {
                Entry entry = entries.get(next);
                if (entry == null) throw new JsonParseException("Unknown weapon default " + next + " referenced by default " + chain.peek());
                if (!seen.add(next)) throw new JsonParseException("Weapon defaults contain a parent cycle: " + chain + " -> " + next);
                chain.push(next);
                next = entry.parent;
            }
            Profile parent = next == null ? Profile.EMPTY : resolved.get(next);
            while (!chain.isEmpty()) {
                var child = chain.pop();
                parent = entries.get(child).fields.inherit(parent);
                resolved.put(child, parent);
            }
        }
        return resolved;
    }

    private static Entry parse(JsonObject json) {
        var parent = json.has("parent") ? new ResourceLocation(GsonHelper.getAsString(json, "parent")) : null;
        var type = json.has("type") ? Type.parse(GsonHelper.getAsString(json, "type")) : null;
        Integer color = null;
        if (json.has("effect_color")) {
            String value = GsonHelper.getAsString(json, "effect_color");
            if (!value.matches("#[0-9a-fA-F]{6}")) throw new JsonParseException("Expected #RRGGBB for effect_color: " + value);
            color = Integer.parseInt(value.substring(1), 16);
        }
        Boolean guard = null;
        if (json.has("allow_guard")) {
            if (!GsonHelper.isBooleanValue(json, "allow_guard")) throw new JsonParseException("Expected boolean allow_guard");
            guard = GsonHelper.getAsBoolean(json, "allow_guard");
        }
        return new Entry(parent, new Profile(type, color, guard));
    }

    @Override protected void apply(Map<ResourceLocation, Profile> profiles, ResourceManager manager, ProfilerFiller profiler) {
        synchronized (LOADED) { LOADED.put(recipes, profiles); }
    }

    private static void activate(MinecraftServer instance) {
        synchronized (LOADED) { server = LOADED.getOrDefault(instance.getRecipeManager(), Map.of()); }
    }

    @SubscribeEvent public static void start(ServerAboutToStartEvent event) {
        activate(event.getServer());
    }

    @SubscribeEvent public static void sync(OnDatapackSyncEvent event) {
        activate(event.getPlayerList().getServer());
        var message = new WeaponProfilesMessage(server);
        if (event.getPlayer() != null) StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(event::getPlayer), message);
        else StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.ALL.noArg(), message);
    }

    public static void receive(Map<ResourceLocation, Profile> profiles) { client = Map.copyOf(profiles); }
    public static void clearClient() { client = Map.of(); }
}
