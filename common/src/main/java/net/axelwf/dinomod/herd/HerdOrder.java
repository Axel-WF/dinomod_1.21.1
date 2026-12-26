package net.axelwf.dinomod.herd;

import org.jetbrains.annotations.Nullable;

/** What a player can tell their dinosaurs. Which of it is for whom is in {@link Audience}. */
public enum HerdOrder {
    ATTACK(null, 1.6F),
    AGGRESSIVE(Mood.AGGRESSIVE, 1.4F),
    DEFENSIVE(Mood.DEFENSIVE, 1.2F),
    PASSIVE(Mood.PASSIVE, 1.0F),
    STAY(null, 0.7F),
    HOME(null, 0.8F),
    /** Takes the dinosaur the player looks at into the herd, or out of it. */
    MEMBER(null, 1.0F),
    FOLLOW(null, 0.9F),
    WANDER(null, 1.1F);

    private final @Nullable Mood mood;
    private final float pitch;

    HerdOrder(@Nullable Mood mood, float pitch) {
        this.mood = mood;
        this.pitch = pitch;
    }

    /** The one it switches to, or null if it is about something else. */
    public @Nullable Mood mood() {
        return mood;
    }

    /** Of the whistle. */
    float pitch() {
        return pitch;
    }

    /** Whether it is about whatever the player looks at. */
    public boolean needsTarget() {
        return this == ATTACK || this == MEMBER;
    }

    /** Whom a herd fights without being told. */
    public enum Mood {
        /** Nobody. */
        PASSIVE,
        /** Whoever hurts its owner or one of them, or is hurt by its owner. */
        DEFENSIVE,
        /** Also monsters and wild hunters that come close. */
        AGGRESSIVE
    }
}
