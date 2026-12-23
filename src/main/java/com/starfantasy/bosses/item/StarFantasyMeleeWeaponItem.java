package com.starfantasy.bosses.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public abstract class StarFantasyMeleeWeaponItem extends Item {
    protected StarFantasyMeleeWeaponItem(Properties properties) {
        super(properties);
    }

    public static boolean blocksBlockAttack(ItemStack stack) {
        return stack.getItem() instanceof StarFantasyMeleeWeaponItem || PolearmItems.hasMoveset(stack);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }
}
