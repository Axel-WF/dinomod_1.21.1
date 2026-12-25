package net.axelwf.dinomod.registry;

import net.axelwf.dinomod.mixin.BooleanValueInvoker;
import net.axelwf.dinomod.mixin.GameRulesInvoker;
import net.axelwf.dinomod.mixin.IntegerValueInvoker;
import net.minecraft.world.level.GameRules;

public final class ModGameRules {
    private static final int MAX_SPEED = 100_000;

    /** How fast dinosaurs grow up, in percent. 0 stops it. */
    public static final GameRules.Key<GameRules.IntegerValue> GROWTH_SPEED = GameRulesInvoker.dinomod$register("dinomodGrowthSpeed", GameRules.Category.MOBS,
        IntegerValueInvoker.dinomod$create(100, 0, MAX_SPEED, (server, value) -> { }));

    /** The same for how fast eggs hatch. What they need in that time stays the same. */
    public static final GameRules.Key<GameRules.IntegerValue> HATCHING_SPEED = GameRulesInvoker.dinomod$register("dinomodHatchingSpeed", GameRules.Category.MOBS,
        IntegerValueInvoker.dinomod$create(100, 0, MAX_SPEED, (server, value) -> { }));

    /** How fast the break after an egg goes by, in percent. */
    public static final GameRules.Key<GameRules.IntegerValue> BREEDING_SPEED = GameRulesInvoker.dinomod$register("dinomodBreedingSpeed", GameRules.Category.MOBS,
        IntegerValueInvoker.dinomod$create(100, 1, MAX_SPEED, (server, value) -> { }));

    /** Whether creatures of other mods and the game itself still appear in the Overworld, see {@link net.axelwf.dinomod.spawning.VanillaMobs}. Worlds save all their rules, so they keep the value they had. */
    public static final GameRules.Key<GameRules.BooleanValue> VANILLA_MOBS = GameRulesInvoker.dinomod$register("dinomodVanillaMobs", GameRules.Category.SPAWNING,
        BooleanValueInvoker.dinomod$create(false));

    private ModGameRules() {
    }

    /** Registers them by loading this class. */
    public static void register() {
    }
}
