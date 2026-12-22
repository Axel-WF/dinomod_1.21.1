package net.axelwf.dinomod.mixin;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelMixin implements DinosaurTracker {
    @Unique
    private final Set<DinosaurEntity> dinomod$dinosaurs = new ReferenceOpenHashSet<>();

    @Override
    public Set<DinosaurEntity> dinomod$dinosaurs() {
        dinomod$dinosaurs.removeIf(dinosaur -> dinosaur.isRemoved() || dinosaur.level() != (Object) this);
        return dinomod$dinosaurs;
    }

    /** Vanilla only does this for the ender dragon. */
    @Inject(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("RETURN"))
    private void dinomod$findParts(@Nullable Entity except, AABB area, Predicate<? super Entity> filter, CallbackInfoReturnable<List<Entity>> info) {
        if (dinomod$dinosaurs.isEmpty()) {
            return;
        }
        for (DinosaurEntity dinosaur : dinomod$dinosaurs()) {
            if (dinosaur == except || !dinosaur.partBounds().intersects(area)) {
                continue;
            }
            for (DinosaurPart part : dinosaur.parts()) {
                if (part.getBoundingBox().intersects(area) && filter.test(part)) {
                    info.getReturnValue().add(part);
                }
            }
        }
    }

    /** Searches for a kind of mob, like splash potions do, find a dinosaur by any part of its body. */
    @Inject(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V", at = @At("TAIL"))
    private <T extends Entity> void dinomod$findByParts(EntityTypeTest<Entity, T> type, AABB area, Predicate<? super T> filter, List<? super T> found, int limit, CallbackInfo info) {
        if (dinomod$dinosaurs.isEmpty()) {
            return;
        }
        for (DinosaurEntity dinosaur : dinomod$dinosaurs()) {
            if (found.size() >= limit) {
                return;
            }
            T match = type.tryCast(dinosaur);
            if (match != null && dinosaur.touches(area) && !found.contains(match) && filter.test(match)) {
                found.add(match);
            }
        }
    }
}
