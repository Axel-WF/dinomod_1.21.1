package net.axelwf.dinomod.item;

import net.axelwf.dinomod.entity.projectile.ThrownFoodEgg;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An egg to eat, see {@link net.axelwf.dinomod.entity.FoodEggs}. Can be thrown like the one of a chicken, also by dispensers. */
public class FoodEggItem extends EggItem {
    private static final float SPEED = 1.5F;
    private static final float SPREAD = 1.0F;

    public FoodEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.5F, 0.35F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide) {
            ThrownFoodEgg egg = new ThrownFoodEgg(level, player);
            egg.setItem(stack);
            egg.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, SPEED, SPREAD);
            level.addFreshEntity(egg);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public Projectile asProjectile(Level level, Position place, ItemStack stack, Direction direction) {
        ThrownFoodEgg egg = new ThrownFoodEgg(level, place.x(), place.y(), place.z());
        egg.setItem(stack);
        return egg;
    }
}
