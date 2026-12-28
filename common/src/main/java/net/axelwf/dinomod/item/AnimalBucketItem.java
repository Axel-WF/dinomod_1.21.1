package net.axelwf.dinomod.item;

import dev.architectury.core.item.ArchitecturyMobBucketItem;
import java.util.function.Supplier;
import net.axelwf.dinomod.entity.Bucketing;
import net.axelwf.dinomod.entity.SimpleAnimalEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** A bucket of water with a small swimmer in it, see {@link Bucketing}. Each species that fits has one. */
public final class AnimalBucketItem extends ArchitecturyMobBucketItem {
    private final Supplier<EntityType<SimpleAnimalEntity>> species;

    public AnimalBucketItem(Supplier<EntityType<SimpleAnimalEntity>> species, Properties properties) {
        super(species, () -> Fluids.WATER, () -> SoundEvents.BUCKET_EMPTY_FISH, properties);
        this.species = species;
    }

    public EntityType<SimpleAnimalEntity> species() {
        return species.get();
    }

    @Override
    public void checkExtraContent(@Nullable Player player, Level level, ItemStack bucket, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            Bucketing.empty(server, species.get(), bucket, pos);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.dinomod.animal_bucket", species.get().getDescription());
    }
}
