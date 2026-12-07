package com.imba.undyingarcana;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

/** /uareload: reads loot.json, balance.json and shop.json again. */
public class ReloadCommand extends CommandBase {
    @Override
    public String getName() {
        return "uareload";
    }

    @Override
    public String getUsage(ICommandSender s) {
        return "/uareload (loot.json, balance.json, shop.json)";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
        sender.sendMessage(new TextComponentString("\u00a76" + Loot.load()));
        sender.sendMessage(new TextComponentString("\u00a76" + Balance.load()));
        Shop.load();
        sender.sendMessage(new TextComponentString("\u00a76shop.json loaded"));
    }
}
