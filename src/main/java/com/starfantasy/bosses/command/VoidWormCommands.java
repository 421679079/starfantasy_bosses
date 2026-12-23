package com.starfantasy.bosses.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.VoidWormConfig;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import java.util.Comparator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class VoidWormCommands {
    @SubscribeEvent public static void register(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("voidworm").requires(source->source.hasPermission(2))
                .then(Commands.literal("phase").then(Commands.argument("phase",IntegerArgumentType.integer(1,4))
                        .executes(context->setPhase(context.getSource(),IntegerArgumentType.getInteger(context,"phase")))))
                .then(Commands.literal("cinematic").then(Commands.argument("stage",IntegerArgumentType.integer(1,4))
                        .executes(context->setCinematic(context.getSource(),IntegerArgumentType.getInteger(context,"stage")))))
                .then(Commands.literal("finale").executes(context->startFinale(context.getSource(),null))
                        .then(Commands.argument("denia",BoolArgumentType.bool())
                                .executes(context->startFinale(context.getSource(),BoolArgumentType.getBool(context,"denia"))))));
    }
    private static VoidWormEntity nearest(CommandSourceStack source){
        var pos=source.getPosition();
        return source.getLevel().getEntitiesOfClass(VoidWormEntity.class,new AABB(pos,pos).inflate(256),
                worm->worm.isHead()&&worm.isAlive()&&!worm.isDying()&&worm.distanceToSqr(pos)<=256*256)
                .stream().min(Comparator.comparingDouble(worm->worm.distanceToSqr(pos))).orElse(null);
    }
    private static int setCinematic(CommandSourceStack source,int stage){
        if(cinematicsDisabled(source))return 0;
        var boss=nearest(source);
        if(boss==null||!boss.setFinalCinematicForTesting(stage)) {
            source.sendFailure(Component.translatable("command.starfantasy_bosses.voidworm.phase.not_found"));return 0;
        }
        source.sendSuccess(()->Component.translatable("command.starfantasy_bosses.voidworm.cinematic.set",stage),true);
        return 1;
    }
    private static int startFinale(CommandSourceStack source,Boolean denia){
        if(cinematicsDisabled(source))return 0;
        var boss=nearest(source);
        if(boss==null){source.sendFailure(Component.translatable("command.starfantasy_bosses.voidworm.phase.not_found"));return 0;}
        if(!boss.isHopeRewardStage()){
            source.sendFailure(Component.translatable("command.starfantasy_bosses.voidworm.finale.stage_required"));return 0;
        }
        if(!boss.startHopeFinaleForTesting(source.getPlayer(),denia)){
            source.sendFailure(Component.translatable("command.starfantasy_bosses.voidworm.finale.unavailable"));return 0;
        }
        source.sendSuccess(()->Component.translatable(boss.isDeniaSupportEnabled()
                ?"command.starfantasy_bosses.voidworm.finale.denia":"command.starfantasy_bosses.voidworm.finale.solo"),true);
        return 1;
    }
    private static int setPhase(CommandSourceStack source,int phase){
        if(phase==4&&cinematicsDisabled(source))return 0;
        var boss=nearest(source);
        if(boss==null||!boss.setCombatPhaseForTesting(phase)){
            source.sendFailure(Component.translatable("command.starfantasy_bosses.voidworm.phase.not_found"));return 0;
        }
        source.sendSuccess(()->phase==4
                ?Component.translatable("command.starfantasy_bosses.voidworm.phase.rewind",boss.getDisplayName(),(int)boss.getHealth(),(int)boss.getMaxHealth())
                :Component.translatable("command.starfantasy_bosses.voidworm.phase.set",phase,(int)boss.getHealth(),(int)boss.getMaxHealth()),true);
        return 1;
    }
    private static boolean cinematicsDisabled(CommandSourceStack source) {
        if(VoidWormConfig.includeCinematicStages())return false;
        source.sendFailure(Component.translatable("command.starfantasy_bosses.voidworm.cinematic.disabled"));return true;
    }
    private VoidWormCommands(){}
}
