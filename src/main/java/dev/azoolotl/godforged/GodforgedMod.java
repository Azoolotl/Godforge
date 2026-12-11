package dev.azoolotl.godforged;

import dev.azoolotl.godforged.ability.GodforgedAbilityRequests;
import dev.azoolotl.godforged.ability.GodforgedEvents;
import dev.azoolotl.godforged.command.GodforgedCommands;
import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.item.GodforgedItems;
import dev.azoolotl.godforged.network.AbilityRequestPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GodforgedMod implements ModInitializer {
    public static final String MOD_ID = "godforged";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
    @Override public void onInitialize() {
        GodforgedComponents.initialize();
        GodforgedItems.initialize();
        PayloadTypeRegistry.playC2S().register(AbilityRequestPayload.TYPE, AbilityRequestPayload.CODEC);
        GodforgedAbilityRequests.register();
        GodforgedEvents.register();
        GodforgedCommands.register();
        LOGGER.info("GODFORGED systems initialized.");
    }
}
