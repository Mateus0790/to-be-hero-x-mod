package dev.tobeherox.core;

/** A player's saved state. Mirrors {@code herox-core}'s {@code HeroData}. */
public final class HeroData {
    public int trust = Rules.STARTING_TRUST;
    public int fear = 0;
    public Hero hero = null;
    public int mode = 0;

    public HeroData() {}

    public HeroData(int trust, int fear, Hero hero, int mode) {
        this.trust = trust;
        this.fear = fear;
        this.hero = hero;
        this.mode = mode;
    }

    public HeroData copy() {
        return new HeroData(trust, fear, hero, mode);
    }

    public Standing standing() {
        if (fear >= Rules.VILLAIN_FEAR && fear > trust) return Standing.VILLAIN;
        if (trust <= 0) return Standing.POWERLESS;
        return Standing.HERO;
    }

    public int tier() {
        return Rules.tierOf(standing() == Standing.VILLAIN ? fear : trust);
    }

    public void addTrust(int delta) {
        trust = clamp((long) trust + delta);
    }

    public void addFear(int delta) {
        fear = clamp((long) fear + delta);
    }

    private static int clamp(long v) {
        return (int) Math.max(0, Math.min(Rules.MAX_VALUE, v));
    }

    /** The public loses a tenth of its faith (at least 5); returns the loss. */
    public int onDeath() {
        int loss = Math.min(Math.max(trust / 10, 5), trust);
        addTrust(-loss);
        return loss;
    }

    /** Applies a kill; returns {trust, fear} gained. */
    public int[] onKill(String kind) {
        int[] outcome = Rules.killOutcome(kind);
        int trustGain = standing() == Standing.VILLAIN && outcome[0] > 0 ? outcome[0] / 2 : outcome[0];
        addTrust(trustGain);
        addFear(outcome[1]);
        return new int[] {trustGain, outcome[1]};
    }

    /** The hero whose power may be used now, or the refusal message key. */
    public Refusal canUsePower(boolean isTopRanked) {
        if (hero == null) return Refusal.NO_HERO;
        if (hero == Hero.X && !isTopRanked) return Refusal.NOT_X;
        if (standing() == Standing.POWERLESS && !hero.ignoresTrust()) return Refusal.NO_TRUST;
        return null;
    }

    public enum Standing { HERO, VILLAIN, POWERLESS }

    public enum Refusal {
        NO_HERO, NO_TRUST, NOT_X;

        public Msg message() {
            switch (this) {
                case NO_HERO: return new Msg("msg.tobeherox.no_hero",
                        "You are nobody's hero yet. Choose one with /herox choose <hero>.");
                case NO_TRUST: return new Msg("msg.tobeherox.no_trust",
                        "Nobody believes in you anymore. Your power is gone.");
                default: return new Msg("msg.tobeherox.not_x",
                        "Only the #1 hero, with at least 1000 Trust, can be X.");
            }
        }
    }
}
