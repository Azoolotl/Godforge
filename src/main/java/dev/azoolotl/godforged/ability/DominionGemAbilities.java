package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.data.GodforgedWorldData;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;

public final class DominionGemAbilities {
    private static final String SUMMON_TAG = "godforged_dominion_summon";
    private static final String OWNER_PREFIX = "godforged_dominion_owner:";
    private static final String BRUTE_TAG = "godforged_dominion_brute";
    private static final String WARDEN_TAG = "godforged_dominion_warden";
    private static final double HUNT_RANGE = 40.0D;

    private DominionGemAbilities() {}

    public static void start(ServerPlayer owner, int ability) {
        if (!GodforgedItems.isHoldingDominion(owner)) return;
        if (ability == 0) summonBrutes(owner);
        else if (ability == 1) summonWarden(owner);
    }

    private static void summonBrutes(ServerPlayer owner) {
        MinecraftServer server = owner.level().getServer();
        int existing = countSummons(server, owner.getUUID(), BRUTE_TAG);
        int toSpawn = Math.max(0, 5 - existing);
        if (toSpawn == 0) {
            owner.displayClientMessage(Component.literal("Your Brute Legion is already at full strength."), true);
            return;
        }
        ServerLevel level = owner.level();
        int spawned = 0;
        for (int i = 0; i < toSpawn; i++) {
            double angle = (Math.PI * 2.0D * i / toSpawn) + owner.getRandom().nextDouble() * 0.25D;
            double radius = 2.0D + (i % 2) * 0.8D;
            PiglinBrute brute = EntityType.PIGLIN_BRUTE.create(level, EntitySpawnReason.TRIGGERED);
            if (brute == null) continue;
            brute.setPos(owner.getX() + Math.cos(angle) * radius, owner.getY(),
                    owner.getZ() + Math.sin(angle) * radius);
            brute.setImmuneToZombification(true);
            brute.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
            brute.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, false, false, true));
            brute.setPersistenceRequired();
            markSummon(brute, owner.getUUID(), BRUTE_TAG);
            if (level.addFreshEntity(brute)) {
                spawned++;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, brute.getX(), brute.getY() + 1.0D,
                        brute.getZ(), 18, 0.35D, 0.6D, 0.35D, 0.025D);
            }
        }
        level.sendParticles(ParticleTypes.SOUL, owner.getX(), owner.getY() + 1.0D, owner.getZ(),
                45, 1.2D, 0.8D, 1.2D, 0.04D);
        owner.displayClientMessage(Component.literal("BRUTE LEGION — " + spawned + " loyal warriors answer the call."), true);
    }

    private static void summonWarden(ServerPlayer owner) {
        MinecraftServer server = owner.level().getServer();
        if (countSummons(server, owner.getUUID(), WARDEN_TAG) > 0) {
            owner.displayClientMessage(Component.literal("Your Warden is already bound to you."), true);
            return;
        }
        ServerLevel level = owner.level();
        BlockPos spawnPos = findSafeWardenSpawn(level, owner);
        if (spawnPos == null) {
            owner.displayClientMessage(Component.literal("No safe, dry space nearby to summon your Warden."), true);
            return;
        }
        Warden warden = EntityType.WARDEN.create(level, EntitySpawnReason.TRIGGERED);
        if (warden == null) return;
        warden.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        warden.setPersistenceRequired();
        // Wardens ignore PersistenceRequired while their calm burrow timer is active.
        // A custom name prevents that special burrow-and-despawn behaviour.
        warden.setCustomName(Component.literal("Dominion Warden"));
        warden.setCustomNameVisible(false);
        markSummon(warden, owner.getUUID(), WARDEN_TAG);
        if (!level.addFreshEntity(warden)) {
            owner.displayClientMessage(Component.literal("The Warden could not enter this location."), true);
            return;
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(), warden.getY() + 1.0D,
                warden.getZ(), 70, 1.0D, 1.0D, 1.0D, 0.06D);
        owner.displayClientMessage(Component.literal("WARDEN'S DECREE — An ancient guardian is bound to your will."), true);
    }

    private static BlockPos findSafeWardenSpawn(ServerLevel level, ServerPlayer owner) {
        BlockPos origin = owner.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx * dx + dz * dz < 4) continue;
                    BlockPos feet = origin.offset(dx, dy, dz);
                    BlockPos floor = feet.below();
                    if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) continue;
                    boolean clear = true;
                    for (int height = 0; height < 3; height++) {
                        BlockPos space = feet.above(height);
                        if (!level.getBlockState(space).isAir() || !level.getFluidState(space).isEmpty()) {
                            clear = false;
                            break;
                        }
                    }
                    if (!clear) continue;
                    double distance = feet.getCenter().distanceToSqr(owner.position());
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = feet;
                    }
                }
            }
        }
        return best;
    }

    private static void markSummon(Entity entity, UUID owner, String typeTag) {
        entity.addTag(SUMMON_TAG);
        entity.addTag(OWNER_PREFIX + owner);
        entity.addTag(typeTag);
    }

    private static int countSummons(MinecraftServer server, UUID owner, String typeTag) {
        int count = 0;
        String ownerTag = OWNER_PREFIX + owner;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity.isAlive() && entity.getTags().contains(SUMMON_TAG)
                        && entity.getTags().contains(ownerTag) && entity.getTags().contains(typeTag)) count++;
            }
        }
        return count;
    }

    public static void tick(MinecraftServer server) {
        clearOwnedWardenDarkness(server);
        if ((server.overworld().getGameTime() % 5L) != 0L) return;
        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> loaded = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity.getTags().contains(SUMMON_TAG)) loaded.add(entity);
            }
            for (Entity entity : loaded) {
                if (!(entity instanceof Mob mob) || !mob.isAlive()) continue;
                UUID ownerId = readOwner(mob);
                if (ownerId == null) continue;

                if (mob instanceof PiglinBrute brute) {
                    maintainBruteEquipment(brute);
                    UUID angryAt = brute.getBrain().getMemory(MemoryModuleType.ANGRY_AT).orElse(null);
                    if (angryAt != null && isProtectedPlayer(server, ownerId, angryAt)) {
                        brute.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
                        brute.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                        brute.setTarget(null);
                    }
                } else if (mob instanceof Warden warden) {
                    clearWardenFriendlyAnger(server, level, ownerId, warden);
                    LivingEntity currentWardenTarget = warden.getTarget();
                    if (isProtectedTarget(warden, currentWardenTarget)) {
                        warden.clearAnger(currentWardenTarget);
                        warden.setAttackTarget(null);
                    }
                }

                LivingEntity current;
                if (mob instanceof PiglinBrute brute) {
                    current = brute.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
                } else if (mob instanceof Warden warden) {
                    current = warden.getTarget();
                } else {
                    current = mob.getTarget();
                }
                if (isValidTarget(server, ownerId, current, mob)) continue;
                LivingEntity target = findTarget(server, level, ownerId, mob);
                if (mob instanceof PiglinBrute brute) {
                    brute.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
                    brute.setTarget(target);
                } else if (mob instanceof Warden warden) {
                    warden.setAttackTarget(target);
                    if (target != null) warden.increaseAngerAt(target, 150, true);
                } else {
                    mob.setTarget(target);
                }
            }
        }
    }

    private static void maintainBruteEquipment(PiglinBrute brute) {
        if (!brute.getMainHandItem().is(Items.DIAMOND_AXE)) {
            brute.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
        }
        MobEffectInstance speed = brute.getEffect(MobEffects.SPEED);
        if (speed == null || speed.getAmplifier() < 1 || speed.getDuration() < 100) {
            brute.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, false, false, true));
        }
    }

    private static boolean isProtectedPlayer(MinecraftServer server, UUID owner, UUID playerId) {
        if (owner.equals(playerId)) return true;
        return GodforgedWorldData.get(server).isTrusted(owner, playerId);
    }

    private static void clearWardenFriendlyAnger(MinecraftServer server, ServerLevel level,
            UUID owner, Warden warden) {
        ServerPlayer ownerPlayer = server.getPlayerList().getPlayer(owner);
        if (ownerPlayer != null && ownerPlayer.level() == level) warden.clearAnger(ownerPlayer);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() == level && isProtectedPlayer(server, owner, player.getUUID())) {
                warden.clearAnger(player);
            }
        }
    }

    private static void clearOwnedWardenDarkness(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<Warden> nearby = player.level().getEntitiesOfClass(Warden.class,
                    player.getBoundingBox().inflate(20.0D),
                    warden -> warden.getTags().contains(SUMMON_TAG)
                            && warden.getTags().contains(OWNER_PREFIX + player.getUUID())
                            && warden.distanceToSqr(player) <= 20.0D * 20.0D);
            if (!nearby.isEmpty()) player.removeEffect(MobEffects.DARKNESS);
        }
    }

    public static boolean blocksOwnerInflictedDamage(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof PiglinBrute brute)
                || !brute.getTags().contains(SUMMON_TAG)
                || !brute.getTags().contains(BRUTE_TAG)) return false;
        UUID owner = readOwner(brute);
        Entity attacker = source.getEntity();
        if (owner == null || !(attacker instanceof ServerPlayer player)) return false;
        return isProtectedPlayer(player.level().getServer(), owner, player.getUUID());
    }

    public static boolean isOwnedBrute(PiglinBrute brute) {
        return brute.getTags().contains(SUMMON_TAG) && brute.getTags().contains(BRUTE_TAG)
                && readOwner(brute) != null;
    }

    public static boolean isOwnedWarden(Warden warden) {
        return warden.getTags().contains(SUMMON_TAG) && warden.getTags().contains(WARDEN_TAG)
                && readOwner(warden) != null;
    }

    public static boolean isProtectedTarget(Entity summon, Entity target) {
        if (summon == null || target == null || !summon.getTags().contains(SUMMON_TAG)) return false;
        UUID owner = readOwner(summon);
        if (owner == null) return false;
        if (target.getUUID().equals(owner)) return true;
        if (target.getTags().contains(SUMMON_TAG) && target.getTags().contains(OWNER_PREFIX + owner)) return true;
        return target instanceof ServerPlayer player
                && summon.level() instanceof ServerLevel level
                && isProtectedPlayer(level.getServer(), owner, player.getUUID());
    }

    private static LivingEntity findTarget(MinecraftServer server, ServerLevel level, UUID owner, Mob mob) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(HUNT_RANGE),
                candidate -> isValidTarget(server, owner, candidate, mob));
        return targets.stream().min((a, b) -> Double.compare(
                mob.distanceToSqr(a), mob.distanceToSqr(b))).orElse(null);
    }

    private static boolean isValidTarget(MinecraftServer server, UUID owner, LivingEntity target, Mob summon) {
        if (target == null || !target.isAlive() || target.isRemoved() || target.isSpectator()
                || target == summon || target.getUUID().equals(owner)) return false;
        if (target.getTags().contains(SUMMON_TAG)
                && target.getTags().contains(OWNER_PREFIX + owner)) return false;
        if (target instanceof ServerPlayer player
                && GodforgedWorldData.get(server).isTrusted(owner, player.getUUID())) return false;
        return summon.distanceToSqr(target) <= HUNT_RANGE * HUNT_RANGE;
    }

    private static UUID readOwner(Entity entity) {
        for (String tag : entity.getTags()) {
            if (!tag.startsWith(OWNER_PREFIX)) continue;
            try { return UUID.fromString(tag.substring(OWNER_PREFIX.length())); }
            catch (IllegalArgumentException ignored) { return null; }
        }
        return null;
    }

    public static boolean protectsFrom(Mob attacker, LivingEntity victim) {
        if (!attacker.getTags().contains(SUMMON_TAG)) return false;
        UUID owner = readOwner(attacker);
        if (owner == null || victim.getUUID().equals(owner)) return true;
        return victim instanceof ServerPlayer player
                && GodforgedWorldData.get(player.level().getServer()).isTrusted(owner, player.getUUID());
    }

    public static void dismissAll(MinecraftServer server, UUID owner) {
        String ownerTag = OWNER_PREFIX + owner;
        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> remove = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity.getTags().contains(SUMMON_TAG) && entity.getTags().contains(ownerTag)) remove.add(entity);
            }
            remove.forEach(Entity::discard);
        }
    }
}
