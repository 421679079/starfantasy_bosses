package com.starfantasy.bosses.network;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.polearm.PolearmClientInput;
import com.starfantasy.bosses.combat.polearm.FlurryTiming;
import com.starfantasy.bosses.combat.polearm.PolearmCombat;
import com.starfantasy.bosses.combat.polearm.PolearmPlunge;
import com.starfantasy.bosses.combat.polearm.SpearDash;
import com.starfantasy.bosses.combat.polearm.StaffDash;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import com.starfantasy.bosses.combat.polearm.SpearSweep;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.combat.polearm.StaffView;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class PolearmNetwork {
    public enum Button { PRESS, RELEASE, JUMP, UPPERCUT_PRESS, BACK_DOWN, BACK_UP, DASH_PRESS, SPEAR_PLUNGE_PRESS, STAFF_DASH_PRESS }

    public record Input(Button button, int slot, StaffView view) {
        public Input(Button button, int slot) { this(button, slot, null); }

        public static void encode(Input packet, FriendlyByteBuf buf) {
            buf.writeEnum(packet.button);
            buf.writeByte(packet.slot);
            if (packet.button == Button.PRESS || packet.button == Button.UPPERCUT_PRESS) buf.writeNullable(packet.view, StaffView::write);
        }
        public static Input decode(FriendlyByteBuf buf) {
            Button button = buf.readEnum(Button.class);
            return new Input(button, buf.readByte(), button == Button.PRESS || button == Button.UPPERCUT_PRESS ? buf.readNullable(StaffView::read) : null);
        }
        public static void handle(Input packet, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                if (packet.button == Button.RELEASE) {
                    PolearmCombat.input(player, false);
                    return;
                }
                if (player.isSpectator() || !player.isAlive() || player.getInventory().selected != packet.slot
                        || !PolearmItems.hasMoveset(player.getMainHandItem())) return;
                switch (packet.button) {
                    case PRESS, UPPERCUT_PRESS -> PolearmCombat.press(player, packet.button == Button.UPPERCUT_PRESS, packet.view);
                    case STAFF_DASH_PRESS -> PolearmCombat.staffDash(player, player.level().getGameTime());
                    case DASH_PRESS -> PolearmCombat.dash(player, player.level().getGameTime());
                    case SPEAR_PLUNGE_PRESS -> PolearmCombat.spearPlunge(player, player.level().getGameTime());
                    case BACK_DOWN, BACK_UP -> PolearmCombat.backward(player, packet.button == Button.BACK_DOWN);
                    case JUMP -> PolearmCombat.jump(player);
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record ShotAim(long start, int index, StaffView view) {
        public static void encode(ShotAim packet, FriendlyByteBuf buf) {
            buf.writeVarLong(packet.start);
            buf.writeByte(packet.index);
            StaffView.write(buf, packet.view);
        }
        public static ShotAim decode(FriendlyByteBuf buf) {
            return new ShotAim(buf.readVarLong(), buf.readUnsignedByte(), StaffView.read(buf));
        }
        public static void handle(ShotAim packet, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            var player = context.getSender();
            if (player != null) context.enqueueWork(() -> PolearmCombat.updateShotAim(player, packet.start, packet.index, packet.view));
            context.setPacketHandled(true);
        }
    }

    public record RainField(Vec3 center, int color, long firstLoop, StaffForm form) {
        static void write(FriendlyByteBuf buf, RainField field) {
            buf.writeDouble(field.center.x);
            buf.writeDouble(field.center.y);
            buf.writeDouble(field.center.z);
            buf.writeInt(field.color);
            buf.writeVarLong(field.firstLoop);
            buf.writeEnum(field.form);
        }
        static RainField read(FriendlyByteBuf buf) {
            return new RainField(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    buf.readInt(), buf.readVarLong(), buf.readEnum(StaffForm.class));
        }
    }

    public record Motion(UUID player, ResourceLocation dimension, String comboId, long start, int windup, int duration,
                         FlurryTiming flurry, float facing, int recoveryTicks, int weaponUseTicks, RainField rain, boolean groundStart) {
        public Motion(UUID player, ResourceLocation dimension, String comboId, long start, int windup, int duration,
                      FlurryTiming flurry, float facing, int recoveryTicks, int weaponUseTicks, RainField rain) {
            this(player, dimension, comboId, start, windup, duration, flurry, facing, recoveryTicks, weaponUseTicks, rain, false);
        }
        private static boolean showsRain(String id) { return id.equals("staff_combo_b_loop") || id.equals("staff_combo_b_end"); }
        public Motion(UUID player, ResourceLocation dimension, String comboId, long start, int windup, int duration, FlurryTiming flurry) {
            this(player, dimension, comboId, start, windup, duration, flurry, 0, 0, 0, null);
        }
        public static void encode(Motion packet, FriendlyByteBuf buf) {
            buf.writeUUID(packet.player);
            buf.writeResourceLocation(packet.dimension);
            buf.writeUtf(packet.comboId, 48);
            buf.writeVarLong(packet.start);
            buf.writeVarInt(packet.windup);
            buf.writeVarInt(packet.duration);
            buf.writeVarInt(packet.weaponUseTicks);
            if (SpearDash.motion(packet.comboId)) buf.writeFloat(packet.facing);
            if (StaffDash.MOTION.equals(packet.comboId)) buf.writeFloat(packet.facing).writeBoolean(packet.groundStart);
            if (PolearmPlunge.isLanding(packet.comboId)) buf.writeVarInt(packet.recoveryTicks);
            if (showsRain(packet.comboId)) buf.writeNullable(packet.rain, RainField::write);
            buf.writeNullable(packet.flurry, (out, timing) -> {
                out.writeDouble(timing.start());
                out.writeDouble(timing.scale());
            });
        }
        public static Motion decode(FriendlyByteBuf buf) {
            UUID player = buf.readUUID();
            ResourceLocation dimension = buf.readResourceLocation();
            String id = buf.readUtf(48);
            long start = buf.readVarLong();
            int windup = buf.readVarInt(), duration = buf.readVarInt();
            int weaponUseTicks = buf.readVarInt();
            boolean staffDash = StaffDash.MOTION.equals(id);
            float facing = SpearDash.motion(id) || staffDash ? buf.readFloat() : 0;
            boolean groundStart = staffDash && buf.readBoolean();
            int recovery = PolearmPlunge.isLanding(id) ? buf.readVarInt() : 0;
            RainField rain = showsRain(id) ? buf.readNullable(RainField::read) : null;
            return new Motion(player, dimension, id, start, windup, duration,
                    buf.readNullable(in -> new FlurryTiming(in.readDouble(), in.readDouble())), facing, recovery, weaponUseTicks, rain, groundStart);
        }
        public static void handle(Motion packet, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PolearmClientInput.receive(packet)));
            context.setPacketHandled(true);
        }
    }

    private record Playback(Motion motion, ItemStack weapon, int slot) {}

    public record SweepLift(long start) {
        public static void encode(SweepLift packet, FriendlyByteBuf buf) { buf.writeVarLong(packet.start); }
        public static SweepLift decode(FriendlyByteBuf buf) { return new SweepLift(buf.readVarLong()); }
        public static void handle(SweepLift packet, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PolearmClientInput.confirmSweepLift(packet.start)));
            context.setPacketHandled(true);
        }
    }

    public static void confirmSweepLift(ServerPlayer actor, long start) {
        if (!(actor instanceof net.minecraftforge.common.util.FakePlayer))
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> actor), new SweepLift(start));
    }
    private static final Map<ServerPlayer, Playback> motions = new WeakHashMap<>();
    private PolearmNetwork() {}

    public static void play(ServerPlayer actor, String comboId, long start, int windup, int duration) {
        play(actor, comboId, start, windup, duration, null, 0, null);
    }

    public static void play(ServerPlayer actor, String comboId, long start, int windup, int duration, FlurryTiming flurry, int weaponUseTicks, RainField rain) {
        int recovery = 0;
        var flight = StaffDash.MOTION.equals(comboId) ? StaffDash.get(actor) : null;
        var packet = new Motion(actor.getUUID(), actor.level().dimension().location(), comboId, start, windup, duration,
                flurry, flight == null ? actor.getYRot() : flight.yaw, recovery, weaponUseTicks, rain, flight != null && flight.grounded);
        motions.put(actor, new Playback(packet, actor.getMainHandItem(), actor.getInventory().selected));
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor), packet);
    }

    public static void stop(ServerPlayer actor) {
        if (motions.remove(actor) == null) return;
        var packet = new Motion(actor.getUUID(), actor.level().dimension().location(), "", actor.level().getGameTime(), 0, 0, null);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor), packet);
    }

    public static void tickRecovery(ServerPlayer actor, long now) {
        Playback playing = motions.get(actor);
        if (playing == null) return;
        if (now >= playing.motion.start + playing.motion.duration) motions.remove(actor);
        else if (actor.isUsingItem() || !PolearmCombat.canUseWeapon(actor, playing.weapon, playing.slot)
                || actor.onGround() && SpearSweep.activeTicks(playing.motion.comboId) > 0) stop(actor);
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer actor) || !(event.getEntity() instanceof ServerPlayer watcher)) return;
        Playback playing = motions.get(actor);
        if (playing == null) return;
        Motion packet = playing.motion;
        if (packet.dimension.equals(actor.level().dimension().location())
                && actor.level().getGameTime() < packet.start + packet.duration)
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> watcher), packet);
    }
}
