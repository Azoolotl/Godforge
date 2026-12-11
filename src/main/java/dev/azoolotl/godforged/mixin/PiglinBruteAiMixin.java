package dev.azoolotl.godforged.mixin;

import dev.azoolotl.godforged.ability.DominionGemAbilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.piglin.PiglinBruteAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PiglinBruteAi.class)
public abstract class PiglinBruteAiMixin {
    @Inject(method = "isNearestValidAttackTarget", at = @At("HEAD"), cancellable = true)
    private static void godforged$ignoreProtectedPlayers(ServerLevel level, AbstractPiglin piglin,
            LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (piglin instanceof PiglinBrute brute && DominionGemAbilities.isOwnedBrute(brute)
                && DominionGemAbilities.isProtectedTarget(brute, target)) cir.setReturnValue(false);
    }

    @Inject(method = "wasHurtBy", at = @At("HEAD"), cancellable = true)
    private static void godforged$ignoreFriendlyRetaliation(ServerLevel level, PiglinBrute brute,
            LivingEntity attacker, CallbackInfo ci) {
        if (DominionGemAbilities.isOwnedBrute(brute)
                && DominionGemAbilities.isProtectedTarget(brute, attacker)) ci.cancel();
    }
}
