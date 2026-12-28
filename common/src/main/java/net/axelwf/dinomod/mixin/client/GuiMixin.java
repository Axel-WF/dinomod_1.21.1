package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.compendium.Viewfinder;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever looks through a camera sees its frame, and no bars. */
@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void dinomod$showViewfinder(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
        if (Viewfinder.isActive()) {
            Viewfinder.draw(graphics);
            info.cancel();
        }
    }
}
