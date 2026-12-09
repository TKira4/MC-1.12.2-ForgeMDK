package com.imba.undyingarcana;

/**
 * What a domain does while it is open. The five built-in laws are fixed presets of these rules;
 * a Domain Weave compiles its Shell, Rule and Terrain nodes into the same struct, so both run
 * through one set of code in SpellDomains.
 */
public final class DomainRules {
    // ---- shell
    /** SpellGraph.SHELL_SHAPE: 0 sphere (the built-in laws), 1 dome, 2 pillar, 3 box, 4 ring. */
    public int shape;
    /** Fx colour, or -1 to take it from the domain's source. */
    public int color = -1;
    public int pattern;
    public int sound;
    /** SpellGraph.BARRIER: 0 traps enemies inside, 1 open, 2 repels enemies. */
    public int barrier;
    // ---- projectiles
    /** Sure-Hit steering of your shots (0 = off). */
    public double steer;
    /** Steered bolts pass through walls. */
    public boolean ghost;
    /** Your bolts loop back and live longer (Orbit). */
    public boolean orbitOwn;
    public boolean catchShots;
    public boolean reflect;
    public boolean seal;
    // ---- bodies
    /** Positive lifts enemies, negative presses them down. */
    public int gravity;
    public double liftHeight;
    public float floatAmp = 1.0f;
    public boolean crash;
    public int slowPct;
    public int hastePct;
    // ---- damage
    /** Multiplier on your own damage to enemies inside. */
    public float ampOwner = 1.0f;
    /** Multiplier on anyone's damage to enemies inside. */
    public float ampAll = 1.0f;
    /** Share of damage moved off players inside onto enemies inside. */
    public float pain;
    /** Share of max HP an enemy that dies inside explodes for. */
    public float chain;
    public double chainRadius = 4.0;
    // ---- support
    public float heal;
    public float mana;
    public float stamina;
    public double reach;
    public int tickEl = -1;
    public float tickPow;
    public int terrain = -1;
    public int density;

    /** The built-in law presets; any other value (bosses) is a domain with no rules. */
    public static DomainRules ofLaw(int law) {
        DomainRules r = new DomainRules();
        switch (law) {
            case SpellDomains.SURE_HIT: {
                r.steer = 0.85;
                r.ghost = true;
                r.ampOwner = 1.2f;
                r.reach = 2.0;
                break;
            }
            case SpellDomains.GRAVITY: {
                r.gravity = 2;
                r.liftHeight = 3.5;
                r.floatAmp = 1.2f;
                r.crash = true;
                break;
            }
            case SpellDomains.ORBIT: {
                r.orbitOwn = true;
                r.catchShots = true;
                break;
            }
            case SpellDomains.CHAIN: {
                r.chain = 0.25f;
                r.chainRadius = 4.0;
                break;
            }
            case SpellDomains.PAIN: {
                r.pain = 0.5f;
                break;
            }
        }
        return r;
    }

    /** Compiles a Domain Weave's Shell, Rule and Terrain nodes. */
    public static DomainRules of(SpellGraph g) {
        DomainRules r = new DomainRules();
        for (SpellGraph.Node n : g.nodes) {
            int[] p = n.p;
            switch (n.type) {
                case SpellGraph.SHELL: {
                    r.shape = p[0];
                    r.color = p[3];
                    r.pattern = p[4];
                    r.sound = p[5];
                    r.barrier = p[6];
                    break;
                }
                case SpellGraph.R_BEND: {
                    r.steer = new double[]{0.3, 0.6, 0.85}[Math.max(0, Math.min(2, p[0] - 1))];
                    r.ghost = p[0] >= 3;
                    r.catchShots = p[1] == 1;
                    r.reflect = p[1] == 2;
                    break;
                }
                case SpellGraph.R_GRAVITY: {
                    r.gravity = p[0];
                    r.liftHeight = p[0] > 0 ? 1.5 * p[0] + 0.5 : 0.0;
                    r.floatAmp = p[0] > 0 ? 1.0f + 0.1f * p[0] : 1.0f;
                    r.crash = p[1] == 1 && p[0] > 0;
                    break;
                }
                case SpellGraph.R_TIME: {
                    r.slowPct = p[0];
                    r.hastePct = p[1];
                    break;
                }
                case SpellGraph.R_AMPLIFY: {
                    if (p[1] == 1) {
                        r.ampOwner = 1.0f + p[0] / 100.0f;
                    } else {
                        r.ampAll = 1.0f + p[0] / 100.0f;
                    }
                    break;
                }
                case SpellGraph.R_PAIN: {
                    r.pain = p[0] / 100.0f;
                    break;
                }
                case SpellGraph.R_CHAIN: {
                    r.chain = p[0] / 100.0f;
                    r.chainRadius = p[1];
                    break;
                }
                case SpellGraph.R_SANCTUARY: {
                    r.heal = p[0];
                    r.mana = p[1];
                    r.stamina = p[2];
                    break;
                }
                case SpellGraph.R_REACH: {
                    r.reach = p[0];
                    break;
                }
                case SpellGraph.R_SEAL: {
                    r.seal = true;
                    break;
                }
                case SpellGraph.R_ELEMENT: {
                    r.tickEl = p[0];
                    r.tickPow = p[1];
                    break;
                }
                case SpellGraph.TERRAIN: {
                    r.terrain = p[0];
                    r.density = p[1];
                    break;
                }
            }
        }
        return r;
    }

    /** One short line per active rule, for the HUD, the Domain screen and the guide. */
    public String summary() {
        StringBuilder b = new StringBuilder();
        if (this.steer > 0.0) add(b, "Bend");
        if (this.orbitOwn) add(b, "Orbit");
        if (this.catchShots) add(b, "Catch");
        if (this.reflect) add(b, "Reflect");
        if (this.seal) add(b, "Seal");
        if (this.gravity > 0) add(b, "Lift");
        if (this.gravity < 0) add(b, "Press");
        if (this.slowPct > 0 || this.hastePct > 0) add(b, "Time");
        if (this.ampOwner > 1.0f || this.ampAll > 1.0f) add(b, "Amplify");
        if (this.pain > 0.0f) add(b, "Pain");
        if (this.chain > 0.0f) add(b, "Chain");
        if (this.heal > 0.0f || this.mana > 0.0f || this.stamina > 0.0f) add(b, "Sanctuary");
        if (this.reach > 0.0) add(b, "Reach");
        if (this.tickEl >= 0) add(b, "Element");
        if (this.terrain >= 0) add(b, "Terrain");
        return b.toString();
    }

    private static void add(StringBuilder b, String s) {
        if (b.length() > 0) {
            b.append(", ");
        }
        b.append(s);
    }
}
