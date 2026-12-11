package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative Cataclysm abilities. */
public final class CataclysmGemAbilities {
    private static final String CATACLYSM_TNT_TAG = "godforged_cataclysm_tnt";
    private static final long ORBITAL_COOLDOWN = 90L * 20L;
    private static final long STAB_COOLDOWN = 140L * 20L;
    private static final double TARGET_RANGE = 40.0D;
    private static final double STAB_RANGE = 96.0D;
    private static final int TNT_FUSE = 100;
    private static final int MAX_COLUMN_BLASTS = 52;
    private static final Set<PrimedTnt> ACTIVE_TNT = ConcurrentHashMap.newKeySet();

    private CataclysmGemAbilities() {}

    public static void start(ServerPlayer caster, int ability) {
        if (!GodforgedItems.isHoldingCataclysm(caster)) return;
        if (ability == 0) orbitalStrike(caster);
        else if (ability == 1) stabShot(caster);
    }

    public static void tick(MinecraftServer server) {
        for (PrimedTnt tnt : new ArrayList<>(ACTIVE_TNT)) {
            if (tnt.isRemoved() || !tnt.isAlive()) {
                ACTIVE_TNT.remove(tnt);
            } else if (tnt.onGround() && tnt.getFuse() > 0) {
                tnt.setFuse(0);
            }
        }
    }

