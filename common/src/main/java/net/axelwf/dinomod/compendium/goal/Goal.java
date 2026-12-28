package net.axelwf.dinomod.compendium.goal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * Something a player could do next. Its title and its hint are {@code goal.dinomod.<name of its file>} in the language file.
 *
 * @param stage the {@link Stage} it belongs to, or 0 if it always has the last place
 * @param order the lowest ones come first
 * @param animal whom its picture shows, or nothing
 * @param item what it shows instead
 * @param needs what it only makes sense after, or nothing
 * @param done when it is over, or nothing if it is about the next skull. Then it is there as long as only one step is missing for one, and says which
 */
public record Goal(int stage, int order, Optional<EntityType<?>> animal, Optional<Item> item, Optional<Requirement> needs, Optional<Requirement> done) {
    static final Codec<Goal> CODEC = RecordCodecBuilder.create(goal -> goal.group(
        Codec.INT.fieldOf("stage").forGetter(Goal::stage),
        Codec.INT.optionalFieldOf("order", 0).forGetter(Goal::order),
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("animal").forGetter(Goal::animal),
        BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item").forGetter(Goal::item),
        Requirement.CODEC.optionalFieldOf("needs").forGetter(Goal::needs),
        Requirement.CODEC.optionalFieldOf("done").forGetter(Goal::done)
    ).apply(goal, Goal::new));
}
