package com.starfantasy.mirrorboss.client;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

public final class MirrorBossPostEffectChain extends PostChain {
    private static Field passesField;

    private final Minecraft minecraft;
    private int lastWidth;
    private int lastHeight;

    public MirrorBossPostEffectChain(ResourceLocation name) throws IOException, JsonSyntaxException {
        this(Minecraft.getInstance(), name);
    }

    private MirrorBossPostEffectChain(Minecraft minecraft, ResourceLocation name) throws IOException, JsonSyntaxException {
        this(minecraft, minecraft.getTextureManager(), minecraft.getResourceManager(), minecraft.getMainRenderTarget(), name);
    }

    private MirrorBossPostEffectChain(Minecraft minecraft, TextureManager textureManager, ResourceManager resourceManager,
                                      RenderTarget screenTarget, ResourceLocation name) throws IOException, JsonSyntaxException {
        super(textureManager, resourceManager, screenTarget, name);
        this.minecraft = minecraft;
        Window window = minecraft.getWindow();
        this.lastWidth = window.getWidth();
        this.lastHeight = window.getHeight();
        resize(this.lastWidth, this.lastHeight);
    }

    public EffectInstance getMainShader() {
        try {
            Field field = getPassesField();
            if (field == null) {
                return null;
            }
            @SuppressWarnings("unchecked")
            List<PostPass> passes = (List<PostPass>) field.get(this);
            if (passes.isEmpty()) {
                return null;
            }
            return passes.get(0).getEffect();
        } catch (IllegalAccessException exception) {
            return null;
        }
    }

    public void processAndRestore(float partialTick) {
        Window window = minecraft.getWindow();
        int width = window.getWidth();
        int height = window.getHeight();
        if (width != lastWidth || height != lastHeight) {
            resize(width, height);
            lastWidth = width;
            lastHeight = height;
        }
        process(partialTick);
        minecraft.getMainRenderTarget().bindWrite(false);
    }

    private Field getPassesField() {
        if (passesField != null) {
            return passesField;
        }
        passesField = findNamedField("passes");
        if (passesField != null) {
            return passesField;
        }
        passesField = findNamedField("f_110009_");
        if (passesField != null) {
            return passesField;
        }
        return findPassesFieldByValue();
    }

    private static Field findNamedField(String name) {
        try {
            Field field = PostChain.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException exception) {
            return null;
        }
    }

    private Field findPassesFieldByValue() {
        for (Field field : PostChain.class.getDeclaredFields()) {
            if (!List.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                field.setAccessible(true);
                Object value = field.get(this);
                if (value instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof PostPass) {
                    passesField = field;
                    return field;
                }
            } catch (IllegalAccessException ignored) {
            }
        }
        return null;
    }
}
