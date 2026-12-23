package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.ruingrader.GraderPullClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record GraderPullMessage(double fromX,double fromZ,double toX,double toZ) {
    public static void send(ServerPlayer player,Vec3 before) {
        if (player.getX()==before.x && player.getZ()==before.z) return;
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new GraderPullMessage(before.x,before.z,player.getX(),player.getZ()));
    }
    static void encode(GraderPullMessage m,FriendlyByteBuf buf) {
        buf.writeDouble(m.fromX).writeDouble(m.fromZ).writeDouble(m.toX).writeDouble(m.toZ);
    }
    static GraderPullMessage decode(FriendlyByteBuf buf) {
        return new GraderPullMessage(buf.readDouble(),buf.readDouble(),buf.readDouble(),buf.readDouble());
    }
    static void handle(GraderPullMessage message,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->GraderPullClient.accept(message)));
        context.setPacketHandled(true);
    }
}
