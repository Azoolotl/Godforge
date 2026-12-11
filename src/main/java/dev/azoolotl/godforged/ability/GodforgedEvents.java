package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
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
import net.minecraft.world.item.ItemStack;

public final class GodforgedEvents {
    private static final long TOTEM_RECHARGE_TICKS = 5L * 60L * 20L;
    private static final int EFFECT_REFRESH_TICKS = 40;
    private static final int EFFECT_REFRESH_THRESHOLD = 15;
    private GodforgedEvents() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(GodforgedEvents::onServerTick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(GodforgedEvents::allowDamage);
        ServerLivingEntityEvents.ALLOW_DEATH.register(GodforgedEvents::allowDeath);
    }

    private static void onServerTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (GodforgedItems.isHeldBy(player)) {
                maintainEffect(player, MobEffects.SPEED, 1);
                maintainEffect(player, MobEffects.STRENGTH, 1);
                maintainEffect(player, MobEffects.RESISTANCE, 2);
                player.removeEffect(MobEffects.WITHER);
                player.clearFire();
                player.setAirSupply(player.getMaxAirSupply());
                if ((player.level().getGameTime() & 3L) == 0L) spawnAura(player);
            } else if (GodforgedItems.isHoldingCrimson(player)) {
                maintainEffect(player, MobEffects.STRENGTH, 1);
                maintainEffect(player, MobEffects.RESISTANCE, 1);
                if ((player.level().getGameTime() & 3L) == 0L) spawnCrimsonAura(player);
            } else if (GodforgedItems.isHoldingAzure(player)) {
                maintainEffect(player, MobEffects.SPEED, 2);
            }
        }
    }

    private static void maintainEffect(ServerPlayer player,
            net.minecraft.core.Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.getAmplifier() < amplifier
                || (current.getAmplifier() == amplifier && current.getDuration() < EFFECT_REFRESH_THRESHOLD)) {
            player.addEffect(new MobEffectInstance(effect, EFFECT_REFRESH_TICKS, amplifier, false, false, true));
        }
    }

    private static void spawnAura(ServerPlayer player) {
        ServerLevel level = player.level();
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double radius = 0.65 + player.getRandom().nextDouble() * 0.35;
        double x = player.getX() + Math.cos(angle) * radius;
        double z = player.getZ() + Math.sin(angle) * radius;
        double y = player.getY() + 0.35 + player.getRandom().nextDouble() * 1.45;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.015, 0.025, 0.015, 0.0);
        level.sendParticles(ParticleTypes.WITCH, x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
    }

    private static void spawnCrimsonAura(ServerPlayer player) {
        ServerLevel level = player.level();
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double radius = 0.55 + player.getRandom().nextDouble() * 0.55;
        double x = player.getX() + Math.cos(angle) * radius;
        double z = player.getZ() + Math.sin(angle) * radius;
        double y = player.getY() + 0.25 + player.getRandom().nextDouble() * 1.55;
        level.sendParticles(ParticleTypes.CRIT, x, y, z, 2, 0.035, 0.035, 0.035, 0.08);
        level.sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0.015, 0.025, 0.015, 0.0);
    }

    private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) return true;
        // Divine Ascension grants total immunity for its entire active flight window.
        if (GodforgedAbilities.isAscensionActive(player)) return false;
        if (!GodforgedItems.isHeldBy(player)) return true;
        return !(source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_DROWNING));
    }

    private static boolean allowDeath(LivingEntity entity, DamageSource source, float damageAmount) {
        if (!(entity instanceof ServerPlayer player)) return true;
        ItemStack artifact = GodforgedItems.getHeldStack(player);
        if (artifact.isEmpty()) return true;
        long now = player.level().getServer().overworld().getGameTime();
        long readyAt = artifact.getOrDefault(GodforgedComponents.TOTEM_READY_AT, 0L);
        if (now < readyAt) return true;

        artifact.set(GodforgedComponents.TOTEM_READY_AT, now + TOTEM_RECHARGE_TICKS);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, false, true, true));
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(), player.getY() + 1.0, player.getZ(), 90, 0.65, 0.9, 0.65, 0.15);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.85f);
        player.displayClientMessage(Component.literal(
                "GODFORGED saved you. Divine Reincarnation recharges for 5 minutes."), true);
        return false;
    }
}
