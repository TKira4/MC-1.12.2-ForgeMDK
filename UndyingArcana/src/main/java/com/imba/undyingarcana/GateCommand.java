package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

/** /uagate leave | info, and for operators: list | spawn <rank> [theme] | break <id> | clear <id> | tp <id> | enter <id>. */
public class GateCommand extends CommandBase {
    static final List<String> OP = Arrays.asList("list", "spawn", "break", "clear", "tp", "enter", "tower");

    @Override
    public String getName() {
        return "uagate";
    }

    @Override
    public String getUsage(ICommandSender s) {
        return "/uagate leave | ascend | info   (ops: list | spawn <E..S> [theme 0-7] | tower [floor] | break <id> | clear <id> | tp <id> | enter <id>)";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    static void say(ICommandSender s, String m) {
        s.sendMessage(new TextComponentString(m));
    }

    static int rank(String a) throws CommandException {
        int i = Arrays.asList(GateBlocks.RANK).indexOf(a.toUpperCase());
        if (i < 0) {
            i = parseInt(a, 0, 5);
        }
        return i;
    }

    static Gates.Gate gate(String a) throws CommandException {
        Gates.Gate g = Gates.data().gates.get(parseInt(a));
        if (g == null) {
            throw new CommandException("No gate #" + a + " (see /uagate list).");
        }
        return g;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            throw new WrongUsageException(this.getUsage(sender));
        }
        String sub = args[0].toLowerCase();
        if (OP.contains(sub) && !sender.canUseCommand(2, "uagate")) {
            throw new CommandException("Only operators can use /uagate " + sub + ".");
        }
        switch (sub) {
            case "leave": {
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                if (p.dimension != GateDimension.ID && Gates.runOfMember(p.getUniqueID()) == null) {
                    throw new CommandException("You are not in a gate.");
                }
                Gates.leave(p);
                return;
            }
            case "ascend": {
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                Gates.Run r = Gates.runOfMember(p.getUniqueID());
                if (r == null || !r.tower || r.state != Gates.CLEARED) {
                    throw new CommandException("Clear the current Abyssal Tower floor before ascending.");
                }
                AbyssTower.ascend(p, r);
                return;
            }
            case "tower": {
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                int floor = args.length > 1 ? parseInt(args[1], 1, 200) : AbyssTower.selectedCheckpoint(p);
                String err = AbyssTower.enter(p, floor, false, net.minecraft.item.ItemStack.EMPTY);
                if (err != null) {
                    throw new CommandException(err);
                }
                return;
            }
            case "info": {
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                Gates.Run r = Gates.runOfMember(p.getUniqueID());
                if (r == null) {
                    Gates.Gate g = Gates.nearest(server.getWorld(0), p.posX, p.posZ);
                    say(sender, g == null ? "\u00a77No gate is open." : "\u00a77Nearest gate: rank " + GateBlocks.rank(g.rank) + "\u00a77 " + GateBuilder.THEME[g.theme] + " at " + g.x + ", " + g.z
                            + (g.broken ? " \u00a7c(broken)" : ""));
                    return;
                }
                long left = Math.max(0L, (r.deadline - Gates.now()) / 20L);
                say(sender, "\u00a7bGate " + GateBlocks.rank(r.gate.rank) + "\u00a7b " + r.theme() + "\u00a77: " + Gates.STATE[r.state] + ", rooms " + r.cleared + "/" + r.layout.lockable()
                        + ", " + left / 60L + ":" + String.format("%02d", left % 60L) + " left, party " + r.members.size() + "/" + Gates.cap(r.gate.rank));
                return;
            }
            case "list": {
                List<String> l = Gates.info();
                if (l.isEmpty()) {
                    say(sender, "\u00a77No gates.");
                }
                for (String s : l) {
                    say(sender, s);
                }
                return;
            }
            case "spawn": {
                if (args.length < 2) {
                    throw new WrongUsageException("/uagate spawn <E..S> [theme 0-7]");
                }
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                if (p.dimension != 0) {
                    throw new CommandException("Gates stand in the Overworld.");
                }
                int rank = rank(args[1]);
                int theme = args.length > 2 ? parseInt(args[2], 0, GateBuilder.THEME.length - 1) : p.world.rand.nextInt(GateBuilder.THEME.length);
                Gates.Gate g = Gates.spawnWild(p.world, p, rank, theme);
                say(sender, g == null ? "\u00a7cNo good ground found 60-150 blocks around you." : "\u00a7aGate #" + g.id + " at " + g.x + " " + g.y + " " + g.z);
                return;
            }
            case "break": {
                Gates.Gate g = gate(args.length > 1 ? args[1] : "");
                if (g.key) {
                    throw new CommandException("Key gates never break.");
                }
                g.createdDay -= Gates.breakDays(g.rank);
                Gates.data().markDirty();
                say(sender, "\u00a7cGate #" + g.id + " will break on the next check.");
                return;
            }
            case "clear": {
                Gates.Gate g = gate(args.length > 1 ? args[1] : "");
                Gates.Run r = Gates.runOf(g);
                if (r != null) {
                    Gates.end(r, true);
                }
                Gates.removeGate(g, null);
                say(sender, "\u00a77Gate #" + g.id + " removed.");
                return;
            }
            case "tp": {
                Gates.Gate g = gate(args.length > 1 ? args[1] : "");
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                double side = g.axis == 0 ? 0 : 3;
                GateDimension.send(p, 0, g.x + 0.5 + side, g.y, g.z + 0.5 + (3 - side), p.rotationYaw);
                return;
            }
            case "enter": {
                Gates.Gate g = gate(args.length > 1 ? args[1] : "");
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                String err = Gates.join(p, g, Gates.now());
                if (err != null) {
                    throw new CommandException(err);
                }
                return;
            }
            default:
                throw new WrongUsageException(this.getUsage(sender));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos target) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<String>(Arrays.asList("leave", "ascend", "info"));
            if (sender.canUseCommand(2, "uagate")) {
                subs.addAll(OP);
            }
            return getListOfStringsMatchingLastWord(args, subs);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("spawn")) {
            return getListOfStringsMatchingLastWord(args, GateBlocks.RANK);
        }
        return Collections.emptyList();
    }
}
