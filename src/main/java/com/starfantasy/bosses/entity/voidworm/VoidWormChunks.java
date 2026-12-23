package com.starfantasy.bosses.entity.voidworm;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

final class VoidWormChunks {
    private static final TicketType<UUID> TICKET = TicketType.create("void_worm", Comparator.<UUID>naturalOrder(), 40);
    private static final TicketType<UUID> HEAD_TICKET = TicketType.create("void_worm_head", Comparator.<UUID>naturalOrder(), 40);
    private static final TicketType<UUID> WHITE_HOLE_TICKET = TicketType.create("void_worm_white_hole", Comparator.<UUID>naturalOrder(), 40);
    private static final int WHITE_HOLE_TICKET_RADIUS = (int)Math.ceil(VoidWormWhiteHoleTrajectory.maximumTravelDistance()/16)+2;
    private final Set<ChunkPos> held = new HashSet<>();
    private ChunkPos headChunk;
    private ChunkPos whiteHoleChunk;
    void whiteHole(ServerLevel level, UUID owner, ChunkPos anchor) {
        if(whiteHoleChunk!=null&&!whiteHoleChunk.equals(anchor))clearWhiteHole(level,owner);
        level.getChunkSource().addRegionTicket(WHITE_HOLE_TICKET,anchor,WHITE_HOLE_TICKET_RADIUS,owner);
        whiteHoleChunk=anchor;
    }
    void clearWhiteHole(ServerLevel level, UUID owner) {
        if(whiteHoleChunk!=null)level.getChunkSource().removeRegionTicket(WHITE_HOLE_TICKET,whiteHoleChunk,WHITE_HOLE_TICKET_RADIUS,owner);
        whiteHoleChunk=null;
    }
    void update(ServerLevel level, UUID owner, Set<ChunkPos> requested, ChunkPos head) {
        level.getChunkSource().addRegionTicket(HEAD_TICKET,head,4,owner);
        if(headChunk!=null&&!headChunk.equals(head))level.getChunkSource().removeRegionTicket(HEAD_TICKET,headChunk,4,owner);
        headChunk=head;
        update(level,owner,requested);
    }
    void update(ServerLevel level, UUID owner, Set<ChunkPos> requested) {
        for (ChunkPos old : held) if (!requested.contains(old)) level.getChunkSource().removeRegionTicket(TICKET, old, 2, owner);
        held.clear();
        requested.stream().limit(64).forEach(pos -> {
            level.getChunkSource().addRegionTicket(TICKET, pos, 2, owner);
            held.add(pos);
        });
    }
    void dormant(ServerLevel level, UUID owner, ChunkPos portal) {
        clearWhiteHole(level,owner);
        if(headChunk!=null)level.getChunkSource().removeRegionTicket(HEAD_TICKET,headChunk,4,owner);
        headChunk=null;
        update(level,owner,Set.of(portal));
    }
    void clear(ServerLevel level, UUID owner) {
        clearWhiteHole(level,owner);
        if(headChunk!=null)level.getChunkSource().removeRegionTicket(HEAD_TICKET,headChunk,4,owner);
        headChunk=null;
        for (ChunkPos pos : held) level.getChunkSource().removeRegionTicket(TICKET, pos, 2, owner);
        held.clear();
    }
}
