package net.axelwf.dinomod.entity.hitbox;

import java.util.Set;
import net.axelwf.dinomod.entity.DinosaurEntity;

/** Implemented by every level, so hit tests can find dinosaurs whose main box is out of reach. */
public interface DinosaurTracker {
    /** Dinosaurs that ticked in this level. May hold removed ones until the next query. */
    Set<DinosaurEntity> dinomod$dinosaurs();
}
