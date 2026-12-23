package com.starfantasy.bosses.mixin.compat.oculus;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.outworld.OutWorlds;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.PipelineManager", remap = false)
public abstract class PipelineManagerMixin {
    private static final String VANILLA_PIPELINE_CLASS = "net.irisshaders.iris.pipeline.VanillaRenderingPipeline";
    private static boolean warnedPipelineAccess;

    @Inject(method = "preparePipeline", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void starfantasy$useVanillaPipelineForOutWorld(@Coerce Object dimensionId,
                                                           CallbackInfoReturnable<Object> callbackInfo) {
        if (!isOutWorldDimension(dimensionId)) {
            return;
        }

        Object vanillaPipeline = getOrCreateVanillaPipeline(dimensionId);
        if (vanillaPipeline != null) {
            callbackInfo.setReturnValue(vanillaPipeline);
        }
    }

    private Object getOrCreateVanillaPipeline(Object dimensionId) {
        try {
            Object self = this;
            Field pipelinesField = self.getClass().getDeclaredField("pipelinesPerDimension");
            Field pipelineField = self.getClass().getDeclaredField("pipeline");
            pipelinesField.setAccessible(true);
            pipelineField.setAccessible(true);

            Map<?, ?> pipelines = (Map<?, ?>) pipelinesField.get(self);
            Object existingPipeline = pipelines.get(dimensionId);
            if (isVanillaPipeline(existingPipeline)) {
                pipelineField.set(self, existingPipeline);
                return existingPipeline;
            }

            if (existingPipeline != null) {
                destroyPipeline(existingPipeline);
            }

            Object vanillaPipeline = createVanillaPipeline();
            if (vanillaPipeline == null) {
                return null;
            }

            putPipeline(pipelines, dimensionId, vanillaPipeline);
            pipelineField.set(self, vanillaPipeline);
            return vanillaPipeline;
        } catch (ReflectiveOperationException | ClassCastException exception) {
            warnOnce("Failed to switch out_world to Oculus vanilla pipeline", exception);
            return null;
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void putPipeline(Map pipelines, Object dimensionId, Object pipeline) {
        pipelines.put(dimensionId, pipeline);
    }

    private static boolean isOutWorldDimension(Object dimensionId) {
        if (dimensionId != null) {
            try {
                Method getNamespace = dimensionId.getClass().getMethod("getNamespace");
                Method getName = dimensionId.getClass().getMethod("getName");
                Object namespace = getNamespace.invoke(dimensionId);
                Object name = getName.invoke(dimensionId);
                return StarFantasyBossesMod.MODID.equals(namespace) && ("out_world".equals(name) || "creation_vortex".equals(name));
            } catch (ReflectiveOperationException ignored) {
                return OutWorlds.OUT_WORLD.location().toString().equals(dimensionId.toString())
                        || com.starfantasy.bosses.halo.CreationRealm.KEY.location().toString().equals(dimensionId.toString());
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        return OutWorlds.isOutWorld(minecraft.level) || com.starfantasy.bosses.halo.CreationRealm.isRealm(minecraft.level);
    }

    private static Object createVanillaPipeline() {
        try {
            return Class.forName(VANILLA_PIPELINE_CLASS).getConstructor().newInstance();
        } catch (ReflectiveOperationException exception) {
            warnOnce("Failed to create Oculus vanilla pipeline for out_world", exception);
            return null;
        }
    }

    private static boolean isVanillaPipeline(Object pipeline) {
        return pipeline != null && VANILLA_PIPELINE_CLASS.equals(pipeline.getClass().getName());
    }

    private static void destroyPipeline(Object pipeline) {
        try {
            Method destroy = pipeline.getClass().getMethod("destroy");
            destroy.invoke(pipeline);
        } catch (ReflectiveOperationException exception) {
            warnOnce("Failed to destroy replaced Oculus pipeline for out_world", exception);
        }
    }

    private static void warnOnce(String message, Exception exception) {
        if (!warnedPipelineAccess) {
            warnedPipelineAccess = true;
            StarFantasyBossesMod.LOGGER.warn(message, exception);
        }
    }
}
