package net.axelwf.dinomod.entity;

/** Pulling everything under its shell and waiting there, for species with the animations for that. While nothing but the shell is out, every hit lands on it. */
public final class Sheltering {
    /** Ticks into pulling everything in until it is, and into coming out until it is not any more. */
    private static final int CLOSED_TICK = 6;
    private static final int OPEN_TICK = 4;

    private final DinosaurEntity dinosaur;

    Sheltering(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether it does this right now, from the start to the end. */
    public boolean isActive() {
        return dinosaur.action() == DinosaurAction.HIDE_START || dinosaur.action() == DinosaurAction.HIDE;
    }

    /** Whether nothing but its shell is out, also as a ball. Known on every side. */
    public boolean isClosed() {
        return dinosaur.rolling().isBall() || switch (dinosaur.action()) {
            case HIDE_START -> dinosaur.actionTicks() >= CLOSED_TICK;
            case HIDE -> true;
            case HIDE_END -> dinosaur.actionTicks() <= OPEN_TICK;
            default -> false;
        };
    }

    /** Returns false if it is busy. */
    public boolean hide() {
        return dinosaur.perform(DinosaurAction.HIDE_START);
    }

    public void comeOut() {
        if (isActive()) {
            dinosaur.start(DinosaurAction.HIDE_END);
        }
    }
}
