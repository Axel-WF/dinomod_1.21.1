package net.axelwf.dinomod.mixin.spawning;

import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeehiveDecorator.class)
abstract class BeehiveDecoratorMixin {
    /** Nests on trees come with bees inside, which fly out later. */
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void dinomod$placeNest(TreeDecorator.Context context, CallbackInfo info) {
        if (context.level() instanceof ServerLevelAccessor level && !VanillaMobs.mayAppear(level.getLevel())) {
            info.cancel();
        }
    }
}
