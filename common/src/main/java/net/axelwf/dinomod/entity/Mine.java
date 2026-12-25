package net.axelwf.dinomod.entity;

import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * How a species breaks stone, see {@link Mining}.
 *
 * @param blocks what it breaks
 * @param cover what it throws away at work to get to that
 * @param reach how far in front of its centre the middle of the block is, in blocks at scale 1
 * @param swings its animations for that
 */
public record Mine(TagKey<Block> blocks, TagKey<Block> cover, double reach, List<Swing> swings) {
    /**
     * @param hits ticks of the animation in which it hits the stone
     * @param lowest how much higher than its feet the block may be at least, in blocks
     * @param highest the same at most
     * @param weight how often it picks this one, compared to the others for the same height. With a rider it only uses the most common one
     */
    public record Swing(DinosaurAction action, List<Integer> hits, int lowest, int highest, int weight) {
    }
}
