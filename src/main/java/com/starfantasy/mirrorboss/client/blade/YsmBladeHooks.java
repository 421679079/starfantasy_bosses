package com.starfantasy.mirrorboss.client.blade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.mirrorboss.animation.MirrorBladeMotion;
import com.starfantasy.mirrorboss.client.YsmMirrorBossClientBridge;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.item.MirrorBladeItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class YsmBladeHooks {
    private static final String PREFIX = "com.elfmcys.yesstevemodel.";
    private static final String CALL = "Oo0Oo0o00O00Oo0OOoOOoooo";
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> REGISTERING = ThreadLocal.withInitial(() -> false);
    private YsmBladeHooks() {}

    public static Object invoke(Object target, String name, Object... args) {
        try {
            Class<?> type = target instanceof Class<?> cls ? cls : target.getClass();
            String key = type.getName()+"/"+name+Arrays.toString(Arrays.stream(args).map(a -> a.getClass().getName()).toArray());
            Method method = METHODS.computeIfAbsent(key, ignored -> {
                for (Method candidate : type.getMethods()) {
                    if (!candidate.getName().equals(name) || candidate.getParameterCount()!=args.length) continue;
                    Class<?>[] params = candidate.getParameterTypes();
                    boolean match = true;
                    for (int i=0;i<params.length;i++) if (!params[i].isInstance(args[i]) && !(params[i].isPrimitive() && args[i] instanceof Number)) match=false;
                    if (match) { candidate.setAccessible(true); return candidate; }
                }
                throw new IllegalStateException("Unsupported YSM method: "+key);
            });
            return method.invoke(target instanceof Class<?> ? null : target,args);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("YSM blade bridge failed",e); }
    }
    public static MirrorBossEntity fromContext(Object context) {
        Object model = invoke(context,"o0OOooo0o0OO00OoOOOo0o0O");
        return YsmMirrorBossClientBridge.sourceBoss((Entity)invoke(model,"OO00OOOOo0Ooo0oo0o0Oo0OO"));
    }
    public static Object baseAnimation(Object context, String name, Object loop) {
        return baseAnimation(context, name, loop, name);
    }
    public static Object baseAnimation(Object context, String name, Object loop, String fallback) {
        Object model = invoke(context,"o0OOooo0o0OO00OoOOOo0o0O");
        String candidate = "slashblade:"+name;
        if (invoke(model,"OOOOo0O0oO0OOo0O0O0Oo0O0",candidate)==null) candidate=fallback;
        return playBaseAnimation(context, candidate, loop);
    }
    public static Object playBaseAnimation(Object context, String name, Object loop) {
        Object controller = invoke(context,"o0OOO0o0o0OOo000oO00o00O");
        if (loop == null) invoke(controller, CALL, name);
        else invoke(controller, CALL, name, loop);
        try { return Class.forName(PREFIX+"O0oOo0OoO0O0o0000o0O00o0").getField(CALL).get(null); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    public static boolean wrapQuery(Object registry, String name, Object original) {
        if (!name.equals("slashblade_animation") || REGISTERING.get()) return false;
        try {
            Class<?> function = Class.forName(PREFIX+"OOo0O00O0OOoo0oO0o0OoOOO");
            Object wrapper = Proxy.newProxyInstance(function.getClassLoader(),new Class<?>[]{function},(proxy,method,args) -> {
                if (args != null && args.length == 1 && method.getDeclaringClass()!=Object.class) {
                    Object value = invoke(args[0],CALL);
                    if (value instanceof Entity entity) {
                        MirrorBossEntity boss = YsmMirrorBossClientBridge.sourceBoss(entity);
                        if (boss != null && MirrorBladeItem.isBlade(boss.getMainHandItem())) return MirrorBladeMotion.ysmAnimation(boss);
                    }
                }
                return method.invoke(original,args);
            });
            REGISTERING.set(true);
            invoke(registry,"O00OOOooOoooOoo0o0o0oO0O",name,wrapper);
            return true;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        finally { REGISTERING.remove(); }
    }
    @SuppressWarnings("unchecked") private static List<Object> bones(Object model,String method) { return (List<Object>)invoke(model,method); }
    private static void transform(PoseStack pose,List<Object> bones) {
        try { invoke(Class.forName(PREFIX+"o000OO00oooOo00000ooo0Oo"),CALL,pose,bones); }
        catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
    }
    private static boolean visible(List<Object> bones) {
        Object end = bones.get(bones.size()-1);
        return ((Number)invoke(end,"oo0OoO00oOoo000O0000o0oo")).floatValue()!=0
                || ((Number)invoke(end,"oooooooOOoOOoO00OooOo00O")).floatValue()!=0
                || ((Number)invoke(end,"Oo00o0OooOOo0ooOoo0oO0o0")).floatValue()!=0;
    }
    public static boolean renderHeld(PoseStack pose,MultiBufferSource buffer,int light,Object animatable,float partial) {
        LivingEntity entity=(LivingEntity)invoke(animatable,"OO00OOOOo0Ooo0oo0o0Oo0OO");
        MirrorBossEntity boss=YsmMirrorBossClientBridge.sourceBoss(entity);
        if (!MirrorBladeItem.isBlade(entity.getMainHandItem())) return false;
        Object model=invoke(animatable,"OOOoOO000000o0o0oOooo0o0");
        if (model==null) return true;
        List<Object> waist=bones(model,"oOo0o0000OOOO0OooooO00oo"), blade=bones(model,"o0o0Oooo00OoOoOOOooo0000"), sheath=bones(model,"ooooO0o00oO0Oo0OOo0O0O0o");
        if (bones(model,"oo0OoO00oOoo000O0000o0oo").isEmpty()) return true;
        if (!waist.isEmpty() && !blade.isEmpty() && !sheath.isEmpty()) {
            drawLocator(pose,buffer,light,waist,false,true,true);
            drawLocator(pose,buffer,light,blade,true,true,false);
            drawLocator(pose,buffer,light,sheath,false,false,true);
        } else {
            pose.pushPose();
            if (!waist.isEmpty()) transform(pose,waist);
            else { pose.translate(-0.25,1.25,0); pose.mulPose(Axis.XP.rotationDegrees(20)); }
            pose.translate(0,0,-0.7); pose.scale(0.01F,0.01F,0.01F);
            pose.mulPose(Axis.YP.rotationDegrees(-90)); pose.mulPose(Axis.ZP.rotationDegrees(180));
            MirrorBladeAssets.draw(pose,buffer,light,"sheath");
            long elapsed=boss == null ? Long.MAX_VALUE : MirrorBladeMotion.elapsed(boss);
            if (elapsed<5) {
                pose.translate(0,0,-71.42857142857143);
                pose.mulPose(Axis.YP.rotationDegrees(60+(elapsed+partial)*48)); pose.mulPose(Axis.XP.rotationDegrees(90));
            }
            MirrorBladeAssets.draw(pose,buffer,light,"blade"); pose.popPose();
        }
        return true;
    }
    private static void drawLocator(PoseStack pose,MultiBufferSource buffer,int light,List<Object> bones,boolean inHand,boolean blade,boolean sheath) {
        if (!visible(bones)) return;
        pose.pushPose(); transform(pose,bones);
        pose.translate(0,inHand ? 0.035 : 0.025,inHand ? 0 : -0.6); pose.scale(0.01F,0.01F,0.01F);
        pose.mulPose(Axis.YP.rotationDegrees(-90)); pose.mulPose((inHand ? Axis.XP : Axis.ZP).rotationDegrees(180));
        if (blade) MirrorBladeAssets.draw(pose,buffer,light,"blade");
        if (sheath) MirrorBladeAssets.draw(pose,buffer,light,"sheath");
        pose.popPose();
    }
}
