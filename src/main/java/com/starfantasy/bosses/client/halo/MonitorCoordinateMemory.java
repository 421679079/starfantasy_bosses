package com.starfantasy.bosses.client.halo;

import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.nio.file.*;
import java.io.IOException;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;

final class MonitorCoordinateMemory {
    private static JsonObject values;
    private static Path path(){return FMLPaths.CONFIGDIR.get().resolve("starfantasy_bosses/monitor_coordinates.json");}
    private static void load(){
        if(values!=null)return;
        values=new JsonObject();
        if(!Files.isRegularFile(path()))return;
        try(var reader=Files.newBufferedReader(path())){var json=JsonParser.parseReader(reader);if(json.isJsonObject())values=json.getAsJsonObject();}
        catch(IOException|RuntimeException ex){LogUtils.getLogger().warn("Could not read dimension monitor coordinates",ex);}
    }
    static String[] read(ResourceLocation dimension,String[] fallback){
        load();
        try{var array=values.getAsJsonArray(dimension.toString());if(array!=null&&array.size()==3){String[] result=new String[3];for(int i=0;i<3;i++){result[i]=array.get(i).getAsString();if(result[i].length()>24||!Double.isFinite(Double.parseDouble(result[i])))return fallback;}return result;}}
        catch(RuntimeException ignored){}
        return fallback;
    }
    static void save(ResourceLocation dimension,String[] coords){
        load();var array=new JsonArray();for(var value:coords)array.add(value);
        if(array.equals(values.get(dimension.toString())))return;
        values.add(dimension.toString(),array);
        var file=path();var temporary=file.resolveSibling(file.getFileName()+".tmp");
        try{
            Files.createDirectories(file.getParent());
            Files.writeString(temporary,new GsonBuilder().setPrettyPrinting().create().toJson(values));
            try{Files.move(temporary,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING);}
        }catch(IOException ex){LogUtils.getLogger().warn("Could not save dimension monitor coordinates",ex);}
    }
    private MonitorCoordinateMemory(){}
}
