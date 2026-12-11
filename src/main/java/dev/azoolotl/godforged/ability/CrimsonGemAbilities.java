package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

public final class CrimsonGemAbilities {
    private static final long PURSUIT_COOLDOWN = 45L * 20L;
    private static final long CATACLYSM_COOLDOWN = 55L * 20L;
    private static final int ASCEND_TICKS = 12;
    private static final int PURSUIT_HITS = 5;
    // Heavy, empowered mace impact; damage is a fixed high-power smash approximation.
    private static final float DENSITY_II_MACE_DAMAGE = 34.0F;
    private static final double PURSUIT_KNOCKBACK = 3.4D;
    private static final double PURSUIT_LAUNCH = 2.7D;
    private static final double PURSUIT_TRACK_SPEED = 5.6D;
    private static final Map<UUID, PursuitState> PURSUITS = new ConcurrentHashMap<>();
    private static final Map<UUID, CataclysmState> CATACLYSMS = new ConcurrentHashMap<>();

    private CrimsonGemAbilities() {}

    public static void start(ServerPlayer player, int ability) {
        if (!GodforgedItems.isHoldingCrimson(player)) return;
        if (PURSUITS.containsKey(player.getUUID()) || CATACLYSMS.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Crimson power is already surging."), true);
            return;
        }
        if (ability == 0) startPursuit(player);
        else if (ability == 1) startCataclysm(player);
    }

    public static void tick(MinecraftServer server) {
        tickPursuits();
        tickCataclysms();
    }

    private static long worldTime(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }

    private static boolean checkCooldown(ServerPlayer player,
            net.minecraft.core.component.DataComponentType<Long> component) {
        var stack = GodforgedItems.getHeldCrimsonStack(player);
        long readyAt = stack.getOrDefault(component, 0L);
        long now = worldTime(player);
        if (now < readyAt) {
            long seconds = Math.max(1L, (readyAt - now + 19L) / 20L);
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Crimson energy recovering: " + seconds + "s remaining."), true);
            return false;
        }
        return true;
    }

