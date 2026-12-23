package com.starfantasy.bosses.halo;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;

public final class DimensionManagerBlockEntity extends BlockEntity implements Nameable {
    private ResourceLocation dimension=new ResourceLocation("minecraft","overworld");
    public DimensionManagerBlockEntity(BlockPos p,BlockState s){super(StarFantasyBossBlockEntityRegistry.DIMENSION_MANAGER.get(),p,s);}
    public ResourceLocation dimension(){return dimension;}
    public void setDimension(ResourceLocation id){if(dimension.equals(id))return;dimension=id;setChanged();if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public Component getName(){return Component.translatable("dimension."+dimension.getNamespace()+"."+dimension.getPath().replace('/','.'));}
    @Override public Component getCustomName(){return getName();}
    @Override public boolean hasCustomName(){return true;}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putString("Dimension",dimension.toString());}
    @Override public void load(CompoundTag tag){super.load(tag);ResourceLocation id=ResourceLocation.tryParse(tag.getString("Dimension"));if(id!=null)dimension=id;}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(){return new net.minecraft.world.phys.AABB(worldPosition).inflate(2);}
}
