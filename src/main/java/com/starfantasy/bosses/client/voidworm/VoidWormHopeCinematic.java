package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.BossSubtitleOverlay;
import com.starfantasy.bosses.network.BossSubtitleMessage;
import com.starfantasy.bosses.network.VoidWormExecutionMessage;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormHopeTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormHopeCinematic {
    private static ClientLevel owner;
    private static UUID id;
    private static long start,leaseUntil;
    private static int previousAge;
    private static int musicStartupTicks;
    private static boolean musicStarted;
    private static boolean finishAfterDeath;
    private static boolean musicOnly;
    private static boolean finishLastLine;
    private static final List<CinematicSound> sounds=new ArrayList<>();
    private static final VoidWormHopeRenderer renderer=new VoidWormHopeRenderer();

    public static void accept(VoidWormExecutionMessage message) {
        var mc=Minecraft.getInstance();
        if(owner!=mc.level)clear();
        if(mc.level==null||!message.dimension().equals(mc.level.dimension().location()))return;
        long now=mc.level.getGameTime();
        if(message.start()>now+100)return;
        boolean nextMusicOnly=message.kind()==VoidWormExecutionMessage.HOPE_MUSIC;
        if(id!=null&&id.equals(message.id())&&start==message.start()) {
            leaseUntil=now+60;
            if(nextMusicOnly&&!musicOnly) {
                musicOnly=true;
                finishLastLine=true;
                sounds.removeIf(sound->{if(sound.music||sound.getLocation().equals(voice(VOICE_COUNT-1).getLocation()))return false;mc.getSoundManager().stop(sound);return true;});
                VoidWormHopeSceneClient.clear();
            }
            return;
        }
        if(musicActive()&&message.start()<start)return;
        clear();owner=mc.level;id=message.id();start=message.start();leaseUntil=now+60;
        musicOnly=nextMusicOnly;
        previousAge=Math.max(-1,(int)(now-start)-1);musicStarted=false;
        if(!musicOnly)renderer.loadSettings();
        com.starfantasy.bosses.client.music.StarFantasyBossMusicClient.clear();
        com.starfantasy.bosses.client.music.VoidWormBossMusicClient.clear();
        mc.getMusicManager().stopPlaying();
        int age=(int)(now-start);
        if(!musicOnly)for(int i=0;i<VOICE_COUNT;i++)if(age>voiceStart(i)&&age<voiceStart(i)+subtitleHold(i))subtitle(i);
    }
    public static boolean musicActive(){return id!=null&&owner!=null&&owner==Minecraft.getInstance().level&&(finishAfterDeath||owner.getGameTime()<leaseUntil);}
    public static boolean active(){return musicActive()&&!musicOnly;}
    public static float age(float partial){return musicActive()?owner.getGameTime()-start+partial:-1;}
    public static boolean owns(UUID session){return active()&&session.equals(id);}
    public static float movieStart(){return (float)renderer.startTicks();}
    public static float movieEnd(){return (float)(movieStart()+renderer.durationTicks());}
    public static boolean coversScreen(){return active()&&age(0)<movieEnd()+WORLD_FADE;}
    public static boolean blackedOut(){return active()&&age(0)<movieStart();}
    public static void cancel(UUID cancelled){if(cancelled.equals(id))clear();}
    public static void finish(UUID session) {
        if(!session.equals(id)||!musicActive())return;
        if(!musicStarted){clear();return;}
        var mc=Minecraft.getInstance();
        clearVisuals();
        sounds.removeIf(sound->{if(sound.music)return false;mc.getSoundManager().stop(sound);return true;});
        musicOnly=true;finishLastLine=false;finishAfterDeath=true;
    }
    public static void clear() {
        var mc=Minecraft.getInstance();
        for(var sound:sounds)mc.getSoundManager().stop(sound);
        sounds.clear();
        clearVisuals();
        id=null;owner=null;musicStarted=false;musicOnly=false;finishLastLine=false;
        finishAfterDeath=false;musicStartupTicks=0;
        VoidWormHopeResources.tick(false);
    }
    private static void clearVisuals() {
        if(id!=null&&owner!=null)BossSubtitleOverlay.accept(new BossSubtitleMessage(id,owner.dimension().location(),Component.empty(),Component.empty(),start,0));
        VoidWormHopeSceneClient.clear();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        VoidWormHopeResources.tick(coversScreen());
        if(id==null)return;
        if(owner!=mc.level||!musicActive()){clear();return;}
        if(mc.isPaused())return;
        if(musicStartupTicks>0)musicStartupTicks--;
        if(musicStarted&&musicStartupTicks==0&&sounds.stream().filter(sound->sound.music).noneMatch(mc.getSoundManager()::isActive)) {
            if(finishAfterDeath){clear();return;}
            sounds.removeIf(sound->sound.music);
            play(StarFantasyBossSoundRegistry.VOID_WORM_END.get(),true);musicStartupTicks=20;
        }
        if(!musicOnly)VoidWormHopeSceneClient.tick();
        int age=(int)age(0);
        if(age%20==0)mc.getMusicManager().stopPlaying();
        if((musicOnly||age>=MUSIC_START)&&!musicStarted) {
            play(StarFantasyBossSoundRegistry.VOID_WORM_END.get(),true);musicStarted=true;musicStartupTicks=20;
        }
        if(musicOnly) {
            int last=VOICE_COUNT-1;
            if(finishLastLine&&previousAge<voiceStart(last)&&age>=voiceStart(last)) {
                play(voice(last),false);subtitle(last);
            }
            if(age>=voiceStart(last)+subtitleHold(last)+BossSubtitleMessage.FADE_TICKS) {
                sounds.removeIf(sound->{if(sound.music)return false;mc.getSoundManager().stop(sound);return true;});
                finishLastLine=false;
            }
            previousAge=age;return;
        }
        for(int i=0;i<VOICE_COUNT;i++)if(previousAge<voiceStart(i)&&age>=voiceStart(i)) {
            play(voice(i),false);subtitle(i);
        }
        if(previousAge<movieEnd()&&age>=movieEnd())playEffect(StarFantasyBossSoundRegistry.VOID_WORM_END_SHIELD.get());
        if(previousAge<movieEnd()+SHIELD_HOLD&&age>=movieEnd()+SHIELD_HOLD)
            playEffect(StarFantasyBossSoundRegistry.VOID_WORM_END_SHIELD_BURST.get());
        previousAge=age;
    }
    private static SoundEvent voice(int i) {
        return switch(i) {
            case 0->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_1.get();
            case 1->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_2.get();
            case 2->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_3.get();
            case 3->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_4.get();
            case 4->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_5.get();
            case 5->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_6.get();
            default->StarFantasyBossSoundRegistry.VOID_WORM_END_VOICE_7.get();
        };
    }
    private static void subtitle(int line) {
        BossSubtitleOverlay.accept(new BossSubtitleMessage(id,owner.dimension().location(),
                Component.translatable("subtitle.starfantasy_bosses.hope."+speaker(line)),
                Component.translatable("subtitle.starfantasy_bosses.hope."+(line+1)).withStyle(ChatFormatting.YELLOW),
                start+voiceStart(line),subtitleHold(line)));
    }
    private static void play(SoundEvent event,boolean music) {
        play(event,music,music?SoundSource.RECORDS:SoundSource.VOICE,music?0:VOICE_VOLUME);
    }
    private static void playEffect(SoundEvent event){play(event,false,SoundSource.PLAYERS,1);}
    private static void play(SoundEvent event,boolean music,SoundSource source,float volume) {
        var sound=new CinematicSound(event,music,id,source,volume);sounds.add(sound);Minecraft.getInstance().getSoundManager().play(sound);
    }
    public static void render(GuiGraphics gui,float partial) {
        if(!coversScreen())return;
        var mc=Minecraft.getInstance();
        renderer.render(gui,age(mc.isPaused()?0:partial)-movieStart());
        BossSubtitleOverlay.renderCinematic(gui,mc.isPaused()?0:partial);
    }
    private static final class CinematicSound extends AbstractTickableSoundInstance {
        private final UUID session;
        private final boolean music;
        private int ticks;
        CinematicSound(SoundEvent event,boolean music,UUID session,SoundSource source,float volume) {
            super(event,source,RandomSource.create());
            this.music=music;this.session=session;relative=true;attenuation=Attenuation.NONE;
            looping=false;delay=0;pitch=1;this.volume=volume;
            if(music&&musicStarted){ticks=MUSIC_FADE;this.volume=1;}
        }
        @Override public boolean canStartSilent(){return true;}
        @Override public void tick() {
            if(!musicActive()||!session.equals(id)){stop();return;}
            if(music)volume=Math.min(1,++ticks/(float)MUSIC_FADE);
        }
    }
    private VoidWormHopeCinematic(){}
}
