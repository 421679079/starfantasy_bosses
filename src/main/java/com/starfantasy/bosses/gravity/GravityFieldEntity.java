package com.starfantasy.bosses.gravity;

import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class GravityFieldEntity extends Entity {
    public static final int GROW_TICKS = 40, DAMAGE_INTERVAL = 10;
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(GravityFieldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(GravityFieldEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START_TICK = SynchedEntityData.defineId(GravityFieldEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(GravityFieldEntity.class, EntityDataSerializers.INT);
    private static final Map<UUID, GravityFieldEntity> ACTIVE = new HashMap<>();
    private UUID owner;
    private InteractionHand hand;
    private int selectedSlot, lifetime;

    public GravityFieldEntity(EntityType<? extends GravityFieldEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public static void start(ServerLevel level, Player player, InteractionHand hand) {
        if (ACTIVE.containsKey(player.getUUID())) return;
        var field = new GravityFieldEntity(StarFantasyBossEntityRegistry.GRAVITY_FIELD.get(), level);
        field.owner = player.getUUID(); field.hand = hand; field.selectedSlot = player.getInventory().selected;
        field.lifetime = ItemConfig.gravityStaffMaxDurationTicks();
        field.entityData.set(CASTER, player.getId()); field.entityData.set(RADIUS, (float)ItemConfig.gravityStaffRadius());
        field.entityData.set(START_TICK, level.getGameTime());
        field.entityData.set(COLOR, PolearmItems.effectColor(player.getItemInHand(hand)));
        field.setPos(player.getBoundingBox().getCenter());
        if (level.addFreshEntity(field)) ACTIVE.put(player.getUUID(), field);
    }
    public static void finish(Player player) {
        var field = ACTIVE.remove(player.getUUID());
        if (field != null) {
            field.discard();
            player.getCooldowns().addCooldown(StarFantasyBossItemRegistry.GRAVITY_STAFF.get(), ItemConfig.gravityStaffCooldownTicks());
        }
    }
    public static void clear() { ACTIVE.clear(); }
    public static GravityFieldEntity active(Player player) { return ACTIVE.get(player.getUUID()); }
    public int effectColor() { return entityData.get(COLOR); }
    public LivingEntity caster() {
        Entity e = level().getEntity(entityData.get(CASTER));
        return e instanceof LivingEntity living ? living : null;
    }
    public float age(float partialTick) { return entityData.get(START_TICK) == Long.MIN_VALUE ? 0 : Math.max(0, level().getGameTime() - entityData.get(START_TICK) + partialTick); }
    public float radius() { return radius(0); }
    public float radius(float partialTick) { return entityData.get(RADIUS) * net.minecraft.util.Mth.clamp(age(partialTick) / GROW_TICKS, 0, 1); }
    public Vec3 visualCenter(float partialTick) {
        var caster = caster();
        return caster == null ? getPosition(partialTick) : caster.getPosition(partialTick).add(0, caster.getBbHeight() * .5, 0);
    }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Entity found = owner == null ? null : ((ServerLevel)level()).getEntity(owner);
        if (!(found instanceof Player player)) { if (owner != null) ACTIVE.remove(owner, this); discard(); return; }
        if (!player.isAlive() || !player.isUsingItem() || !player.getUseItem().is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get())
                || player.getUsedItemHand() != hand || hand == InteractionHand.MAIN_HAND && player.getInventory().selected != selectedSlot
                || age(0) > lifetime) {
            finish(player);
            if (player.isUsingItem() && player.getUseItem().is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get())) player.stopUsingItem();
            return;
        }
        Vec3 center = player.getBoundingBox().getCenter(); setPos(center);
        float radius = radius();
        if (radius <= 0) return;
        int age = (int)age(0);
        float damage = age > 0 && age % DAMAGE_INTERVAL == 0 ? (float)ItemConfig.gravityStaffDamage() : 0;
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius), e -> e.isAlive() && !e.isSpectator())) {
            if (!inside(center, radius, target.getBoundingBox())) continue;
            var effect = target.getEffect(StarFantasyBossMobEffectRegistry.GRAVITY_ANOMALY.get());
            if (effect == null || effect.getDuration() <= 5) target.addEffect(new MobEffectInstance(StarFantasyBossMobEffectRegistry.GRAVITY_ANOMALY.get(), 10, 0, false, false, true), player);
            if (damage > 0 && PlayerAreaTargeting.canTarget(player, target)) {
                target.invulnerableTime = 0;
                try { target.hurt(level().damageSources().magic(), damage); }
                finally { target.invulnerableTime = 0; }
            }
        }
        if (age >= lifetime) {
            finish(player);
            if (player.isUsingItem() && player.getUseItem().is(StarFantasyBossItemRegistry.GRAVITY_STAFF.get())) player.stopUsingItem();
        }
    }
    public static boolean inside(Vec3 center, double radius, AABB bounds) {
        double x = Math.max(bounds.minX - center.x, Math.max(0, center.x - bounds.maxX));
        double y = Math.max(bounds.minY - center.y, Math.max(0, center.y - bounds.maxY));
        double z = Math.max(bounds.minZ - center.z, Math.max(0, center.z - bounds.maxZ));
        return x*x + y*y + z*z <= radius*radius;
    }
    @Override protected void defineSynchedData() {
        entityData.define(CASTER, -1);
        entityData.define(RADIUS, 10F);
        entityData.define(START_TICK, Long.MIN_VALUE);
        entityData.define(COLOR, 0xFFFFFF);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public AABB getBoundingBoxForCulling() { return new AABB(position(), position()).inflate(entityData.get(RADIUS)); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256*256; }
}
