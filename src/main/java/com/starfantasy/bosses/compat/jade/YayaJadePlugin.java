package com.starfantasy.bosses.compat.jade;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.block.RuinGraderAltarBlock;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class YayaJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(CompanionInfo.INSTANCE, YayaEntity.class);
        registration.registerBlockComponent(AltarInfo.INSTANCE, RuinGraderAltarBlock.class);
    }

    private enum AltarInfo implements IBlockComponentProvider {
        INSTANCE;
        private static final ResourceLocation ID = StarFantasyBossesMod.id("ruin_grader_altar");

        @Override
        public ResourceLocation getUid() { return ID; }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.add(Component.translatable("tooltip.starfantasy_bosses.ruin_grader_altar.use",
                    StarFantasyBossItemRegistry.PERPETUAL_MECHANISM.get().getDescription(),
                    StarFantasyBossEntityRegistry.RUIN_GRADER.get().getDescription()));
        }
    }

    private enum CompanionInfo implements IEntityComponentProvider {
        INSTANCE;

        private static final ResourceLocation ID = StarFantasyBossesMod.id("yaya");
        private static final String YAYA = "gui.starfantasy_bosses.yaya.";

        @Override
        public ResourceLocation getUid() {
            return ID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!(accessor.getEntity() instanceof YayaEntity pet)) return;
            var viewer = accessor.getPlayer();
            if (pet.isTame() && viewer != null && viewer.getUUID().equals(pet.getOwnerUUID())) {
                Component mode = Component.translatable(YAYA + "mode." + pet.mode().name().toLowerCase(Locale.ROOT));
                Component job = Component.translatable(YAYA + "job." + pet.job().name().toLowerCase(Locale.ROOT));
                Component status = Component.translatable(YAYA + "status." + pet.workStatus().name().toLowerCase(Locale.ROOT));
                tooltip.add(Component.translatable("tooltip.starfantasy_bosses.yaya.mode", mode));
                tooltip.add(Component.translatable("tooltip.starfantasy_bosses.yaya.job", job));
                tooltip.add(Component.translatable("tooltip.starfantasy_bosses.yaya.status", status));
            }
            tooltip.add(Component.translatable(YAYA + "mood", pet.displayedMood()));
        }
    }
}
