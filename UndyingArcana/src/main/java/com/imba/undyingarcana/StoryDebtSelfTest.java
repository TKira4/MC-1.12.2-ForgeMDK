package com.imba.undyingarcana;

import com.google.gson.Gson;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** After the end: what the merchant knows, the one who lent the king his night, and the lantern that turns golden once. */
final class StoryDebtSelfTest {
    private static final String T = "story's debt: ";
    private static final int ALL = (1 << Story.COUNT) - 1;
    private static WorldServer w;
    private static BlockPos o;

    private StoryDebtSelfTest() {
    }

    private static StoryRoomSelfTest.Guest hero(String name, int seen) {
        StoryRoomSelfTest.Guest p = StoryRoomSelfTest.guest(w, o, name);
        p.inventory.clear();
        Story.data(p).setInteger("seen", seen);
        return p;
    }

    private static StoryRoomSelfTest.Guest done(String name) {
        return hero(name, ALL);
    }

    private static String said(EntityPlayerMP p) {
        StringBuilder b = new StringBuilder();
        for (String s : new ArrayList<String>(Story.heard)) {
            if (s.startsWith(p.getName() + " ")) {
                b.append(b.length() == 0 ? "" : ",").append(s.substring(p.getName().length() + 1).replace(Story.LENDER, ""));
                Story.heard.remove(s);
            }
        }
        return b.toString();
    }

    private static void beats(EntityPlayerMP p) {
        BossBestiary.credit(p, Story.LENDER);
    }

    /** The moment has come in which the lantern turns. */
    private static void later(EntityPlayerMP p) {
        Story.data(p).setLong("kindles", w.getTotalWorldTime());
        Story.look(p);
    }

    private static int lamp(ItemStack s) {
        return NellLantern.is(s) ? s.getItemDamage() : -1;
    }

    static void run(ClanSelfTest.Run r, WorldServer world, BlockPos at) {
        w = world;
        o = at;
        long clock = w.getWorldTime();
        Story.heard = new ArrayList<String>();
        try {
            StorySelfTest.evening();
            key(r);
            before(r);
            paid(r);
            fresh(r);
            together(r);
            home(r);
            settings(r);
            message(r);
        } finally {
            Story.heard = null;
            w.setWorldTime(clock);
            StoryRoom.reset();
            for (WorldServer x : w.getMinecraftServer().worlds) {
                for (EntityPlayer e : new ArrayList<EntityPlayer>(x.playerEntities)) {
                    if (e instanceof StoryRoomSelfTest.Guest) {
                        x.removeEntityDangerously(e);
                    }
                }
            }
        }
    }

    /** The way to the lender needs an Abyssal Key, which could not be crafted for a while. */
    private static void key(ClanSelfTest.Run r) {
        IRecipe k = ForgeRegistries.RECIPES.getValue(new ResourceLocation("undyingarcana", "abyssal_key"));
        boolean any = k != null;
        for (int rank = 0; any && rank < 6; ++rank) {
            InventoryCrafting grid = new InventoryCrafting(new Container() {
                @Override
                public boolean canInteractWith(EntityPlayer p) {
                    return true;
                }
            }, 3, 3);
            for (int i = 0; i < 9; ++i) {
                grid.setInventorySlotContents(i, i == 4 ? GateBlocks.Key.of(rank) : i % 2 == 0 ? new ItemStack(ModItems.RELIC_SHARD) : i == 1 || i == 7 ? new ItemStack(ModItems.MYTHIC_CORE) : new ItemStack(Items.ENDER_EYE));
            }
            any = k.matches(grid, w) && k.getCraftingResult(grid).getItem() == AbyssTower.ABYSSAL_KEY;
        }
        r.check(any, T + "an Abyssal Key can be crafted from a Gate Key of any rank");
        r.check(ForgeRegistries.RECIPES.getValue(new ResourceLocation("undyingarcana", "sigil_astral_calamity")) != null, T + "and the lender's sigil from that");
    }

    private static EntityLSBoss lender(double x) {
        EntityLSBoss b = new EntityAstralCalamity(w);
        b.setPosition(o.getX() + x, o.getY(), o.getZ() + 0.5);
        w.spawnEntity(b);
        return b;
    }

    private static void away(EntityLSBoss b) {
        b.setDead();
        w.removeEntityDangerously(b);
    }

