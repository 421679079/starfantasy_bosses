package com.starfantasy.bosses.mixin.client;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(Gui.class)
public interface CreationHudAccessor {
    @Accessor("overlayMessageTime") int starfantasy$overlayMessageTime();
    @Accessor("overlayMessageString") Component starfantasy$overlayMessage();
}
