package net.axelwf.dinomod.animal;

import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A thrown egg. Like that of a chicken, but a dodo is inside. */
public class DodoEgg extends ThrowableItemProjectile {
    private static final EntityDimensions NOTHING = EntityDimensions.fixed(0.0F, 0.0F);
    /** One in this many hatches, and one in this many of those has several chicks inside. The same as vanilla's. */
    private static final int HATCHES = 8;
    private static final int SEVERAL = 32;
    private static final int MOST_CHICKS = 4;
    private static final int SPLINTERS = 8;
    private static final double SPLINTER_SPEED = 0.08;

    public DodoEgg(EntityType<? extends DodoEgg> type, Level level) {
        super(type, level);
    }

    public DodoEgg(Level level, LivingEntity thrower) {
        super(ModEntityTypes.DODO_EGG.get(), thrower, level);
    }

    public DodoEgg(Level level, double x, double y, double z) {
        super(ModEntityTypes.DODO_EGG.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.DODO_EGG.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(damageSources().thrown(this, getOwner()), 0.0F);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) {
            return;
        }
        if (random.nextInt(HATCHES) == 0) {
            int chicks = random.nextInt(SEVERAL) == 0 ? MOST_CHICKS : 1;
            for (int i = 0; i < chicks && hatch(); i++) {
            }
        }
        level().broadcastEntityEvent(this, EntityEvent.DEATH);
        discard();
    }

    /** Returns whether there was room for it. */
    private boolean hatch() {
        DodoEntity chick = ModEntityTypes.DODO.get().create(level());
        if (chick == null) {
            return false;
        }
        chick.setBaby(true);
        chick.body().setVariant(DodoEntity.SPECIES.randomVariant(random));
        chick.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        return chick.fudgePositionAfterSizeChange(NOTHING) && level().addFreshEntity(chick);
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
