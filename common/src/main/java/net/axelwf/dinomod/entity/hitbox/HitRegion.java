package net.axelwf.dinomod.entity.hitbox;

/** Where a hit landed, and how much of its damage counts. */
public enum HitRegion {
    HEAD(2.0F),
    BODY(1.0F),
    LEG(0.75F),
    TAIL(0.5F),
    WING(0.5F);

    private final float damageMultiplier;

    HitRegion(float damageMultiplier) {
        this.damageMultiplier = damageMultiplier;
    }

    public float damageMultiplier() {
        return damageMultiplier;
    }
}
