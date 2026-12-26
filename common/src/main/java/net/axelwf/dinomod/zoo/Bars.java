package net.axelwf.dinomod.zoo;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;

/** What cables and gates have in common: nobody gets through between them, but arrows and thrown food do. */
final class Bars {
    private Bars() {
    }

    static boolean letThrough(CollisionContext context) {
        return context instanceof EntityCollisionContext mover && (mover.getEntity() instanceof Projectile || mover.getEntity() instanceof ItemEntity);
    }
}