    public static boolean blocksFriendlyFire(LivingEntity victim, DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof PrimedTnt tnt && tnt.getTags().contains(CATACLYSM_TNT_TAG)
                && tnt.getOwner() instanceof ServerPlayer owner && isProtected(owner, victim)) return true;
        Entity causing = source.getEntity();
        return causing instanceof ServerPlayer owner && GodforgedItems.isHoldingCataclysm(owner)
                && isProtected(owner, victim);
    }

    private static boolean isProtected(ServerPlayer owner, LivingEntity victim) {
        return victim == owner || victim.getUUID().equals(owner.getUUID())
                || GodforgedItems.isTrusted(owner, victim);
    }

    private static long now(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }

    private static boolean ready(ServerPlayer player,
            net.minecraft.core.component.DataComponentType<Long> component, long cooldown) {
        long at = GodforgedItems.getHeldCataclysmStack(player).getOrDefault(component, 0L);
        long current = now(player);
        if (current < at) {
            player.displayClientMessage(Component.literal("Cataclysm recharging: "
                    + Math.max(1L, (at - current + 19L) / 20L) + "s remaining."), true);
            return false;
        }
        return true;
    }

    private static void orbitalStrike(ServerPlayer caster) {
        if (!ready(caster, GodforgedComponents.CATACLYSM_ORBITAL_READY_AT, ORBITAL_COOLDOWN)) return;
        ServerLevel level = caster.level();
        LivingEntity target = findNearestTarget(caster, level, TARGET_RANGE);
        if (target == null) {
            caster.displayClientMessage(Component.literal("No valid target is within 40 blocks."), true);
            return;
        }
        GodforgedItems.getHeldCataclysmStack(caster).set(
                GodforgedComponents.CATACLYSM_ORBITAL_READY_AT, now(caster) + ORBITAL_COOLDOWN);
        Vec3 center = target.position();
        spawnRing(caster, center, 4, 3.0D, 16.0D);
        spawnRing(caster, center, 8, 6.0D, 17.0D);
        spawnRing(caster, center, 12, 9.0D, 18.0D);
        spawnTnt(caster, center.x, center.y + 19.0D, center.z);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 13.0D, center.z,
                55, 5.5D, 5.0D, 5.5D, 0.12D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + 13.0D, center.z,
                30, 4.5D, 4.0D, 4.5D, 0.035D);
        level.playSound(null, BlockPos.containing(center), SoundEvents.TNT_PRIMED,
                SoundSource.PLAYERS, 2.0F, 0.65F);
        caster.displayClientMessage(Component.literal(
                "ORBITAL STRIKE CANNON — 25 TNT charges are descending on your target."), true);
    }

    private static void spawnRing(ServerPlayer caster, Vec3 center, int count, double radius, double height) {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            spawnTnt(caster, x, center.y + height + (i % 3), z);
        }
    }

    private static void spawnTnt(ServerPlayer caster, double x, double y, double z) {
        ServerLevel level = caster.level();
        double spawnY = Math.min(y, level.getMaxBuildHeight() - 2.0D);
        PrimedTnt tnt = new PrimedTnt(level, x, spawnY, z, caster);
        tnt.setFuse(TNT_FUSE);
        tnt.setDeltaMovement(0.0D, -0.38D, 0.0D);
        tnt.addTag(CATACLYSM_TNT_TAG);
        if (level.addFreshEntity(tnt)) ACTIVE_TNT.add(tnt);
    }

    private static void stabShot(ServerPlayer caster) {
        if (!ready(caster, GodforgedComponents.CATACLYSM_STAB_READY_AT, STAB_COOLDOWN)) return;
        ServerLevel level = caster.level();
        Vec3 from = caster.getEyePosition();
        Vec3 to = from.add(caster.getLookAngle().normalize().scale(STAB_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) {
            caster.displayClientMessage(Component.literal("Stab Shot needs a block to lock onto."), true);
            return;
        }
        BlockPos target = hit.getBlockPos();
        int topY = Math.min(target.getY(), level.getMaxBuildHeight() - 1);
        int bottomY = level.getMinBuildHeight();
        GodforgedItems.getHeldCataclysmStack(caster).set(
                GodforgedComponents.CATACLYSM_STAB_READY_AT, now(caster) + STAB_COOLDOWN);

        int depth = Math.max(1, topY - bottomY);
        int blasts = Math.min(MAX_COLUMN_BLASTS, Math.max(3, (depth + 7) / 8));
        for (int i = 0; i < blasts; i++) {
            double fraction = (double) i / (double) (blasts - 1);
            double y = topY - depth * fraction;
            level.explode(caster, target.getX() + 0.5D, y + 0.5D, target.getZ() + 0.5D,
                    4.0F, false, Level.ExplosionInteraction.TNT);
            level.sendParticles(ParticleTypes.EXPLOSION, target.getX() + 0.5D, y + 0.5D,
                    target.getZ() + 0.5D, 3, 1.1D, 0.9D, 1.1D, 0.02D);
        }
        carveBedrockShaft(level, target, topY, bottomY);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.getX() + 0.5D,
                topY + 0.5D, target.getZ() + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, target.getX() + 0.5D, topY + 1.0D,
                target.getZ() + 0.5D, 90, 3.0D, 2.0D, 3.0D, 0.16D);
        level.playSound(null, target, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0F, 0.55F);
        caster.displayClientMessage(Component.literal(
                "STAB SHOT — carved to the bedrock layer; every bedrock block is preserved."), true);
    }

    private static void carveBedrockShaft(ServerLevel level, BlockPos center, int topY, int bottomY) {
        final int outerRadius = 5;
        for (int dx = -outerRadius; dx <= outerRadius; dx++) {
            for (int dz = -outerRadius; dz <= outerRadius; dz++) {
                double radius = Math.sqrt(dx * dx + dz * dz);
                if (radius > outerRadius + 0.25D) continue;
                int lowestY = radius <= 3.5D ? bottomY : Math.max(bottomY, topY - 6);
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                for (int y = topY; y >= lowestY; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.hasChunkAt(pos)) break;
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.BEDROCK)) break;
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F
                            || level.getBlockEntity(pos) != null || state.getFluidState().isSource()) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static LivingEntity findNearestTarget(ServerPlayer caster, ServerLevel level, double radius) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(radius),
                target -> target != caster && target.isAlive() && !target.isSpectator()
                        && !GodforgedItems.isTrusted(caster, target)
                        && target.position().distanceToSqr(caster.position()) <= radius * radius);
        return targets.stream().min(Comparator.comparingDouble(caster::distanceToSqr)).orElse(null);
    }
}
