package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.polearm.StaffFieldEffects;
import com.starfantasy.bosses.combat.polearm.StaffFieldStage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record StaffFieldMessage(ResourceLocation dimension, Vec3 center, float yaw, long start, int color, StaffFieldStage stage) {
    static void encode(StaffFieldMessage msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeDouble(msg.center.x).writeDouble(msg.center.y).writeDouble(msg.center.z);
        buf.writeFloat(msg.yaw);
        buf.writeVarLong(msg.start);
        buf.writeInt(msg.color);
        buf.writeEnum(msg.stage);
    }

    static StaffFieldMessage decode(FriendlyByteBuf buf) {
        return new StaffFieldMessage(buf.readResourceLocation(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                buf.readFloat(), buf.readVarLong(), buf.readInt(), buf.readEnum(StaffFieldStage.class));
    }

    static void handle(StaffFieldMessage msg, Supplier<NetworkEvent.Context> supplier) {
        var ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StaffFieldEffects.receive(msg)));
        ctx.setPacketHandled(true);
    }
}
