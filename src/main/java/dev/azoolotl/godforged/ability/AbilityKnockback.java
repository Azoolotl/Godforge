package dev.azoolotl.godforged.ability;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Consistent server-side launches for artifact abilities. */
public final class AbilityKnockback {
    private AbilityKnockback() {}

    /** Returns a normalized horizontal direction from source to target, with a safe fallback. */
    public static Vec3 horizontalAway(Entity source, Entity target, Vec3 fallback) {
        Vec3 direction = new Vec3(target.getX() - source.getX(), 0.0D,
                target.getZ() - source.getZ());
        if (direction.lengthSqr() < 0.0001D) {
            direction = new Vec3(fallback.x, 0.0D, fallback.z);
        }
        if (direction.lengthSqr() < 0.0001D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        return direction.normalize();
    }

    /** Marks the velocity for replication and resets accumulated fall distance after a launch. */
    public static void launch(LivingEntity target, Vec3 velocity) {
        if (target == null || !target.isAlive() || target.isRemoved()) return;
        target.setDeltaMovement(velocity);
        target.fallDistance = 0.0F;
        target.hurtMarked = true;
    }
}
