package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;

/**
 * A mob model in Blockbench's Bedrock format, {@code assets/undyingarcana/geo/<id>.geo.json} (bones with pivot,
 * rotation and parent; box-UV cubes with origin, size, uv, inflate and mirror), read on both sides: the client
 * builds it ({@link GeoModel}), the self-test checks it. Texture: {@code textures/entity/geo/<id>.png}.
 *
 * <p>The six biped bones (head, body, rightArm, leftArm, rightLeg, leftLeg) are top level, as in ModelBiped, so
 * the walk, the head look and every MobAnim clip keep working; any other bone hangs under one of them (forearms,
 * shins, armour, weapons, wings). A "root" bone is ignored (its children become top level).</p>
 */
public final class GeoData {
    public static final String[] STD = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
    private static final Map<String, GeoData> CACHE = new HashMap<>();
    private static List<String> ids;

    public static final class Cube {
        public final float[] origin;
        public final int[] size;
        public final int u;
        public final int v;
        public final float inflate;
        public final boolean mirror;

        Cube(float[] origin, int[] size, int u, int v, float inflate, boolean mirror) {
            this.origin = origin;
            this.size = size;
            this.u = u;
            this.v = v;
            this.inflate = inflate;
            this.mirror = mirror;
        }
    }

    public static final class Bone {
        public final String name;
        public final String parent;
        /** Bedrock pivot: y up from the feet. */
        public final float[] pivot;
        /** Bedrock degrees; Java angles are (-x, -y, z). */
        public final float[] rotation;
        public final List<Cube> cubes = new ArrayList<>();

        Bone(String name, String parent, float[] pivot, float[] rotation) {
            this.name = name;
            this.parent = parent;
            this.pivot = pivot;
            this.rotation = rotation;
        }
    }

    public final String id;
    public final int texW;
    public final int texH;
    public final Map<String, Bone> bones = new LinkedHashMap<>();

    private GeoData(String id, int texW, int texH) {
        this.id = id;
        this.texW = texW;
        this.texH = texH;
    }

    /** The model for an id such as "zombie/walker", or null if there is none (the old model is used). */
    public static synchronized GeoData get(String id) {
        if (CACHE.containsKey(id)) {
            return CACHE.get(id);
        }
        GeoData g = null;
        try (InputStream in = GeoData.class.getResourceAsStream("/assets/undyingarcana/geo/" + id + ".geo.json")) {
            if (in != null) {
                g = parse(id, new JsonParser().parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))).getAsJsonObject());
            }
        } catch (Exception ex) {
            LogManager.getLogger("undyingarcana").warn("Model geo/{} could not be read: {}", id, ex.toString());
        }
        CACHE.put(id, g);
        return g;
    }

    /** Every model id the jar ships (geo/index.txt, one per line). */
    public static synchronized List<String> ids() {
        if (ids == null) {
            List<String> out = new ArrayList<>();
            try (InputStream in = GeoData.class.getResourceAsStream("/assets/undyingarcana/geo/index.txt")) {
                if (in != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (String line; (line = r.readLine()) != null; ) {
                        if (!line.trim().isEmpty()) {
                            out.add(line.trim());
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            ids = Collections.unmodifiableList(out);
        }
        return ids;
    }

    private static GeoData parse(String id, JsonObject root) {
        JsonObject g = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject d = g.getAsJsonObject("description");
        GeoData out = new GeoData(id, d.get("texture_width").getAsInt(), d.get("texture_height").getAsInt());
        for (JsonElement be : g.getAsJsonArray("bones")) {
            JsonObject b = be.getAsJsonObject();
            String parent = b.has("parent") ? b.get("parent").getAsString() : null;
            Bone bone = new Bone(b.get("name").getAsString(), parent, vec(b, "pivot"), vec(b, "rotation"));
            if (b.has("cubes")) {
                for (JsonElement ce : b.getAsJsonArray("cubes")) {
                    JsonObject c = ce.getAsJsonObject();
                    float[] size = vec(c, "size");
                    JsonArray uv = c.getAsJsonArray("uv");
                    bone.cubes.add(new Cube(vec(c, "origin"), new int[]{Math.round(size[0]), Math.round(size[1]), Math.round(size[2])},
                            uv.get(0).getAsInt(), uv.get(1).getAsInt(), c.has("inflate") ? c.get("inflate").getAsFloat() : 0.0f,
                            c.has("mirror") && c.get("mirror").getAsBoolean()));
                }
            }
            out.bones.put(bone.name, bone);
        }
        return out;
    }

    private static float[] vec(JsonObject o, String key) {
        float[] v = new float[3];
        if (o.has(key)) {
            JsonArray a = o.getAsJsonArray(key);
            for (int i = 0; i < 3 && i < a.size(); ++i) {
                v[i] = a.get(i).getAsFloat();
            }
        }
        return v;
    }

    /** The parent a bone really hangs from: "root" and missing parents count as none. */
    public String parentOf(Bone b) {
        String p = b.parent;
        while (p != null && "root".equals(p)) {
            Bone r = this.bones.get(p);
            p = r == null ? null : r.parent;
        }
        return p;
    }

    /** What is wrong with the model; empty when it is fine. */
    public List<String> problems() {
        List<String> out = new ArrayList<>();
        // beasts (GeoBeast) have no biped bones
        for (String s : this.id.startsWith("beast/") ? new String[0] : STD) {
            Bone b = this.bones.get(s);
            if (b == null) {
                out.add("no " + s);
            } else if (this.parentOf(b) != null) {
                out.add(s + " must be top level");
            }
        }
        for (Bone b : this.bones.values()) {
            String p = this.parentOf(b);
            if (p != null && !this.bones.containsKey(p)) {
                out.add(b.name + ": unknown parent " + p);
            }
            for (Cube c : b.cubes) {
                int w = 2 * (c.size[0] + c.size[2]);
                int h = c.size[1] + c.size[2];
                if (c.u < 0 || c.v < 0 || c.u + w > this.texW || c.v + h > this.texH) {
                    out.add(b.name + ": uv " + c.u + "," + c.v + " +" + w + "x" + h + " outside " + this.texW + "x" + this.texH);
                }
            }
        }
        return out;
    }
}
