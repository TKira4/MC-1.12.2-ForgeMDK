package com.imba.undyingarcana;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Biome forms of the zombie types: Frost (cold), Husk (dry hot), Bog (swamp), Cinder (Nether). */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class BiomeZombies {
    public static final int NONE = 0, FROST = 1, HUSK = 2, BOG = 3, CINDER = 4;
    public static final String[] NAMES = {"", "Frost", "Husk", "Bog", "Cinder"};
    public static final String[] TABLES = {"", "frost_zombie", "husk_zombie", "bog_zombie", "cinder_zombie"};
    /** Render tint per variant, 0xRRGGBB. */
    public static final int[] TINT = {0xFFFFFF, 0xA8D8FF, 0xE8D39A, 0x8FB878, 0xFF9A6A};

    private BiomeZombies() {
    }

    /** The biome form that fits pos, ignoring chance. */
    public static int forBiome(World w, BlockPos pos) {
        if (w.provider.getDimension() == -1) {
            return CINDER;
        }
        Biome b = w.getBiome(pos);
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SNOWY) || b.getTemperature(pos) < 0.15f) {
            return FROST;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SWAMP)) {
            return BOG;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SANDY) && (BiomeDictionary.hasType(b, BiomeDictionary.Type.HOT) || BiomeDictionary.hasType(b, BiomeDictionary.Type.MESA))) {
            return HUSK;
        }
        return NONE;
    }

    /** Rolls the biome form for a new zombie at pos (Nether always Cinder). */
    public static int roll(World w, BlockPos pos) {
        if (!Balance.get().biomeZombies) {
            return NONE;
        }
        int v = forBiome(w, pos);
        if (v == NONE || v == CINDER) {
            return v;
        }
        return w.rand.nextFloat() < Balance.get().biomeZombieShare ? v : NONE;
    }

    /** On-hit effect of the biome form. */
    static void onHit(EntityUAZombie z, EntityLivingBase t) {
        switch (z.variant()) {
            case FROST:
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                t.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 60, 0));
                break;
            case HUSK:
                t.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 140, 0));
                break;
            case BOG:
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0));
                break;
            case CINDER:
                t.setFire(4);
                break;
            default:
        }
    }

    /** The Nether has no zombie director: some zombie pigman spawns bring a Cinder zombie along. */
    @SubscribeEvent
    public static void onSpawn(LivingSpawnEvent.CheckSpawn e) {
        if (e.getWorld().isRemote || !(e.getEntityLiving() instanceof EntityPigZombie) || e.getWorld().provider.getDimension() != -1
                || !Balance.get().biomeZombies || e.isSpawner()) {
            return;
        }
        World w = e.getWorld();
        if (w.rand.nextFloat() >= Balance.get().biomeZombieShare * 0.4f) {
            return;
        }
        if (w.getEntitiesWithinAABB(EntityUAZombie.class, e.getEntityLiving().getEntityBoundingBox().grow(48.0)).size() >= 6) {
            return;
        }
        int r = w.rand.nextInt(10);
        ZType t = r < 5 ? ZType.WALKER : (r < 8 ? ZType.RUNNER : (r < 9 ? ZType.BRUTE : ZType.ARMORED));
        BlockPos pos = new BlockPos(e.getX(), e.getY(), e.getZ());
        if (t.height > 2.5f && !(w.isAirBlock(pos.up(2)) && w.isAirBlock(pos.up(3)))) {
            t = ZType.WALKER;
        }
        EntityUAZombie z = new EntityUAZombie(w);
        z.setLocationAndAngles(e.getX(), e.getY(), e.getZ(), w.rand.nextFloat() * 360.0f, 0.0f);
        z.setVariant(CINDER);
        z.setup(t, 0, true, false);
        w.spawnEntity(z);
    }
}
