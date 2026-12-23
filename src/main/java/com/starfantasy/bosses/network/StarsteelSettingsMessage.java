package com.starfantasy.bosses.network;

import com.starfantasy.bosses.config.StarsteelSettings;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.network.NetworkEvent;

public record StarsteelSettingsMessage(StarsteelSettings.Snapshot settings) {
    public static void encode(StarsteelSettingsMessage msg, FriendlyByteBuf buf) {
        writeArmor(buf, msg.settings.pieces());
        writeArmor(buf, msg.settings.exostrider());
        writeArmor(buf, msg.settings.threnodian());
        var w = msg.settings.weapon();
        buf.writeDouble(w.damage()); buf.writeDouble(w.speed()); buf.writeDouble(w.reach()); buf.writeVarInt(w.durability());
        buf.writeDouble(w.skillDamageMultiplier()); buf.writeVarInt(w.skillCooldownTicks());
        var lance = msg.settings.lance();
        buf.writeDouble(lance.damage());
        buf.writeDouble(lance.speed());
        buf.writeDouble(lance.reach());
        buf.writeVarInt(lance.durability());
        buf.writeDouble(lance.skillDamageMultiplier());
        buf.writeVarInt(lance.skillCooldownTicks());
        buf.writeDouble(lance.blackHoleRadius());
        var staff = msg.settings.dreamMaker();
        buf.writeDouble(staff.damage());
        buf.writeDouble(staff.speed());
        buf.writeDouble(staff.reach());
        buf.writeVarInt(staff.durability());
        writePolearm(buf, msg.settings.netheriteHalberd());
        writePolearm(buf, msg.settings.netheriteSpear());
        writePolearm(buf, msg.settings.netheriteStaff());
        writePolearm(buf, msg.settings.gravityStaff());
    }

    private static void writePolearm(FriendlyByteBuf buf, StarsteelSettings.Polearm polearm) {
        buf.writeDouble(polearm.damage());
        buf.writeDouble(polearm.speed());
        buf.writeDouble(polearm.reach());
    }

    private static StarsteelSettings.Polearm readPolearm(FriendlyByteBuf buf) {
        return new StarsteelSettings.Polearm(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static void writeArmor(FriendlyByteBuf buf, Map<Type, StarsteelSettings.Armor> pieces) {
        for (Type type : Type.values()) {
            var a = pieces.get(type);
            buf.writeVarInt(a.defense()); buf.writeDouble(a.toughness());
            buf.writeVarInt(a.durability()); buf.writeDouble(a.resistance());
            if (type == Type.CHESTPLATE) {
                buf.writeBoolean(a.revival() != null);
                if (a.revival() == null) continue;
                buf.writeDouble(a.revival().healthFraction());
                buf.writeVarInt(a.revival().invincibilityTicks());
                buf.writeVarInt(a.revival().cooldownTicks());
            } else if (type == Type.BOOTS) {
                buf.writeBoolean(a.boots() != null);
                if (a.boots() == null) continue;
                buf.writeDouble(a.boots().teleportDistance());
                buf.writeVarInt(a.boots().invincibilityTicks());
                buf.writeVarInt(a.boots().cooldownTicks());
            } else if (type == Type.LEGGINGS) {
                buf.writeBoolean(a.leggings() != null);
                if (a.leggings() == null) continue;
                buf.writeBoolean(a.leggings().immuneToAll());
                buf.writeCollection(a.leggings().whitelist(), FriendlyByteBuf::writeUtf);
            } else if (type == Type.HELMET) {
                buf.writeBoolean(a.damageLimit() != null);
                if (a.damageLimit() != null) buf.writeDouble(a.damageLimit());
            }
        }
    }

    private static Map<Type, StarsteelSettings.Armor> readArmor(FriendlyByteBuf buf) {
        var pieces = new EnumMap<Type, StarsteelSettings.Armor>(Type.class);
        for (Type type : Type.values()) {
            pieces.put(type, new StarsteelSettings.Armor(buf.readVarInt(), buf.readDouble(), buf.readVarInt(), buf.readDouble(),
                    type == Type.CHESTPLATE && buf.readBoolean()
                            ? new StarsteelSettings.Revival(buf.readDouble(), buf.readVarInt(), buf.readVarInt()) : null,
                    type == Type.BOOTS && buf.readBoolean()
                            ? new StarsteelSettings.BootSkill(buf.readDouble(), buf.readVarInt(), buf.readVarInt()) : null,
                    type == Type.LEGGINGS && buf.readBoolean()
                            ? new StarsteelSettings.Leggings(buf.readBoolean(), buf.readList(FriendlyByteBuf::readUtf)) : null,
                    type == Type.HELMET && buf.readBoolean() ? buf.readDouble() : null));
        }
        return pieces;
    }

    public static StarsteelSettingsMessage decode(FriendlyByteBuf buf) {
        var pieces = readArmor(buf);
        var exostrider = readArmor(buf);
        var threnodian = readArmor(buf);
        var weapon = new StarsteelSettings.Weapon(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(),
                buf.readDouble(), buf.readVarInt());
        var lance = new StarsteelSettings.Lance(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(),
                buf.readDouble(), buf.readVarInt(), buf.readDouble());
        var staff = new StarsteelSettings.Staff(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
        return new StarsteelSettingsMessage(new StarsteelSettings.Snapshot(pieces, exostrider, threnodian, weapon, lance,
                staff, readPolearm(buf), readPolearm(buf), readPolearm(buf), readPolearm(buf)));
    }

    public static void handle(StarsteelSettingsMessage msg, Supplier<NetworkEvent.Context> supplier) {
        var ctx = supplier.get();
        ctx.enqueueWork(() -> StarsteelSettings.receive(msg.settings));
        ctx.setPacketHandled(true);
    }
}
