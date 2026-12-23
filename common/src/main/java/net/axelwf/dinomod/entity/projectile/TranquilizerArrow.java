package net.axelwf.dinomod.entity.projectile;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Barely hurts, but puts dinosaurs to sleep. Anything else just gets drowsy. */
public class TranquilizerArrow extends AbstractArrow {
    private static final double BASE_DAMAGE = 0.5;
    private static final float DOSE = 30.0F;
    /** Blocks per tick at which it delivers the whole dose. Bows that are not fully drawn deliver less. */
    private static final double FULL_DOSE_SPEED = 2.5;
    private static final int DROWSY_TICKS = 100;

    public TranquilizerArrow(EntityType<? extends TranquilizerArrow> type, Level level) {
        super(type, level);
        setBaseDamage(BASE_DAMAGE);
    }

    public TranquilizerArrow(Level level, LivingEntity shooter, ItemStack ammo, @Nullable ItemStack weapon) {
        super(ModEntityTypes.TRANQUILIZER_ARROW.get(), shooter, level, ammo, weapon);
        setBaseDamage(BASE_DAMAGE);
    }

    public TranquilizerArrow(Level level, double x, double y, double z, ItemStack ammo) {
        super(ModEntityTypes.TRANQUILIZER_ARROW.get(), x, y, z, level, ammo, null);
        setBaseDamage(BASE_DAMAGE);
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        if (target instanceof DinosaurEntity dinosaur) {
            dinosaur.tranquilize(DOSE * (float) Math.min(getDeltaMovement().length() / FULL_DOSE_SPEED, 1.0));
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DROWSY_TICKS, 1), getEffectSource());
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.TRANQUILIZER_ARROW.get());
    }
}
