package com.starfantasy.bosses.outworld.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.sky.StarFantasySkyMode;
import com.starfantasy.library.sky.client.StarFantasySkySettings;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class OutWorldSkyClientCommands {
    private OutWorldSkyClientCommands() {
    }

    @SubscribeEvent
    public static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("outworld")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("sky")
                        .then(Commands.argument("mode", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        StarFantasySkyMode.ids(), builder))
                                .executes(context -> setMode(StringArgumentType.getString(context, "mode"))))));
    }

    private static int setMode(String id) {
        StarFantasySkyMode mode = StarFantasySkyMode.byId(id);
        if (mode == null) {
            return 0;
        }

        StarFantasySkySettings.setModeAndClearTemporary(mode);
        return 1;
    }
}
