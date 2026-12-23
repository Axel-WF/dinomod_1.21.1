package net.axelwf.dinomod.spawning;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.registry.ModGameRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * Keeps every creature that is not from this mod from appearing by itself in the Overworld, when the game rule says so.
 * The mixins in {@code mixin.spawning} ask here. Spawn eggs, commands, breeding and golems built by players always work,
 * and so do the Nether and the End, which have no dinosaurs.
 */
public final class VanillaMobs {
    private VanillaMobs() {
    }

    /** Whether vanilla's own ways of spawning may run in this world. */
    public static boolean mayAppear(ServerLevel level) {
        return level.dimension() != Level.OVERWORLD || level.getGameRules().getBoolean(ModGameRules.VANILLA_MOBS);
    }

    /** The same for one kind of creature. Ours always may. */
    public static boolean mayAppear(ServerLevel level, EntityType<?> type) {
        return mayAppear(level) || BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(DinoMod.MOD_ID);
    }

    /** The same for a single entity. Everything that is not a creature always may. */
    public static boolean mayAppear(ServerLevel level, Entity entity) {
        return !(entity instanceof Mob) || mayAppear(level, entity.getType());
    }
}
