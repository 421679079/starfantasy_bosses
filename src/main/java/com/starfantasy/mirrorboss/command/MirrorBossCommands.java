package com.starfantasy.mirrorboss.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.core.Direction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossCommands {
    private MirrorBossCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mirrorboss")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("test")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> spawn(context.getSource(),
                                        EntityArgument.getPlayer(context, "player"),
                                        true,
                                        1))
                                .then(Commands.argument("phase", IntegerArgumentType.integer(1, 3))
                                        .executes(context -> spawn(context.getSource(),
                                                EntityArgument.getPlayer(context, "player"),
                                                true,
                                                IntegerArgumentType.getInteger(context, "phase")))))));
    }

    private static int spawn(CommandSourceStack source, ServerPlayer target, boolean testSkillSelectionOrder,
                             int testPhase) {
        ServerLevel level = source.getLevel();
        Vec3 position = source.getPosition();
        Direction facing = Direction.fromYRot(source.getRotation().y);
        float yaw = facing.toYRot();

        MirrorBossEntity boss = MirrorBossEntityRegistry.MIRROR_BOSS.get().create(level);
        if (boss == null) {
            return 0;
        }

        boss.moveTo(position.x, position.y, position.z, yaw, 0.0F);
        level.addFreshEntity(boss);
        boss.copyAppearanceFrom(target);
        boss.faceMirrorYaw(yaw, "test_command");
        if (testSkillSelectionOrder) {
            boss.enableMirrorTestSkillSelectionOrder();
            boss.configureMirrorTestPhase(testPhase);
        }
        boss.kickstartMirrorOrbit();
        if (MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} spawned for target={} at commandPos={} level={} testSkillSelectionOrder={} testPhase={}.",
                    boss.getUUID(), target.getGameProfile().getName(), position, level.dimension().location(),
                    testSkillSelectionOrder, testSkillSelectionOrder ? testPhase : 1);
        }

        return 1;
    }

}
