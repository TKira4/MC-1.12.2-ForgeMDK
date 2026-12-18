package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Self test for the Overworld events and the Astral Monolith: every monster they can make elite, and all three obelisk waves. */
final class EventSelfTest {
    static ClanSelfTest.TP p;

    private EventSelfTest() {
    }

    /** Elite health and damage must survive the mob's first ticks, a save and a hit, whatever kind of mob it is. */
    private static void elite(ClanSelfTest.Run r, EntityLiving plain, EntityLiving e, BlockPos at, String what) {
        plain.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 0.0f, 0.0f);
        e.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
        Affixes.apply(e, Affixes.CHAMPION | Affixes.SWIFT | Affixes.THORNED | Affixes.WARDED, 2.0, what);
        r.w.spawnEntity(plain);
        r.w.spawnEntity(e);
        for (int k = 0; k < 3; ++k) {
            plain.onUpdate();
            e.onUpdate();
        }
        double hp = e.getMaxHealth() / plain.getMaxHealth();
        double dmg = e.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() / plain.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue();
        r.check(Affixes.isChampion(e) && Math.abs(hp - 4.0) < 0.01 && Math.abs(dmg - 1.5) < 0.01 && e.getHealth() > e.getMaxHealth() * 0.9f,
                String.format("%s can be a champion and keeps its health and damage after its first ticks (x%.2f, x%.2f)", what, hp, dmg));
        NBTTagCompound t = new NBTTagCompound();
        e.writeEntityToNBT(t);
        EntityLiving copy = e instanceof EntityWraith ? new EntityWraith(r.w) : new EntityArcanist(r.w);
        copy.readEntityFromNBT(t);
        r.check(Affixes.of(copy) == Affixes.of(e) && Math.abs(copy.getMaxHealth() - e.getMaxHealth()) < 0.01f, what + " keeps its affixes when saved");
        Affixes.track(e, p, true);
        boolean bar = Affixes.BARS.containsKey(e);
        EntityLiving kin = ((Affixes.Holder) e).minion();
        EliteSelfTest.kill(e);
        r.check(bar && !Affixes.BARS.containsKey(e) && kin != null && kin.getClass() == e.getClass() && !Affixes.isElite(kin),
                what + " champion shows a boss bar until it dies, and calls plain kin");
        plain.setDead();
    }

    static void clear(WorldServer w) {
        for (EntityLiving e : w.getEntities(EntityLiving.class, e -> e instanceof IMob && e.getDistanceSq(p) < 10000.0)) {
            e.setDead();
        }
    }

    static List<EntityLiving> foes(WorldServer w, List<String> ids) {
        List<EntityLiving> out = new ArrayList<EntityLiving>();
        for (String id : ids) {
            Entity e = w.getEntityFromUuid(java.util.UUID.fromString(id));
            if (e instanceof EntityLiving && e.isEntityAlive()) {
                out.add((EntityLiving) e);
            }
        }
        return out;
    }

    /** Right-clicks a block the way a player does. */
    static void click(EntityPlayerMP who, BlockPos at) {
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(who, EnumHand.MAIN_HAND, at, EnumFacing.UP, new Vec3d(at)));
    }

    static void run(ClanSelfTest.Run r) {
        WorldServer w = r.w;
        WorldEvents.Data d = WorldEvents.data(w);
        p = WeaponSelfTest.fighter(r, "EventTester", r.s, ItemStack.EMPTY);
        BlockPos at = r.s.add(0, 40, 0);
        EliteSelfTest.floor(w, at, 8, 8);
        elite(r, new EntityArcanist(w), new EntityArcanist(w), at, "Arcanist");
        elite(r, new EntityWraith(w).scaled(), new EntityWraith(w).scaled(), at, "Wraith");
        EntityZombie z = new EntityZombie(w);
        float hp = z.getMaxHealth();
        Affixes.apply(z, Affixes.SWIFT, 2.0, "Zombie");
        r.check(z.getMaxHealth() == hp && !Affixes.isElite(z), "a mob that cannot carry affixes stays plain instead of stopping the server");
        // ---- rift storms: each makes six defenders, about one in four elite
        int elites = 0, storms = 0;
        for (int k = 0; k < 12; ++k) {
            storms += WorldEvents.startRiftStorm(w, p) ? 1 : 0;
            for (EntityLiving e : w.getEntities(EntityLiving.class, e -> e instanceof EntityWraith || e instanceof EntityArcanist)) {
                elites += e.isEntityAlive() && Affixes.isElite(e) ? 1 : 0;
                e.setDead();
            }
        }
        r.check(storms > 0 && elites > 0, storms + " rift storms start, with elite wraiths and arcanists among the defenders (" + elites + ")");
        d.riftEndTick = 0L;
        // ---- meteor fall: guardians, then the core
        boolean fell = WorldEvents.startMeteorFall(w, p);
        List<EntityLiving> g = foes(w, d.meteorMobs);
        int eg = 0;
        for (EntityLiving e : g) {
            eg += Affixes.isElite(e) ? 1 : 0;
        }
        r.check(fell && g.size() == 4 && eg == 1, "a meteor falls with four guardians, one elite (" + g.size() + ", " + eg + " elite)");
        BlockPos core = new BlockPos(d.meteorX, d.meteorY + 1, d.meteorZ);
        click(p, core);
        r.check(d.meteorActive, "the meteor's core stays sealed while its guardians live");
        for (EntityLiving e : g) {
            EliteSelfTest.kill(e);
        }
        click(p, core);
        r.check(!d.meteorActive, "with the guardians dead the core can be claimed");
        // ---- obelisk
        boolean rose = WorldEvents.startObelisk(w, p);
        click(p, new BlockPos(d.obeliskX, d.obeliskY + 2, d.obeliskZ));
        r.check(rose && d.obeliskWave == 1 && foes(w, d.obeliskMobs).size() == 4, "right-clicking the obelisk starts wave 1 (" + foes(w, d.obeliskMobs).size() + " foes)");
        // ---- the Astral Monolith's warden is an elite arcanist too
        WorldStructures.Site s = new WorldStructures.Site();
        s.type = WorldStructures.MONOLITH;
        s.x = at.getX();
        s.y = at.getY();
        s.z = at.getZ();
        WorldStructures.activateMonolith(w, WorldStructures.data(w), s, p);
        Entity warden = s.guardianUuid.isEmpty() ? null : w.getEntityFromUuid(java.util.UUID.fromString(s.guardianUuid));
        r.check(warden instanceof EntityArcanist && Affixes.isElite(warden), "the Astral Monolith calls an elite warden");
        if (warden != null) {
            warden.setDead();
        }
    }

    /** Called after the events had time to tick: the wave's foes fall and the next wave (or the reward) must come. */
    static void wave(ClanSelfTest.Run r, int wave) {
        WorldEvents.Data d = WorldEvents.data(r.w);
        List<EntityLiving> f = foes(r.w, d.obeliskMobs);
        int elites = 0, champs = 0;
        for (EntityLiving e : f) {
            elites += Affixes.isElite(e) ? 1 : 0;
            champs += e instanceof EntityArcanist && Affixes.isChampion(e) ? 1 : 0;
        }
        boolean ok = wave == 1 ? elites == 1 : (wave == 2 ? f.size() == 5 && elites == 1 : f.size() == 3 && elites == 3 && champs == 1);
        r.check(d.obeliskActive && d.obeliskWave == wave && ok, "obelisk wave " + wave + " stands with its elites (wave " + d.obeliskWave + ", " + f.size() + " foes, " + elites + " elite)");
        for (EntityLiving e : f) {
            e.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1.0e6f);
            e.setDead();
        }
    }

    /** The trial is won; then a saved trial whose chunk is not loaded, as after a restart with nobody online. */
    static void won(ClanSelfTest.Run r) {
        WorldEvents.Data d = WorldEvents.data(r.w);
        r.check(!d.obeliskActive && GateSelfTest.chestWithItems(r.w, chest(r.w, d)), "the third wave falls: the obelisk leaves its chest");
        clear(r.w);
        d.obeliskActive = true;
        d.obeliskWave = 2;
        d.obeliskX = d.obeliskZ = 20000;
        d.obeliskY = 70;
        d.obeliskMobs.clear();
        d.obeliskBlocks.clear();
        d.obeliskEndTick = r.w.getTotalWorldTime() + 1000L;
    }

    static void unloaded(ClanSelfTest.Run r) {
        WorldEvents.Data d = WorldEvents.data(r.w);
        r.check(d.obeliskActive && d.obeliskWave == 2 && !r.w.isBlockLoaded(new BlockPos(20000, 70, 20000)), "a saved trial waits while nobody is near, instead of running its waves (wave " + d.obeliskWave + ")");
        d.obeliskActive = false;
        d.obeliskWave = 0;
        d.markDirty();
        clear(r.w);
        p.setDead();
        r.w.removeEntity(p);
    }

    private static BlockPos chest(WorldServer w, WorldEvents.Data d) {
        for (BlockPos b : BlockPos.getAllInBox(new BlockPos(d.obeliskX, d.obeliskY - 3, d.obeliskZ), new BlockPos(d.obeliskX, d.obeliskY + 6, d.obeliskZ))) {
            if (w.getBlockState(b).getBlock() == Blocks.CHEST) {
                return b;
            }
        }
        return new BlockPos(d.obeliskX, d.obeliskY, d.obeliskZ);
    }
}
