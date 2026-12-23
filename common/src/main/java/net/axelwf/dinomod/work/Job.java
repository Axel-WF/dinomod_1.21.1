package net.axelwf.dinomod.work;

import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What a species does at a {@link WorkAntennaBlock}. It reaches the ground with its mouth like for grazing.
 *
 * @param reach how far in front of its centre its mouth reaches the ground, in blocks at scale 1
 * @param digs the ground it finds something in
 * @param finds what that is, for each time it digs
 */
public record Job(double reach, TagKey<Block> digs, ResourceKey<LootTable> finds) {
    /** Reads the block tag {@code dinomod:<species>_digs} and the loot table {@code dinomod:gameplay/digging/<species>}. */
    public static Job digging(String species, double reach) {
        return new Job(reach, TagKey.create(Registries.BLOCK, DinoMod.id(species + "_digs")), ResourceKey.create(Registries.LOOT_TABLE, DinoMod.id("gameplay/digging/" + species)));
    }
}
