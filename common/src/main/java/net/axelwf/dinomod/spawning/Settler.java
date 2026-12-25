package net.axelwf.dinomod.spawning;

import net.axelwf.dinomod.entity.Visit;

/** Every animal that the spawner can bring. All of them extend vanilla's {@link net.minecraft.world.entity.animal.Animal}. */
public interface Settler {
    Visit visit();

    /** From its center to the farther end of its body, in blocks. */
    float bodyRadius();

    /** @param grown from 0 for a newborn to 1 for an adult */
    void arriveYoung(float grown);
}
