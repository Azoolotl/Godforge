package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.data.GodforgedWorldData;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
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
        Warden warden = EntityType.WARDEN.create(level, EntitySpawnReason.TRIGGERED);
        if (warden == null) return;
        warden.setPos(owner.getX() + 2.0D, owner.getY(), owner.getZ() + 2.0D);
        warden.setPersistenceRequired();
        markSummon(warden, owner.getUUID(), WARDEN_TAG);
        level.addFreshEntity(warden);
        level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(), warden.getY() + 1.0D,
                warden.getZ(), 70, 1.0D, 1.0D, 1.0D, 0.06D);
        owner.displayClientMessage(Component.literal("WARDEN'S DECREE — An ancient guardian is bound to your will."), true);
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
                } else {
                    mob.setTarget(target);
                }
            }
        }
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
