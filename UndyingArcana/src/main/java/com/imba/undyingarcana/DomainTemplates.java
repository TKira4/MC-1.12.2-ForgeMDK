package com.imba.undyingarcana;

/** Starting points for a Domain Weave: the five built-in laws rebuilt from nodes, and three new ideas. */
public final class DomainTemplates {
    public static final String[] NAME = {"Sure-Hit", "Inverted Gravity", "Orbit", "Chain Detonation", "Shared Pain", "Frozen Arena", "Stone Forest", "Slow Time Field"};

    private DomainTemplates() {
    }

    public static SpellGraph build(int i) {
        SpellGraph g = new SpellGraph();
        g.name = NAME[Math.max(0, Math.min(NAME.length - 1, i))];
        SpellGraph.Node sh = g.add(SpellGraph.SHELL, 0, 0);
        sh.p[1] = 24;
        sh.p[2] = 15;
        switch (i) {
            case 0: {
                g.add(SpellGraph.R_BEND, 0, 70).p[0] = 3;
                SpellGraph.Node a = g.add(SpellGraph.R_AMPLIFY, 0, 115);
                a.p[0] = 20;
                a.p[1] = 1;
                g.add(SpellGraph.R_REACH, 0, 160).p[0] = 2;
                break;
            }
            case 1: {
                g.add(SpellGraph.R_GRAVITY, 0, 70);
                break;
            }
            case 2: {
                SpellGraph.Node b = g.add(SpellGraph.R_BEND, 0, 70);
                b.p[0] = 1;
                b.p[1] = 1;
                break;
            }
            case 3: {
                g.add(SpellGraph.R_CHAIN, 0, 70);
                break;
            }
            case 4: {
                g.add(SpellGraph.R_PAIN, 0, 70);
                break;
            }
            case 5: {
                sh.p[0] = 3;
                sh.p[1] = 20;
                sh.p[3] = 2;
                sh.p[4] = 1;
                sh.p[5] = 3;
                g.add(SpellGraph.TERRAIN, 0, 90).p[0] = 1;
                SpellGraph.Node t = g.add(SpellGraph.R_TIME, 0, 135);
                t.p[0] = 30;
                // every enemy caught is frozen on the way in
                int ev = g.nodes.size();
                g.add(SpellGraph.D_ENTER, 150, 0);
                int st = g.nodes.size();
                g.add(SpellGraph.STATUSA, 270, 0).p[0] = 1;
                g.link(ev, 0, st, 0);
                g.link(ev, 1, st, 1);
                break;
            }
            case 6: {
                sh.p[0] = 1;
                sh.p[1] = 20;
                sh.p[3] = 5;
                sh.p[4] = 2;
                sh.p[5] = 2;
                g.add(SpellGraph.TERRAIN, 0, 90).p[0] = 2;
                // the forest strikes: every 3 s, up to 3 enemies take a hit
                int ev = g.nodes.size();
                g.add(SpellGraph.D_PULSE, 150, 0).p[0] = 3;
                int c = g.nodes.size();
                g.add(SpellGraph.D_CENTER, 150, 60);
                int fe = g.nodes.size();
                SpellGraph.Node each = g.add(SpellGraph.FOR_EACH, 270, 0);
                each.p[0] = 12;
                each.p[1] = 3;
                int dm = g.nodes.size();
                g.add(SpellGraph.DAMAGE, 400, 0).p[0] = 5;
                g.link(ev, 0, fe, 0);
                g.link(c, 0, fe, 1);
                g.link(fe, 0, dm, 0);
                g.link(fe, 2, dm, 1);
                break;
            }
            case 7: {
                sh.p[3] = 6;
                sh.p[5] = 5;
                SpellGraph.Node t = g.add(SpellGraph.R_TIME, 0, 90);
                t.p[0] = 45;
                t.p[1] = 20;
                // when time starts again, everything near the heart is hit at once
                int ev = g.nodes.size();
                g.add(SpellGraph.D_COLLAPSE, 150, 0);
                int fe = g.nodes.size();
                SpellGraph.Node each = g.add(SpellGraph.FOR_EACH, 270, 0);
                each.p[0] = 12;
                each.p[1] = 8;
                int dm = g.nodes.size();
                g.add(SpellGraph.DAMAGE, 400, 0).p[0] = 8;
                g.link(ev, 0, fe, 0);
                g.link(ev, 1, fe, 1);
                g.link(fe, 0, dm, 0);
                g.link(fe, 2, dm, 1);
                break;
            }
        }
        return g;
    }
}
