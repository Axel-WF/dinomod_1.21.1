package net.axelwf.dinomod.entity.projectile;

import net.axelwf.dinomod.registry.ModEntityTypes;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** An egg to eat that somebody throws, see {@link net.axelwf.dinomod.item.FoodEggItem}. It breaks, and nothing hatches. */
public class ThrownFoodEgg extends ThrowableItemProjectile {
    private static final int SPLINTERS = 8;
    private static final double SPLINTER_SPEED = 0.08;

    public ThrownFoodEgg(EntityType<? extends ThrownFoodEgg> type, Level level) {
        super(type, level);
    }

    public ThrownFoodEgg(Level level, LivingEntity thrower) {
        super(ModEntityTypes.FOOD_EGG.get(), thrower, level);
    }

    public ThrownFoodEgg(Level level, double x, double y, double z) {
        super(ModEntityTypes.FOOD_EGG.get(), x, y, z, level);
    }

    /** Whoever throws one says which one it is. */
    @Override
    protected Item getDefaultItem() {
        return Items.EGG;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(damageSources().thrown(this, getOwner()), 0.0F);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            level().broadcastEntityEvent(this, EntityEvent.DEATH);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event != EntityEvent.DEATH) {
            super.handleEntityEvent(event);
            return;
        }
        for (int i = 0; i < SPLINTERS; i++) {
            level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                (random.nextFloat() - 0.5) * SPLINTER_SPEED, (random.nextFloat() - 0.5) * SPLINTER_SPEED, (random.nextFloat() - 0.5) * SPLINTER_SPEED);
        }
    }
}
