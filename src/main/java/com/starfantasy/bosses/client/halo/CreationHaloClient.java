package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.platform.InputConstants;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.CreationHaloToggleMessage;
import com.starfantasy.bosses.client.BossClientConnection;
import com.starfantasy.bosses.halo.CreationHaloControl;
import com.starfantasy.library.vfx.client.RadialChromaticFilter;
import com.starfantasy.library.vfx.client.WorldScreenEffectEvent;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class CreationHaloClient {
    public static final KeyMapping PEEK = new KeyMapping("key.starfantasy_bosses.creation_halo_peek", KeyConflictContext.IN_GAME,
            KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, "key.categories.starfantasy_bosses");
    private static final RadialChromaticFilter FILTER = new RadialChromaticFilter();
    private static boolean active;
    public static int selected;
    private static int rayCooldown,rayCooldownTotal=300;
    private static int shieldCooldown,shieldCooldownTotal=400;
    public static void powerState(int skill,int cooldown,int total){powerState(skill,cooldown,total,0,400);}
    public static void powerState(int skill,int cooldown,int total,int shield,int shieldTotal){selected=skill;rayCooldown=Math.max(0,cooldown);rayCooldownTotal=Math.max(1,total);shieldCooldown=Math.max(0,shield);shieldCooldownTotal=Math.max(1,shieldTotal);}
    public static float rayCooldown(float partial){return Math.max(0,rayCooldown-partial)/(float)rayCooldownTotal;}
    public static float cooldown(int skill,float partial){return skill==3?Math.max(0,shieldCooldown-partial)/(float)shieldCooldownTotal:skill==2?rayCooldown(partial):0;}
    private static int holding;
    private static boolean latched,vanillaHandled;
    private CreationHaloClient() {}

    public static void state(boolean enabled) {
        active = enabled;
        if (!enabled) FILTER.close();
    }
    public static int color(ResourceKey<Level> dimension) {
        if (dimension.equals(Level.OVERWORLD)) return 0;
        if (dimension.equals(Level.NETHER)) return 1;
        if (dimension.equals(Level.END)) return 2;
        return 3;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if(!mc.isPaused()&&rayCooldown>0)rayCooldown--;
        if(!mc.isPaused()&&shieldCooldown>0)shieldCooldown--;
        boolean pressed = false;
        while (PEEK.consumeClick()) pressed = true;
        if (!BossClientConnection.isPlaying(mc)) {
            holding = 0;
            latched = false;
            vanillaHandled = false;
            if (active) state(false);
            return;
        }
        if (active && !mc.player.isSpectator()) state(false);
        if (!CreationHaloControl.equipped(mc.player)) {
            if (holding > 0) {
                send(3);
                holding = 0;
                latched = true;
            }
            vanillaHandled = false;
            return;
        }
        if (pressed && mc.isWindowActive() && mc.screen == null && !mc.player.isSpectator())
            mc.setScreen(new CreationPowerWheel());
        boolean down=physicalDown(mc.options.keyUse);
        if(!down){
            if(holding>0)send(3);
            holding=0;latched=false;vanillaHandled=false;
        } else if(vanillaHandled||!canCast(mc)){
            if(holding>0)send(3);
            holding=0;latched=true;
        } else if(!latched&&holding>0){
            if(holding++%5==0)send(2);
        }
    }
    private static boolean canCast(Minecraft mc){
        var p=mc.player;
        return mc.isWindowActive()&&mc.screen==null&&p.isAlive()&&!p.isSpectator()
                &&selected>0&&cooldown(selected,0)==0
                &&!p.isUsingItem()&&!p.isHandsBusy()&&mc.gameMode!=null&&!mc.gameMode.isDestroying();
    }
    public static void send(int action) {
        if(action==3){CreationCastSounds.cancelLocal();if(selected==3)SeraphShieldEffect.releaseLocal();}
        BossClientConnection.send(new com.starfantasy.bosses.network.CreationPowerMessage(action));
    }
    public static boolean physicalDown(KeyMapping mapping) {
        var mc = Minecraft.getInstance(); var key = mapping.getKey(); long window = mc.getWindow().getWindow();
        return key.getType() == InputConstants.Type.MOUSE ? GLFW.glfwGetMouseButton(window,key.getValue()) == GLFW.GLFW_PRESS
                : key.getValue() >= 0 && InputConstants.isKeyDown(window,key.getValue());
    }
    public static boolean beforeVanillaUse(){
        var mc=Minecraft.getInstance();
        if(!BossClientConnection.isPlaying(mc)||!CreationHaloControl.equipped(mc.player))return false;
        if(holding>0&&canCast(mc)&&physicalDown(mc.options.keyUse))return true;
        vanillaHandled=true;return false;
    }
    public static void afterVanillaUse(){
        var mc=Minecraft.getInstance();
        if(!BossClientConnection.isPlaying(mc)||!canCast(mc)||!CreationHaloControl.equipped(mc.player))return;
        vanillaHandled=false;
        if(latched)return;
        if(holding==0){holding=1;send(2);}
    }
    @SubscribeEvent public static void equippedPower(net.minecraftforge.client.event.RenderGuiOverlayEvent.Post event) {
        if(!event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ITEM_NAME.id()))return;
        var mc=Minecraft.getInstance();
        if(selected==0||mc.player==null||mc.options.hideGui||mc.player.isSpectator()
                ||!com.starfantasy.bosses.halo.CreationHaloControl.equipped(mc.player))return;
        var g=event.getGuiGraphics();int x=g.guiWidth()/2;
        int bars=mc.gui instanceof net.minecraftforge.client.gui.overlay.ForgeGui gui?Math.max(gui.leftHeight,gui.rightHeight):59;
        int textTop=g.guiHeight()-Math.max(bars,59)+(mc.gameMode!=null&&!mc.gameMode.canHurtPlayer()?14:0);
        if(((com.starfantasy.bosses.mixin.client.CreationHudAccessor)mc.gui).starfantasy$overlayMessageTime()>0)
            textTop=Math.min(textTop,g.guiHeight()-Math.max(bars+9,68)-4);
        int y=textTop-10;
        CreationPowerArt.icon(g,selected,x-6,y-6,12);
        CreationPowerArt.cooldown(g,x-6,y-6,12,cooldown(selected,event.getPartialTick()));
        CreationPowerArt.pointers(g,x,y,9,CreationAnimationClock.seconds());
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { state(false); selected=0;holding=0;latched=vanillaHandled=false;rayCooldown=shieldCooldown=0; }
    @SubscribeEvent public static void filter(WorldScreenEffectEvent event) {
        var mc = Minecraft.getInstance();
        if (!active || mc.player == null || !mc.player.isSpectator()) return;
        float aspect = mc.getMainRenderTarget().width / (float)Math.max(1, mc.getMainRenderTarget().height);
        FILTER.render(event.partialTick(), .5F, .5F, (float)Math.hypot(aspect, 1), .025F, .3136F, 1);
    }

    @Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void renderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry.DIMENSION_MANAGER.get(), DimensionManagerRenderer::new);
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(PEEK); }
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                CuriosRendererRegistry.register(MirrorBossItemRegistry.HALO_OF_CREATION.get(), CreationHaloRenderer::new);
            });
        }
    }
}
