package com.starfantasy.bosses.halo;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class CreationRealmData extends SavedData {
    private final Map<UUID,Integer> claims = new HashMap<>();
    public static final List<String> SKIES=List.of("default","starfield","hope","aurora","bloodmoon","triplemoon","none","wanderers_end");
    public static final int WANDERERS_END=7;
    public static String skyTranslation(int sky){return ((sky==WANDERERS_END||sky==0)?"sky_mode.starfantasy_bosses.":"sky_mode.star_fantasy_library.")+SKIES.get(sky);}
    public static String librarySky(int sky){return sky==WANDERERS_END?"none":SKIES.get(sky);}
    public static final List<String> GROUNDS=List.of("wanderers_end","grid","none");
    public static final int GROUND_SCENE=0,GROUND_GRID=1,GROUND_NONE=2;
    public static String groundTranslation(int ground){return "ground_mode.starfantasy_bosses."+GROUNDS.get(ground);}
    public static final int DEFAULT_BEAM=0x18DCEA;
    public record Settings(int sky,int ground,int beam) {
        public static final Settings DEFAULT=new Settings(WANDERERS_END,GROUND_SCENE,DEFAULT_BEAM);
        public Settings { if(sky<0||sky>=SKIES.size()||ground<0||ground>=GROUNDS.size()||beam<0||beam>0xFFFFFF)throw new IllegalArgumentException("Invalid realm settings"); }
    }
    private final Map<UUID,Settings> settings=new HashMap<>();
    public Settings settings(UUID player){return settings.getOrDefault(player,Settings.DEFAULT);}
    public void settings(UUID player,Settings value){settings.put(player,value);setDirty();}
    private int next;
    public static CreationRealmData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CreationRealmData::load,
                CreationRealmData::new, "star_fantasy_creation_realms");
    }
    public int claim(UUID player) {
        Integer existing = claims.get(player);
        if (existing != null) return existing;
        if (next > 29998) throw new IllegalStateException("Creation realm world border reached");
        int x = next++ * 1000;
        claims.put(player, x); setDirty(); return x;
    }
    public Integer find(UUID player) { return claims.get(player); }
    public static CreationRealmData load(CompoundTag tag) {
        var data = new CreationRealmData(); data.next = tag.getInt("Next");
        for (Tag value : tag.getList("Claims", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag)value;
            if (!entry.hasUUID("Player")) continue;
            int x=entry.getInt("X"); data.claims.put(entry.getUUID("Player"),x);
            int sky=SKIES.indexOf(entry.getString("Sky"));
            int ground=GROUNDS.indexOf(entry.getString("Ground"));
            int beam=entry.contains("Beam")?entry.getInt("Beam"):DEFAULT_BEAM;
            data.settings.put(entry.getUUID("Player"),new Settings(sky<0?WANDERERS_END:sky,ground<0?GROUND_SCENE:ground,beam>=0&&beam<=0xFFFFFF?beam:DEFAULT_BEAM));
            data.next=Math.max(data.next,x/1000+1);
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        tag.putInt("Next",next); ListTag list=new ListTag();
        claims.forEach((id,x)->{var e=new CompoundTag();e.putUUID("Player",id);e.putInt("X",x);var s=settings(id);e.putString("Sky",SKIES.get(s.sky()));e.putString("Ground",GROUNDS.get(s.ground()));e.putInt("Beam",s.beam());list.add(e);});
        tag.put("Claims",list); return tag;
    }
}
