package net.axelwf.dinomod.entity.hitbox;

/** Where a hit landed, and how much of its damage counts. The same goes for the drug of a tranquilizer arrow. */
public enum HitRegion {
    HEAD(2.0F),
    BODY(1.0F),
    LEG(0.75F),
    TAIL(0.5F),
    WING(0.5F),
    HORN(0.5F),
    /** A shield of bone in front of the neck. */
    FRILL(0.5F),
    /** Plates of bone on the back. Arrows bounce off, see {@link DinosaurPart#deflection}. */
    PLATE(0.75F),
    /** A closed shell. The same, and hardly anything else gets through either. Whoever hides under one has nothing else, see {@link net.axelwf.dinomod.entity.Sheltering}. */
    SHELL(0.25F),
    /** A shell of leather over open ribs. It takes half of every blow, but a needle gets through. */
    CARAPACE(0.5F);

    private final float damageMultiplier;

    HitRegion(float damageMultiplier) {
        this.damageMultiplier = damageMultiplier;
    }

    public float damageMultiplier() {
        return damageMultiplier;
    }

    /** The same for the venom of a sting. That goes deep, so a leg takes all of it. */
    public float venomMultiplier() {
        return this == LEG ? 1.0F : damageMultiplier;
    }

    /** Whether no needle and no arrow gets through. */
    public boolean isShield() {
        return this == PLATE || this == SHELL;
    }

    /** Whether this is the middle of its body, without head, legs and tail. */
    public boolean isTrunk() {
        return this == BODY || this == SHELL || this == CARAPACE;
    }

    /** Whether it attacks with this. */
    public boolean strikes() {
        return this == HEAD || this == HORN;
    }
}
