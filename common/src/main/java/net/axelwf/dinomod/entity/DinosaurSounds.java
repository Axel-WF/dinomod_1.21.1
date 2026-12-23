package net.axelwf.dinomod.entity;

import net.minecraft.sounds.SoundEvent;

/**
 * What a species sounds like.
 *
 * @param step one footstep while walking. Running ones are twice as loud
 * @param swim one beat of the tail in the water
 * @param breath one breath while asleep
 * @param bite the jaws snapping shut, or whatever else it attacks with
 * @param collapse passing out
 * @param impact the body hitting the ground after that
 */
public record DinosaurSounds(Sound step, Sound swim, Sound breath, Sound roar, Sound bite, Sound eat, Sound collapse, Sound impact, Sound wake) {
    public record Sound(SoundEvent event, float volume, float pitch) {
    }
}
