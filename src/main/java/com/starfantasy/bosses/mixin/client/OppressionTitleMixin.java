package com.starfantasy.bosses.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ForgeGui.class)
public abstract class OppressionTitleMixin extends Gui {
    protected OppressionTitleMixin(Minecraft minecraft){super(minecraft,minecraft.getItemRenderer());}

    @ModifyArg(method="renderTitle",remap=false,index=0,at=@At(value="INVOKE",
            target="Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V",ordinal=0,remap=true))
    private float starfantasy$fitOppressionTitleX(float scale){return starfantasy$oppressionScale(scale);}

    @ModifyArg(method="renderTitle",remap=false,index=1,at=@At(value="INVOKE",
            target="Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V",ordinal=0,remap=true))
    private float starfantasy$fitOppressionTitleY(float scale){return starfantasy$oppressionScale(scale);}

    @Unique private float starfantasy$oppressionScale(float original) {
        if(title==null||!(title.getContents() instanceof TranslatableContents text)
                ||!text.getKey().equals("message.starfantasy_bosses.void_worm.oppression"))return original;
        return Math.min(original,minecraft.getWindow().getGuiScaledWidth()*.9F/Math.max(1,getFont().width(title)));
    }
}
