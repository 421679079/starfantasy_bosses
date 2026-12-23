package com.starfantasy.bosses.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

public abstract class PolearmCombatEvent extends Event {
    private final ServerPlayer player;
    private final ItemStack weapon;
    private final String comboId;

    protected PolearmCombatEvent(ServerPlayer player, ItemStack weapon, String comboId) {
        this.player = player;
        this.weapon = weapon.copy();
        this.comboId = comboId;
    }

    public ServerPlayer getPlayer() { return player; }
    public ItemStack getWeapon() { return weapon.copy(); }
    public String getComboId() { return comboId; }

    public static final class ComboStart extends PolearmCombatEvent {
        public ComboStart(ServerPlayer player, ItemStack weapon, String comboId) {
            super(player, weapon, comboId);
        }
    }

    public abstract static class StrikeEvent extends PolearmCombatEvent {
        private final int hitIndex;
        protected StrikeEvent(ServerPlayer player, ItemStack weapon, String comboId, int hitIndex) {
            super(player, weapon, comboId);
            this.hitIndex = hitIndex;
        }
        public int getHitIndex() { return hitIndex; }
    }

    public static final class Active extends StrikeEvent {
        public Active(ServerPlayer player, ItemStack weapon, String comboId, int index) {
            super(player, weapon, comboId, index);
        }
    }

    public abstract static class TargetEvent extends StrikeEvent {
        private final LivingEntity target;
        protected TargetEvent(ServerPlayer player, ItemStack weapon, String comboId, int index, LivingEntity target) {
            super(player, weapon, comboId, index);
            this.target = target;
        }
        public LivingEntity getTarget() { return target; }
    }

    public static final class Hit extends TargetEvent {
        public Hit(ServerPlayer player, ItemStack weapon, String comboId, int index, LivingEntity target) {
            super(player, weapon, comboId, index, target);
        }
    }

    public static final class Damaged extends TargetEvent {
        private final float damage;
        public Damaged(ServerPlayer player, ItemStack weapon, String comboId, int index, LivingEntity target, float damage) {
            super(player, weapon, comboId, index, target);
            this.damage = damage;
        }
        public float getDamage() { return damage; }
    }
}
