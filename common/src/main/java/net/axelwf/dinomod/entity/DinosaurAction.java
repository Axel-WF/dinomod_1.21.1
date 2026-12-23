package net.axelwf.dinomod.entity;

/** One-off animations that play over standing, walking, running or sleeping. */
public enum DinosaurAction {
    NONE("none", false),
    ROAR("roar", true),
    /** At head height, for big targets. */
    BITE("bite", true, 8, 11),
    /** Down to the ground, for small ones. */
    BITE_LOW("bite_low", true, 8, 11),
    /** Down to the ground without slowing down, for targets that run. Only moves the front of the body. */
    BITE_RUN("bite_run", false, 6, 9),
    /** Only moves the jaw, so it can do it lying down too. */
    EAT("eat", false),
    /** Passing out. Ends lying on its side. */
    FALL("fall", true),
    /** Coming to. Ends standing. */
    WAKE("wake", true),
    /** Crouching and leaping. Lasts until it touches down or hits something, see {@link Pouncing}. */
    POUNCE("pounce", true),
    LAND("land", true),
    /** Holding prey down after a leap. */
    PIN("pin", true);

    private final String animation;
    private final boolean rooted;
    private final int firstBiteTick;
    private final int lastBiteTick;

    DinosaurAction(String animation, boolean rooted) {
        this(animation, rooted, 0, -1);
    }

    /** The bite ticks run from the jaws reaching the target to them closing. */
    DinosaurAction(String animation, boolean rooted, int firstBiteTick, int lastBiteTick) {
        this.animation = animation;
        this.rooted = rooted;
        this.firstBiteTick = firstBiteTick;
        this.lastBiteTick = lastBiteTick;
    }

    public String animation() {
        return animation;
    }

    /** Whether the animation moves the whole body, so the dinosaur cannot walk meanwhile. */
    public boolean isRooted() {
        return rooted;
    }

    /** Whether this happens to the dinosaur, instead of it choosing to. It cannot do anything else meanwhile. */
    public boolean isInvoluntary() {
        return this == FALL || this == WAKE;
    }

    /** Whether it goes for a target with this. */
    public boolean isAttack() {
        return lastBiteTick > 0 || this == POUNCE || this == LAND || this == PIN;
    }

    public boolean bitesAt(int tick) {
        return tick >= firstBiteTick && tick <= lastBiteTick;
    }

    /** The tick the jaws close, or -1 if this is not a bite. */
    public int lastBiteTick() {
        return lastBiteTick;
    }
}
