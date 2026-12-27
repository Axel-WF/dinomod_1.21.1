package net.axelwf.dinomod.spawning;

/**
 * The sea has room of its own, apart from rivers and swamps. The numbers are for a player with nothing but sea around him. At a coast there are as
 * many fewer as there is less sea, see {@link Census}. Whoever is under rock does not count, because nobody sees him there.
 */
enum SeaCrowd implements Crowd {
    /** Shoals and whoever swims between them. Nobody sees a small fish from far away, so all of them are close to the player and go along with him, and there are many groups instead of a few big ones. */
    SMALL(450, 12, 4.0F, 0.6F, 20, 130, 40.0, 72.0, true),
    /** Up to about 6 blocks long, also in groups. */
    MEDIUM(14, 2, 0.3F, 0.15F, 20, 0, 96.0, Census.AREA, false),
    /** The giants. Meeting one is an event. */
    LARGE(3, 1, 0.12F, 0.02F, 8, 0, 96.0, Census.AREA, false),
    /** Small ones on the ground, who are only there for divers. They never take the place of those further up. */
    FLOOR(30, 3, 0.5F, 0.2F, 20, 5, 40.0, 72.0, true);

    /** Small ones come one after the other so quickly that a shoal is there within a second. */
    private static final int SMALL_PACE = 6;

    private final int room;
    private final int groups;
    private final float settled;
    private final float chance;
    private final int rarity;
    private final int near;
    private final double surroundings;
    private final double area;
    private final boolean fleeting;

    SeaCrowd(int room, int groups, float settled, float chance, int rarity, int near, double surroundings, double area, boolean fleeting) {
        this.room = room;
        this.groups = groups;
        this.settled = settled;
        this.chance = chance;
        this.rarity = rarity;
        this.near = near;
        this.surroundings = surroundings;
        this.area = area;
        this.fleeting = fleeting;
    }

    static SeaCrowd of(SpawnRule rule) {
        return switch (rule.realm()) {
            case MEDIUM -> MEDIUM;
            case LARGE -> LARGE;
            default -> rule.place() == SpawnRule.Place.SEA_FLOOR ? FLOOR : SMALL;
        };
    }

    /** With nothing but sea around. */
    int room() {
        return room;
    }

    @Override
    public int groups() {
        return groups;
    }

    @Override
    public float settled() {
        return settled;
    }

    @Override
    public float chance() {
        return chance;
    }

    @Override
    public int rarity() {
        return rarity;
    }

    @Override
    public int near() {
        return near;
    }

    @Override
    public double surroundings() {
        return surroundings;
    }

    @Override
    public double area() {
        return area;
    }

    @Override
    public float plenty() {
        return fleeting ? 0.85F : Crowd.super.plenty();
    }

    @Override
    public boolean isFleeting() {
        return fleeting;
    }

    @Override
    public int pace() {
        return fleeting ? SMALL_PACE : 1;
    }
}
