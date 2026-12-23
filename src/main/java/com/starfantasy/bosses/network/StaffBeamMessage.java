package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.polearm.StaffBeamEffects;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record StaffBeamMessage(ResourceLocation dimension, int casterId, Vec3 origin, Vec3 end, long start,
                               Kind kind, int color, StaffForm form) {
    public enum Kind { SINGLE, SUSTAINED, SWEEP }

    public boolean sustained() { return kind != Kind.SINGLE; }

    static void encode(StaffBeamMessage msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeVarInt(msg.casterId);
        write(buf, msg.origin);
        write(buf, msg.end);
        buf.writeLong(msg.start);
        buf.writeEnum(msg.kind);
        buf.writeInt(msg.color);
        buf.writeEnum(msg.form);
    }

    private static void write(FriendlyByteBuf buf, Vec3 p) { buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z); }
    private static Vec3 read(FriendlyByteBuf buf) { return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()); }

    static StaffBeamMessage decode(FriendlyByteBuf buf) {
        return new StaffBeamMessage(buf.readResourceLocation(), buf.readVarInt(), read(buf), read(buf),
                buf.readLong(), buf.readEnum(Kind.class), buf.readInt(), buf.readEnum(StaffForm.class));
    }

    static void handle(StaffBeamMessage msg, Supplier<NetworkEvent.Context> supplier) {
        var network = supplier.get();
        network.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StaffBeamEffects.receive(msg)));
        network.setPacketHandled(true);
    }
}
