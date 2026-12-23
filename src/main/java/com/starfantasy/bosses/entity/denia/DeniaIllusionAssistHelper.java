package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class DeniaIllusionAssistHelper {
    public static final Settings COMBO_1_SETTINGS = new Settings(
            6.0D,
            40.0D,
            42,
            15.0F
    );

    private static final double PHASE_2_WARNING_WIDTH = 10.0D;
    private static final double PHASE_2_DIAGONAL_LENGTH = 57.0D;
    private static final double PHASE_2_CROSS_LENGTH = DeniaEntity.ARENA_SIZE;
    private static final double PHASE_3_WARNING_WIDTH = 10.0D;
    private static final double PHASE_3_LASER_LENGTH = DeniaEntity.ARENA_SIZE;
    private static final int PHASE_3_DIVISION_POINT_COUNT = 4;
    private static final int PHASE_3_POINT_GAP = 2;
    private static final double ARENA_EDGE_DISTANCE = DeniaEntity.ARENA_HALF_SIZE - 0.5D;
    private static final double CORNER_DISTANCE = DeniaEntity.ARENA_HALF_SIZE - 1.0D;

    private DeniaIllusionAssistHelper() {
    }

    public static void spawnForPhase(DeniaEntity owner, Vec3 arenaHome, int combatPhase, Settings settings) {
        if (!(owner.level() instanceof ServerLevel level) || owner.isRemoved() || !owner.isAlive()
                || arenaHome == null || settings == null || combatPhase < 2) {
            return;
        }

        level.playSound(null, arenaHome.x, arenaHome.y, arenaHome.z,
                StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get(),
                SoundSource.HOSTILE, 1.0F, 1.0F);
        if (combatPhase >= 3) {
            spawnPhase3Pattern(level, owner, arenaHome, settings);
        } else {
            spawnPhase2Pattern(level, owner, arenaHome, settings);
        }
    }

    private static void spawnPhase2Pattern(
            ServerLevel level, DeniaEntity owner, Vec3 arenaHome, Settings settings) {
        if (owner.getRandom().nextBoolean()) {
            spawnPhase2DiagonalPattern(level, owner, arenaHome, settings);
        } else {
            spawnPhase2CrossPattern(level, owner, arenaHome, settings);
        }
    }

    private static void spawnPhase2DiagonalPattern(
            ServerLevel level, DeniaEntity owner, Vec3 arenaHome, Settings settings) {
        double x = owner.getRandom().nextBoolean() ? CORNER_DISTANCE : -CORNER_DISTANCE;
        double z = owner.getRandom().nextBoolean() ? CORNER_DISTANCE : -CORNER_DISTANCE;
        boolean adjacentAlongX = owner.getRandom().nextBoolean();
        Vec3 firstStart = arenaHome.add(x, 0.0D, z);
        Vec3 secondStart = arenaHome.add(adjacentAlongX ? -x : x, 0.0D, adjacentAlongX ? z : -z);

        spawnArenaLaser(level, owner, arenaHome, firstStart, arenaHome,
                PHASE_2_WARNING_WIDTH, PHASE_2_DIAGONAL_LENGTH, settings, true);
        spawnArenaLaser(level, owner, arenaHome, secondStart, arenaHome,
                PHASE_2_WARNING_WIDTH, PHASE_2_DIAGONAL_LENGTH, settings, false);
    }

    private static void spawnPhase2CrossPattern(
            ServerLevel level, DeniaEntity owner, Vec3 arenaHome, Settings settings) {
        ArenaEdge firstEdge = ArenaEdge.random(owner);
        ArenaEdge secondEdge = firstEdge.adjacent(owner.getRandom().nextBoolean());
        spawnArenaLaserFromEdge(level, owner, arenaHome, firstEdge, 0.0D,
                PHASE_2_WARNING_WIDTH, PHASE_2_CROSS_LENGTH, settings, true);
        spawnArenaLaserFromEdge(level, owner, arenaHome, secondEdge, 0.0D,
                PHASE_2_WARNING_WIDTH, PHASE_2_CROSS_LENGTH, settings, false);
    }

    private static void spawnPhase3Pattern(
            ServerLevel level, DeniaEntity owner, Vec3 arenaHome, Settings settings) {
        ArenaEdge firstEdge = ArenaEdge.random(owner);
        ArenaEdge secondEdge = firstEdge.adjacent(owner.getRandom().nextBoolean());
        boolean playHitSound = true;
        for (ArenaEdge edge : new ArenaEdge[]{firstEdge, secondEdge}) {
            int firstPoint = owner.getRandom().nextInt(PHASE_3_DIVISION_POINT_COUNT);
            int secondPoint = pairedPhase3Point(owner, firstPoint);
            spawnArenaLaserFromEdge(level, owner, arenaHome, edge, phase3PointOffset(firstPoint),
                    PHASE_3_WARNING_WIDTH, PHASE_3_LASER_LENGTH, settings, playHitSound);
            playHitSound = false;
            spawnArenaLaserFromEdge(level, owner, arenaHome, edge, phase3PointOffset(secondPoint),
                    PHASE_3_WARNING_WIDTH, PHASE_3_LASER_LENGTH, settings, false);
        }
    }

    private static int pairedPhase3Point(DeniaEntity owner, int firstPoint) {
        boolean canSubtract = firstPoint - PHASE_3_POINT_GAP >= 0;
        boolean canAdd = firstPoint + PHASE_3_POINT_GAP < PHASE_3_DIVISION_POINT_COUNT;
        if (canSubtract && canAdd) {
            return owner.getRandom().nextBoolean()
                    ? firstPoint - PHASE_3_POINT_GAP
                    : firstPoint + PHASE_3_POINT_GAP;
        }
        return canSubtract ? firstPoint - PHASE_3_POINT_GAP : firstPoint + PHASE_3_POINT_GAP;
    }

    private static double phase3PointOffset(int pointIndex) {
        double laneWidth = DeniaEntity.ARENA_SIZE / PHASE_3_DIVISION_POINT_COUNT;
        return -DeniaEntity.ARENA_HALF_SIZE + laneWidth * (pointIndex + 0.5D);
    }

    private static void spawnArenaLaserFromEdge(
            ServerLevel level, DeniaEntity owner, Vec3 arenaHome, ArenaEdge edge, double edgeOffset,
            double width, double length, Settings settings, boolean playHitSound) {
        Vec3 start = arenaHome.add(edge.startOffset(edgeOffset));
        Vec3 end = start.add(edge.inward().scale(length));
        spawnArenaLaser(level, owner, arenaHome, start, end, width, length, settings, playHitSound);
    }

    private static void spawnArenaLaser(
            ServerLevel level, DeniaEntity owner, Vec3 arenaHome, Vec3 desiredStart, Vec3 desiredEnd,
            double width, double length, Settings settings, boolean playHitSound) {
        Vec3 forward = new Vec3(
                desiredEnd.x - desiredStart.x,
                0.0D,
                desiredEnd.z - desiredStart.z);
        DeniaIllusionEntity.spawn(level, owner, desiredStart, arenaHome, forward,
                settings.warningTicks(), width, length, settings.damage(), playHitSound);
    }

    private enum ArenaEdge {
        NORTH {
            @Override
            Vec3 startOffset(double alongEdge) {
                return new Vec3(alongEdge, 0.0D, -ARENA_EDGE_DISTANCE);
            }

            @Override
            Vec3 inward() {
                return new Vec3(0.0D, 0.0D, 1.0D);
            }
        },
        EAST {
            @Override
            Vec3 startOffset(double alongEdge) {
                return new Vec3(ARENA_EDGE_DISTANCE, 0.0D, alongEdge);
            }

            @Override
            Vec3 inward() {
                return new Vec3(-1.0D, 0.0D, 0.0D);
            }
        },
        SOUTH {
            @Override
            Vec3 startOffset(double alongEdge) {
                return new Vec3(alongEdge, 0.0D, ARENA_EDGE_DISTANCE);
            }

            @Override
            Vec3 inward() {
                return new Vec3(0.0D, 0.0D, -1.0D);
            }
        },
        WEST {
            @Override
            Vec3 startOffset(double alongEdge) {
                return new Vec3(-ARENA_EDGE_DISTANCE, 0.0D, alongEdge);
            }

            @Override
            Vec3 inward() {
                return new Vec3(1.0D, 0.0D, 0.0D);
            }
        };

        private static final ArenaEdge[] VALUES = values();

        abstract Vec3 startOffset(double alongEdge);

        abstract Vec3 inward();

        static ArenaEdge random(DeniaEntity owner) {
            return VALUES[owner.getRandom().nextInt(VALUES.length)];
        }

        ArenaEdge adjacent(boolean clockwise) {
            int offset = clockwise ? 1 : VALUES.length - 1;
            return VALUES[(this.ordinal() + offset) % VALUES.length];
        }
    }

    public record Settings(double warningWidth, double warningLength, int warningTicks, float damage) {
    }
}
