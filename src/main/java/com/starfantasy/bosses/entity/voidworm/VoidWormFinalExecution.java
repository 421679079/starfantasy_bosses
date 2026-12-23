package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.VoidWormExecutionMessage;
import com.starfantasy.bosses.network.BossSubtitleMessage;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import com.starfantasy.library.network.ScreenShakeMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.TimeStopOptions;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public final class VoidWormFinalExecution {
    public static final int OPEN=24, CHARGE=100, HOLD=80, FLIGHT=20;
    public static final int PROTECTION_PROMPT=OPEN+20;
    public static final int CHARGED=OPEN+CHARGE, THROW=CHARGED+HOLD, IMPACT=THROW+FLIGHT;
    public static final int CRACK_EXPAND=40, CRACK_HOLD=20, BURST=IMPACT+CRACK_EXPAND+CRACK_HOLD;
    public static final int FLASH=40, SHATTER=BURST+FLASH, END=SHATTER+30;
    public static final int SECOND_OPEN=END+100, REVERSE_START=SECOND_OPEN+OPEN;
    public static final int REVERSE_CLEAVE=REVERSE_START+15, REVERSE_FLIGHT=REVERSE_START+75;
    public static final int REVERSE_CLOSE=REVERSE_START+90, SECOND_CHARGED=REVERSE_START+100;
    public static final int SECOND_THROW=SECOND_CHARGED+HOLD, SECOND_IMPACT=SECOND_THROW+FLIGHT;
    public static final int IMPACT_SOUND=IMPACT-10, SECOND_IMPACT_SOUND=SECOND_IMPACT-10;
    public static final int STAGE_THREE=SECOND_IMPACT+30;
    public static final TimeStopOptions REWIND_OPTIONS=new TimeStopOptions(15,75,10,.3136F);
    public static final int PURPLE=0x8C30D9, GATHER_PURPLE=0x4D167E;
    public static final float RADIUS=20, GROUND_RADIUS=0;
    private final VoidWormEntity head;
    private final ServerLevel level;
    private final UUID id=UUID.randomUUID();
    private final UUID chromaticId=UUID.randomUUID();
    private final UUID impactId=UUID.randomUUID();
    private final UUID rewindId=UUID.randomUUID();
    private final Set<UUID> recipients=new HashSet<>();
    private final Set<UUID> rewindRecipients=new HashSet<>();
    private final java.util.Map<ServerPlayer,Integer> subtitleRecipients=new java.util.HashMap<>();
    private record Dialogue(int start,int hold,String key){}
    private static final Dialogue[] DIALOGUE={
            new Dialogue(OPEN,100,"stars"),new Dialogue(END+40,70,"potential"),
            new Dialogue(REVERSE_START,100,"destruction"),new Dialogue(SECOND_CHARGED,80,"fate")};
    private final VoidWormEffectEntity aleph;
    private final VoidWormExecutionEntity orb;
    private final Vec3 clock,clockNormal;
    private boolean impacted,burst,executed,rewound,secondImpacted,finished;
    private boolean firstRoared,firstThrown,secondRoared,secondThrown;
    private boolean firstImpactSound,secondImpactSound,firstChargePrompt;
    private int lastSecond=-1;

    VoidWormFinalExecution(VoidWormEntity head,Vec3 base,Vec3 forward,Vec3 raisedHead,Vec3 raisedAim) {
        this.head=head;level=(ServerLevel)head.level();head.startFinalExecution();
        clock=raisedHead.add(raisedAim.scale(10));clockNormal=forward;
        aleph=StarFantasyBossEntityRegistry.ALEPH1.get().create(level);
        Vec3 behind=VoidWormPlacement.ground(level,base.subtract(forward.scale(40))).add(0,60,0);
        aleph.initialize(head,behind,forward);aleph.setPersistentAleph(true);level.addFreshEntity(aleph);
        VoidWormSounds.playInDimension(aleph,SoundEvents.END_PORTAL_SPAWN);
        orb=new VoidWormExecutionEntity(level,head,raisedHead,raisedAim,
                VoidWormPlacement.ground(level,base.add(forward.scale(30))));
        level.addFreshEntity(orb);
    }
    public VoidWormExecutionEntity orb(){return orb;}
    public VoidWormEffectEntity aleph(){return aleph;}
    public boolean finished(){return finished;}
    public boolean executed(){return executed;}
    public static int countdown(float age) {
        if(age>=SECOND_CHARGED&&age<SECOND_IMPACT)return (int)Math.ceil((SECOND_IMPACT-age)/20F);
        return age>=CHARGED&&age<IMPACT?(int)Math.ceil((IMPACT-age)/20F):0;
    }
    public static int animation(float age) {
        if(age<0)return 0;
        int opening=age>=SECOND_OPEN?SECOND_OPEN:0,throwing=age>=SECOND_OPEN?SECOND_THROW:THROW;
        return age<opening+OPEN?1:age<throwing?5:age<throwing+VoidWormFinalAttackEntity.CLOSE_TICKS?3:0;
    }
    public static float pose(float age) {
        if(age>=SECOND_OPEN)return age<SECOND_THROW?Mth.clamp((age-SECOND_OPEN)/OPEN,0,1)
                :1-Mth.clamp((age-SECOND_THROW)/VoidWormFinalAttackEntity.CLOSE_TICKS,0,1);
        return age<THROW?Mth.clamp(age/OPEN,0,1)
                :1-Mth.clamp((age-THROW)/VoidWormFinalAttackEntity.CLOSE_TICKS,0,1);
    }
    public static float sphereAge(float age) {
        if(age<SHATTER)return age;
        if(age<REVERSE_CLEAVE||age>=STAGE_THREE)return -1;
        if(age<REVERSE_FLIGHT)return Mth.lerp((age-REVERSE_CLEAVE)/(REVERSE_FLIGHT-REVERSE_CLEAVE),(float)SHATTER,(float)IMPACT);
        if(age<REVERSE_CLOSE)return IMPACT-(age-REVERSE_FLIGHT)*FLIGHT/(REVERSE_CLOSE-REVERSE_FLIGHT);
        if(age<SECOND_CHARGED)return THROW;
        return CHARGED+age-SECOND_CHARGED;
    }
    public static float sphereRadius(float age) {
        float replay=sphereAge(age);
        if(replay<0)return 0;
        if(replay<IMPACT)return RADIUS*Mth.clamp((replay-OPEN)/CHARGE,0,1);
        return Mth.lerp(Mth.clamp((replay-IMPACT)/(BURST-IMPACT),0,1),RADIUS,GROUND_RADIUS);
    }
    public static float rewindClockAge(float age) {
        if(age<REVERSE_START||age>=SECOND_CHARGED)return -1;
        return age<REVERSE_CLOSE?VoidWormFinalSkill.REWIND_START+(age-REVERSE_START)*VoidWormFinalSkill.REWIND/(REVERSE_CLOSE-REVERSE_START)
                :VoidWormFinalSkill.REWIND_END+age-REVERSE_CLOSE;
    }
    public static float cleaveAge(float age) {
        if(age>=IMPACT&&age<END)return age-IMPACT;
        if(age>=REVERSE_CLEAVE&&age<REVERSE_FLIGHT)return sphereAge(age)-IMPACT;
        if(age>=SECOND_IMPACT&&age<STAGE_THREE)return age-SECOND_IMPACT;
        return -1;
    }
    void tick() {
        if(finished)return;
        int age=(int)head.finalCinematicAge(0);
        if(age>=PROTECTION_PROMPT&&!firstChargePrompt){firstChargePrompt=true;promptProtection();}
        subtitles(age);
        if((age>=OPEN&&age<THROW&&(age-OPEN)%40==0)
                ||(age>=SECOND_CHARGED&&age<SECOND_THROW&&(age-SECOND_CHARGED)%40==0))for(var player:level.players())
            player.playNotifySound(StarFantasyBossSoundRegistry.BURST_LOOP.get(),SoundSource.HOSTILE,1F,1F);
        if(age>=CHARGED&&!firstRoared){firstRoared=true;VoidWormSounds.playAt(head,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),10F);}
        if(age>=THROW&&!firstThrown){firstThrown=true;VoidWormSounds.playAt(head,StarFantasyBossSoundRegistry.VOID_WORM_LANSER_START.get(),10F);}
        if(age>=SECOND_CHARGED&&!secondRoared){secondRoared=true;VoidWormSounds.playAt(head,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),10F);applyOppression();}
        if(age>=SECOND_THROW&&!secondThrown){secondThrown=true;VoidWormSounds.playAt(head,StarFantasyBossSoundRegistry.VOID_WORM_LANSER_START.get(),10F);}
        if(age>=IMPACT_SOUND&&!firstImpactSound){firstImpactSound=true;playImpactSound();}
        if(age>=SECOND_IMPACT_SOUND&&!secondImpactSound){secondImpactSound=true;playImpactSound();}
        int seconds=countdown(age);
        if(seconds>0) {
            var text=Component.translatable("message.starfantasy_bosses.void_worm.execution_countdown",seconds).withStyle(ChatFormatting.RED);
            for(var player:level.players()) {
                player.displayClientMessage(text,true);
                if(seconds!=lastSecond)player.sendSystemMessage(text);
            }
            lastSecond=seconds;
        }
        if(age>=IMPACT&&!impacted) {
            impacted=true;
            for(var player:level.players()) {
                StarFantasyScreenEffects.impact(player,impactId);
                StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),new ScreenShakeMessage(0,20,40,4.5F));
            }
        }
        if(age>=IMPACT&&age<STAGE_THREE)for(var player:level.players()) {
            boolean first=recipients.add(player.getUUID());
            if(first||level.getGameTime()%20==0) {
                if(age<SHATTER)StarFantasyScreenEffects.chromatic(player,chromaticId,.15F,SHATTER-age);
                if(age>=SECOND_IMPACT)StarFantasyScreenEffects.chromatic(player,chromaticId,.15F,STAGE_THREE-age);
                send(player,VoidWormExecutionMessage.TIMELINE,level.getGameTime()-age);
            }
        }
        if(age>=BURST&&!burst) {
            burst=true;
            for(var player:level.players()) {
                player.playNotifySound(StarFantasyBossSoundRegistry.VOID_WORM_FATE_END.get(),SoundSource.HOSTILE,1,1);
                StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),new ScreenShakeMessage(0,20,20,3));
            }
        }
        if(age>=SHATTER&&!executed) {
            executed=true;
            for(var player:level.players()) {
                StarFantasyScreenEffects.clear(player,chromaticId);
                send(player,VoidWormExecutionMessage.STOP_DISTORTION,0);
            }
            for(var player:java.util.List.copyOf(level.players()))protectOrExecute(player);
        }
        if(age>=REVERSE_START&&!rewound) {
            rewound=true;head.startExecutionRewindClock(clock,clockNormal);
            VoidWormSounds.playInDimension(head,StarFantasyBossSoundRegistry.VOID_WORM_TIME_STOP_START.get());
        }
        if(age>=REVERSE_START&&age<SECOND_CHARGED)announceRewind(age);
        if(age>=SECOND_CHARGED&&head.coreRewindClock())head.clearRewindClock();
        if(age>=SECOND_IMPACT&&!secondImpacted) {
            secondImpacted=true;
            for(var player:level.players()) {
                StarFantasyScreenEffects.impact(player,impactId);
                StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),new ScreenShakeMessage(0,20,40,4.5F));
                StarFantasyScreenEffects.chromatic(player,chromaticId,.15F,STAGE_THREE-age);
            }
        }
        if(age>=STAGE_THREE) {
            finished=true;orb.discard();aleph.discard();clearFilters();
            head.finishExecutionToStageThree();
        }
    }
    private void playImpactSound() {
        for(var player:level.players())player.playNotifySound(StarFantasyBossSoundRegistry.MIRROR_BOSS_SUMMON.get(),SoundSource.HOSTILE,1,1);
    }
    private void applyOppression() {
        for(var player:level.players())if(player.isAlive()) {
            player.stopRiding();
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry.OPPRESSION.get(),
                    com.starfantasy.bosses.effect.OppressionMobEffect.DURATION,0,false,false,true));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10,70,20));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                    Component.translatable("message.starfantasy_bosses.void_worm.oppression").withStyle(ChatFormatting.RED)));
        }
    }
    private void subtitles(int age) {
        for(int i=DIALOGUE.length-1;i>=0;i--) {
            var line=DIALOGUE[i];
            if(age<line.start)continue;
            if(age>=line.start+line.hold+BossSubtitleMessage.FADE_TICKS)return;
            for(var player:level.players())if(subtitleRecipients.getOrDefault(player,-1)!=i) {
                subtitleRecipients.put(player,i);
                StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                        new BossSubtitleMessage(id,level.dimension().location(),head.getDisplayName(),
                                Component.translatable("subtitle.starfantasy_bosses.void_worm."+line.key),level.getGameTime()-age+line.start,line.hold));
            }
            return;
        }
    }
    private void announceRewind(int age) {
        var message=Component.translatableWithFallback("message.starfantasy_bosses.void_worm.rewind","%s正在回溯时间！",head.getDisplayName())
                .withStyle(style->style.withColor(0xAADDFF));
        long start=level.getGameTime()-age+REVERSE_START;
        for(var player:level.players()) {
            boolean first=rewindRecipients.add(player.getUUID());
            if(first) {
                player.sendSystemMessage(message);
                player.playNotifySound(StarFantasyLibrarySoundRegistry.TIME_STOP.get(),SoundSource.HOSTILE,1F,1F);
            }
            player.displayClientMessage(message,true);
            if(first||level.getGameTime()%20==0)StarFantasyScreenEffects.timeStop(player,rewindId,clock,start,REWIND_OPTIONS);
        }
    }
    private void promptProtection() {
        for(var player:level.players())IdealCityAwakening.prompt(player);
    }
    static boolean hasIdealCity(ServerPlayer player) {
        return player.hasEffect(StarFantasyBossMobEffectRegistry.DISTANT_IDEAL_CITY.get());
    }
    static void protectOrExecute(ServerPlayer player) {
        if(!player.isAlive()||player.isCreative()||player.isSpectator())return;
        if(!player.hasEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get())
                &&DistantIdealCityProtection.consumeProtection(player))return;
        StarFantasyTrueKillHelper.trueKillPlayer(player,Float.MAX_VALUE,"void_worm_final_execution");
    }
    private void send(ServerPlayer player,int kind,long start) {
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new VoidWormExecutionMessage(id,level.dimension().location(),kind,start));
    }
    private void clearFilters() {
        for(var previous:subtitleRecipients.keySet()) {
            var player=level.getServer().getPlayerList().getPlayer(previous.getUUID());
            if(player!=null)StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                    new BossSubtitleMessage(id,level.dimension().location(),Component.empty(),Component.empty(),0,0));
        }
        subtitleRecipients.clear();
        for(var uuid:rewindRecipients) {
            var player=level.getServer().getPlayerList().getPlayer(uuid);
            if(player!=null)StarFantasyScreenEffects.clear(player,rewindId);
        }
        rewindRecipients.clear();
        for(var uuid:recipients) {
            var player=level.getServer().getPlayerList().getPlayer(uuid);
            if(player!=null){StarFantasyScreenEffects.clear(player,chromaticId);StarFantasyScreenEffects.clear(player,impactId);send(player,VoidWormExecutionMessage.CLEAR,0);}
        }
        recipients.clear();
    }
    void cancel(){orb.discard();aleph.discard();head.clearRewindClock();clearFilters();}
}
