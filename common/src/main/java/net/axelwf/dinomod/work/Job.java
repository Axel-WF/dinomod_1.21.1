package net.axelwf.dinomod.work;

import java.util.function.Function;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Haul;
import net.axelwf.dinomod.entity.Mine;
import net.axelwf.dinomod.entity.ai.Chore;
import net.axelwf.dinomod.entity.ai.CollectChore;
import net.axelwf.dinomod.entity.ai.DigChore;
import net.axelwf.dinomod.entity.ai.FellChore;
import net.axelwf.dinomod.entity.ai.MineChore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.Nullable;

/**
 * What a species does at a {@link WorkAntennaBlock}.
 *
 * @param reach how far in front of its centre its mouth reaches the ground, in blocks at scale 1
 * @param bag how many things it carries at once
 * @param saddleBag the same with its saddle on
 * @param haul how it carries a log where everybody sees it, or null if it brings no wood
 * @param chore makes what it does there
 */
public record Job(double reach, int bag, int saddleBag, @Nullable Haul haul, Function<DinosaurEntity, Chore> chore) {
    private static final int BAG = 16;
    private static final int WOOD_BAG = 32;
    private static final int WOOD_SADDLE_BAG = 64;
    private static final int STONE_BAG = 32;
    private static final int STONE_SADDLE_BAG = 64;

    /** Digs in the ground, and finds what is in the block tag {@code dinomod:<species>_digs} and the loot table {@code dinomod:gameplay/digging/<species>}. */
    public static Job digging(String species, double reach) {
        return new Job(reach, BAG, BAG, null, dinosaur -> new DigChore(dinosaur, reach, TagKey.create(Registries.BLOCK, DinoMod.id(species + "_digs")),
            ResourceKey.create(Registries.LOOT_TABLE, DinoMod.id("gameplay/digging/" + species))));
    }

    /** Picks up everything that lies around. */
    public static Job collecting(double reach, int saddleBag) {
        return new Job(reach, BAG, saddleBag, null, dinosaur -> new CollectChore(dinosaur, reach));
    }

    /**
     * Fells small trees and brings the wood. It always takes a whole tree, also when that is more than fits into its bag.
     *
     * @param distance how far in front of its centre the trunk has to stand, in blocks at scale 1
     */
    public static Job felling(double distance, Haul haul) {
        return new Job(distance, WOOD_BAG, WOOD_SADDLE_BAG, haul, dinosaur -> new FellChore(dinosaur, distance));
    }

    /** Digs a pit and brings the stone. */
    public static Job mining(Mine mine) {
        return new Job(mine.reach(), STONE_BAG, STONE_SADDLE_BAG, null, dinosaur -> new MineChore(dinosaur, mine));
    }
}
