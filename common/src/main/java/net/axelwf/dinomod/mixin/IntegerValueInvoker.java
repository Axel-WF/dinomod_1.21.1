package net.axelwf.dinomod.mixin;

import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRules.IntegerValue.class)
public interface IntegerValueInvoker {
    @Invoker("create")
    static GameRules.Type<GameRules.IntegerValue> dinomod$create(int initial, int min, int max, BiConsumer<MinecraftServer, GameRules.IntegerValue> listener) {
        throw new AssertionError();
    }
}
