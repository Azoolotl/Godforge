package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.item.GodforgedItems;
import dev.azoolotl.godforged.network.AbilityRequestPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class GodforgedAbilityRequests {
    private GodforgedAbilityRequests() {}
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(AbilityRequestPayload.TYPE,
                (payload, context) -> handle(context.player(), payload));
    }
    private static void handle(ServerPlayer player, AbilityRequestPayload payload) {
        if (payload.ability() < 0 || payload.ability() > 1) return;
        if (!GodforgedItems.isHeldBy(player)) {
            player.displayClientMessage(Component.literal("You must hold GODFORGED to use its abilities."), true);
            return;
        }
        String name = payload.ability() == 0 ? "Divine Ascension" : "Heaven's Punishment";
        player.displayClientMessage(Component.literal(name + " controller is scheduled for the next milestone."), true);
    }
}
