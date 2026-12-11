package dev.azoolotl.godforged.ability;

import dev.azoolotl.godforged.item.GodforgedItems;
import dev.azoolotl.godforged.network.AbilityRequestPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class GodforgedAbilityRequests{
    private GodforgedAbilityRequests(){}
    public static void register(){
        ServerPlayNetworking.registerGlobalReceiver(AbilityRequestPayload.TYPE,
                (payload,context)->handle(context.player(),payload));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            GodforgedAbilities.tick(server);CrimsonGemAbilities.tick(server);
            AzureVoidGemAbilities.tick(server);VitalisGemAbilities.tick(server);DominionGemAbilities.tick(server);CataclysmGemAbilities.tick(server);
        });
    }
    private static void handle(ServerPlayer player,AbilityRequestPayload payload){
        if(payload.ability()<0||payload.ability()>1)return;
        if(GodforgedItems.isHeldBy(player))GodforgedAbilities.start(player,payload.ability());
        else if(GodforgedItems.isHoldingCrimson(player))CrimsonGemAbilities.start(player,payload.ability());
        else if(GodforgedItems.isHoldingAzure(player))AzureVoidGemAbilities.start(player,payload.ability());
        else if(GodforgedItems.isHoldingVitalis(player))VitalisGemAbilities.start(player,payload.ability());
        else if(GodforgedItems.isHoldingDominion(player))DominionGemAbilities.start(player,payload.ability());
        else if(GodforgedItems.isHoldingCataclysm(player))CataclysmGemAbilities.start(player,payload.ability());
        else player.displayClientMessage(Component.literal("Hold an authorized artifact to use its abilities."),true);
    }
}
