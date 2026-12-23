package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.StructureEyeEntity;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.worldgen.FixedVoidTempleStructure;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class StructureEyeItem extends Item {
    private static final int COOLDOWN = 60;
    private static final int SEARCH_RADIUS = 100;
    private final ResourceKey<Level> dimension;
    private final TagKey<Structure> targets;
    private final RegistryObject<? extends EntityType<?>> boss;
    private final Map<Player, Search> searches = new WeakHashMap<>();

    public StructureEyeItem(RegistryObject<? extends EntityType<?>> boss, ResourceKey<Level> dimension) {
        super(new Properties().stacksTo(1));
        this.dimension = dimension;
        this.targets = TagKey.create(Registries.STRUCTURE, StarFantasyBossesMod.id(boss.getId().getPath() + "_eye_located"));
        this.boss = boss;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.structure_eye",
                boss.get().getDescription()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) return InteractionResultHolder.success(held);

        BlockPos target = level.dimension() == dimension ? locate(server, player) : null;
        if (target == null) {
            player.getCooldowns().addCooldown(this, 20);
            player.displayClientMessage(Component.translatable("message.starfantasy_bosses.structure_eye.not_found"), true);
            return InteractionResultHolder.fail(held);
        }

        StructureEyeEntity eye = new StructureEyeEntity(server, this, player.getEyePosition().add(0, -0.4, 0), target);
        if (!server.addFreshEntity(eye)) return InteractionResultHolder.fail(held);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH,
                SoundSource.NEUTRAL, 0.5F, 0.4F / (server.random.nextFloat() * 0.4F + 0.8F));
        return InteractionResultHolder.consume(held);
    }

    @Nullable
    private BlockPos locate(ServerLevel level, Player player) {
        BlockPos origin = player.blockPosition();
        Search recent = searches.get(player);
        long now = level.getGameTime();
        if (recent == null || now >= recent.expires || !recent.origin.closerThan(origin, 128)) {
            BlockPos found = level.findNearestMapStructure(targets, origin, SEARCH_RADIUS, false);
            recent = new Search(origin, found, now + (found == null ? 60 : 600));
            searches.put(player, recent);
        }
        BlockPos found = recent.target;
        if (found == null) return null;

        ChunkPos chunkPos = new ChunkPos(found);
        if (dimension == Level.END) {
            return found.equals(chunkPos.getWorldPosition()) ? FixedVoidTempleStructure.altarAt(chunkPos) : found;
        }

        if (boss == StarFantasyBossEntityRegistry.RUIN_GRADER) return found;

        var chunk = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
        if (chunk == null) return found;
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var start : chunk.getAllStarts().values()) {
            if (start.isValid() && structures.wrapAsHolder(start.getStructure()).is(targets)) {
                return start.getBoundingBox().getCenter();
            }
        }
        return found;
    }

    private record Search(BlockPos origin, @Nullable BlockPos target, long expires) {}
}
