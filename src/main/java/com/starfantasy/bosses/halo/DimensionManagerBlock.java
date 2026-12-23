package com.starfantasy.bosses.halo;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class DimensionManagerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public DimensionManagerBlock(Properties properties) { super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    private static final VoxelShape SHAPE=Shapes.or(Block.box(2,0,2,14,3,14),Block.box(4,3,4,12,15,12),Block.box(0,14,3,16,25,13));
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        return s.getValue(FACING).getAxis()==Direction.Axis.X?EAST_WEST:SHAPE;
    }
    private static final VoxelShape EAST_WEST=Shapes.or(Block.box(2,0,2,14,3,14),Block.box(4,3,4,12,15,12),Block.box(3,14,0,13,25,16));
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new DimensionManagerBlockEntity(p,s);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(!l.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer && l.getBlockEntity(p) instanceof DimensionManagerBlockEntity be){
            if(be.dimension().equals(CreationRealm.KEY.location()))CreationRealmConsole.open(serverPlayer,p);
            else if(CreationHaloControl.equipped(player))DimensionMonitor.open(serverPlayer,p);
            else player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.starfantasy_bosses.realm.ring_required").withStyle(net.minecraft.ChatFormatting.RED),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public ItemStack getCloneItemStack(BlockGetter l,BlockPos p,BlockState s){
        ItemStack stack=new ItemStack(com.starfantasy.bosses.registry.StarFantasyBossItemRegistry.DIMENSION_MANAGER.get());
        if(l.getBlockEntity(p) instanceof DimensionManagerBlockEntity be)stack.setHoverName(be.getDisplayName());
        return stack;
    }
}
