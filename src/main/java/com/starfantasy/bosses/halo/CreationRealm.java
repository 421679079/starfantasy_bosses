package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.bosses.network.*;
import com.starfantasy.library.api.StarFantasySkyApi;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID)
public final class CreationRealm {
    public static final ResourceKey<Level> KEY=ResourceKey.create(Registries.DIMENSION,StarFantasyBossesMod.id("creation_vortex"));
    public static final String RETURN="StarFantasyCreationReturn", SKILL="StarFantasyCreationSkill";
    public static final int FLOOR=64, SIZE=21, HALF=10;
    private static final Map<UUID,Cast> CASTS=new HashMap<>();
    private static final Map<UUID,Repair> REPAIRS=new LinkedHashMap<>();
    private static final Set<UUID> LATCHED=new HashSet<>();
    private static final Map<UUID,Integer> LAST_SKILL=new HashMap<>();
    private static final Map<UUID,ResourceKey<Level>> LAST_LEVEL=new HashMap<>();
    private static long nextCast;
    private static final class Cast {int elapsed,last;final int skill,duration;final double horizontalLimit;final long token=++nextCast;final ResourceKey<Level> from;Vec3 position;Cast(ServerPlayer p){skill=selected(p);duration=skill==SeraphShield.SKILL?com.starfantasy.bosses.config.ItemConfig.seraphShieldDuration():skill==LifeRay.SKILL?LifeRay.CAST_TICKS:com.starfantasy.bosses.config.ItemConfig.creationRealmCastTicks();horizontalLimit=com.starfantasy.bosses.config.ItemConfig.creationCastHorizontalLimit();last=p.server.getTickCount();from=p.level().dimension();position=p.position();}}
    public static boolean casting(ServerPlayer p){return CASTS.containsKey(p.getUUID());}
    private static CreationCastMessage castMessage(ServerPlayer p,Cast c,int action){return new CreationCastMessage(p.getUUID(),c.token,c.from.location(),c.position,c.elapsed,action,c.skill,c.duration,c.horizontalLimit);}
    private static void broadcastCast(ServerPlayer p,Cast c,int action){
        var message=castMessage(p,c,action);
        if(p.level().dimension().equals(c.from))StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),message);
        else StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.NEAR.with(()->new PacketDistributor.TargetPoint(c.position.x,c.position.y,c.position.z,128,c.from)),message);
    }
    private static void stopCast(ServerPlayer p,boolean completed){
        Cast c=CASTS.remove(p.getUUID());CreationCastMovement.clear(p);
        if(c!=null)broadcastCast(p,c,completed?CreationCastMessage.FINISH:CreationCastMessage.CANCEL);
        if(c!=null&&c.skill==SeraphShield.SKILL){SeraphShield.end(p);LATCHED.add(p.getUUID());if(allowed(p))sync(p);}
    }
    static void endShield(ServerPlayer p){var c=CASTS.get(p.getUUID());if(c!=null&&c.skill==SeraphShield.SKILL)stopCast(p,false);}
    public static boolean isRealm(Level l){return l!=null&&l.dimension().equals(KEY);}
    public static int selected(ServerPlayer p){int value=p.getPersistentData().getInt(SKILL);return value>=0&&value<=3?value:0;}
    private static boolean allowed(ServerPlayer p){return p.isAlive()&&!p.isSpectator()&&CreationHaloControl.equipped(p);}
    public static void select(ServerPlayer p,int skill){
        if(!allowed(p)||skill<0||skill>3)return;
        p.getPersistentData().putInt(SKILL,skill);stopCast(p,false);sync(p);
    }
    public static void input(ServerPlayer p,boolean held){
        UUID id=p.getUUID();
        if(!held){if(CASTS.containsKey(id))stopCast(p,false);LATCHED.remove(id);return;}
        if(LATCHED.contains(id))return;
        if(!allowed(p)||p.isUsingItem()||selected(p)==0||REPAIRS.containsKey(id)||(selected(p)==LifeRay.SKILL&&LifeRay.cooldown(p)>0)
                ||selected(p)==SeraphShield.SKILL&&SeraphShield.cooldown(p)>0)return;
        Cast c=CASTS.get(id);
        if(c==null){c=new Cast(p);CASTS.put(id,c);CreationCastMovement.begin(p,c.horizontalLimit);broadcastCast(p,c,CreationCastMessage.START);
            if(c.skill==SeraphShield.SKILL)SeraphShield.begin(p,c.token,c.duration);}
        c.last=p.server.getTickCount();
    }
    static void sync(ServerPlayer p){
        int skill=selected(p);LAST_SKILL.put(p.getUUID(),skill);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->p),new CreationPowerStateMessage(skill,LifeRay.cooldown(p),LifeRay.cooldownTotal(p),SeraphShield.cooldown(p),SeraphShield.cooldownTotal(p)));
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        LifeRay.tick(e.getServer());
        for(ServerPlayer p:List.copyOf(e.getServer().getPlayerList().getPlayers()))tickPlayer(p);
        int budget=8192;
        for(var entry:List.copyOf(REPAIRS.entrySet())){
            if(budget<=0)break;
            var p=e.getServer().getPlayerList().getPlayer(entry.getKey());var job=entry.getValue();
            if(p==null||!p.isAlive()||(!isRealm(p.level())&&!allowed(p))||!p.level().dimension().equals(job.from)){REPAIRS.remove(entry.getKey());continue;}
            int used=job.step(budget);budget-=used;
            if(job.done()){
                REPAIRS.remove(entry.getKey());
                var origin=isRealm(p.level())?null:returnPoint(p);
                if(!transfer(p,job.level,arrival(job.x),180F,0F))continue;
                if(origin!=null)p.getPersistentData().put(RETURN,origin);
                LAST_LEVEL.put(p.getUUID(),KEY);
                CreationRealmConsole.syncPersonal(p);
            }
        }
    }
    public static void tickPlayer(ServerPlayer p){
        UUID id=p.getUUID();
        if(!p.isAlive()){stopCast(p,false);LAST_SKILL.remove(id);LATCHED.remove(id);return;}
        ResourceKey<Level> previous=LAST_LEVEL.put(id,p.level().dimension());
        if(!isRealm(p.level())&&previous!=null&&previous.equals(KEY)) {
            if(!DimensionMonitor.active(p))p.getPersistentData().remove(RETURN);REPAIRS.remove(id);
        }
        if(!allowed(p)){
            if(CASTS.containsKey(id))stopCast(p,false);
            LAST_SKILL.remove(id);LATCHED.remove(id);return;
        }
        if(!LAST_SKILL.containsKey(id)||LAST_SKILL.get(id)!=selected(p)||p.server.getTickCount()%20==0)sync(p);
        Cast c=CASTS.get(id);if(c==null)return;
        if(p.isUsingItem()||selected(p)!=c.skill||!p.level().dimension().equals(c.from)||p.server.getTickCount()-c.last>10){stopCast(p,false);return;}
        CreationCastMovement.apply(p);c.position=p.position();
        if(c.elapsed<Integer.MAX_VALUE)c.elapsed++;
        if(c.skill==SeraphShield.SKILL){SeraphShield.tick(p,c.elapsed);if(c.duration>0&&c.elapsed>=c.duration)stopCast(p,true);return;}
        if(c.elapsed>=c.duration){stopCast(p,true);LATCHED.add(id);if(c.skill==LifeRay.SKILL){LifeRay.fire(p);sync(p);}else if(isRealm(p.level())){REPAIRS.remove(id);leave(p);}else prepare(p);}
    }
    public static boolean inside(ServerPlayer p,int x){
        var b=p.getBoundingBox();return b.minX>=x-HALF&&b.maxX<=x+HALF+1&&b.minZ>=-HALF&&b.maxZ<=HALF+1&&b.minY>=FLOOR+1&&b.maxY<=FLOOR+1+SIZE;
    }
    private static CompoundTag returnPoint(ServerPlayer p){
        var t=new CompoundTag();t.putString("Dimension",p.level().dimension().location().toString());
        t.putDouble("X",p.getX());t.putDouble("Y",p.getY());t.putDouble("Z",p.getZ());t.putFloat("Yaw",p.getYRot());t.putFloat("Pitch",p.getXRot());return t;
    }
    public static void prepare(ServerPlayer p){
        ServerLevel level=p.server.getLevel(KEY);if(level==null){p.displayClientMessage(Component.translatable("message.starfantasy_bosses.realm.missing"),true);return;}
        int x=CreationRealmData.get(p.server).claim(p.getUUID());
        REPAIRS.put(p.getUUID(),new Repair(level,x,p.level().dimension()));

    }
    public static void leave(ServerPlayer p){
        stopCast(p,false);REPAIRS.remove(p.getUUID());CreationRealmConsole.close(p);
        var t=p.getPersistentData().getCompound(RETURN);ResourceLocation id=ResourceLocation.tryParse(t.getString("Dimension"));
        ServerLevel dest=id==null?null:p.server.getLevel(ResourceKey.create(Registries.DIMENSION,id));
        Vec3 pos;float yaw=t.getFloat("Yaw"),pitch=t.getFloat("Pitch");
        if(dest==null||isRealm(dest)){dest=p.server.overworld();pos=Vec3.atBottomCenterOf(dest.getSharedSpawnPos());}
        else pos=new Vec3(t.getDouble("X"),t.getDouble("Y"),t.getDouble("Z"));
        if(!transfer(p,dest,pos,yaw,pitch))return;
        p.getPersistentData().remove(RETURN);LAST_LEVEL.put(p.getUUID(),dest.dimension());
    }
    public static boolean returnFromMonitor(ServerPlayer p){
        var realm=p.server.getLevel(KEY);if(realm==null)return false;
        int x=CreationRealmData.get(p.server).claim(p.getUUID());
        if(!transfer(p,realm,arrival(x),p.getYRot(),p.getXRot()))return false;
        LAST_LEVEL.put(p.getUUID(),KEY);
        prepare(p);CreationRealmConsole.syncPersonal(p);
        return true;
    }
    private static boolean transfer(ServerPlayer p,ServerLevel l,Vec3 v,float yaw,float pitch){
        boolean visual=!p.isSpectator()&&(!p.level().dimension().equals(l.dimension())||p.position().distanceToSqr(v)>16);
        if(visual)CreationTransferEffects.depart(p);
        p.stopRiding();p.teleportTo(l,v.x,v.y,v.z,yaw,pitch);
        if(p.serverLevel()!=l||p.isRemoved())return false;
        p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
        com.starfantasy.bosses.entity.voidworm.ThreeRealmsFlight.sync(p);
        if(visual)CreationTransferEffects.arrive(p);
        return true;
    }
    public static Vec3 arrival(int x){return new Vec3(x+.5,FLOOR+1,3.5);}

    public static Map<BlockPos,Direction> wallSlots(int x){
        Map<BlockPos,Direction> slots=new LinkedHashMap<>();
        for(int parity:new int[]{0,1})for(int wall=0;wall<4;wall++)for(int n=1;n<=SIZE;n++){
            if(n%2!=parity)continue;
            int offset=-HALF+n-1;
            BlockPos pos=switch(wall){
                case 0->new BlockPos(x+offset,FLOOR+1,-HALF);
                case 1->new BlockPos(x+HALF,FLOOR+1,offset);
                case 2->new BlockPos(x-offset,FLOOR+1,HALF);
                default->new BlockPos(x-HALF,FLOOR+1,-offset);
            };
            Direction facing=switch(wall){case 0->Direction.SOUTH;case 1->Direction.WEST;case 2->Direction.NORTH;default->Direction.EAST;};
            slots.putIfAbsent(pos,facing);
        }
        return slots;
    }
    public static Map<BlockPos,ResourceLocation> managers(MinecraftServer server,int x){
        return managerLayout(server.levelKeys().stream().map(ResourceKey::location).toList(),x);
    }
    public static Map<BlockPos,ResourceLocation> managerLayout(Collection<ResourceLocation> dimensions,int x){
        var worlds=dimensions.stream().filter(id->!id.equals(KEY.location())).distinct().sorted().toList();
        Map<BlockPos,ResourceLocation> result=new LinkedHashMap<>();
        var slots=wallSlots(x).keySet().iterator();
        for(var id:worlds){if(!slots.hasNext())break;result.put(slots.next(),id);}
        result.put(new BlockPos(x,FLOOR+1,0),KEY.location());
        return result;
    }
    public static final class Repair {
        public final ServerLevel level;public final int x;final ResourceKey<Level> from;
        private final Map<BlockPos,ResourceLocation> managers;private int cursor;
        private static final int WIDTH=SIZE+2,HEIGHT=SIZE+2,TOTAL=WIDTH*WIDTH*HEIGHT;
        private final Map<BlockPos,Direction> facing;
        Repair(ServerLevel l,int x,ResourceKey<Level> from){level=l;this.x=x;this.from=from;managers=managers(l.getServer(),x);facing=wallSlots(x);facing.put(new BlockPos(x,FLOOR+1,0),Direction.SOUTH);}
        public int step(int budget){
            int end=Math.min(TOTAL,cursor+budget),start=cursor;var pos=new BlockPos.MutableBlockPos();
            BlockState shield=StarFantasyBossBlockRegistry.OUT_WORLD_SHIELD_GRID.get().defaultBlockState();
            BlockState wall=StarFantasyBossBlockRegistry.CREATION_REALM_SHIELD.get().defaultBlockState();
            for(;cursor<end;cursor++){
                int dx=cursor%WIDTH-HALF-1,dz=(cursor/WIDTH)%WIDTH-HALF-1,y=cursor/(WIDTH*WIDTH)+FLOOR;
                pos.set(x+dx,y,dz);
                boolean innerXZ=dx>=-HALF&&dx<=HALF&&dz>=-HALF&&dz<=HALF;
                boolean outerXZ=dx>=-HALF-1&&dx<=HALF+1&&dz>=-HALF-1&&dz<=HALF+1;
                boolean shell=y==FLOOR || outerXZ && (y==FLOOR+1+SIZE || !innerXZ&&y>FLOOR&&y<FLOOR+1+SIZE);
                ResourceLocation target=managers.get(pos);
                BlockState desired=target!=null?StarFantasyBossBlockRegistry.DIMENSION_MANAGER.get().defaultBlockState().setValue(DimensionManagerBlock.FACING,facing.get(pos)):shell?(y==FLOOR?shield:wall):Blocks.AIR.defaultBlockState();
                if(!level.getBlockState(pos).equals(desired))level.setBlock(pos,desired,18);
                if(target!=null&&level.getBlockEntity(pos) instanceof DimensionManagerBlockEntity be)be.setDimension(target);
            }
            return cursor-start;
        }
        public boolean done(){return cursor==TOTAL;}
    }
    @SubscribeEvent public static void bucket(net.minecraftforge.event.entity.player.FillBucketEvent e){if(isRealm(e.getLevel()))e.setCanceled(true);}
    @SubscribeEvent public static void useBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e){
        if(isRealm(e.getLevel()))e.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent e){if(e.getLevel() instanceof Level l&&isRealm(l))e.setCanceled(true);}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void attackBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock e){
        Level level=e.getLevel();
        if(!isRealm(level)&&!level.getBlockState(e.getPos()).is(StarFantasyBossBlockRegistry.DIMENSION_MANAGER.get()))return;
        e.setCanceled(true);
        e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
        e.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
        if(e.getEntity() instanceof ServerPlayer player){
            protectedNotice(player);
            if(level.hasChunkAt(e.getPos())){
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(level,e.getPos()));
                var be=level.getBlockEntity(e.getPos());
                if(be!=null&&be.getUpdatePacket()!=null)player.connection.send(be.getUpdatePacket());
            }
        }
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void breakBlock(BlockEvent.BreakEvent e){
        if(e.getLevel() instanceof Level level&&(isRealm(level)||e.getState().is(StarFantasyBossBlockRegistry.DIMENSION_MANAGER.get()))){
            e.setCanceled(true);protectedNotice(e.getPlayer());
        }
    }
    private static void protectedNotice(net.minecraft.world.entity.player.Player player){
        if(player.level().isClientSide)return;
        var data=player.getPersistentData();long now=player.level().getGameTime();String key="StarFantasyProtectionNotice";
        if(data.contains(key)){long last=data.getLong(key);if(now>=last&&now-last<20)return;}
        data.putLong(key,now);
        player.displayClientMessage(Component.translatable("message.star_fantasy_library.structure_protected")
                .withStyle(net.minecraft.ChatFormatting.RED),true);
    }
    @SubscribeEvent public static void explode(ExplosionEvent.Detonate e){if(isRealm(e.getLevel()))e.getAffectedBlocks().clear();else e.getAffectedBlocks().removeIf(p->e.getLevel().getBlockState(p).is(StarFantasyBossBlockRegistry.DIMENSION_MANAGER.get()));}
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking e){if(e.getEntity() instanceof ServerPlayer viewer&&e.getTarget() instanceof ServerPlayer p){var c=CASTS.get(p.getUUID());if(c!=null)StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->viewer),castMessage(p,c,CreationCastMessage.START));SeraphShield.tracking(viewer,p);}}
    @SubscribeEvent public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)stopCast(p,false);}
    @SubscribeEvent public static void died(net.minecraftforge.event.entity.living.LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)stopCast(p,false);}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)CreationCastMovement.clear(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){UUID id=e.getEntity().getUUID();if(e.getEntity() instanceof ServerPlayer p)stopCast(p,false);LATCHED.remove(id);CASTS.remove(id);REPAIRS.remove(id);LAST_SKILL.remove(id);LAST_LEVEL.remove(id);}
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone e){for(String key:List.of(RETURN,SKILL,LifeRay.COOLDOWN,LifeRay.COOLDOWN_TOTAL,SeraphShield.COOLDOWN,SeraphShield.COOLDOWN_TOTAL))if(e.getOriginal().getPersistentData().contains(key))e.getEntity().getPersistentData().put(key,e.getOriginal().getPersistentData().get(key).copy());}
    @SubscribeEvent public static void stopped(ServerStoppedEvent e){LATCHED.clear();CASTS.clear();REPAIRS.clear();LAST_SKILL.clear();LAST_LEVEL.clear();LifeRay.clear();SeraphShield.clear();CreationCastMovement.clearAll();}
}
