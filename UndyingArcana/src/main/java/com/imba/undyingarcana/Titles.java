package com.imba.undyingarcana;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.util.text.TextComponentString;

/** Server side of {@link TopCard}: a title of the mod, marked so its card draws it. */
final class Titles {
    /** Invisible, and nothing else sends it. */
    static final String MARK = "\u00a7r\u00a7r\u00a7r";

    private Titles() {
    }

    static void send(EntityPlayerMP p, String main, String sub, int in, int stay, int out) {
        if (p.connection == null) {
            return;
        }
        p.connection.sendPacket(new SPacketTitle(in, stay, out));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, new TextComponentString(sub)));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, new TextComponentString(MARK + main)));
    }
}
