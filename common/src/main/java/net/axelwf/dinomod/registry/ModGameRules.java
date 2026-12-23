package net.axelwf.dinomod.registry;

import net.axelwf.dinomod.mixin.GameRulesInvoker;
import net.axelwf.dinomod.mixin.IntegerValueInvoker;
import net.minecraft.world.level.GameRules;

public final class ModGameRules {
    private static final int MAX_SPEED = 100_000;

    /** How fast dinosaurs grow up, in percent. 0 stops it. */
    public static final GameRules.Key<GameRules.IntegerValue> GROWTH_SPEED = GameRulesInvoker.dinomod$register("dinomodGrowthSpeed", GameRules.Category.MOBS,
        IntegerValueInvoker.dinomod$create(100, 0, MAX_SPEED, (server, value) -> { }));

    private ModGameRules() {
    }

    /** Registers them by loading this class. */
    public static void register() {
    }
}
