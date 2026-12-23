package com.starfantasy.bosses.client.denia;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class DeniaBlackHolePostEffectChain extends PostChain {
    private static Field passesField;

    private final Minecraft minecraft;
    private int lastWidth;
    private int lastHeight;

    DeniaBlackHolePostEffectChain(ResourceLocation name) throws IOException, JsonSyntaxException {
        this(Minecraft.getInstance(), name);
    }

    private DeniaBlackHolePostEffectChain(Minecraft minecraft, ResourceLocation name)
            throws IOException, JsonSyntaxException {
        this(minecraft, minecraft.getTextureManager(), minecraft.getResourceManager(),
                minecraft.getMainRenderTarget(), name);
    }

    private DeniaBlackHolePostEffectChain(Minecraft minecraft, TextureManager textureManager,
                                          ResourceManager resourceManager, RenderTarget screenTarget,
                                          ResourceLocation name) throws IOException, JsonSyntaxException {
        super(textureManager, resourceManager, screenTarget, name);
        this.minecraft = minecraft;
        Window window = minecraft.getWindow();
        this.lastWidth = window.getWidth();
        this.lastHeight = window.getHeight();
        this.resize(this.lastWidth, this.lastHeight);
    }

    EffectInstance getMainShader() {
        try {
            Field field = this.getPassesField();
            if (field == null) {
                return null;
            }
            @SuppressWarnings("unchecked")
            List<PostPass> passes = (List<PostPass>) field.get(this);
            return passes.isEmpty() ? null : passes.get(0).getEffect();
        } catch (IllegalAccessException exception) {
            return null;
        }
    }

    void processAndRestore(float partialTick) {
        Window window = this.minecraft.getWindow();
        int width = window.getWidth();
        int height = window.getHeight();
        if (width != this.lastWidth || height != this.lastHeight) {
            this.resize(width, height);
            this.lastWidth = width;
            this.lastHeight = height;
        }
        this.process(partialTick);
        this.minecraft.getMainRenderTarget().bindWrite(false);
    }

    private Field getPassesField() {
        if (passesField != null) {
            return passesField;
        }
        passesField = findNamedField("passes");
        if (passesField == null) {
            passesField = findNamedField("f_110009_");
        }
        if (passesField == null) {
            passesField = this.findPassesFieldByValue();
        }
        return passesField;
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
                    return field;
                }
            } catch (IllegalAccessException ignored) {
            }
        }
        return null;
    }
}
