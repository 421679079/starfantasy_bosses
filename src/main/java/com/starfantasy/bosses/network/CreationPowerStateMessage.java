package com.starfantasy.bosses.network;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
public record CreationPowerStateMessage(int skill,int rayCooldown,int cooldownTotal,int shieldCooldown,int shieldCooldownTotal) {
    public CreationPowerStateMessage(int skill,int rayCooldown,int cooldownTotal){this(skill,rayCooldown,cooldownTotal,0,400);}
    public CreationPowerStateMessage(int skill,int rayCooldown){this(skill,rayCooldown,300);}
    public static void encode(CreationPowerStateMessage m,FriendlyByteBuf b){b.writeByte(m.skill);b.writeVarInt(m.rayCooldown);b.writeVarInt(m.cooldownTotal);b.writeVarInt(m.shieldCooldown);b.writeVarInt(m.shieldCooldownTotal);}
    public static CreationPowerStateMessage decode(FriendlyByteBuf b){return new CreationPowerStateMessage(b.readByte(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt());}
    public static void handle(CreationPowerStateMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.CreationHaloClient.powerState(m.skill,m.rayCooldown,m.cooldownTotal,m.shieldCooldown,m.shieldCooldownTotal)));c.setPacketHandled(true);}
}
