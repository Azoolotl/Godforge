package dev.azoolotl.godforged.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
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

public final class GodforgedCommands{
    private GodforgedCommands(){}
    public static void register(){
        CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->register(dispatcher));
    }
    private static void register(CommandDispatcher<CommandSourceStack> dispatcher){
        dispatcher.register(Commands.literal("trust").then(Commands.argument("player",EntityArgument.player())
                .executes(c->trust(c.getSource(),EntityArgument.getPlayer(c,"player")))));
        dispatcher.register(Commands.literal("untrust").then(Commands.argument("player",EntityArgument.player())
                .executes(c->untrust(c.getSource(),EntityArgument.getPlayer(c,"player")))));
        dispatcher.register(Commands.literal("godforged").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("give").then(Commands.argument("player",EntityArgument.player()).executes(c->give(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("remove").then(Commands.argument("player",EntityArgument.player()).executes(c->remove(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("give_crimson").then(Commands.argument("player",EntityArgument.player()).executes(c->giveCrimson(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("remove_crimson").then(Commands.argument("player",EntityArgument.player()).executes(c->removeCrimson(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("give_azure").then(Commands.argument("player",EntityArgument.player()).executes(c->giveAzure(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("remove_azure").then(Commands.argument("player",EntityArgument.player()).executes(c->removeAzure(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("give_vitalis").then(Commands.argument("player",EntityArgument.player()).executes(c->giveVitalis(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("remove_vitalis").then(Commands.argument("player",EntityArgument.player()).executes(c->removeVitalis(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("give_dominion").then(Commands.argument("player",EntityArgument.player()).executes(c->giveDominion(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("remove_dominion").then(Commands.argument("player",EntityArgument.player()).executes(c->removeDominion(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("give_cataclysm").then(Commands.argument("player",EntityArgument.player()).executes(c->giveCataclysm(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("remove_cataclysm").then(Commands.argument("player",EntityArgument.player()).executes(c->removeCataclysm(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("recharge").then(Commands.argument("player",EntityArgument.player()).executes(c->recharge(c.getSource(),EntityArgument.getPlayer(c,"player")))))
            .then(Commands.literal("status").executes(c->status(c.getSource())))
            .then(Commands.literal("reset").executes(c->reset(c.getSource()))));
    }
    private static int give(CommandSourceStack s,ServerPlayer p){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());if(d.isArtifactIssued()){s.sendFailure(Component.literal("GODFORGED has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();ItemStack stack=new ItemStack(GodforgedItems.GODFORGED);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);d.setArtifactId(token);if(!p.getInventory().add(stack))p.drop(stack,false);
        s.sendSuccess(()->Component.literal("GODFORGED issued to "+p.getGameProfile().name()+"."),true);
        p.displayClientMessage(Component.literal("You have been chosen to wield GODFORGED."),false);return 1;
    }
    private static int giveCrimson(CommandSourceStack s,ServerPlayer p){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());if(d.isCrimsonArtifactIssued()){s.sendFailure(Component.literal("The Crimson Gem has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();ItemStack stack=new ItemStack(GodforgedItems.CRIMSON_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);d.setCrimsonArtifactId(token);if(!p.getInventory().add(stack))p.drop(stack,false);
        s.sendSuccess(()->Component.literal("Crimson Gem issued to "+p.getGameProfile().name()+"."),true);
        p.displayClientMessage(Component.literal("The Crimson Gem has chosen you. Its power is yours."),false);return 1;
    }
    private static int giveAzure(CommandSourceStack s,ServerPlayer p){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());if(d.isAzureArtifactIssued()){s.sendFailure(Component.literal("The Azure Void Gem has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();ItemStack stack=new ItemStack(GodforgedItems.AZURE_VOID_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);d.setAzureArtifactId(token);if(!p.getInventory().add(stack))p.drop(stack,false);
        s.sendSuccess(()->Component.literal("Azure Void Gem issued to "+p.getGameProfile().name()+"."),true);
        p.displayClientMessage(Component.literal("The Azure Void Gem has chosen you. Space bends to your will."),false);return 1;
    }
    private static int giveVitalis(CommandSourceStack s,ServerPlayer p){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());if(d.isVitalisArtifactIssued()){s.sendFailure(Component.literal("VITALIS has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();ItemStack stack=new ItemStack(GodforgedItems.VITALIS_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);d.setVitalisArtifactId(token);if(!p.getInventory().add(stack))p.drop(stack,false);
        s.sendSuccess(()->Component.literal("VITALIS issued to "+p.getGameProfile().name()+"."),true);
        p.displayClientMessage(Component.literal("VITALIS has chosen you. Life itself answers your call."),false);return 1;
    }
    private static int remove(CommandSourceStack s,ServerPlayer p){
        int n=p.getInventory().clearOrCountMatchingItems(x->GodforgedItems.isAuthorized(x,p),Integer.MAX_VALUE,p.inventoryMenu.getCraftSlots());
        if(n>0){GodforgedWorldData.get(s.getServer()).setArtifactId("");s.sendSuccess(()->Component.literal("GODFORGED removed. A new divine artifact may be issued."),true);return 1;}
        s.sendFailure(Component.literal("That player does not have the authorized GODFORGED artifact in inventory."));return 0;
    }
    private static int removeCrimson(CommandSourceStack s,ServerPlayer p){
        int n=p.getInventory().clearOrCountMatchingItems(x->GodforgedItems.isCrimsonAuthorized(x,p),Integer.MAX_VALUE,p.inventoryMenu.getCraftSlots());
        if(n>0){GodforgedWorldData.get(s.getServer()).setCrimsonArtifactId("");s.sendSuccess(()->Component.literal("Crimson Gem removed. A new Crimson Gem may be issued."),true);return 1;}
        s.sendFailure(Component.literal("That player does not have the authorized Crimson Gem in inventory."));return 0;
    }
    private static int removeAzure(CommandSourceStack s,ServerPlayer p){
        int n=p.getInventory().clearOrCountMatchingItems(x->GodforgedItems.isAzureAuthorized(x,p),Integer.MAX_VALUE,p.inventoryMenu.getCraftSlots());
        if(n>0){GodforgedWorldData.get(s.getServer()).setAzureArtifactId("");s.sendSuccess(()->Component.literal("Azure Void Gem removed. A new Azure Void Gem may be issued."),true);return 1;}
        s.sendFailure(Component.literal("That player does not have the authorized Azure Void Gem in inventory."));return 0;
    }
    private static int removeVitalis(CommandSourceStack s,ServerPlayer p){
        int n=p.getInventory().clearOrCountMatchingItems(x->GodforgedItems.isVitalisAuthorized(x,p),Integer.MAX_VALUE,p.inventoryMenu.getCraftSlots());
        if(n>0){GodforgedWorldData.get(s.getServer()).setVitalisArtifactId("");s.sendSuccess(()->Component.literal("VITALIS removed. A new VITALIS may be issued."),true);return 1;}
        s.sendFailure(Component.literal("That player does not have the authorized VITALIS in inventory."));return 0;
    }
    private static int giveDominion(CommandSourceStack s,ServerPlayer p){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());if(d.isDominionArtifactIssued()){s.sendFailure(Component.literal("The Dominion Gem has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();ItemStack stack=new ItemStack(GodforgedItems.DOMINION_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);d.setDominionArtifactId(token);if(!p.getInventory().add(stack))p.drop(stack,false);
        s.sendSuccess(()->Component.literal("Dominion Gem issued to "+p.getGameProfile().name()+"."),true);
        p.displayClientMessage(Component.literal("The Dominion Gem has chosen you. Command the living and the fallen."),false);return 1;
    }
    private static int giveCataclysm(CommandSourceStack s,ServerPlayer p){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());if(d.isCataclysmArtifactIssued()){s.sendFailure(Component.literal("The Cataclysm Gem has already been issued in this world."));return 0;}
        String token=UUID.randomUUID().toString();ItemStack stack=new ItemStack(GodforgedItems.CATACLYSM_GEM);
        stack.set(GodforgedComponents.ARTIFACT_ID,token);d.setCataclysmArtifactId(token);if(!p.getInventory().add(stack))p.drop(stack,false);
        s.sendSuccess(()->Component.literal("Cataclysm Gem issued to "+p.getGameProfile().name()+"."),true);
        p.displayClientMessage(Component.literal("The Cataclysm Gem has chosen you. Ruin descends at your command."),false);return 1;
    }
    private static int removeCataclysm(CommandSourceStack s,ServerPlayer p){
        int n=p.getInventory().clearOrCountMatchingItems(x->GodforgedItems.isCataclysmAuthorized(x,p),Integer.MAX_VALUE,p.inventoryMenu.getCraftSlots());
        if(n>0){GodforgedWorldData.get(s.getServer()).setCataclysmArtifactId("");s.sendSuccess(()->Component.literal("Cataclysm Gem removed. A new Cataclysm Gem may be issued."),true);return 1;}
        s.sendFailure(Component.literal("That player does not have the authorized Cataclysm Gem in inventory."));return 0;
    }
    private static int removeDominion(CommandSourceStack s,ServerPlayer p){
        int n=p.getInventory().clearOrCountMatchingItems(x->GodforgedItems.isDominionAuthorized(x,p),Integer.MAX_VALUE,p.inventoryMenu.getCraftSlots());
        if(n>0){
            dev.azoolotl.godforged.ability.DominionGemAbilities.dismissAll(s.getServer(),p.getUUID());
            GodforgedWorldData.get(s.getServer()).setDominionArtifactId("");
            s.sendSuccess(()->Component.literal("Dominion Gem removed and its summoned guardians dismissed."),true);return 1;
        }
        s.sendFailure(Component.literal("That player does not have the authorized Dominion Gem in inventory."));return 0;
    }
    private static int trust(CommandSourceStack s,ServerPlayer target)throws CommandSyntaxException{
        ServerPlayer owner=s.getPlayerOrException();if(owner.getUUID().equals(target.getUUID())){s.sendFailure(Component.literal("You cannot trust yourself."));return 0;}
        boolean added=GodforgedWorldData.get(s.getServer()).trust(owner.getUUID(),target.getUUID());
        if(added)s.sendSuccess(()->Component.literal(target.getGameProfile().name()+" is now trusted. Your gem abilities will not harm them."),false);
        else s.sendFailure(Component.literal(target.getGameProfile().name()+" is already trusted."));
        return added?1:0;
    }
    private static int untrust(CommandSourceStack s,ServerPlayer target)throws CommandSyntaxException{
        ServerPlayer owner=s.getPlayerOrException();boolean removed=GodforgedWorldData.get(s.getServer()).untrust(owner.getUUID(),target.getUUID());
        if(removed)s.sendSuccess(()->Component.literal(target.getGameProfile().name()+" is no longer trusted by you."),false);
        else s.sendFailure(Component.literal(target.getGameProfile().name()+" was not on your trust list."));
        return removed?1:0;
    }
    private static int recharge(CommandSourceStack s,ServerPlayer p){
        ItemStack stack=GodforgedItems.getHeldStack(p);if(stack.isEmpty()){s.sendFailure(Component.literal("The target must hold GODFORGED in a hand."));return 0;}
        stack.set(GodforgedComponents.TOTEM_READY_AT,0L);s.sendSuccess(()->Component.literal("Divine Reincarnation recharged for "+p.getGameProfile().name()+"."),true);return 1;
    }
    private static int status(CommandSourceStack s){
        GodforgedWorldData d=GodforgedWorldData.get(s.getServer());
        s.sendSuccess(()->Component.literal("World artifacts — GODFORGED: "+(d.isArtifactIssued()?"issued":"available")
                +"; Crimson Gem: "+(d.isCrimsonArtifactIssued()?"issued":"available")
                +"; Azure Void Gem: "+(d.isAzureArtifactIssued()?"issued":"available")
                +"; VITALIS: "+(d.isVitalisArtifactIssued()?"issued":"available")+"; Dominion Gem: "+(d.isDominionArtifactIssued()?"issued":"available")
                +"; Cataclysm Gem: "+(d.isCataclysmArtifactIssued()?"issued":"available")+"."),false);return 1;
    }
    private static int reset(CommandSourceStack s){
        GodforgedWorldData.get(s.getServer()).resetArtifacts();
        s.sendSuccess(()->Component.literal("All world artifact tokens reset. Old copies are now inert."),true);return 1;
    }
}
