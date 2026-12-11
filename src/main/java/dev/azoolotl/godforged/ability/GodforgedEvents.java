package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;

public final class GodforgedEvents {
    private static final long TOTEM_RECHARGE_TICKS=5L*60L*20L;
    private static final int EFFECT_REFRESH_TICKS=40;
    private static final int EFFECT_REFRESH_THRESHOLD=15;
    private static final long VITALIS_ABSORPTION_INTERVAL=7L*20L;
    private static final int VITALIS_ABSORPTION_DURATION=40;
    private static final Map<UUID,Long> VITALIS_ABSORPTION_NEXT=new ConcurrentHashMap<>();
    private GodforgedEvents(){}
    public static void register(){
        ServerTickEvents.END_SERVER_TICK.register(GodforgedEvents::onServerTick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(GodforgedEvents::allowDamage);
        ServerLivingEntityEvents.ALLOW_DEATH.register(GodforgedEvents::allowDeath);
    }
    private static void onServerTick(MinecraftServer server){
        for(ServerPlayer player:server.getPlayerList().getPlayers()){
            if(GodforgedItems.isHeldBy(player)){
                maintainEffect(player,MobEffects.SPEED,1);
                maintainEffect(player,MobEffects.STRENGTH,1);
                maintainEffect(player,MobEffects.RESISTANCE,1);
                player.removeEffect(MobEffects.WITHER);
                player.clearFire();
                player.setAirSupply(player.getMaxAirSupply());
                if((player.level().getGameTime()&3L)==0L)spawnAura(player);
            }else if(GodforgedItems.isHoldingCrimson(player)){
                maintainEffect(player,MobEffects.STRENGTH,1);
                maintainEffect(player,MobEffects.RESISTANCE,1);
                if((player.level().getGameTime()&3L)==0L)spawnCrimsonAura(player);
            }else if(GodforgedItems.isHoldingAzure(player)){
                maintainEffect(player,MobEffects.SPEED,2);
            }else if(GodforgedItems.isHoldingDominion(player)){
                maintainEffect(player,MobEffects.RESISTANCE,0);
                maintainEffect(player,MobEffects.STRENGTH,0);
            }else if(GodforgedItems.isHoldingCataclysm(player)){
                maintainEffect(player,MobEffects.STRENGTH,1);
                maintainEffect(player,MobEffects.RESISTANCE,0);
                if((player.level().getGameTime()&3L)==0L)spawnCrimsonAura(player);
            }else if(GodforgedItems.isHoldingVitalis(player)){
                maintainEffect(player,MobEffects.REGENERATION,1);
                long now=server.overworld().getGameTime();
                long next=VITALIS_ABSORPTION_NEXT.getOrDefault(player.getUUID(),0L);
                if(now>=next){
                    player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,VITALIS_ABSORPTION_DURATION,1,false,false,true));
                    VITALIS_ABSORPTION_NEXT.put(player.getUUID(),now+VITALIS_ABSORPTION_INTERVAL);
                }
                maintainEffect(player,MobEffects.HEALTH_BOOST,2);
                if((player.level().getGameTime()&3L)==0L){
                    ServerLevel level=player.level();
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,player.getX(),player.getY()+1.0D,player.getZ(),3,.45,.65,.45,.02);
                    level.sendParticles(ParticleTypes.HEART,player.getX(),player.getY()+1.0D,player.getZ(),1,.35,.5,.35,0);
                }
            }
            if(!GodforgedItems.isHoldingVitalis(player))VITALIS_ABSORPTION_NEXT.remove(player.getUUID());
        }
    }
    private static void maintainEffect(ServerPlayer p,net.minecraft.core.Holder<MobEffect> effect,int amplifier){
        MobEffectInstance current=p.getEffect(effect);
        if(current==null||current.getAmplifier()<amplifier
                ||(current.getAmplifier()==amplifier&&current.getDuration()<EFFECT_REFRESH_THRESHOLD))
            p.addEffect(new MobEffectInstance(effect,EFFECT_REFRESH_TICKS,amplifier,false,false,true));
    }
    private static void spawnAura(ServerPlayer p){
        ServerLevel l=p.level();double a=p.getRandom().nextDouble()*Math.PI*2.0;
        double r=.65+p.getRandom().nextDouble()*.35,x=p.getX()+Math.cos(a)*r,z=p.getZ()+Math.sin(a)*r;
        double y=p.getY()+.35+p.getRandom().nextDouble()*1.45;
        l.sendParticles(ParticleTypes.END_ROD,x,y,z,1,.015,.025,.015,0);
        l.sendParticles(ParticleTypes.WITCH,x,y,z,1,.02,.02,.02,0);
    }
    private static void spawnCrimsonAura(ServerPlayer p){
        ServerLevel l=p.level();double a=p.getRandom().nextDouble()*Math.PI*2.0;
        double r=.55+p.getRandom().nextDouble()*.55,x=p.getX()+Math.cos(a)*r,z=p.getZ()+Math.sin(a)*r;
        double y=p.getY()+.25+p.getRandom().nextDouble()*1.55;
        l.sendParticles(ParticleTypes.CRIT,x,y,z,2,.035,.035,.035,.08);
        l.sendParticles(ParticleTypes.FLAME,x,y,z,1,.015,.025,.015,0);
    }
    private static boolean allowDamage(LivingEntity entity,DamageSource source,float amount){
        if(CataclysmGemAbilities.blocksFriendlyFire(entity,source))return false;
        if(DominionGemAbilities.blocksOwnerInflictedDamage(entity,source))return false;
        if(source.getEntity() instanceof net.minecraft.world.entity.Mob attacker
                && DominionGemAbilities.protectsFrom(attacker,entity))return false;
        if(!(entity instanceof ServerPlayer player))return true;
        if(VitalisGemAbilities.handleIncomingDamage(player,amount))return false;
        if(GodforgedAbilities.isAscensionActive(player))return false;
        if(!GodforgedItems.isHeldBy(player))return true;
        return !(source.is(DamageTypeTags.IS_FIRE)||source.is(DamageTypeTags.IS_FALL)||source.is(DamageTypeTags.IS_DROWNING));
    }
    private static boolean allowDeath(LivingEntity entity,DamageSource source,float damageAmount){
        if(!(entity instanceof ServerPlayer player))return true;
        ItemStack vitalis=GodforgedItems.getHeldVitalisStack(player);
        if(!vitalis.isEmpty()){
            long now=player.level().getServer().overworld().getGameTime();
            long ready=vitalis.getOrDefault(GodforgedComponents.VITALIS_REVIVE_READY_AT,0L);
            if(now>=ready){
                vitalis.set(GodforgedComponents.VITALIS_REVIVE_READY_AT,now+5L*60L*20L);
                player.setHealth(Math.max(1.0F,player.getMaxHealth()*.5F));
                player.clearFire();
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,100,1,false,true,true));
                VitalisGemAbilities.grantResurrectionShield(player,100);
                ServerLevel l=player.level();
                l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,player.getX(),player.getY()+1,player.getZ(),90,.65,.9,.65,.15);
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER,player.getX(),player.getY()+1,player.getZ(),45,.8,.8,.8,.12);
                l.playSound(null,player.blockPosition(),SoundEvents.TOTEM_USE,SoundSource.PLAYERS,1F,1.05F);
                player.displayClientMessage(Component.literal("VITALIS revived you at 50% health. Invulnerability: 5 seconds. Recharge: 5 minutes."),true);
                return false;
            }
        }
        ItemStack artifact=GodforgedItems.getHeldStack(player);
        if(artifact.isEmpty())return true;
        long now=player.level().getServer().overworld().getGameTime();
        long ready=artifact.getOrDefault(GodforgedComponents.TOTEM_READY_AT,0L);
        if(now<ready)return true;
        artifact.set(GodforgedComponents.TOTEM_READY_AT,now+TOTEM_RECHARGE_TICKS);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,120,1,false,true,true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,1,false,true,true));
        ServerLevel l=player.level();
        l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,player.getX(),player.getY()+1,player.getZ(),90,.65,.9,.65,.15);
        l.playSound(null,player.blockPosition(),SoundEvents.TOTEM_USE,SoundSource.PLAYERS,1F,.85F);
        player.displayClientMessage(Component.literal("GODFORGED saved you. Divine Reincarnation recharges for 5 minutes."),true);
        return false;
    }
}

