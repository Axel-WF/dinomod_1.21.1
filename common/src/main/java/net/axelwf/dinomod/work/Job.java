package net.axelwf.dinomod.work;

import java.util.function.Function;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.ai.Chore;
import net.axelwf.dinomod.entity.ai.CollectChore;
import net.axelwf.dinomod.entity.ai.DigChore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

/**
 * What a species does at a {@link WorkAntennaBlock}.
 *
 * @param reach how far in front of its centre its mouth reaches the ground, in blocks at scale 1
 * @param bag how many things it carries at once
 * @param saddleBag the same with its saddle on
 * @param chore makes what it does there
 */
public record Job(double reach, int bag, int saddleBag, Function<DinosaurEntity, Chore> chore) {
    private static final int BAG = 16;

    /** Digs in the ground, and finds what is in the block tag {@code dinomod:<species>_digs} and the loot table {@code dinomod:gameplay/digging/<species>}. */
    public static Job digging(String species, double reach) {
        return new Job(reach, BAG, BAG, dinosaur -> new DigChore(dinosaur, reach, TagKey.create(Registries.BLOCK, DinoMod.id(species + "_digs")),
            ResourceKey.create(Registries.LOOT_TABLE, DinoMod.id("gameplay/digging/" + species))));
    }

    /** Picks up everything that lies around. */
    public static Job collecting(double reach, int saddleBag) {
        return new Job(reach, BAG, saddleBag, dinosaur -> new CollectChore(dinosaur, reach));
    }
}
