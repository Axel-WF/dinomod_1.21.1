package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.RiderKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On the back of a dinosaur, the attack key is its bite. Whoever hangs in its trunk hits that, wherever he looks. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    public @Nullable LocalPlayer player;

    @Shadow
    protected int missTime;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void dinomod$bite(CallbackInfoReturnable<Boolean> info) {
        if (RiderKeys.isRiding(player)) {
            RiderKeys.bite(player);
            info.setReturnValue(false);
        } else if (missTime <= 0 && RiderKeys.hitTrunk((Minecraft) (Object) this)) {
            info.setReturnValue(false);
        }
    }

    /** Holding the key keeps it biting, instead of breaking blocks. */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void dinomod$keepBiting(boolean held, CallbackInfo info) {
        if (RiderKeys.isRiding(player)) {
            if (held) {
                RiderKeys.bite(player);
            }
            info.cancel();
        }
    }
}
