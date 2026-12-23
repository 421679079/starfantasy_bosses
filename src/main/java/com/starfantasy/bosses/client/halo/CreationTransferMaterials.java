package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import java.util.LinkedHashMap;
import net.minecraft.client.renderer.RenderType;

public final class CreationTransferMaterials {
    private static final Map<RenderType,RenderType> TYPES=new LinkedHashMap<>();
    public static long mappedCount(){return TYPES.size();}
    public static RenderType ghost(RenderType source){if(TYPES.size()>=256&&!TYPES.containsKey(source))TYPES.remove(TYPES.keySet().iterator().next());return TYPES.computeIfAbsent(source,Transparent::new);}
    private static final class Transparent extends RenderType {
        Transparent(RenderType type){super("starfantasy_bosses:transfer_translucent",type.format(),type.mode(),8192,false,true,
                ()->{type.setupRenderState();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.depthMask(false);},
                ()->{type.clearRenderState();RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();RenderSystem.depthMask(true);});}
    }
    public static void clear(){TYPES.clear();}
    private CreationTransferMaterials(){}
}
