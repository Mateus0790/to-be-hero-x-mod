package dev.tobeherox.core;

import java.util.UUID;

/** Prints the same lines as herox-core/examples/golden.rs. */
public final class Golden {
    public static void main(String[] args) {
        UUID uuid = new UUID(0x0123456789abcdefL, 0x0123456789abcdefL);
        int[][] states = {{0, 0}, {50, 0}, {500, 0}, {5_000, 0}, {50_000, 0}, {0, 100}, {10, 9_000}};
        long[] rolls = {0, 1, 2, 3, 4, 7, 42, 99, 4_000_000_000L};
        StringBuilder out = new StringBuilder();
        for (Hero hero : Hero.values()) {
            for (int[] s : states) {
                for (int mode = 0; mode < 12; mode++) {
                    for (long roll : rolls) {
                        HeroData data = new HeroData(s[0], s[1], hero, mode);
                        Rules.PowerPlan plan = Rules.powerPlan(hero, data, uuid, roll);
                        out.append(hero.id()).append(" t").append(s[0]).append(" f").append(s[1])
                                .append(" m").append(mode).append(" r").append(roll)
                                .append(" -> next ").append(plan.nextMode).append('\n');
                        for (String c : plan.commands) out.append("  ").append(c).append('\n');
                    }
                }
                HeroData data = new HeroData(s[0], s[1], hero, 0);
                int[] ranks = {-1, 0, 3};
                String[] shown = {"None", "Some(0)", "Some(3)"};
                for (int i = 0; i < ranks.length; i++) {
                    out.append("second ").append(hero.id()).append(" t").append(s[0]).append(" f").append(s[1])
                            .append(' ').append(shown[i]).append('\n');
                    for (String c : Rules.secondCommands(data, ranks[i], "ana")) out.append("  ").append(c).append('\n');
                }
            }
        }
        for (String kind : new String[] {"minecraft:zombie", "minecraft:villager", "minecraft:wither", "minecraft:pig", "player", "minecraft:wolf"}) {
            int[] o = Rules.killOutcome(kind);
            out.append("kill ").append(kind).append(' ').append(o[0]).append(' ').append(o[1]).append('\n');
        }
        for (String c : Rules.setupCommands()) out.append("setup ").append(c).append('\n');
        out.append("world\n");
        for (String c : Rules.worldSecondCommands()) out.append("  ").append(c).append('\n');
        for (Hero hero : Hero.values()) {
            for (int mode = 0; mode < 13; mode++) {
                HeroData data = new HeroData(5_000, 0, hero, mode);
                out.append("cooldown ").append(hero.id()).append(" m").append(mode).append(' ')
                        .append(Rules.powerCooldownSeconds(hero, mode)).append('\n');
                Rules.PowerPlan plan = Rules.selectPlan(hero, data);
                if (plan != null) {
                    out.append("select ").append(hero.id()).append(" m").append(mode).append(" -> ").append(plan.nextMode).append('\n');
                    for (String c : plan.commands) out.append("  ").append(c).append('\n');
                }
            }
        }
        out.append("sneaking ").append(Rules.sneakingCommand()).append('\n');
        System.out.print(out);
    }
}
