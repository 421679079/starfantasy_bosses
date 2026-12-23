package com.starfantasy.bosses.client.halo;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.CreationRealmData;
import com.starfantasy.bosses.network.CreationConsoleStateMessage;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class CreationConsoleClient {
    public static int sky=CreationRealmData.WANDERERS_END,ground=CreationRealmData.GROUND_SCENE,beam=CreationRealmData.DEFAULT_BEAM;
    public static void accept(CreationConsoleStateMessage m){
        if(m.sky()<0||m.sky()>=CreationRealmData.SKIES.size()||m.ground()<0||m.ground()>=CreationRealmData.GROUNDS.size()||m.beam()<0||m.beam()>0xFFFFFF)return;
        var mc=Minecraft.getInstance();
        if(m.action()==2){if(mc.screen instanceof CreationConsoleScreen s&&s.session()==m.session())s.closeFromServer();return;}
        sky=m.sky();ground=m.ground();beam=m.beam();
        if(m.action()==1&&mc.player!=null)mc.setScreen(new CreationConsoleScreen(m.session(),sky,ground,beam));
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){sky=CreationRealmData.WANDERERS_END;ground=CreationRealmData.GROUND_SCENE;beam=CreationRealmData.DEFAULT_BEAM;}
    private CreationConsoleClient(){}
}
