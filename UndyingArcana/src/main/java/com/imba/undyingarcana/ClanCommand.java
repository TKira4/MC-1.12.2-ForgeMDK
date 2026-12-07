package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

/** /clan: everything the Soul Shrine GUI does except founding and upgrading, which need the shrine. */
public class ClanCommand extends CommandBase {
    private static final List<String> SUBS = Arrays.asList("info", "list", "join", "leave", "invite", "kick", "promote", "demote",
            "leader", "deposit", "withdraw", "ally", "unally", "border");

    @Override
    public String getName() {
        return "clan";
    }

    @Override
    public String getUsage(ICommandSender s) {
        return "/clan info|list|join <clan>|leave|invite <player>|kick <player>|promote <player>|demote <player>|leader <player>|deposit <n>|withdraw <n>|ally <clan>|unally <clan>|border";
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
        String sub = args.length == 0 ? "info" : args[0].toLowerCase();
        String rest = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "";
        switch (sub) {
            case "info":
                p.sendMessage(new TextComponentString(Clans.info(p)));
                return;
            case "list": {
                StringBuilder sb = new StringBuilder("\u00a76Clans:");
                for (Clans.Clan c : Clans.data(p.world).clans.values()) {
                    sb.append("\n\u00a77- \u00a7f").append(c.name).append("\u00a77 (level ").append(c.level).append(", ").append(c.members.size()).append(" members)");
                }
                p.sendMessage(new TextComponentString(sb.toString()));
                return;
            }
            case "join":
                Clans.act(p, Clans.A_JOIN, 0, need(rest));
                return;
            case "leave":
                Clans.act(p, Clans.A_LEAVE, 0, "");
                return;
            case "invite":
                Clans.act(p, Clans.A_INVITE, 0, need(rest));
                return;
            case "kick":
                Clans.act(p, Clans.A_KICK, 0, member(p, need(rest)));
                return;
            case "promote":
                Clans.act(p, Clans.A_PROMOTE, 0, member(p, need(rest)));
                return;
            case "demote":
                Clans.act(p, Clans.A_DEMOTE, 0, member(p, need(rest)));
                return;
            case "leader":
                Clans.act(p, Clans.A_TRANSFER, 0, member(p, need(rest)));
                return;
            case "deposit":
                Clans.act(p, Clans.A_DEPOSIT, parseInt(need(rest), 1, 1000000), "");
                return;
            case "withdraw":
                Clans.act(p, Clans.A_WITHDRAW, parseInt(need(rest), 1, 1000000), "");
                return;
            case "ally":
                Clans.act(p, Clans.A_ALLY, 0, need(rest));
                return;
            case "unally": {
                Clans.Clan t = Clans.byName(p.world, need(rest));
                Clans.act(p, Clans.A_ALLY_BREAK, 0, t == null ? "" : t.id);
                return;
            }
            case "border":
                Clans.act(p, Clans.A_BORDER, 0, "");
                return;
            default:
                throw new WrongUsageException(this.getUsage(sender));
        }
    }

    private static String need(String s) throws CommandException {
        if (s.isEmpty()) {
            throw new CommandException("Missing name or amount.");
        }
        return s;
    }

    /** Player name -> uuid of a member of the sender's clan. */
    private static String member(EntityPlayerMP p, String name) throws CommandException {
        Clans.Clan c = Clans.clanOf(p);
        if (c != null) {
            for (Map.Entry<String, String> e : c.names.entrySet()) {
                if (e.getValue().equalsIgnoreCase(name) && c.members.containsKey(e.getKey())) {
                    return e.getKey();
                }
            }
        }
        throw new CommandException(name + " is not in your clan.");
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBS);
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("invite")) {
                return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
            }
            if (sub.equals("join") || sub.equals("ally") || sub.equals("unally")) {
                List<String> names = new ArrayList<>();
                for (Clans.Clan c : Clans.data(sender.getEntityWorld()).clans.values()) {
                    names.add(c.name);
                }
                return getListOfStringsMatchingLastWord(args, names);
            }
            if (sender instanceof EntityPlayerMP) {
                Clans.Clan c = Clans.clanOf((EntityPlayerMP) sender);
                if (c != null && (sub.equals("kick") || sub.equals("promote") || sub.equals("demote") || sub.equals("leader"))) {
                    return getListOfStringsMatchingLastWord(args, new ArrayList<>(c.names.values()));
                }
            }
        }
        return Collections.emptyList();
    }

    /** /c (clan chat) and /ac (alliance chat). */
    public static class Chat extends CommandBase {
        private final boolean alliance;

        public Chat(boolean alliance) {
            this.alliance = alliance;
        }

        @Override
        public String getName() {
            return this.alliance ? "ac" : "c";
        }

        @Override
        public String getUsage(ICommandSender s) {
            return this.alliance ? "/ac <message> (clan and allies)" : "/c <message> (clan only)";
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
            if (args.length == 0) {
                throw new WrongUsageException(this.getUsage(sender));
            }
            Clans.chat(getCommandSenderAsPlayer(sender), String.join(" ", args), this.alliance);
        }
    }
}
