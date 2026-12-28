package net.axelwf.dinomod.compendium.goal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * One of the stages in {@code docs/PROGRESSION.md}. They lock nothing, they only say which goals fit.
 *
 * @param number from 1
 * @param reached what brings a player there, or nothing for the first one
 */
public record Stage(int number, Item icon, Optional<Requirement> reached) {
    static final Codec<Stage> CODEC = RecordCodecBuilder.create(stage -> stage.group(
        Codec.INT.fieldOf("number").forGetter(Stage::number),
        BuiltInRegistries.ITEM.byNameCodec().fieldOf("icon").forGetter(Stage::icon),
        Requirement.CODEC.optionalFieldOf("reached").forGetter(Stage::reached)
    ).apply(stage, Stage::new));
}
