package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.CustomData;

/** A small swimmer in a bucket of water. Everything about it goes along, as it would be saved, and comes out again. */
public final class Bucketing {
    /** Where it was and what it was doing there stays behind. So does the tank it was in. */
    private static final String[] LEFT_BEHIND = {"Pos", "Motion", "Rotation", "FallDistance", "OnGround", "Tank"};

    private Bucketing() {
    }

    static void fill(SimpleAnimalEntity animal, Player player, InteractionHand hand) {
        animal.residing().leave();
        animal.herding().leave();
        animal.work().leave();
        ItemStack bucket = new ItemStack(ModItems.bucketOf(animal.getType()));
        CompoundTag data = animal.saveWithoutId(new CompoundTag());
        for (String tag : LEFT_BEHIND) {
            data.remove(tag);
        }
        bucket.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(data));
        if (animal.hasCustomName()) {
            bucket.set(DataComponents.CUSTOM_NAME, animal.getCustomName());
        }
        animal.playSound(SoundEvents.BUCKET_FILL_FISH, 1.0F, 1.0F);
        player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, bucket, false));
        if (player instanceof ServerPlayer server) {
            CriteriaTriggers.FILLED_BUCKET.trigger(server, bucket);
        }
        animal.discard();
    }

    /** Puts whoever is in the bucket where its water went. A bucket from the creative inventory holds somebody new. */
    public static void empty(ServerLevel level, EntityType<SimpleAnimalEntity> type, ItemStack bucket, BlockPos pos) {
        SimpleAnimalEntity animal = type.create(level);
        CompoundTag data = bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        float yaw = level.random.nextFloat() * 360.0F;
        if (data.isEmpty()) {
            animal.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.BUCKET, null);
        } else {
            // In creative mode a bucket can be emptied twice.
            if (data.hasUUID("UUID") && level.getEntity(data.getUUID("UUID")) != null) {
                data.remove("UUID");
            }
            animal.load(data);
        }
        animal.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
        animal.yBodyRot = animal.yHeadRot = yaw;
        // Or it would flop for a moment.
        animal.setDiving(true);
        if (!animal.isTame()) {
            // Somebody brought it. In the sea it is one of those there again, everywhere else it stays.
            if (SpawnPlaces.isSea(level, pos.getX(), pos.getZ())) {
                animal.visit().start(true);
            } else {
                animal.visit().end();
            }
        }
        level.addFreshEntity(animal);
    }
}
