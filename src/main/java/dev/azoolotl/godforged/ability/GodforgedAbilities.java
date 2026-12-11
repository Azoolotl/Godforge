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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GodforgedAbilities {
    private static final long ASCENSION_COOLDOWN = 60L * 20L;
    private static final long PUNISHMENT_COOLDOWN = 35L * 20L;
    private static final int ASCENSION_DURATION = 7 * 20;
    private static final int PUNISHMENT_DURATION = 50;
    private static final double ASCENSION_SPEED = 2.2D;
    private static final double CLEAR_RADIUS = 1.45D;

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
                level.getGameTime() + ASCENSION_DURATION, player.noPhysics, player.isNoGravity()));
        player.noPhysics = true;
        player.setNoGravity(true);
        player.fallDistance = 0.0F;
        player.setDeltaMovement(player.getLookAngle().normalize().scale(ASCENSION_SPEED));
        player.hasImpulse = true;
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.4F, 0.65F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D,
                player.getZ(), 35, 0.8D, 0.8D, 0.8D, 0.12D);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "DIVINE ASCENSION — steer with your camera for 7 seconds."), true);
    }

    private static void startPunishment(ServerPlayer player) {
        if (PUNISHMENTS.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Heaven's Punishment is already active."), true);
            return;
        }
        if (!checkCooldown(player, GodforgedComponents.PUNISHMENT_READY_AT)) return;

        ServerLevel level = player.level();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(18.0D),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator()
                        && entity.distanceToSqr(player) <= 18.0D * 18.0D);
        if (targets.isEmpty()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "No living targets are within 18 blocks."), true);
            return;
        }

        var stack = GodforgedItems.getHeldStack(player);
        stack.set(GodforgedComponents.PUNISHMENT_READY_AT, overworldTime(player) + PUNISHMENT_COOLDOWN);
        PUNISHMENTS.put(player.getUUID(), new PunishmentState(player, level,
                level.getGameTime(), targets));
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS, 1.2F, 0.8F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0D,
                player.getZ(), 65, 1.2D, 0.8D, 1.2D, 0.08D);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "HEAVEN'S PUNISHMENT — the force has seized " + targets.size() + " target(s)."), true);
    }

    private static void tickFlights() {
        Iterator<FlightState> iterator = FLIGHTS.values().iterator();
        while (iterator.hasNext()) {
            FlightState state = iterator.next();
            ServerPlayer player = state.player;
            if (!player.isAlive() || player.isRemoved() || player.level() != state.level
                    || !GodforgedItems.isHeldBy(player)) {
                finishFlight(state);
                iterator.remove();
                continue;
            }
            if (state.level.getGameTime() >= state.endsAt) {
                finishFlight(state);
                iterator.remove();
                continue;
            }

            Vec3 direction = player.getLookAngle().normalize();
            if (direction.lengthSqr() < 0.001D) direction = new Vec3(0.0D, 0.0D, 1.0D);
            player.noPhysics = true;
            player.setNoGravity(true);
            player.setDeltaMovement(direction.scale(ASCENSION_SPEED));
            player.hasImpulse = true;
            player.fallDistance = 0.0F;

            destroyFlightPath(state.level, player, direction);
            captureNearby(state, direction);
        }
    }

    private static void destroyFlightPath(ServerLevel level, ServerPlayer player, Vec3 direction) {
        Vec3 eye = player.getEyePosition();
        Set<BlockPos> visited = new HashSet<>();
        for (double distance = 0.5D; distance <= 3.6D; distance += 0.45D) {
            Vec3 center = eye.add(direction.scale(distance));
            int bx = BlockPos.containing(center.x, center.y, center.z).getX();
            int by = BlockPos.containing(center.x, center.y, center.z).getY();
            int bz = BlockPos.containing(center.x, center.y, center.z).getZ();
            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 2; y++) {
                    for (int z = -2; z <= 2; z++) {
                        BlockPos pos = new BlockPos(bx + x, by + y, bz + z);
                        if (pos.distToCenterSqr(center.x, center.y, center.z) > CLEAR_RADIUS * CLEAR_RADIUS
                                || !visited.add(pos)) continue;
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
                entity -> entity != player && entity.isAlive() && !entity.isSpectator());
        for (LivingEntity entity : nearby) {
            if (!state.carried.contains(entity)) state.carried.add(entity);
        }

        int slot = 0;
        for (Iterator<LivingEntity> it = state.carried.iterator(); it.hasNext();) {
            LivingEntity entity = it.next();
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != level) {
                it.remove();
                continue;
            }
            double side = ((slot % 3) - 1) * 0.45D;
            double height = 0.35D + (slot % 4) * 0.28D;
            Vec3 anchor = player.position().subtract(direction.scale(1.05D))
                    .add(direction.z * side, height, -direction.x * side);
            entity.teleportTo(anchor.x, anchor.y, anchor.z);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hasImpulse = true;
            if ((level.getGameTime() % 10L) == 0L) {
                entity.hurtServer(level, level.damageSources().magic(), 3.0F);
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
        player.fallDistance = 0.0F;
        if (!player.isRemoved() && player.isAlive()) {
            player.setDeltaMovement(player.getLookAngle().normalize().scale(0.25D));
            player.hasImpulse = true;
        }
        for (LivingEntity entity : state.carried) {
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != state.level) continue;
            Vec3 away = entity.position().subtract(player.position());
            if (away.lengthSqr() < 0.01D) away = player.getLookAngle();
            Vec3 launch = away.normalize().scale(1.65D).add(0.0D, 0.75D, 0.0D);
            entity.setDeltaMovement(launch);
            entity.hasImpulse = true;
        }
        state.level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.0F, 1.25F);
        state.level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.8D,
                player.getZ(), 8, 0.8D, 0.8D, 0.8D, 0.0D);
    }

    private static void tickPunishments() {
        Iterator<PunishmentState> iterator = PUNISHMENTS.values().iterator();
        while (iterator.hasNext()) {
            PunishmentState state = iterator.next();
            ServerPlayer caster = state.caster;
            long elapsed = state.level.getGameTime() - state.startedAt;
            if (!caster.isAlive() || caster.isRemoved() || caster.level() != state.level
                    || elapsed >= PUNISHMENT_DURATION) {
                flingTargets(state);
                iterator.remove();
                continue;
            }

            for (LivingEntity target : state.targets) {
                if (!target.isAlive() || target.isRemoved() || target.level() != state.level) continue;
                Vec3 velocity = target.getDeltaMovement();
                target.setDeltaMovement(velocity.x * 0.35D, 0.78D, velocity.z * 0.35D);
                target.hasImpulse = true;
                if (elapsed % 10L == 0L) {
                    target.hurtServer(state.level, state.level.damageSources().magic(), 3.0F);
                    state.level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 0.7D,
                            target.getZ(), 7, 0.3D, 0.25D, 0.3D, 0.025D);
                    state.level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                            SoundSource.PLAYERS, 0.65F, 0.65F + (float) (elapsed % 3L) * 0.1F);
                }
            }
        }
    }

    private static void flingTargets(PunishmentState state) {
        ServerPlayer caster = state.caster;
        for (LivingEntity target : state.targets) {
            if (!target.isAlive() || target.isRemoved() || target.level() != state.level) continue;
            Vec3 away = target.position().subtract(caster.position());
            if (away.lengthSqr() < 0.01D) away = caster.getLookAngle();
            Vec3 launch = away.normalize().scale(2.25D).add(0.0D, 1.05D, 0.0D);
            target.setDeltaMovement(launch);
            target.hasImpulse = true;
        }
        state.level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.35F, 0.75F);
        state.level.sendParticles(ParticleTypes.EXPLOSION, caster.getX(), caster.getY() + 1.0D,
                caster.getZ(), 14, 1.5D, 1.0D, 1.5D, 0.04D);
    }

    private static final class FlightState {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final long endsAt;
        private final boolean originalNoPhysics;
        private final boolean originalNoGravity;
        private final List<LivingEntity> carried = new ArrayList<>();

        private FlightState(ServerPlayer player, ServerLevel level, long endsAt,
                boolean originalNoPhysics, boolean originalNoGravity) {
            this.player = player;
            this.level = level;
            this.endsAt = endsAt;
            this.originalNoPhysics = originalNoPhysics;
            this.originalNoGravity = originalNoGravity;
        }
    }

    private static final class PunishmentState {
        private final ServerPlayer caster;
        private final ServerLevel level;
        private final long startedAt;
        private final List<LivingEntity> targets;

        private PunishmentState(ServerPlayer caster, ServerLevel level, long startedAt,
                List<LivingEntity> targets) {
            this.caster = caster;
            this.level = level;
            this.startedAt = startedAt;
            this.targets = targets;
        }
    }
}
