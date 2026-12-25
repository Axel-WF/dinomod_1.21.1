package net.axelwf.dinomod.item;

import net.axelwf.dinomod.entity.projectile.TranquilizerArrow;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class TranquilizerArrowItem extends ArrowItem {
    private final float dose;

    /** @param dose torpor of a fully drawn shot */
    public TranquilizerArrowItem(float dose, Properties properties) {
        super(properties);
        this.dose = dose;
    }

    public float dose() {
        return dose;
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        return new TranquilizerArrow(level, shooter, ammo.copyWithCount(1), weapon);
    }

    /** From dispensers. */
    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack stack, Direction direction) {
        TranquilizerArrow arrow = new TranquilizerArrow(level, position.x(), position.y(), position.z(), stack.copyWithCount(1));
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        return arrow;
    }
}
