package net.axelwf.dinomod.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Player.class)
public interface PlayerAccessor {
    /** How long he has slept. It goes on counting for a moment after he got up, so whoever lies down has to start again. */
    @Accessor("sleepCounter")
    void dinomod$setSleepCounter(int ticks);
}
