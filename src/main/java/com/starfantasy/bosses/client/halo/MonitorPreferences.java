package com.starfantasy.bosses.client.halo;

import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.*;
import net.minecraftforge.fml.loading.FMLPaths;

final class MonitorPreferences {
    private static JsonObject values;
    private static Path path(){return FMLPaths.CONFIGDIR.get().resolve("starfantasy_bosses/monitor_settings.json");}
    private static void load(){
        if(values!=null)return;
        values=new JsonObject();if(!Files.isRegularFile(path()))return;
        try(var reader=Files.newBufferedReader(path())){var json=JsonParser.parseReader(reader);if(json.isJsonObject())values=json.getAsJsonObject();}
        catch(IOException|RuntimeException ex){LogUtils.getLogger().warn("Could not read dimension monitor settings",ex);}
    }
    static boolean get(String key){load();var value=values.get(key);return value!=null&&value.isJsonPrimitive()&&value.getAsJsonPrimitive().isBoolean()&&value.getAsBoolean();}
    static void set(String key,boolean enabled){
        load();values.addProperty(key,enabled);
        var file=path();var temporary=file.resolveSibling(file.getFileName()+".tmp");
        try{
            Files.createDirectories(file.getParent());Files.writeString(temporary,new GsonBuilder().setPrettyPrinting().create().toJson(values));
            try{Files.move(temporary,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING);}
        }catch(IOException ex){LogUtils.getLogger().warn("Could not save dimension monitor settings",ex);}
    }
    private MonitorPreferences(){}
}
