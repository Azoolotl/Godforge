package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class GodforgedAbilities {
    private static final long ASCENSION_COOLDOWN = 60L * 20L;
    private static final long PUNISHMENT_COOLDOWN = 35L * 20L;
    private static final int ASCENSION_DURATION = 7 * 20;
    private static final int LIFT_TICKS = 8;
    private static final int PUNCH_COUNT = 6;
    private static final int PUNCH_CYCLE_TICKS = 12;
    private static final int PUNCH_STUN_TICKS = 5;
    private static final double ASCENSION_SPEED = 2.35D;
    private static final double CLEAR_RADIUS = 1.55D;
    private static final double LIFT_HEIGHT = 5.0D;
    private static final double PUNCH_KNOCKBACK = 2.8D;

    private static final Map<UUID, FlightState> FLIGHTS = new ConcurrentHashMap<>();
    private static final Map<UUID, PunishmentState> PUNISHMENTS = new ConcurrentHashMap<>();

    private GodforgedAbilities() {}

    public static void start(ServerPlayer player, int ability) {
        if (ability == 0) startAscension(player);
        else if (ability == 1) startPunishment(player);
    }

    public static void tick(MinecraftServer server) {
        tickFlights();
        tickPunishments();
    }

    /** True while Divine Ascension is active; the bearer is completely damage-immune. */
    public static boolean isAscensionActive(ServerPlayer player) {
        return FLIGHTS.containsKey(player.getUUID());
    }

    private static long overworldTime(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }

    private static boolean checkCooldown(ServerPlayer player,
            net.minecraft.core.component.DataComponentType<Long> component) {
        var stack = GodforgedItems.getHeldStack(player);
        long now = overworldTime(player);
        long readyAt = stack.getOrDefault(component, 0L);
        if (now < readyAt) {
            long seconds = Math.max(1L, (readyAt - now + 19L) / 20L);
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Divine power recovering: " + seconds + "s remaining."), true);
            return false;
        }
        return true;
    }

    private static void startAscension(ServerPlayer player) {
        if (PUNISHMENTS.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Heaven's Punishment is still active."), true);
            return;
        }
        if (FLIGHTS.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Divine Ascension is already active."), true);
            return;
        }
        if (!checkCooldown(player, GodforgedComponents.ASCENSION_READY_AT)) return;

        var stack = GodforgedItems.getHeldStack(player);
        stack.set(GodforgedComponents.ASCENSION_READY_AT, overworldTime(player) + ASCENSION_COOLDOWN);
        ServerLevel level = player.level();
        FLIGHTS.put(player.getUUID(), new FlightState(player, level,
                level.getGameTime() + ASCENSION_DURATION, player.noPhysics,
                player.isNoGravity(), player.getPose()));
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setPose(Pose.FALL_FLYING);
        player.fallDistance = 0.0F;
        Vec3 direction = player.getLookAngle().normalize();
        player.setDeltaMovement(direction.scale(ASCENSION_SPEED));
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.4F, 0.65F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D,
                player.getZ(), 35, 0.8D, 0.8D, 0.8D, 0.12D);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "DIVINE ASCENSION — steer with your camera for 7 seconds."), true);
    }

    private static void startPunishment(ServerPlayer player) {
        if (FLIGHTS.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Divine Ascension is still active."), true);
            return;
        }
        if (PUNISHMENTS.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Heaven's Punishment is already active."), true);
            return;
        }
        if (!checkCooldown(player, GodforgedComponents.PUNISHMENT_READY_AT)) return;

        ServerLevel level = player.level();
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(18.0D),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && entity.distanceToSqr(player) <= 18.0D * 18.0D
                        && !GodforgedItems.isTrusted(player, entity));
        if (found.isEmpty()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "No living targets are within 18 blocks."), true);
            return;
        }

        List<PunishmentTarget> targets = new ArrayList<>();
        for (LivingEntity entity : found) targets.add(new PunishmentTarget(entity, entity.position()));
        var stack = GodforgedItems.getHeldStack(player);
        stack.set(GodforgedComponents.PUNISHMENT_READY_AT, overworldTime(player) + PUNISHMENT_COOLDOWN);
        PUNISHMENTS.put(player.getUUID(), new PunishmentState(player, level,
                level.getGameTime(), targets));
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS, 1.2F, 0.8F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0D,
                player.getZ(), 65, 1.2D, 0.8D, 1.2D, 0.08D);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "HEAVEN'S PUNISHMENT — SIX DIVINE STRIKES."), true);
    }

    private static void tickFlights() {
        for (FlightState state : new ArrayList<>(FLIGHTS.values())) {
            ServerPlayer player = state.player;
            if (!player.isAlive() || player.isRemoved() || player.level() != state.level
                    || !GodforgedItems.isHeldBy(player)) {
                finishFlight(state);
                FLIGHTS.remove(player.getUUID(), state);
                continue;
            }
            if (state.level.getGameTime() >= state.endsAt) {
                finishFlight(state);
                FLIGHTS.remove(player.getUUID(), state);
                continue;
            }

            // Move the server player explicitly. Velocity alone is overwritten by normal
            // player movement packets, which caused the old ability to leave the user in place.
            Vec3 direction = player.getLookAngle().normalize();
            if (direction.lengthSqr() < 0.001D) direction = new Vec3(0.0D, 0.0D, 1.0D);
            Vec3 next = player.position().add(direction.scale(ASCENSION_SPEED));
            player.noPhysics = true;
            player.setNoGravity(true);
            player.setPose(Pose.FALL_FLYING);
            player.teleportTo(next.x, next.y, next.z);
            player.setDeltaMovement(direction.scale(ASCENSION_SPEED));
            player.fallDistance = 0.0F;

            destroyFlightPath(state.level, player, direction);
            captureNearby(state, direction);
            if ((state.level.getGameTime() & 1L) == 0L) {
                state.level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.5D,
                        player.getZ(), 5, 0.35D, 0.45D, 0.35D, 0.035D);
            }
        }
    }

    private static void destroyFlightPath(ServerLevel level, ServerPlayer player, Vec3 direction) {
        Vec3 eye = player.getEyePosition();
        Set<BlockPos> visited = new HashSet<>();
        for (double distance = 0.0D; distance <= 3.8D; distance += 0.4D) {
            Vec3 center = eye.add(direction.scale(distance));
            BlockPos base = BlockPos.containing(center);
            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 2; y++) {
                    for (int z = -2; z <= 2; z++) {
                        BlockPos pos = base.offset(x, y, z);
                        if (pos.distToCenterSqr(center.x, center.y, center.z) > CLEAR_RADIUS * CLEAR_RADIUS
                                || !visited.add(pos)) continue;
                        if (level.getBlockEntity(pos) != null) continue;
                        BlockState block = level.getBlockState(pos);
                        if (!block.isAir() && block.getDestroySpeed(level, pos) >= 0.0F) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
    }

    private static void captureNearby(FlightState state, Vec3 direction) {
        ServerPlayer player = state.player;
        ServerLevel level = state.level;
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(1.8D),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && !GodforgedItems.isTrusted(player, entity));
        for (LivingEntity entity : nearby) {
            if (!state.carried.contains(entity)) state.carried.add(entity);
        }

        int slot = 0;
        for (Iterator<LivingEntity> it = state.carried.iterator(); it.hasNext();) {
            LivingEntity entity = it.next();
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != level
                    || GodforgedItems.isTrusted(player, entity)) {
                it.remove();
                continue;
            }
            double side = ((slot % 3) - 1) * 0.45D;
            double height = 0.35D + (slot % 4) * 0.28D;
            Vec3 anchor = player.position().subtract(direction.scale(1.05D))
                    .add(direction.z * side, height, -direction.x * side);
            entity.teleportTo(anchor.x, anchor.y, anchor.z);
            entity.setDeltaMovement(Vec3.ZERO);
            if ((level.getGameTime() % 10L) == 0L) {
                entity.hurtServer(level, level.damageSources().magic(), 7.0F);
                level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + 0.8D,
                        entity.getZ(), 5, 0.25D, 0.35D, 0.25D, 0.02D);
            }
            slot++;
        }
    }

    private static void finishFlight(FlightState state) {
        ServerPlayer player = state.player;
        player.noPhysics = state.originalNoPhysics;
        player.setNoGravity(state.originalNoGravity);
        player.setPose(state.originalPose);
        player.fallDistance = 0.0F;
        if (!player.isRemoved() && player.isAlive()) {
            player.setDeltaMovement(player.getLookAngle().normalize().scale(0.25D));
        }
        for (LivingEntity entity : state.carried) {
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != state.level
                    || GodforgedItems.isTrusted(player, entity)) continue;
            Vec3 away = entity.position().subtract(player.position());
            if (away.lengthSqr() < 0.01D) away = player.getLookAngle();
            Vec3 launch = away.normalize().scale(1.65D).add(0.0D, 0.75D, 0.0D);
            AbilityKnockback.launch(entity, launch);
        }
        state.level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS, 1.0F, 1.25F);
        state.level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.8D,
                player.getZ(), 8, 0.8D, 0.8D, 0.8D, 0.0D);
    }

    private static void tickPunishments() {
        for (PunishmentState state : new ArrayList<>(PUNISHMENTS.values())) {
            ServerPlayer caster = state.caster;
            long elapsed = state.level.getGameTime() - state.startedAt;
            long totalDuration = LIFT_TICKS + (long) PUNCH_COUNT * PUNCH_CYCLE_TICKS;
            if (!caster.isAlive() || caster.isRemoved() || caster.level() != state.level
                    || !GodforgedItems.isHeldBy(caster) || elapsed >= totalDuration) {
                releasePunishmentTargets(state);
                PUNISHMENTS.remove(caster.getUUID(), state);
                continue;
            }

            if (elapsed < LIFT_TICKS) {
                double lift = LIFT_HEIGHT * (elapsed + 1.0D) / LIFT_TICKS;
                for (PunishmentTarget target : state.targets) {
                    if (!validTarget(target, state.level) || GodforgedItems.isTrusted(caster, target.entity)) continue;
                    Vec3 origin = target.original;
                    target.entity.teleportTo(origin.x, origin.y + lift, origin.z);
                    target.entity.setDeltaMovement(Vec3.ZERO);
                }
                continue;
            }

            long actionTick = elapsed - LIFT_TICKS;
            int punchIndex = (int) (actionTick / PUNCH_CYCLE_TICKS);
            int cycleTick = (int) (actionTick % PUNCH_CYCLE_TICKS);
            if (punchIndex >= PUNCH_COUNT) {
                releasePunishmentTargets(state);
                PUNISHMENTS.remove(caster.getUUID(), state);
                continue;
            }

            if (cycleTick == 0) {
                caster.swing(InteractionHand.MAIN_HAND, true);
                state.level.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                        SoundSource.PLAYERS, 1.1F, 0.65F + punchIndex * 0.09F);
                for (PunishmentTarget target : state.targets) {
                    if (!validTarget(target, state.level) || GodforgedItems.isTrusted(caster, target.entity)) continue;
                    Vec3 hover = target.original.add(0.0D, LIFT_HEIGHT, 0.0D);
                    target.entity.teleportTo(hover.x, hover.y, hover.z);
                    Vec3 away = target.entity.position().subtract(caster.position());
                    if (away.lengthSqr() < 0.01D) away = caster.getLookAngle();
                    Vec3 direction = away.normalize();
                    target.entity.hurtServer(state.level, state.level.damageSources().playerAttack(caster), 9.0F);
                    AbilityKnockback.launch(target.entity, direction.scale(PUNCH_KNOCKBACK)
                            .add(0.0D, 0.85D, 0.0D));
                    target.stunPosition = null;
                    state.level.sendParticles(ParticleTypes.CRIT, target.entity.getX(),
                            target.entity.getY() + target.entity.getBbHeight() * 0.55D,
                            target.entity.getZ(), 18, 0.45D, 0.45D, 0.45D, 0.08D);
                    state.level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.entity.getX(),
                            target.entity.getY() + 1.0D, target.entity.getZ(), 2,
                            0.2D, 0.2D, 0.2D, 0.0D);
                }
            } else if (cycleTick >= 4 && cycleTick < 4 + PUNCH_STUN_TICKS) {
                for (PunishmentTarget target : state.targets) {
                    if (!validTarget(target, state.level) || GodforgedItems.isTrusted(caster, target.entity)) continue;
                    if (target.stunPosition == null) target.stunPosition = target.entity.position();
                    Vec3 hold = target.stunPosition;
                    target.entity.teleportTo(hold.x, hold.y, hold.z);
                    target.entity.setDeltaMovement(Vec3.ZERO);
                }
            } else if (cycleTick > 4 + PUNCH_STUN_TICKS && punchIndex < PUNCH_COUNT - 1) {
                for (PunishmentTarget target : state.targets) {
                    if (!validTarget(target, state.level) || GodforgedItems.isTrusted(caster, target.entity)) continue;
                    Vec3 hover = target.original.add(0.0D, LIFT_HEIGHT, 0.0D);
                    target.entity.teleportTo(hover.x, hover.y, hover.z);
                    target.entity.setDeltaMovement(Vec3.ZERO);
                    target.stunPosition = null;
                }
            }
        }
    }

    private static boolean validTarget(PunishmentTarget target, ServerLevel level) {
        return target.entity.isAlive() && !target.entity.isRemoved() && target.entity.level() == level;
    }

    private static void releasePunishmentTargets(PunishmentState state) {
        for (PunishmentTarget target : state.targets) {
            if (!validTarget(target, state.level) || GodforgedItems.isTrusted(state.caster, target.entity)) continue;
            // Return to the original horizontal position above its starting point, then let gravity act.
            Vec3 fallStart = target.original.add(0.0D, LIFT_HEIGHT, 0.0D);
            target.entity.teleportTo(fallStart.x, fallStart.y, fallStart.z);
            target.entity.setDeltaMovement(Vec3.ZERO);
            target.entity.fallDistance = 0.0F;
        }
        state.level.playSound(null, state.caster.blockPosition(), SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS, 1.35F, 0.75F);
        state.level.sendParticles(ParticleTypes.EXPLOSION, state.caster.getX(),
                state.caster.getY() + 1.0D, state.caster.getZ(), 14,
                1.5D, 1.0D, 1.5D, 0.04D);
    }

    private static final class FlightState {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final long endsAt;
        private final boolean originalNoPhysics;
        private final boolean originalNoGravity;
        private final Pose originalPose;
        private final List<LivingEntity> carried = new ArrayList<>();

        private FlightState(ServerPlayer player, ServerLevel level, long endsAt,
                boolean originalNoPhysics, boolean originalNoGravity, Pose originalPose) {
            this.player = player;
            this.level = level;
            this.endsAt = endsAt;
            this.originalNoPhysics = originalNoPhysics;
            this.originalNoGravity = originalNoGravity;
            this.originalPose = originalPose;
        }
    }

    private static final class PunishmentTarget {
        private final LivingEntity entity;
        private final Vec3 original;
        private Vec3 stunPosition;

        private PunishmentTarget(LivingEntity entity, Vec3 original) {
            this.entity = entity;
            this.original = original;
        }
    }

    private static final class PunishmentState {
        private final ServerPlayer caster;
        private final ServerLevel level;
        private final long startedAt;
        private final List<PunishmentTarget> targets;

        private PunishmentState(ServerPlayer caster, ServerLevel level, long startedAt,
                List<PunishmentTarget> targets) {
            this.caster = caster;
            this.level = level;
            this.startedAt = startedAt;
            this.targets = targets;
        }
    }
}
