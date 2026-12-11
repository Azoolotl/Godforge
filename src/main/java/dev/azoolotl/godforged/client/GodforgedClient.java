package dev.azoolotl.godforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.azoolotl.godforged.GodforgedMod;
import dev.azoolotl.godforged.network.AbilityRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class GodforgedClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(GodforgedMod.id("divine"));
    private static KeyMapping ascensionKey;
    private static KeyMapping punishmentKey;
    @Override public void onInitializeClient() {
        ascensionKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.godforged.divine_ascension", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        punishmentKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.godforged.heavens_punishment", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (ascensionKey.consumeClick()) {
                if (client.player != null && client.getConnection() != null)
                    ClientPlayNetworking.send(new AbilityRequestPayload(0));
            }
            while (punishmentKey.consumeClick()) {
                if (client.player != null && client.getConnection() != null)
                    ClientPlayNetworking.send(new AbilityRequestPayload(1));
            }
        });
    }
}
