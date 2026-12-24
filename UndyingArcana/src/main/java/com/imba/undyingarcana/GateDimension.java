package com.imba.undyingarcana;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProviderSingle;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

/**
 * The gate dimension: an empty, dark world where gate dungeons are built, one run per slot along the X axis.
 * Nothing generates or spawns here on its own; the mod builds every room.
 */
public final class GateDimension {
    public static int ID = 77;
    public static DimensionType TYPE;

    private GateDimension() {
    }

    /** The id a dimension of the mod gets: from balance.json (read early, before the server), or a free one if that is taken. */
    static int freeId(String key, int want, String what) {
        try {
            File f = new File(Loader.instance().getConfigDir(), "undyingarcana/balance.json");
            if (f.isFile()) {
                try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                    JsonObject o = new JsonParser().parse(r).getAsJsonObject();
                    if (o.has(key)) {
                        want = o.get(key).getAsInt();
                    }
                }
            }
        }
        catch (Exception ex) {
            LogManager.getLogger("UndyingArcana").warn("Could not read " + key + " from balance.json, using " + want + ": " + ex.getMessage());
        }
        if (DimensionManager.isDimensionRegistered(want)) {
            int free = DimensionManager.getNextFreeDimId();
            LogManager.getLogger("UndyingArcana").warn("Dimension " + want + " is taken, " + what + " uses " + free + " (set " + key + " in balance.json)");
            want = free;
        }
        return want;
    }

    public static void register() {
        ID = freeId("gateDimension", 77, "the gate dimension");
        TYPE = DimensionType.register("ua_gate", "_ua_gate", ID, Provider.class, false);
        DimensionManager.registerDimension(ID, TYPE);
    }

    public static boolean is(World w) {
        return w != null && w.provider.getDimension() == ID;
    }

    public static WorldServer world(net.minecraft.server.MinecraftServer s) {
        return s == null ? null : s.getWorld(ID);
    }

    /** Moves a player to another dimension and point (works for the gate dimension and back). */
    public static void send(EntityPlayerMP p, int dim, double x, double y, double z, float yaw) {
        SpellDomains.release(p);
        if (p.isRiding()) {
            p.dismountRidingEntity();
        }
        p.removePassengers();
        if (p.dimension == dim) {
            p.connection.setPlayerLocation(x, y, z, yaw, p.rotationPitch);
        } else {
            p.changeDimension(dim, new Tp(x, y, z, yaw));
        }
        p.fallDistance = 0.0f;
        p.motionX = 0.0;
        p.motionY = 0.0;
        p.motionZ = 0.0;
    }

    /** Places the entity at a fixed point, no portal search or building. */
    static final class Tp implements ITeleporter {
        final double x, y, z;
        final float yaw;

        Tp(double x, double y, double z, float yaw) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }

        @Override
        public void placeEntity(World world, Entity e, float yaw) {
            e.setLocationAndAngles(this.x, this.y, this.z, this.yaw, e.rotationPitch);
            e.motionX = 0.0;
            e.motionY = 0.0;
            e.motionZ = 0.0;
            e.fallDistance = 0.0f;
        }
    }

    public static class Provider extends WorldProvider {
        @Override
        protected void init() {
            this.biomeProvider = new BiomeProviderSingle(Biomes.VOID);
            this.hasSkyLight = false;
        }

        /** Dim, but never black: walls far from a lamp keep their shape at every brightness setting. */
        @Override
        protected void generateLightBrightnessTable() {
            for (int i = 0; i <= 15; ++i) {
                float dark = 1.0f - i / 15.0f;
                this.lightBrightnessTable[i] = (1.0f - dark) / (dark * 2.0f + 1.0f) * 0.91f + 0.09f;
            }
        }

        @Override
        public DimensionType getDimensionType() {
            return TYPE;
        }

        @Override
        public IChunkGenerator createChunkGenerator() {
            return new Empty(this.world);
        }

        @Override
        public boolean canDropChunk(int x, int z) {
            // with nobody inside, every chunk is queued for unload each tick: keep the ones being built or cleared
            return !Gates.busyChunk(x, z) && super.canDropChunk(x, z);
        }

        @Override
        public boolean canRespawnHere() {
            return false;
        }

        @Override
        public int getRespawnDimension(EntityPlayerMP player) {
            return 0;
        }

        @Override
        public boolean isSurfaceWorld() {
            return false;
        }

        @Override
        public float calculateCelestialAngle(long worldTime, float partialTicks) {
            return 0.5f;
        }

        @Override
        public boolean isDaytime() {
            return false;
        }

        @Override
        public boolean canDoLightning(Chunk chunk) {
            return false;
        }

        @Override
        public boolean canDoRainSnowIce(Chunk chunk) {
            return false;
        }

        @Override
        public boolean canSnowAt(BlockPos pos, boolean checkLight) {
            return false;
        }

        @Override
        public boolean canBlockFreeze(BlockPos pos, boolean byWater) {
            return false;
        }

        @Override
        public void updateWeather() {
            // no weather in the gate dimension
        }

        @Override
        public BlockPos getSpawnPoint() {
            return new BlockPos(0, 65, 0);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public Vec3d getFogColor(float angle, float pt) {
            return GateAtmosphereClient.fogColor();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public Vec3d getSkyColor(Entity camera, float pt) {
            return GateAtmosphereClient.skyColor();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean isSkyColored() {
            return false;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public float getCloudHeight() {
            return -1000.0f;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean doesXZShowFog(int x, int z) {
            return true;
        }

        @Override
        public double getHorizon() {
            return 0.0;
        }
    }

    /** Empty chunks of the void biome; nothing populates or spawns. */
    static final class Empty implements IChunkGenerator {
        final World world;

        Empty(World w) {
            this.world = w;
        }

        @Override
        public Chunk generateChunk(int x, int z) {
            Chunk c = new Chunk(this.world, new ChunkPrimer(), x, z);
            byte[] b = c.getBiomeArray();
            Arrays.fill(b, (byte)Biome.getIdForBiome(Biomes.VOID));
            c.generateSkylightMap();
            return c;
        }

        @Override
        public void populate(int x, int z) {
        }

        @Override
        public boolean generateStructures(Chunk chunk, int x, int z) {
            return false;
        }

        @Override
        public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
            return Collections.emptyList();
        }

        @Nullable
        @Override
        public BlockPos getNearestStructurePos(World w, String name, BlockPos pos, boolean find) {
            return null;
        }

        @Override
        public void recreateStructures(Chunk chunk, int x, int z) {
        }

        @Override
        public boolean isInsideStructure(World w, String name, BlockPos pos) {
            return false;
        }
    }
}
