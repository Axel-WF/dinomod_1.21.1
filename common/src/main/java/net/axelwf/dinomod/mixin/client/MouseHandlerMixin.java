package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.compendium.Viewfinder;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The closer a camera brings everything, the slower one turns. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
    private double dinomod$turnSlowly(double angle) {
        return angle * Viewfinder.sensitivity();
    }

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
    private double dinomod$nodSlowly(double angle) {
        return angle * Viewfinder.sensitivity();
    }
}