/** VITALIS's server-side healing, defensive ability and resurrection grace period. */
final class VitalisGemAbilities{
    private static final long GENESIS_COOLDOWN=35L*20L,BASTION_COOLDOWN=90L*20L;
    private static final int BASTION_DURATION=8*20;
    private static final double PULSE_RADIUS=14.0D;
    private static final Map<UUID,BastionState> BASTIONS=new ConcurrentHashMap<>();
    private static final Map<UUID,Long> RESURRECTION_SHIELDS=new ConcurrentHashMap<>();
    private VitalisGemAbilities(){}
    static void start(ServerPlayer p,int ability){
        if(!GodforgedItems.isHoldingVitalis(p))return;
        if(ability==0)genesisPulse(p);else if(ability==1)lastBastion(p);
    }
    static void tick(MinecraftServer server){
        long now=server.overworld().getGameTime();
        RESURRECTION_SHIELDS.entrySet().removeIf(e->e.getValue()<=now);
        for(BastionState s:new ArrayList<>(BASTIONS.values())){
            ServerPlayer p=s.player;
            if(p.isRemoved()||!p.isAlive()||p.level()!=s.level||now>=s.endsAt){
                BASTIONS.remove(p.getUUID(),s);
                if(!p.isRemoved()&&p.isAlive())finishBastion(s);
                continue;
            }
            if((now&1L)==0L){
                s.level.sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),5,.7,.8,.7,.025);
                s.level.sendParticles(ParticleTypes.HEART,p.getX(),p.getY()+1,p.getZ(),1,.45,.55,.45,0);
            }
        }
    }
    static boolean handleIncomingDamage(ServerPlayer p,float amount){
        long now=p.level().getServer().overworld().getGameTime();
        Long shield=RESURRECTION_SHIELDS.get(p.getUUID());
        if(shield!=null&&shield>now)return true;
        if(shield!=null)RESURRECTION_SHIELDS.remove(p.getUUID(),shield);
        BastionState s=BASTIONS.get(p.getUUID());
        if(s!=null&&s.endsAt>now&&s.level==p.level())p.heal(Math.min(2.5F,Math.max(0,amount*.35F)));
        return false;
    }
    static void grantResurrectionShield(ServerPlayer p,int ticks){
        RESURRECTION_SHIELDS.put(p.getUUID(),p.level().getServer().overworld().getGameTime()+ticks);
    }
    private static long now(ServerPlayer p){return p.level().getServer().overworld().getGameTime();}
    private static boolean ready(ServerPlayer p,net.minecraft.core.component.DataComponentType<Long> component){
        long at=GodforgedItems.getHeldVitalisStack(p).getOrDefault(component,0L),t=now(p);
        if(t<at){p.displayClientMessage(Component.literal("Vitality recovering: "+Math.max(1,(at-t+19)/20)+"s remaining."),true);return false;}
        return true;
    }
    private static void genesisPulse(ServerPlayer caster){
        if(!ready(caster,GodforgedComponents.VITALIS_GENESIS_READY_AT))return;
        GodforgedItems.getHeldVitalisStack(caster).set(GodforgedComponents.VITALIS_GENESIS_READY_AT,now(caster)+GENESIS_COOLDOWN);
        ServerLevel l=caster.level();
        List<LivingEntity> nearby=l.getEntitiesOfClass(LivingEntity.class,caster.getBoundingBox().inflate(PULSE_RADIUS),
                e->e.isAlive()&&!e.isSpectator()&&e.distanceToSqr(caster)<=PULSE_RADIUS*PULSE_RADIUS);
        caster.heal(12F);cleanse(caster);
        caster.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,160,1,false,true,true));
        for(LivingEntity e:nearby){
            if(e==caster)continue;
            if(GodforgedItems.isTrusted(caster,e)){
                e.heal(12F);cleanse(e);e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,160,1,false,true,true));
            }else if(e.getType().is(EntityTypeTags.UNDEAD)){
                e.hurtServer(l,l.damageSources().playerAttack(caster),14F);
                Vec3 away=e.position().subtract(caster.position());
                if(away.lengthSqr()<.001)away=caster.getLookAngle();
                e.setDeltaMovement(away.normalize().scale(1.1).add(0,.65,0));e.hurtMarked=true;
            }
        }
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER,caster.getX(),caster.getY()+1,caster.getZ(),100,4.5,2,4.5,.12);
        l.sendParticles(ParticleTypes.HEART,caster.getX(),caster.getY()+1,caster.getZ(),35,3.5,1.8,3.5,0);
        l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,caster.getX(),caster.getY()+1,caster.getZ(),35,2.5,1.5,2.5,.12);
        l.playSound(null,caster.blockPosition(),SoundEvents.TOTEM_USE,SoundSource.PLAYERS,1.3F,1.35F);
        caster.displayClientMessage(Component.literal("GENESIS PULSE — LIFE RESTORED."),true);
    }
    private static void cleanse(LivingEntity e){
        e.removeEffect(MobEffects.BLINDNESS);e.removeEffect(MobEffects.DARKNESS);e.removeEffect(MobEffects.POISON);
        e.removeEffect(MobEffects.WITHER);e.removeEffect(MobEffects.WEAKNESS);e.removeEffect(MobEffects.SLOWNESS);
        e.removeEffect(MobEffects.MINING_FATIGUE);e.removeEffect(MobEffects.HUNGER);e.removeEffect(MobEffects.NAUSEA);
    }
    private static void lastBastion(ServerPlayer p){
        if(!ready(p,GodforgedComponents.VITALIS_BASTION_READY_AT))return;
        UUID id=p.getUUID();
        if(BASTIONS.containsKey(id)){p.displayClientMessage(Component.literal("Last Bastion is already active."),true);return;}
        GodforgedItems.getHeldVitalisStack(p).set(GodforgedComponents.VITALIS_BASTION_READY_AT,now(p)+BASTION_COOLDOWN);
        ServerLevel l=p.level();BASTIONS.put(id,new BastionState(p,l,now(p)+BASTION_DURATION));
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,BASTION_DURATION,1,false,true,true));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,BASTION_DURATION,2,false,true,true));
        l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,p.getX(),p.getY()+1,p.getZ(),80,1.2,1,1.2,.08);
        l.playSound(null,p.blockPosition(),SoundEvents.BEACON_ACTIVATE,SoundSource.PLAYERS,1.4F,1.4F);
        p.displayClientMessage(Component.literal("LAST BASTION — INCOMING FORCE BECOMES VITALITY."),true);
    }
    private static void finishBastion(BastionState s){
        ServerPlayer p=s.player;p.heal(8F);p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,100,1,false,true,true));
        s.level.sendParticles(ParticleTypes.HEART,p.getX(),p.getY()+1,p.getZ(),45,1,.9,1,0);
        s.level.sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),60,1.2,.9,1.2,.08);
        s.level.playSound(null,p.blockPosition(),SoundEvents.TOTEM_USE,SoundSource.PLAYERS,1F,1.25F);
    }
    private static final class BastionState{
        final ServerPlayer player;final ServerLevel level;final long endsAt;
        BastionState(ServerPlayer p,ServerLevel l,long end){player=p;level=l;endsAt=end;}
    }
}
