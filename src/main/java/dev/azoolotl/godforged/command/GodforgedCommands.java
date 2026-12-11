package dev.azoolotl.godforged.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.azoolotl.godforged.component.GodforgedComponents;
import dev.azoolotl.godforged.data.GodforgedWorldData;
import dev.azoolotl.godforged.item.GodforgedItems;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class GodforgedCommands {
    private GodforgedCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("godforged")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("give").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> give(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("remove").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> remove(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("give_crimson").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> giveCrimson(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("remove_crimson").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> removeCrimson(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("give_azure").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> giveAzure(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("remove_azure").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> removeAzure(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("recharge").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> recharge(context.getSource(), EntityArgument.getPlayer(context, "player")))))
            .then(Commands.literal("status").executes(context -> status(context.getSource())))
            .then(Commands.literal("reset").executes(context -> reset(context.getSource()))));
    }

    private static int give(CommandSourceStack source, ServerPlayer target) {
        GodforgedWorldData data = GodforgedWorldData.get(source.getServer());
        if (data.isArtifactIssued()) {
            source.sendFailure(Component.literal("GODFORGED has already been issued in this world."));
            return 0;
        }
        String token = UUID.randomUUID().toString();
        ItemStack stack = new ItemStack(GodforgedItems.GODFORGED);
        stack.set(GodforgedComponents.ARTIFACT_ID, token);
        data.setArtifactId(token);
        if (!target.getInventory().add(stack)) target.drop(stack, false);
        source.sendSuccess(() -> Component.literal(
                "GODFORGED issued to " + target.getGameProfile().name() + "."), true);
        target.displayClientMessage(Component.literal(
                "You have been chosen to wield GODFORGED."), false);
        return 1;
    }

    private static int giveCrimson(CommandSourceStack source, ServerPlayer target) {
        GodforgedWorldData data = GodforgedWorldData.get(source.getServer());
        if (data.isCrimsonArtifactIssued()) {
            source.sendFailure(Component.literal("The Crimson Gem has already been issued in this world."));
            return 0;
        }
        String token = UUID.randomUUID().toString();
        ItemStack stack = new ItemStack(GodforgedItems.CRIMSON_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID, token);
        data.setCrimsonArtifactId(token);
        if (!target.getInventory().add(stack)) target.drop(stack, false);
        source.sendSuccess(() -> Component.literal(
                "Crimson Gem issued to " + target.getGameProfile().name() + "."), true);
        target.displayClientMessage(Component.literal(
                "The Crimson Gem has chosen you. Its power is yours."), false);
        return 1;
    }

    private static int giveAzure(CommandSourceStack source, ServerPlayer target) {
        GodforgedWorldData data=GodforgedWorldData.get(source.getServer());
        if(data.isAzureArtifactIssued()){source.sendFailure(Component.literal("The Azure Void Gem has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();
        ItemStack stack=new ItemStack(GodforgedItems.AZURE_VOID_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);
        data.setAzureArtifactId(token);
        if(!target.getInventory().add(stack))target.drop(stack,false);
        source.sendSuccess(()->Component.literal("Azure Void Gem issued to "+target.getGameProfile().name()+"."),true);
        target.displayClientMessage(Component.literal("The Azure Void Gem has chosen you. Space bends to your will."),false);
        return 1;
    }
    private static int removeAzure(CommandSourceStack source, ServerPlayer target) {
        int removed=target.getInventory().clearOrCountMatchingItems(
            stack->GodforgedItems.isAzureAuthorized(stack,target),Integer.MAX_VALUE,target.inventoryMenu.getCraftSlots());
        if(removed>0){
            GodforgedWorldData.get(source.getServer()).setAzureArtifactId("");
            source.sendSuccess(()->Component.literal("Azure Void Gem removed. A new Azure Void Gem may be issued."),true);
            return 1;
        }
        source.sendFailure(Component.literal("That player does not have the authorized Azure Void Gem in inventory."));
        return 0;
    }
    private static int remove(CommandSourceStack source, ServerPlayer target) {
        int removed = target.getInventory().clearOrCountMatchingItems(
            stack -> GodforgedItems.isAuthorized(stack, target), Integer.MAX_VALUE,
            target.inventoryMenu.getCraftSlots());
        if (removed > 0) {
            GodforgedWorldData.get(source.getServer()).setArtifactId("");
            source.sendSuccess(() -> Component.literal(
                    "GODFORGED removed. A new divine artifact may be issued."), true);
            return 1;
        }
        source.sendFailure(Component.literal(
                "That player does not have the authorized GODFORGED artifact in inventory."));
        return 0;
    }

    private static int removeCrimson(CommandSourceStack source, ServerPlayer target) {
        int removed = target.getInventory().clearOrCountMatchingItems(
            stack -> GodforgedItems.isCrimsonAuthorized(stack, target), Integer.MAX_VALUE,
            target.inventoryMenu.getCraftSlots());
        if (removed > 0) {
            GodforgedWorldData.get(source.getServer()).setCrimsonArtifactId("");
            source.sendSuccess(() -> Component.literal(
                    "Crimson Gem removed. A new Crimson Gem may be issued."), true);
            return 1;
        }
        source.sendFailure(Component.literal(
                "That player does not have the authorized Crimson Gem in inventory."));
        return 0;
    }

    private static int recharge(CommandSourceStack source, ServerPlayer target) {
        ItemStack stack = GodforgedItems.getHeldStack(target);
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("The target must hold GODFORGED in a hand."));
            return 0;
        }
        stack.set(GodforgedComponents.TOTEM_READY_AT, 0L);
        source.sendSuccess(() -> Component.literal(
                "Divine Reincarnation recharged for " + target.getGameProfile().name() + "."), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        GodforgedWorldData data = GodforgedWorldData.get(source.getServer());
        boolean godforged = data.isArtifactIssued();
        boolean crimson = data.isCrimsonArtifactIssued();
        boolean azure = data.isAzureArtifactIssued();
        source.sendSuccess(() -> Component.literal(
                "World artifacts — GODFORGED: " + (godforged ? "issued" : "available")
                + "; Crimson Gem: " + (crimson ? "issued" : "available")
                + "; Azure Void Gem: " + (azure ? "issued" : "available") + "."), false);
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        GodforgedWorldData.get(source.getServer()).resetArtifacts();
        source.sendSuccess(() -> Component.literal(
                "All world artifact tokens reset. Old copies are now inert."), true);
        return 1;
    }
}
