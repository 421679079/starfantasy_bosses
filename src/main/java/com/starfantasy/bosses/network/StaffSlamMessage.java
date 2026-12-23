package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.polearm.StaffSlamEffects;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record StaffSlamMessage(ResourceLocation dimension, Vec3 center, float yaw, long start, int color, StaffForm form) {
    static void encode(StaffSlamMessage msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeDouble(msg.center.x).writeDouble(msg.center.y).writeDouble(msg.center.z);
        buf.writeFloat(msg.yaw);
        buf.writeVarLong(msg.start);
        buf.writeInt(msg.color);
        buf.writeEnum(msg.form);
    }

    static StaffSlamMessage decode(FriendlyByteBuf buf) {
        return new StaffSlamMessage(buf.readResourceLocation(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                buf.readFloat(), buf.readVarLong(), buf.readInt(), buf.readEnum(StaffForm.class));
    }

    static void handle(StaffSlamMessage msg, Supplier<NetworkEvent.Context> supplier) {
        var ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StaffSlamEffects.receive(msg)));
        ctx.setPacketHandled(true);
    }
}
