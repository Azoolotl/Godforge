package dev.azoolotl.godforged.mixin;

import dev.azoolotl.godforged.ability.DominionGemAbilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.warden.Digging;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Digging.class)
public abstract class WardenDiggingMixin {
    @Inject(method = "checkExtraStartConditions", at = @At("HEAD"), cancellable = true)
    private void godforged$keepSummonedWarden(ServerLevel level, Warden warden,
            CallbackInfoReturnable<Boolean> cir) {
        if (DominionGemAbilities.isOwnedWarden(warden)) cir.setReturnValue(false);
    }
}