    /** Whoever meets and beats it before the night is over has not paid anything yet. */
    private static void before(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest p = hero("DebtEarly", ALL & ~(1 << Story.DAWN));
        Story.data(p).setBoolean("king", true);
        p.inventory.addItemStackToInventory(new ItemStack(NellLantern.BLOCK));
        EntityLSBoss b = lender(6.5);
        Story.look(p);
        Story.look(p);
        String a = said(p);
        beats(p);
        String c = said(p);
        beats(p);
        r.check(a.equals(".meet") && c.equals(".fall.early") && said(p).isEmpty(), T + "beaten before the last scene it says that it will come again, once (" + a + "; " + c + ")");
        later(p);
        r.check(Story.debt(p) == Story.NONE && lamp(p.inventory.getStackInSlot(0)) == 0 && Story.peddler(p).length == 0, T + "nothing is paid, no lantern turns, the merchant only trades");
        // then the night ends
        Story.data(p).setInteger("seen", ALL);
        Story.look(p);
        Story.look(p);
        a = said(p);
        r.check(a.equals(".meet.again") && Story.debt(p) == Story.OWED, T + "after the end it speaks of the interest, once (" + a + ")");
        beats(p);
        r.check(said(p).equals(".fall.again") && Story.debt(p) == Story.PAID, T + "and this time the debt is paid");
        away(b);
    }

    private static int[] trade(EntityArcaneMerchant m, EntityPlayer p) {
        // the same words the window gets
        return new Gson().fromJson(m.toClientJson(p, Story.peddler((EntityPlayerMP) p)), EntityArcaneMerchant.Payload.class).says;
    }

    private static void paid(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest p = done("DebtPaid"), other = hero("DebtOther", 7);
        EntityArcaneMerchant m = new EntityArcaneMerchant(w);
        m.setup(w.getTotalWorldTime() + 6000L, w.rand);
        int[] none = trade(m, other), first = trade(m, p), again = trade(m, p);
        r.check(none.length == 0 && Arrays.equals(first, new int[]{1, 2}) && Arrays.equals(again, new int[]{2}) && Story.debt(p) == Story.KNOWN, T + "the merchant tells it to those who saw the end, then only repeats the hint");
        r.check(new Gson().fromJson(m.toClientJson(p), EntityArcaneMerchant.Payload.class).says.length == 0 && m.processInteract(p, EnumHand.MAIN_HAND), T + "a purchase brings no words");

        ItemStack dim = new ItemStack(NellLantern.BLOCK);
        p.inventory.setInventorySlotContents(20, dim.copy());
        p.inventory.offHandInventory.set(0, dim.copy());
        other.inventory.setInventorySlotContents(0, dim.copy());
        beats(p);
        String a = said(p);
        Story.look(p);
        r.check(a.equals(".fall") && Story.debt(p) == Story.PAID && lamp(p.inventory.getStackInSlot(20)) == 0, T + "beaten after the end its last words are that the debt is paid, and the lantern waits for them (" + a + ")");
        p.setHealth(0.0f);
        later(p);
        boolean waits = Story.debt(p) == Story.PAID;
        p.setHealth(p.getMaxHealth());
        // logging out in between keeps only what is saved
        NBTTagCompound saved = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).copy();
        p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
        later(p);
        r.check(waits && Story.debt(p) == Story.GOLD && lamp(p.inventory.getStackInSlot(20)) == 1 && lamp(p.inventory.offHandInventory.get(0)) == 1, T + "then every lantern they carry turns golden, but not while they are dead");
        r.check(lamp(other.inventory.getStackInSlot(0)) == 0 && Story.debt(other) == Story.NONE, T + "nobody else's does");

