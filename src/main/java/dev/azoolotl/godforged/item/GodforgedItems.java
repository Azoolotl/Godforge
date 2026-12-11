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
    private static final ResourceKey<Item> CRIMSON_GEM_KEY =
            ResourceKey.create(Registries.ITEM, GodforgedMod.id("crimson_gem"));
    private static final ResourceKey<Item> AZURE_VOID_GEM_KEY =
            ResourceKey.create(Registries.ITEM, GodforgedMod.id("azure_void_gem"));

    public static final Item GODFORGED = Registry.register(
            BuiltInRegistries.ITEM, GODFORGED_KEY,
            new Item(new Item.Properties().setId(GODFORGED_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.TOTEM_READY_AT, 0L)
                    .component(GodforgedComponents.ARTIFACT_ID, "")));

    public static final Item CRIMSON_GEM = Registry.register(
            BuiltInRegistries.ITEM, CRIMSON_GEM_KEY,
            new Item(new Item.Properties().setId(CRIMSON_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")
                    .component(GodforgedComponents.CRIMSON_PURSUIT_READY_AT, 0L)
                    .component(GodforgedComponents.CRIMSON_CATACLYSM_READY_AT, 0L)));

    public static final Item AZURE_VOID_GEM = Registry.register(
            BuiltInRegistries.ITEM, AZURE_VOID_GEM_KEY,
            new Item(new Item.Properties().setId(AZURE_VOID_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")
                    .component(GodforgedComponents.AZURE_RIFT_READY_AT, 0L)
                    .component(GodforgedComponents.AZURE_METEOR_READY_AT, 0L)));
    private GodforgedItems() {}

    public static boolean isAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(GODFORGED)) return false;
        String token = stack.getOrDefault(GodforgedComponents.ARTIFACT_ID, "");
        return !token.isEmpty() && token.equals(
                GodforgedWorldData.get(player.level().getServer()).getArtifactId());
    }

    public static boolean isCrimsonAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(CRIMSON_GEM)) return false;
        String token = stack.getOrDefault(GodforgedComponents.ARTIFACT_ID, "");
        return !token.isEmpty() && token.equals(
                GodforgedWorldData.get(player.level().getServer()).getCrimsonArtifactId());
    }

    /** True only while the authorized divine GODFORGED artifact is in either hand. */
    public static boolean isHeldBy(ServerPlayer player) {
        return isAuthorized(player.getMainHandItem(), player)
                || isAuthorized(player.getOffhandItem(), player);
    }

    public static boolean isHoldingCrimson(ServerPlayer player) {
        return isCrimsonAuthorized(player.getMainHandItem(), player)
                || isCrimsonAuthorized(player.getOffhandItem(), player);
    }

    public static ItemStack getHeldStack(ServerPlayer player) {
        if (isAuthorized(player.getMainHandItem(), player)) return player.getMainHandItem();
        if (isAuthorized(player.getOffhandItem(), player)) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static ItemStack getHeldCrimsonStack(ServerPlayer player) {
        if (isCrimsonAuthorized(player.getMainHandItem(), player)) return player.getMainHandItem();
        if (isCrimsonAuthorized(player.getOffhandItem(), player)) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static boolean isAzureAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(AZURE_VOID_GEM)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getAzureArtifactId());
    }
    public static boolean isHoldingAzure(ServerPlayer player) {
        return isAzureAuthorized(player.getMainHandItem(),player)||isAzureAuthorized(player.getOffhandItem(),player);
    }
    public static ItemStack getHeldAzureStack(ServerPlayer player) {
        if(isAzureAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isAzureAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static void initialize() {
        GodforgedMod.LOGGER.info("Registered GODFORGED, Crimson Gem and Azure Void Gem.");
    }
}
