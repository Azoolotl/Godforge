package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AzureVoidGemAbilities {
    private static final long RIFT_COOLDOWN=45L*20L, METEOR_COOLDOWN=70L*20L;
    private static final int RIFT_DURATION=100, RIFT_STUN_DURATION=140, METEOR_COUNT=8, SPAWN_INTERVAL=5;
    private static final double RIFT_RADIUS=12.0D, TARGET_RADIUS=40.0D, BLAST_RADIUS=6.0D, CRATER_RADIUS=4.5D;
    private static final double METEOR_SPEED=3.1D, METEOR_SPAWN_HEIGHT=24.0D;
    private static final float RIFT_DAMAGE=22.0F, METEOR_DAMAGE=34.0F;
    private static final Map<UUID,RiftState> RIFTS=new ConcurrentHashMap<>();
    private static final Map<UUID,ShowerState> SHOWERS=new ConcurrentHashMap<>();
    private AzureVoidGemAbilities(){}

    public static void start(ServerPlayer p,int ability){
        if(!GodforgedItems.isHoldingAzure(p))return;
        UUID id=p.getUUID();
        if(RIFTS.containsKey(id)||SHOWERS.containsKey(id)){
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("The void is already bending around you."),true);return;
        }
        if(ability==0)openRift(p); else if(ability==1)summonMeteors(p);
    }
    public static void tick(MinecraftServer server){tickRifts();tickShowers();}
    private static long now(ServerPlayer p){return p.level().getServer().overworld().getGameTime();}
    private static boolean ready(ServerPlayer p,net.minecraft.core.component.DataComponentType<Long> type){
        long at=GodforgedItems.getHeldAzureStack(p).getOrDefault(type,0L),t=now(p);
        if(t<at){p.displayClientMessage(net.minecraft.network.chat.Component.literal(
            "Void energy recovering: "+Math.max(1,(at-t+19)/20)+"s remaining."),true);return false;}return true;
    }

    private static void openRift(ServerPlayer p){
        if(!ready(p,GodforgedComponents.AZURE_RIFT_READY_AT))return;
        ServerLevel level=p.level(); Vec3 dir=p.getLookAngle().normalize();
        Vec3 center=p.getEyePosition().add(dir.scale(9.0D));
        GodforgedItems.getHeldAzureStack(p).set(GodforgedComponents.AZURE_RIFT_READY_AT,now(p)+RIFT_COOLDOWN);
        RIFTS.put(p.getUUID(),new RiftState(p,level,center,level.getGameTime()));
        level.playSound(null,BlockPos.containing(center),SoundEvents.WARDEN_SONIC_BOOM,SoundSource.PLAYERS,1.5F,0.55F);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("EVENT HORIZON — THE VOID PULLS EVERYTHING IN."),true);
    }

    private static void summonMeteors(ServerPlayer p){
        if(!ready(p,GodforgedComponents.AZURE_METEOR_READY_AT))return;
        ServerLevel level=p.level(); List<LivingEntity> targets=findTargets(p,level,TARGET_RADIUS);
        if(targets.isEmpty()){p.displayClientMessage(net.minecraft.network.chat.Component.literal(
            "No entities are within the meteor shower's targeting range."),true);return;}
        GodforgedItems.getHeldAzureStack(p).set(GodforgedComponents.AZURE_METEOR_READY_AT,now(p)+METEOR_COOLDOWN);
        SHOWERS.put(p.getUUID(),new ShowerState(p,level,targets));
        level.playSound(null,p.blockPosition(),SoundEvents.WITHER_SPAWN,SoundSource.PLAYERS,1.4F,0.65F);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("CELESTIAL ANNIHILATION — EIGHT HOMING METEORS INBOUND."),true);
    }

    private static void tickRifts(){
        for(RiftState s:new ArrayList<>(RIFTS.values())){
            ServerPlayer caster=s.caster;
            if(!validCaster(caster,s.level)||!GodforgedItems.isHoldingAzure(caster)
                ||s.level.getGameTime()-s.started>=RIFT_DURATION){
                collapse(s);RIFTS.remove(caster.getUUID(),s);continue;
            }
            long age=s.level.getGameTime()-s.started;
            if((age&1L)==0L){
                s.level.sendParticles(ParticleTypes.PORTAL,s.center.x,s.center.y,s.center.z,28,.35,.35,.35,.8);
                s.level.sendParticles(ParticleTypes.END_ROD,s.center.x,s.center.y,s.center.z,12,.18,.18,.18,.04);
            }
            AABB box=new AABB(s.center.x-RIFT_RADIUS,s.center.y-RIFT_RADIUS,s.center.z-RIFT_RADIUS,
                s.center.x+RIFT_RADIUS,s.center.y+RIFT_RADIUS,s.center.z+RIFT_RADIUS);
            List<LivingEntity> victims=s.level.getEntitiesOfClass(LivingEntity.class,box,
                e->e!=caster&&e.isAlive()&&!e.isSpectator()&&!GodforgedItems.isTrusted(caster,e)
                        &&e.position().distanceToSqr(s.center)<=RIFT_RADIUS*RIFT_RADIUS);
            for(LivingEntity e:victims){
                s.caught.add(e); Vec3 d=s.center.subtract(e.position()); double distance=Math.max(.25,d.length());
                if(distance>2.1){
                    Vec3 pull=d.normalize().scale(.58D);
                    e.setDeltaMovement(e.getDeltaMovement().scale(.25D).add(pull));e.hurtMarked=true;
                }else freeze(s,e);
            }
        }
    }

    private static void freeze(RiftState s,LivingEntity e){
        e.setDeltaMovement(Vec3.ZERO);e.hurtMarked=true;
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,RIFT_STUN_DURATION,0,false,true,true));
        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,RIFT_STUN_DURATION,255,false,true,true));
        e.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST,RIFT_STUN_DURATION,250,false,true,true));
        if(e instanceof Mob mob){s.frozen.putIfAbsent(mob,mob.isNoAi());mob.setNoAi(true);}
    }

    private static void collapse(RiftState s){
        for(Map.Entry<Mob,Boolean> e:s.frozen.entrySet()){
            Mob mob=e.getKey();if(!mob.isRemoved()&&mob.level()==s.level)mob.setNoAi(e.getValue());
        }
        for(LivingEntity e:s.caught){
            if(!e.isAlive()||e.isRemoved()||e.level()!=s.level||GodforgedItems.isTrusted(s.caster,e))continue;
            e.hurtServer(s.level,s.level.damageSources().playerAttack(s.caster),RIFT_DAMAGE);
            Vec3 out = new Vec3(e.getX() - s.center.x, 0.0D, e.getZ() - s.center.z);
            if(out.lengthSqr()<.001)out=AbilityKnockback.horizontalAway(s.caster,e,s.caster.getLookAngle());
            AbilityKnockback.launch(e,out.normalize().scale(2.25D).add(0,1.15D,0));
        }
        s.level.playSound(null,BlockPos.containing(s.center),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,1.6F,.7F);
        s.level.sendParticles(ParticleTypes.EXPLOSION,s.center.x,s.center.y,s.center.z,8,1.4,1.2,1.4,0);
        s.level.sendParticles(ParticleTypes.REVERSE_PORTAL,s.center.x,s.center.y,s.center.z,65,1.3,1.3,1.3,.1);
    }

    private static void tickShowers(){
        for(ShowerState s:new ArrayList<>(SHOWERS.values())){
            ServerPlayer caster=s.caster;
            if(!validCaster(caster,s.level)||!GodforgedItems.isHoldingAzure(caster)){
                SHOWERS.remove(caster.getUUID(),s);continue;
            }
            if(s.spawned<METEOR_COUNT&&s.age%SPAWN_INTERVAL==0){
                LivingEntity t=choose(s,s.spawned);
                if(t!=null){
                    double ox=(caster.getRandom().nextDouble()-.5)*10,oz=(caster.getRandom().nextDouble()-.5)*10;
                    s.meteors.add(new Meteor(t,t.position().add(ox,METEOR_SPAWN_HEIGHT+caster.getRandom().nextDouble()*6,oz)));
                    s.spawned++;
                }else s.spawned=METEOR_COUNT;
            }
            Iterator<Meteor> it=s.meteors.iterator();
            while(it.hasNext()){
                Meteor m=it.next();
                if(!validTarget(m.target,s.level)||GodforgedItems.isTrusted(caster,m.target)){
                    m.target=findNearest(caster,s.level,TARGET_RADIUS);
                    if(m.target==null){it.remove();continue;}
                }
                Vec3 dest=m.target.position().add(0,m.target.getBbHeight()*.5,0);
                Vec3 delta=dest.subtract(m.pos);double distance=delta.length();
                if(distance<=2.4){impact(s,m.pos);it.remove();continue;}
                m.pos=m.pos.add(delta.normalize().scale(Math.min(METEOR_SPEED,distance)));
                s.level.sendParticles(ParticleTypes.END_ROD,m.pos.x,m.pos.y,m.pos.z,5,.22,.22,.22,.04);
                s.level.sendParticles(ParticleTypes.PORTAL,m.pos.x,m.pos.y,m.pos.z,2,.12,.12,.12,.01);
                if((s.age&1)==0)s.level.sendParticles(ParticleTypes.FLAME,m.pos.x,m.pos.y,m.pos.z,3,.18,.18,.18,.02);
            }
            s.age++;
            if(s.spawned>=METEOR_COUNT&&s.meteors.isEmpty()){
                s.level.playSound(null,caster.blockPosition(),SoundEvents.BEACON_DEACTIVATE,SoundSource.PLAYERS,.8F,.8F);
                SHOWERS.remove(caster.getUUID(),s);
            }
        }
    }

    private static LivingEntity choose(ShowerState s,int index){
        List<LivingEntity> live=new ArrayList<>();
        for(LivingEntity e:s.initial)if(validTarget(e,s.level)&&e!=s.caster)live.add(e);
        return live.isEmpty()?findNearest(s.caster,s.level,TARGET_RADIUS):live.get(index%live.size());
    }

    private static void impact(ShowerState s,Vec3 center){
        ServerPlayer caster=s.caster;
        AABB box=new AABB(center.x-BLAST_RADIUS,center.y-BLAST_RADIUS,center.z-BLAST_RADIUS,
            center.x+BLAST_RADIUS,center.y+BLAST_RADIUS,center.z+BLAST_RADIUS);
        List<LivingEntity> victims=s.level.getEntitiesOfClass(LivingEntity.class,box,
            e->e!=caster&&e.isAlive()&&!e.isSpectator()&&!GodforgedItems.isTrusted(caster,e)
                    &&e.position().distanceToSqr(center)<=BLAST_RADIUS*BLAST_RADIUS);
        for(LivingEntity e:victims){
            e.hurtServer(s.level,s.level.damageSources().playerAttack(caster),METEOR_DAMAGE);
            Vec3 away = new Vec3(e.getX() - center.x, 0.0D, e.getZ() - center.z);
            if(away.lengthSqr()<.001)away=AbilityKnockback.horizontalAway(caster,e,caster.getLookAngle());
            AbilityKnockback.launch(e,away.normalize().scale(2.4D).add(0,2.4D,0));
        }
        destroyTerrain(s.level,center,CRATER_RADIUS);
        s.level.playSound(null,BlockPos.containing(center),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,2F,.55F);
        s.level.sendParticles(ParticleTypes.EXPLOSION,center.x,center.y,center.z,14,1.35,1,1.35,0);
        s.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,center.x,center.y,center.z,1,0,0,0,0);
        s.level.sendParticles(ParticleTypes.PORTAL,center.x,center.y,center.z,90,BLAST_RADIUS*.55,.8,BLAST_RADIUS*.55,.08);
        s.level.sendParticles(ParticleTypes.END_ROD,center.x,center.y,center.z,55,2,1.2,2,.12);
    }

    /** Permanently removes ordinary breakable blocks; unbreakable blocks and block entities are preserved. */
    private static void destroyTerrain(ServerLevel level,Vec3 center,double radius){
        int r=(int)Math.ceil(radius);BlockPos base=BlockPos.containing(center);
        for(int x=-r;x<=r;x++)for(int y=-r;y<=r;y++)for(int z=-r;z<=r;z++){
            BlockPos pos=base.offset(x,y,z);
            double dx=pos.getX()+.5-center.x,dy=pos.getY()+.5-center.y,dz=pos.getZ()+.5-center.z;
            if(dx*dx+dy*dy+dz*dz>radius*radius||!level.hasChunkAt(pos)||level.getBlockEntity(pos)!=null)continue;
            BlockState b=level.getBlockState(pos);
            if(b.isAir()||b.getDestroySpeed(level,pos)<0||b.getFluidState().isSource())continue;
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        }
    }

    private static List<LivingEntity> findTargets(ServerPlayer p,ServerLevel l,double radius){
        return l.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
            e->e!=p&&e.isAlive()&&!e.isSpectator()&&!GodforgedItems.isTrusted(p,e)
                    &&e.position().distanceToSqr(p.position())<=radius*radius);
    }
    private static LivingEntity findNearest(ServerPlayer p,ServerLevel l,double radius){
        return findTargets(p,l,radius).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }
    private static boolean validCaster(ServerPlayer p,ServerLevel l){return p.isAlive()&&!p.isRemoved()&&p.level()==l;}
    private static boolean validTarget(LivingEntity e,ServerLevel l){return e!=null&&e.isAlive()&&!e.isRemoved()&&e.level()==l;}

    private static final class RiftState{
        final ServerPlayer caster;final ServerLevel level;final Vec3 center;final long started;
        final Set<LivingEntity> caught=new HashSet<>();final Map<Mob,Boolean> frozen=new HashMap<>();
        RiftState(ServerPlayer p,ServerLevel l,Vec3 c,long t){caster=p;level=l;center=c;started=t;}
    }
    private static final class ShowerState{
        final ServerPlayer caster;final ServerLevel level;final List<LivingEntity> initial;
        final List<Meteor> meteors=new ArrayList<>();int age,spawned;
        ShowerState(ServerPlayer p,ServerLevel l,List<LivingEntity> t){caster=p;level=l;initial=new ArrayList<>(t);}
    }
    private static final class Meteor{
        LivingEntity target;Vec3 pos;Meteor(LivingEntity t,Vec3 p){target=t;pos=p;}
    }
}