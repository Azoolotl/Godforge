package dev.azoolotl.godforged.item;

import dev.azoolotl.godforged.GodforgedMod;
import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.data.GodforgedWorldData;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GodforgedItems {
    private static final ResourceKey<Item> GODFORGED_KEY = ResourceKey.create(Registries.ITEM, GodforgedMod.id("godforged"));
    private static final ResourceKey<Item> CRIMSON_GEM_KEY = ResourceKey.create(Registries.ITEM, GodforgedMod.id("crimson_gem"));
    private static final ResourceKey<Item> AZURE_VOID_GEM_KEY = ResourceKey.create(Registries.ITEM, GodforgedMod.id("azure_void_gem"));
    private static final ResourceKey<Item> VITALIS_GEM_KEY = ResourceKey.create(Registries.ITEM, GodforgedMod.id("vitalis_gem"));
    private static final ResourceKey<Item> DOMINION_GEM_KEY = ResourceKey.create(Registries.ITEM, GodforgedMod.id("dominion_gem"));
    private static final ResourceKey<Item> CATACLYSM_GEM_KEY = ResourceKey.create(Registries.ITEM, GodforgedMod.id("cataclysm_gem"));

    public static final Item GODFORGED = Registry.register(BuiltInRegistries.ITEM, GODFORGED_KEY,
            new Item(new Item.Properties().setId(GODFORGED_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.TOTEM_READY_AT, 0L)
                    .component(GodforgedComponents.ARTIFACT_ID, "")));
    public static final Item CRIMSON_GEM = Registry.register(BuiltInRegistries.ITEM, CRIMSON_GEM_KEY,
            new Item(new Item.Properties().setId(CRIMSON_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")
                    .component(GodforgedComponents.CRIMSON_PURSUIT_READY_AT, 0L)
                    .component(GodforgedComponents.CRIMSON_CATACLYSM_READY_AT, 0L)));
    public static final Item AZURE_VOID_GEM = Registry.register(BuiltInRegistries.ITEM, AZURE_VOID_GEM_KEY,
            new Item(new Item.Properties().setId(AZURE_VOID_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")
                    .component(GodforgedComponents.AZURE_RIFT_READY_AT, 0L)
                    .component(GodforgedComponents.AZURE_METEOR_READY_AT, 0L)));
    public static final Item VITALIS_GEM = Registry.register(BuiltInRegistries.ITEM, VITALIS_GEM_KEY,
            new Item(new Item.Properties().setId(VITALIS_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")
                    .component(GodforgedComponents.VITALIS_REVIVE_READY_AT, 0L)
                    .component(GodforgedComponents.VITALIS_GENESIS_READY_AT, 0L)
                    .component(GodforgedComponents.VITALIS_BASTION_READY_AT, 0L)));

    public static final Item DOMINION_GEM = Registry.register(BuiltInRegistries.ITEM, DOMINION_GEM_KEY,
            new Item(new Item.Properties().setId(DOMINION_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")));

    public static final Item CATACLYSM_GEM = Registry.register(BuiltInRegistries.ITEM, CATACLYSM_GEM_KEY,
            new Item(new Item.Properties().setId(CATACLYSM_GEM_KEY).stacksTo(1).fireResistant()
                    .component(GodforgedComponents.ARTIFACT_ID, "")
                    .component(GodforgedComponents.CATACLYSM_ORBITAL_READY_AT, 0L)
                    .component(GodforgedComponents.CATACLYSM_STAB_READY_AT, 0L)));

    private GodforgedItems() {}
    public static boolean isAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(GODFORGED)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getArtifactId());
    }
    public static boolean isCrimsonAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(CRIMSON_GEM)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getCrimsonArtifactId());
    }
    public static boolean isAzureAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(AZURE_VOID_GEM)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getAzureArtifactId());
    }
    public static boolean isVitalisAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(VITALIS_GEM)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getVitalisArtifactId());
    }
    public static boolean isDominionAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(DOMINION_GEM)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getDominionArtifactId());
    }
    public static boolean isCataclysmAuthorized(ItemStack stack, ServerPlayer player) {
        if (!stack.is(CATACLYSM_GEM)) return false;
        String token=stack.getOrDefault(GodforgedComponents.ARTIFACT_ID,"");
        return !token.isEmpty() && token.equals(GodforgedWorldData.get(player.level().getServer()).getCataclysmArtifactId());
    }
    public static boolean isHoldingCataclysm(ServerPlayer player) {
        return isCataclysmAuthorized(player.getMainHandItem(),player)||isCataclysmAuthorized(player.getOffhandItem(),player);
    }
    public static boolean isHoldingDominion(ServerPlayer player) {
        return isDominionAuthorized(player.getMainHandItem(),player)||isDominionAuthorized(player.getOffhandItem(),player);
    }
    public static ItemStack getHeldDominionStack(ServerPlayer player) {
        if(isDominionAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isDominionAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static ItemStack getHeldCataclysmStack(ServerPlayer player) {
        if(isCataclysmAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isCataclysmAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static boolean isHeldBy(ServerPlayer player) {
        return isAuthorized(player.getMainHandItem(),player)||isAuthorized(player.getOffhandItem(),player);
    }
    public static boolean isHoldingCrimson(ServerPlayer player) {
        return isCrimsonAuthorized(player.getMainHandItem(),player)||isCrimsonAuthorized(player.getOffhandItem(),player);
    }
    public static boolean isHoldingAzure(ServerPlayer player) {
        return isAzureAuthorized(player.getMainHandItem(),player)||isAzureAuthorized(player.getOffhandItem(),player);
    }
    public static boolean isHoldingVitalis(ServerPlayer player) {
        return isVitalisAuthorized(player.getMainHandItem(),player)||isVitalisAuthorized(player.getOffhandItem(),player);
    }
    public static ItemStack getHeldStack(ServerPlayer player) {
        if(isAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static ItemStack getHeldCrimsonStack(ServerPlayer player) {
        if(isCrimsonAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isCrimsonAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static ItemStack getHeldAzureStack(ServerPlayer player) {
        if(isAzureAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isAzureAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static ItemStack getHeldVitalisStack(ServerPlayer player) {
        if(isVitalisAuthorized(player.getMainHandItem(),player))return player.getMainHandItem();
        if(isVitalisAuthorized(player.getOffhandItem(),player))return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
    public static boolean isTrusted(ServerPlayer owner, LivingEntity target) {
        return target instanceof ServerPlayer ally
                && GodforgedWorldData.get(owner.level().getServer()).isTrusted(owner.getUUID(),ally.getUUID());
    }
    public static void initialize() {
        GodforgedMod.LOGGER.info("Registered GODFORGED, Crimson, Azure Void, VITALIS, Dominion and Cataclysm gems.");
    }
}
