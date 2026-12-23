package com.starfantasy.bosses.network;

import com.starfantasy.bosses.item.WeaponGuard;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record WeaponGuardInputMessage(Action action, int slot) {
    public enum Action { PRESS, PRESS_WHILE_MOVING, RELEASE, MOVE, ATTACK }
    public static void encode(WeaponGuardInputMessage message, FriendlyByteBuf buf) {
        buf.writeEnum(message.action);
        buf.writeByte(message.slot);
    }
    public static WeaponGuardInputMessage decode(FriendlyByteBuf buf) {
        return new WeaponGuardInputMessage(buf.readEnum(Action.class), buf.readByte());
    }
    public static void handle(WeaponGuardInputMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> {
            var sender = context.getSender();
            if (sender == null) return;
            switch (message.action) {
                case PRESS, RELEASE -> WeaponGuard.input(sender, message.action == Action.PRESS, message.slot);
                case PRESS_WHILE_MOVING -> WeaponGuard.press(sender, message.slot, true);
                case MOVE -> WeaponGuard.onMoving(sender);
                case ATTACK -> WeaponGuard.onAttack(sender);
            }
        });
        context.setPacketHandled(true);
    }
}
