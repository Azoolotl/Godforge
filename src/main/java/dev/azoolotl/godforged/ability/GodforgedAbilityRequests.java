package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.item.GodforgedItems;
import dev.azoolotl.godforged.network.AbilityRequestPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class GodforgedAbilityRequests {
    private GodforgedAbilityRequests() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(AbilityRequestPayload.TYPE,
                (payload, context) -> handle(context.player(), payload));
        ServerTickEvents.END_SERVER_TICK.register(GodforgedAbilities::tick);
    }

    private static void handle(ServerPlayer player, AbilityRequestPayload payload) {
        if (payload.ability() < 0 || payload.ability() > 1) return;
        if (!GodforgedItems.isHeldBy(player)) {
            player.displayClientMessage(Component.literal(
                    "You must hold GODFORGED to use its abilities."), true);
            return;
        }
        GodforgedAbilities.start(player, payload.ability());
    }
}
