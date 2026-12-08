package com.imba.undyingarcana;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

/** /uaweapon opens the talent screen for the held weapon; /uaweapon xp <n> (op) adds weapon XP. */
public class WeaponCommand extends CommandBase {
    @Override
    public String getName() {
        return "uaweapon";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/uaweapon | /uaweapon xp <amount>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        EntityPlayerMP p = getCommandSenderAsPlayer(sender);
        ItemStack s = p.getHeldItemMainhand();
        if (!WeaponLevel.levelable(s)) {
            sender.sendMessage(new TextComponentString("\u00a77Hold a weapon first."));
            return;
        }
        if (args.length >= 2 && args[0].equals("xp")) {
            if (!sender.canUseCommand(2, "uaweapon")) {
                sender.sendMessage(new TextComponentString("\u00a7cOnly operators can add weapon XP."));
                return;
            }
            WeaponLevel.addXp(p, s, parseInt(args[1], 1, 100000) * 10);
            sender.sendMessage(new TextComponentString("\u00a77Weapon level " + WeaponLevel.level(s) + " (" + WeaponLevel.xp(s) / 10 + " XP)"));
            return;
        }
        SkillNet.NET.sendTo(new SkillNet.MsgOpen(5, ""), p);
    }
}