    private static void startPursuit(ServerPlayer player) {
        if (!checkCooldown(player, GodforgedComponents.CRIMSON_PURSUIT_READY_AT)) return;
        ServerLevel level = player.level();
        LivingEntity target = findNearestTarget(player, level, 36.0D);
        if (target == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "No target is close enough for Crimson Pursuit."), true);
            return;
        }
        var stack = GodforgedItems.getHeldCrimsonStack(player);
        stack.set(GodforgedComponents.CRIMSON_PURSUIT_READY_AT, worldTime(player) + PURSUIT_COOLDOWN);
        PursuitState state = new PursuitState(player, level, target,
                player.noPhysics, player.isNoGravity(), player.getPose());
        PURSUITS.put(player.getUUID(), state);
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setPose(Pose.FALL_FLYING);
        player.fallDistance = 0.0F;
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS, 1.4F, 1.15F);
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(),
                player.getZ(), 24, 0.45D, 0.5D, 0.45D, 0.08D);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "CRIMSON PURSUIT — FIVE IMPACTS."), true);
    }

    private static void startCataclysm(ServerPlayer player) {
        if (!checkCooldown(player, GodforgedComponents.CRIMSON_CATACLYSM_READY_AT)) return;
        var stack = GodforgedItems.getHeldCrimsonStack(player);
        stack.set(GodforgedComponents.CRIMSON_CATACLYSM_READY_AT,
                worldTime(player) + CATACLYSM_COOLDOWN);
        ServerLevel level = player.level();
        CataclysmState state = new CataclysmState(player, level,
                player.noPhysics, player.isNoGravity(), player.getPose());
        CATACLYSMS.put(player.getUUID(), state);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.5F, 0.55F);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "CRIMSON CATACLYSM — THE GROUND TREMBLES."), true);
    }

    private static void tickPursuits() {
        for (PursuitState state : new ArrayList<>(PURSUITS.values())) {
            ServerPlayer player = state.player;
            if (!validCaster(player, state.level) || !GodforgedItems.isHoldingCrimson(player)) {
                finishPursuit(state);
                PURSUITS.remove(player.getUUID(), state);
                continue;
            }
            player.noPhysics = true;
            player.setNoGravity(true);
            player.setPose(Pose.FALL_FLYING);
            player.fallDistance = 0.0F;

            if (!validTarget(state.target, state.level) || GodforgedItems.isTrusted(player, state.target)) {
                finishPursuit(state);
                PURSUITS.remove(player.getUUID(), state);
                continue;
            }
            if (state.knockbackTicks > 0 && state.target.isAlive()) {
                // Reassert once after the hit tick so entity AI/client motion cannot immediately
                // swallow the burst. Keep both axes; do not normalize the original 3D dive vector.
                AbilityKnockback.launch(state.target, state.knockbackVelocity);
                state.knockbackVelocity = new Vec3(
                        state.knockbackVelocity.x * 0.82D,
                        Math.max(0.9D, state.knockbackVelocity.y * 0.78D),
                        state.knockbackVelocity.z * 0.82D);
                state.knockbackTicks--;
            }

            if (state.phase == PursuitPhase.ASCEND) {
                movePlayer(player, player.position().add(0.0D, 1.6D, 0.0D));
                state.phaseTicks++;
                if (state.phaseTicks >= ASCEND_TICKS) {
                    state.phase = PursuitPhase.DASH;
                    state.phaseTicks = 0;
                }
            } else {
                Vec3 targetPoint = state.target.position().add(0.0D,
                        state.target.getBbHeight() * 0.55D, 0.0D);
                Vec3 delta = targetPoint.subtract(player.position());
                double distance = delta.length();
                if (distance <= 2.35D) {
                    performMaceImpact(state);
                    if (!PURSUITS.containsKey(player.getUUID())) continue;
                } else {
                    Vec3 step = delta.normalize().scale(Math.min(PURSUIT_TRACK_SPEED, distance));
                    movePlayer(player, player.position().add(step));
                }
            }
            state.level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.3D,
                    player.getZ(), 4, 0.16D, 0.22D, 0.16D, 0.025D);
            state.level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 0.6D,
                    player.getZ(), 2, 0.12D, 0.18D, 0.12D, 0.02D);
        }
    }

    private static void performMaceImpact(PursuitState state) {
        ServerPlayer player = state.player;
        LivingEntity target = state.target;
        if (!validTarget(target, state.level) || GodforgedItems.isTrusted(player, target)) {
            finishPursuit(state);
            PURSUITS.remove(player.getUUID(), state);
            return;
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        // Flatten the direction before normalizing: the player is often directly above the
        // target during the dive, so a full 3D vector can produce almost no horizontal force.
        Vec3 horizontal = AbilityKnockback.horizontalAway(player, target, player.getLookAngle());
        Vec3 launch = horizontal.scale(4.6D).add(0.0D, 3.1D, 0.0D);
        target.hurtServer(state.level, state.level.damageSources().playerAttack(player),
                DENSITY_II_MACE_DAMAGE);
        if (target.isAlive()) {
            AbilityKnockback.launch(target, launch);
            state.knockbackVelocity = launch;
            state.knockbackTicks = 2;
        }

        state.level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                SoundSource.PLAYERS, 1.6F, 0.55F + state.hits * 0.08F);
        state.level.sendParticles(ParticleTypes.EXPLOSION, target.getX(),
                target.getY() + 0.65D, target.getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
        state.level.sendParticles(ParticleTypes.CRIT, target.getX(),
                target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                28, 0.65D, 0.55D, 0.65D, 0.12D);
        state.level.sendParticles(ParticleTypes.FLAME, target.getX(),
                target.getY() + 0.65D, target.getZ(), 18, 0.55D, 0.45D, 0.55D, 0.08D);

        state.hits++;
        if (state.hits >= PURSUIT_HITS || !target.isAlive()) {
            finishPursuit(state);
            PURSUITS.remove(player.getUUID(), state);
        } else {
            state.phase = PursuitPhase.ASCEND;
            state.phaseTicks = 0;
        }
    }

    private static void finishPursuit(PursuitState state) {
        ServerPlayer player = state.player;
        player.noPhysics = state.originalNoPhysics;
        player.setNoGravity(state.originalNoGravity);
        player.setPose(state.originalPose);
        player.fallDistance = 0.0F;
        if (!player.isRemoved() && player.isAlive()) player.setDeltaMovement(0.0D, 0.25D, 0.0D);
        state.level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS, 0.9F, 1.45F);
    }

    private static void tickCataclysms() {
        for (CataclysmState state : new ArrayList<>(CATACLYSMS.values())) {
            ServerPlayer player = state.player;
            if (!validCaster(player, state.level) || !GodforgedItems.isHoldingCrimson(player)) {
                finishCataclysm(state);
                CATACLYSMS.remove(player.getUUID(), state);
                continue;
            }

            if (!state.diving) {
                state.chargeTicks++;
                double radius = 1.1D + state.chargeTicks * 0.12D;
                if ((state.chargeTicks & 2) == 0) {
                    state.level.sendParticles(ParticleTypes.FLAME,
                            player.getX(), player.getY() + 0.8D, player.getZ(),
                            12, radius * 0.4D, 0.4D, radius * 0.4D, 0.035D);
                    state.level.sendParticles(ParticleTypes.CRIT,
                            player.getX(), player.getY() + 0.9D, player.getZ(),
                            8, radius * 0.35D, 0.35D, radius * 0.35D, 0.08D);
                }
                if (state.chargeTicks >= 14) {
                    Vec3 origin = player.position();
                    applyRadialImpact(state.level, player, origin, 12.0D, 12.0F, 2.2D);
                    LivingEntity target = findNearestTarget(player, state.level, 12.0D);
                    if (target == null) {
                        finishCataclysm(state);
                        CATACLYSMS.remove(player.getUUID(), state);
                        continue;
                    }
                    state.target = target;
                    state.diving = true;
                    player.noPhysics = true;
                    player.setNoGravity(true);
                    player.setPose(Pose.FALL_FLYING);
                    player.fallDistance = 0.0F;
                    movePlayer(player, target.position().add(0.0D, 8.0D, 0.0D));
                    state.level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                            SoundSource.PLAYERS, 1.3F, 0.75F);
                }
            } else {
                player.noPhysics = true;
                player.setNoGravity(true);
                player.setPose(Pose.FALL_FLYING);
                if (!validTarget(state.target, state.level)
                        || GodforgedItems.isTrusted(player, state.target)) {
                    finishCataclysm(state);
                    CATACLYSMS.remove(player.getUUID(), state);
                    continue;
                }
                Vec3 impactPoint = state.target.position().add(0.0D,
                        state.target.getBbHeight() * 0.45D, 0.0D);
                Vec3 delta = impactPoint.subtract(player.position());
                double distance = delta.length();
                if (distance <= 2.5D) {
                    applyRadialImpact(state.level, player, state.target.position(),
                            9.0D, 30.0F, 2.8D);
                    state.level.playSound(null, state.target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                            SoundSource.PLAYERS, 2.0F, 0.6F);
                    finishCataclysm(state);
                    CATACLYSMS.remove(player.getUUID(), state);
                } else {
                    Vec3 step = delta.normalize().scale(Math.min(4.3D, distance));
                    movePlayer(player, player.position().add(step));
                    state.level.sendParticles(ParticleTypes.FLAME, player.getX(),
                            player.getY() + 0.35D, player.getZ(),
                            5, 0.18D, 0.2D, 0.18D, 0.03D);
                }
            }
        }
    }

    private static void applyRadialImpact(ServerLevel level, ServerPlayer caster, Vec3 center,
            double radius, float damage, double verticalLaunch) {
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                area,
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator()
                        && !GodforgedItems.isTrusted(caster, entity)
                        && entity.position().distanceToSqr(center) <= radius * radius);
        for (LivingEntity target : targets) {
            target.hurtServer(level, level.damageSources().playerAttack(caster), damage);
            Vec3 away = new Vec3(target.getX() - center.x, 0.0D, target.getZ() - center.z);
            if (away.lengthSqr() < 0.0001D) away = AbilityKnockback.horizontalAway(caster, target, caster.getLookAngle());
            AbilityKnockback.launch(target, away.normalize().scale(2.5D)
                    .add(0.0D, verticalLaunch, 0.0D));
        }
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 0.4D, center.z,
                75, radius * 0.55D, 0.8D, radius * 0.55D, 0.14D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.4D, center.z,
                55, radius * 0.5D, 0.65D, radius * 0.5D, 0.07D);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.6D, center.z,
                3, radius * 0.25D, 0.35D, radius * 0.25D, 0.0D);
    }

    private static LivingEntity findNearestTarget(ServerPlayer player, ServerLevel level, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && !GodforgedItems.isTrusted(player, entity)
                        && entity.position().distanceToSqr(player.position()) <= radius * radius)
                .stream().min(Comparator.comparingDouble(entity -> player.distanceToSqr(entity)))
                .orElse(null);
    }

    private static void movePlayer(ServerPlayer player, Vec3 next) {
        Vec3 movement = next.subtract(player.position());
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setPose(Pose.FALL_FLYING);
        player.teleportTo(next.x, next.y, next.z);
        player.setDeltaMovement(movement);
        player.fallDistance = 0.0F;
    }

    private static boolean validCaster(ServerPlayer player, ServerLevel level) {
        return player.isAlive() && !player.isRemoved() && player.level() == level;
    }

    private static boolean validTarget(LivingEntity target, ServerLevel level) {
        return target != null && target.isAlive() && !target.isRemoved() && target.level() == level;
    }

    private static void finishCataclysm(CataclysmState state) {
        ServerPlayer player = state.player;
        player.noPhysics = state.originalNoPhysics;
        player.setNoGravity(state.originalNoGravity);
        player.setPose(state.originalPose);
        player.fallDistance = 0.0F;
        if (!player.isRemoved() && player.isAlive()) player.setDeltaMovement(0.0D, 0.2D, 0.0D);
    }

    private enum PursuitPhase { ASCEND, DASH }

    private static final class PursuitState {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final LivingEntity target;
        private final boolean originalNoPhysics;
        private final boolean originalNoGravity;
        private final Pose originalPose;
        private PursuitPhase phase = PursuitPhase.ASCEND;
        private int phaseTicks;
        private int hits;
        private int knockbackTicks;
        private Vec3 knockbackVelocity = Vec3.ZERO;

        private PursuitState(ServerPlayer player, ServerLevel level, LivingEntity target,
                boolean originalNoPhysics, boolean originalNoGravity, Pose originalPose) {
            this.player = player;
            this.level = level;
            this.target = target;
            this.originalNoPhysics = originalNoPhysics;
            this.originalNoGravity = originalNoGravity;
            this.originalPose = originalPose;
        }
    }

    private static final class CataclysmState {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final boolean originalNoPhysics;
        private final boolean originalNoGravity;
        private final Pose originalPose;
        private int chargeTicks;
        private boolean diving;
        private LivingEntity target;

        private CataclysmState(ServerPlayer player, ServerLevel level,
                boolean originalNoPhysics, boolean originalNoGravity, Pose originalPose) {
            this.player = player;
            this.level = level;
            this.originalNoPhysics = originalNoPhysics;
            this.originalNoGravity = originalNoGravity;
            this.originalPose = originalPose;
        }
    }
}