        int before = Story.data(p).hashCode();
        beats(p);
        EntityLSBoss b = lender(6.5);
        Story.look(p);
        Story.look(p);
        away(b);
        r.check(said(p).isEmpty() && Story.data(p).hashCode() == before, T + "all of it happens once: later victories are only a fight");
        first = trade(m, p);
        again = trade(m, p);
        r.check(Arrays.equals(first, new int[]{3, 4}) && again.length == 0, T + "the merchant has a last word about it, once");
        r.check(Story.next(p) == Story.COUNT && !Story.expects(p), T + "Nell does not come back for it");
    }

    /** One who never saw the merchant or the boss before. */
    private static void fresh(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest p = done("DebtFresh");
        EntityLSBoss b = lender(6.5);
        Story.look(p);
        Story.look(p);
        away(b);
        String a = said(p);
        beats(p);
        r.check(a.equals(".meet") && said(p).equals(".fall") && Story.debt(p) == Story.PAID, T + "the merchant's word is not needed (" + a + ")");
        later(p);
        r.check(Story.gold(p) && !Story.hasLantern(p), T + "without a lantern in the bag it is paid all the same");
        BlockPos sh = o.add(3, 0, 3);
        IBlockState was = w.getBlockState(sh);
        w.setBlockState(sh, ModItems.SHRINE.getDefaultState(), 2);
        StoryRoom.reset();
        StoryRoom.enter(p);
        boolean in = StoryRoomSelfTest.in(p);
        Quests.act(p, Story.OP_LAMP, "", 0);
        int got = -1;
        for (ItemStack s : p.inventory.mainInventory) {
            got = Math.max(got, lamp(s));
        }
        Quests.act(p, Story.OP_LEAVE, "", 0);
        w.setBlockState(sh, was, 2);
        w.removeEntityDangerously(p);
        r.check(in && got == 1, T + "the one on her chair is golden (" + in + " " + got + ")");
    }

    /** One fight, three players: each pays for themselves. */
    private static void together(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest p = done("DebtA"), q = done("DebtB"), z = hero("DebtC", 7);
        for (EntityPlayer e : new EntityPlayer[]{p, q, z}) {
            w.spawnEntity(e);
        }
        EntityLSBoss b = lender(5.5);
        Story.heard.clear();
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(b, DamageSource.causePlayerDamage(p)));
        String a = said(p), c = said(q), d = said(z);
        away(b);
        r.check(a.equals(".fall") && c.equals(".fall") && d.equals(".fall.early") && Story.debt(p) == Story.PAID && Story.debt(q) == Story.PAID && Story.debt(z) == Story.NONE, T + "three beat it together, each has their own part (" + a + "; " + c + "; " + d + ")");
        for (EntityPlayer e : new EntityPlayer[]{p, q, z}) {
            w.removeEntityDangerously(e);
        }
    }

    /** Lanterns that were somewhere else at that moment. */
    private static void home(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest p = done("DebtHome"), z = done("DebtLate");
        beats(p);
        later(p);
        BlockPos at = o.add(2, 0, 2);
        IBlockState was = w.getBlockState(at), dim = NellLantern.BLOCK.getDefaultState();
        w.setBlockState(at, dim, 2);
        z.setPosition(at.getX() + 1.5, at.getY(), at.getZ() + 0.5);
        w.spawnEntity(z);
        NellLantern.BLOCK.updateTick(w, at, w.getBlockState(at), w.rand);
        boolean still = !w.getBlockState(at).getValue(NellLantern.GOLD);
        p.setPosition(at.getX() + 60.5, at.getY(), at.getZ() + 0.5);
        w.spawnEntity(p);
        NellLantern.BLOCK.updateTick(w, at, w.getBlockState(at), w.rand);
        still &= !w.getBlockState(at).getValue(NellLantern.GOLD);
        p.setPosition(at.getX() - 1.5, at.getY(), at.getZ() + 0.5);
        NellLantern.BLOCK.updateTick(w, at, w.getBlockState(at), w.rand);
        IBlockState now = w.getBlockState(at);
        r.check(NellLantern.BLOCK.getTickRandomly() && still && now.getValue(NellLantern.GOLD), T + "one that stands at home turns when its owner is near, and for nobody else");
        r.check(NellLantern.BLOCK.damageDropped(now) == 1 && NellLantern.BLOCK.damageDropped(dim) == 0 && NellLantern.BLOCK.getStateFromMeta(1).equals(now) && NellLantern.BLOCK.getStateFromMeta(0).equals(dim) && now.getLightValue(w, at) == 15, T + "it stays golden when it is picked up, saved and set down");
        w.setBlockState(at, was, 2);
        w.removeEntityDangerously(p);
        w.removeEntityDangerously(z);
        ItemStack chest = new ItemStack(NellLantern.BLOCK), given = new ItemStack(NellLantern.BLOCK);
        chest.getItem().onUpdate(chest, w, p, 5, false);
        given.getItem().onUpdate(given, w, z, 5, false);
        r.check(lamp(chest) == 1 && lamp(given) == 0, T + "one out of a chest turns in their hands");
    }

    private static void settings(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest j = done("DebtJournal"), f = done("DebtOff"), q = done("DebtRule");
        Quests.act(j, Story.OP_MODE, "", Story.JOURNAL);
        Quests.act(f, Story.OP_MODE, "", Story.OFF);
        EntityLSBoss b = lender(6.5);
        Story.look(j);
        Story.look(f);
        away(b);
        int words = Story.peddler(j).length + Story.peddler(f).length;
        beats(j);
        beats(f);
        later(j);
        later(f);
        r.check(words == 0 && said(j).isEmpty() && said(f).isEmpty() && Story.gold(j) && Story.gold(f), T + "Journal only or off: no words, but what was paid is paid");
        String rule = w.getGameRules().getString(Quests.RULE);
        w.getGameRules().setOrCreateGameRule(Quests.RULE, "false");
        beats(q);
        boolean quiet = said(q).isEmpty() && Story.debt(q) == Story.OWED && Story.peddler(q).length == 0;
        w.getGameRules().setOrCreateGameRule(Quests.RULE, rule);
        r.check(quiet, T + "off with the quest rule: nothing happens");
    }

    private static void message(ClanSelfTest.Run r) {
        SkillNet.MsgStory a = SkillNet.MsgStory.state(true, ALL, new int[Story.COUNT], new int[Story.COUNT], 1023, Story.COUNT, false, Story.FULL, Story.GOLD), b = new SkillNet.MsgStory();
        ByteBuf buf = Unpooled.buffer();
        a.toBytes(buf);
        b.fromBytes(buf);
        r.check(b.debt == Story.GOLD && b.scene == Story.COUNT && b.seen == ALL && b.breaths == 1023 && b.line.isEmpty() && buf.readableBytes() == 0, T + "the client is told");
    }
}
