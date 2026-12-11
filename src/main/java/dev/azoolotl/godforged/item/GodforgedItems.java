package dev.azoolotl.godforged.item;

import dev.azoolotl.godforged.GodforgedMod;
import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.data.GodforgedWorldData;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GodforgedItems {
    private static final ResourceKey<Item> GODFORGED_KEY =
            ResourceKey.create(Registries.ITEM, GodforgedMod.id("godforged"));
    public static final Item GODFORGED = Registry.register(
            BuiltInRegistries.ITEM, GODFORGED_KEY,
            new Item(new Item.Properties().setId(GODFORGED_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.TOTEM_READY_AT, 0L)
                    .component(GodforgedComponents.ARTIFACT_ID, "")));
    private GodforgedItems() {}
    public static boolean isAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(GODFORGED)) return false;
        String token = stack.getOrDefault(GodforgedComponents.ARTIFACT_ID, "");
        return !token.isEmpty() && token.equals(
                GodforgedWorldData.get(player.serverLevel().getServer()).getArtifactId());
    }
    public static boolean isHeldBy(ServerPlayer player) {
        return isAuthorized(player.getMainHandItem(), player) || isAuthorized(player.getOffhandItem(), player);
    }
    public static ItemStack getHeldStack(ServerPlayer player) {
        if (isAuthorized(player.getMainHandItem(), player)) return player.getMainHandItem();
        if (isAuthorized(player.getOffhandItem(), player)) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static void initialize() { GodforgedMod.LOGGER.info("Registered GODFORGED."); }
}
