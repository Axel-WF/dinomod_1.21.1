package net.axelwf.dinomod.entity.projectile;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A ball of sticky silk. Hardly hurts, but whoever it hits is slow for a while. */
public class SilkBall extends ThrowableItemProjectile {
    /** Blocks per tick. */
    private static final double SPEED = 1.3;
    private static final double GRAVITY = 0.03;
    /** What the air takes, on average over a normal flight. */
    private static final double DRAG = 0.96;
    private static final float DAMAGE = 1.0F;
    private static final int SLOWED_TICKS = 100;
    /** Wider ones tear free more easily, in blocks. */
    private static final float BIG = 2.0F;
    private static final int SPLASH = 12;

    public SilkBall(EntityType<? extends SilkBall> type, Level level) {
        super(type, level);
    }

    public SilkBall(Level level, DinosaurEntity spider, Vec3 origin) {
        super(ModEntityTypes.SILK_BALL.get(), level);
        setOwner(spider);
        setPos(origin);
    }

    /** Flies to this place, or to where it will be by then if it moves. */
    public void aim(Vec3 place, Vec3 velocity) {
        double ticks = place.distanceTo(position()) / (SPEED * DRAG);
        Vec3 way = place.add(velocity.scale(ticks)).subtract(position());
        ticks = Math.max(way.length() / (SPEED * DRAG), 1.0);
        Vec3 start = way.scale(1.0 / (ticks * DRAG)).add(0.0, GRAVITY * ticks / 2.0, 0.0);
        shoot(start.x, start.y, start.z, (float) start.length(), 0.0F);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.COBWEB;
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY() + getBbHeight() / 2.0, getZ(), 0.0, 0.0, 0.0);
        }
    }

    /** Never the friends of whoever shot it. */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity body = target instanceof DinosaurPart part ? part.dinosaur() : target;
        return super.canHitEntity(target) && !(getOwner() instanceof DinosaurEntity spider && body instanceof LivingEntity living && !spider.canBite(living));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide || !(result.getEntity() instanceof LivingEntity target)) {
            return;
        }
        Entity owner = getOwner();
        // Not when a shield stops it.
        if (target.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity spider ? spider : null), DAMAGE)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWED_TICKS, target.getBbWidth() < BIG ? 3 : 1), owner);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            level().broadcastEntityEvent(this, EntityEvent.DEATH);
            playSound(SoundEvents.COBWEB_PLACE, 1.0F, 0.8F);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event != EntityEvent.DEATH) {
            super.handleEntityEvent(event);
            return;
        }
        for (int i = 0; i < SPLASH; i++) {
            level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                random.nextGaussian() * 0.1, random.nextDouble() * 0.15, random.nextGaussian() * 0.1);
        }
    }
}
