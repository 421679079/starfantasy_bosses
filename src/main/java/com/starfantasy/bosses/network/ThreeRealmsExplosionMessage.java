package com.starfantasy.bosses.network;

import com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;

public record ThreeRealmsExplosionMessage(ResourceLocation dimension,Vec3 center,long birth) {
    public static final double RANGE=1024;
    public static boolean send(ServerLevel level,ServerPlayer player,Vec3 center) {
        if(player.level()!=level||player.distanceToSqr(center)>RANGE*RANGE)return false;
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new ThreeRealmsExplosionMessage(level.dimension().location(),center,level.getGameTime()));
        return true;
    }
    public static void encode(ThreeRealmsExplosionMessage message,FriendlyByteBuf buffer){
        buffer.writeResourceLocation(message.dimension);buffer.writeDouble(message.center.x);
        buffer.writeDouble(message.center.y);buffer.writeDouble(message.center.z);buffer.writeLong(message.birth);
    }
    public static ThreeRealmsExplosionMessage decode(FriendlyByteBuf buffer){
        return new ThreeRealmsExplosionMessage(buffer.readResourceLocation(),
                new Vec3(buffer.readDouble(),buffer.readDouble(),buffer.readDouble()),buffer.readLong());
    }
    public static void handle(ThreeRealmsExplosionMessage message,Supplier<NetworkEvent.Context> supplier){
        var context=supplier.get();
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)
            context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->Client.play(message)));
        context.setPacketHandled(true);
    }
    private static final class Client {
        static void play(ThreeRealmsExplosionMessage message){
            var mc=net.minecraft.client.Minecraft.getInstance();
            if(mc.level==null||!mc.level.dimension().location().equals(message.dimension))return;
            long age=Math.max(0,mc.level.getGameTime()-message.birth);
            if(age>=5||mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(message.center)>RANGE*RANGE)return;
            var p=mc.particleEngine.createParticle(StarFantasyBossParticleRegistry.THREE_REALMS_EXPLOSION.get(),
                    message.center.x,message.center.y,message.center.z,30,0,0);
            if(p!=null)for(int tick=0;tick<age;tick++)p.tick();
        }
    }
}
