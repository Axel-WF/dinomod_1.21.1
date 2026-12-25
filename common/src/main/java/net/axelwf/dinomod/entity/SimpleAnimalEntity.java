package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.AlarmGoal;
import net.axelwf.dinomod.entity.ai.BaskGoal;
import net.axelwf.dinomod.entity.ai.ComeForFoodGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.Haunt;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.NightRestGoal;
import net.axelwf.dinomod.entity.ai.PeckGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.ReturnToWaterGoal;
import net.axelwf.dinomod.entity.ai.RiverbedGoal;
import net.axelwf.dinomod.entity.ai.ShoalGoal;
import net.axelwf.dinomod.entity.ai.SipGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimAwayGoal;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An animal without abilities of its own. What it is like is all in its {@link SimpleAnimal}. It has every system of the mod like all others, but
 * as there are many of them it only has the goals that such a life takes.
 */
public final class SimpleAnimalEntity extends DinosaurEntity {
    private static final double HURRY = 1.25;
    /** Seconds between two times it grazes, on average. */
    private static final int GRAZING_PAUSE = 20;
    /** Ticks until one that likes the sun lies down in it, on average. */
    private static final int BASKING_PAUSE = 2400;
    /** How far from the water one that lives there goes, in blocks. */
    private static final double INLAND = 6.0;
    private static final int POCKETS = 9;

    /** Asked for long before the constructor of this class runs, so it must have no value here. */
    private @Nullable SimpleAnimal kind;

    public SimpleAnimalEntity(EntityType<? extends SimpleAnimalEntity> type, Level level) {
        super(type, level, SimpleAnimals.of(type).species());
    }

    private SimpleAnimal kind() {
        if (kind == null) {
            kind = SimpleAnimals.of(getType());
        }
        return kind;
    }

    @Override
    protected void registerGoals() {
        float run = kind().life().run();
        Dive dive = kind().species().dive();
        if (dive != null) {
            addWaterGoals(run, dive.aquatic());
            return;
        }
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, run));
        goalSelector.addGoal(2, new FleeGoal(this, run, true));
        SimpleAnimal.Fight fight = kind().fight();
        if (fight != null) {
            goalSelector.addGoal(3, new HuntGoal(this, run, fight.reach(), fight.reach(), fight.height(), fight.height()));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new JoinPackGoal(this));
        }
        if (kind().species().animations().has(DinosaurAction.ROOST.animation())) {
            goalSelector.addGoal(4, new NightRestGoal(this));
        }
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(6, new ComeForFoodGoal(this, HURRY));
        goalSelector.addGoal(7, new FollowGoal(this));
        if (kind().species().animations().has(DinosaurAction.LEAP.animation())) {
            goalSelector.addGoal(8, new PlayGoal(this, DinosaurAction.LEAP));
        }
        if (kind().species().animations().has(DinosaurAction.SUNBATHE.animation())) {
            goalSelector.addGoal(8, new BaskGoal(this, BASKING_PAUSE, 0.0));
        }
        goalSelector.addGoal(8, new PeckGoal(this, GRAZING_PAUSE));
        goalSelector.addGoal(9, new HerdGoal(this, 1.0));
        goalSelector.addGoal(10, new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    /** @param aquatic whether it never leaves the water */
    private void addWaterGoals(float run, boolean aquatic) {
        goalSelector.addGoal(0, new SwimAwayGoal(this));
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(5, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(8, new SipGoal(this, GRAZING_PAUSE));
        if (aquatic) {
            goalSelector.addGoal(9, new ShoalGoal(this));
            return;
        }
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeGoal(this, run, true));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(6, new ComeForFoodGoal(this, HURRY));
        goalSelector.addGoal(7, new FollowGoal(this));
        goalSelector.addGoal(8, new RiverbedGoal(this));
        goalSelector.addGoal(9, new ReturnToWaterGoal(this, new Haunt(this), run, INLAND));
        goalSelector.addGoal(10, new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    /** Those that run all run together. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && attacks().isNone() && !isTame() && !isKnockedOut() && isAlive() && source.getEntity() instanceof LivingEntity attacker) {
            AlarmGoal.raise(this, attacker, DinosaurAction.WARN);
        }
        return hurt;
    }

    @Override
    public boolean defendsMates() {
        return !attacks().isNone();
    }

    /** Small ones do not reach the head of a giant. */
    @Override
    public Vec3 placeToStrike(LivingEntity target) {
        SimpleAnimal.Fight fight = kind().fight();
        return fight == null ? super.placeToStrike(target) : placeToStrikeLow(target, fight.height());
    }

    @Override
    protected HandTaming handTaming() {
        return kind().taming();
    }

    @Override
    public @Nullable Harvest harvest() {
        return kind().harvest();
    }

    @Override
    protected float newbornSize() {
        return kind().life().newborn();
    }

    /** Only those with a saddle carry anything. */
    @Override
    protected int slotsWithoutSaddle() {
        return riding().isRideable() ? POCKETS : 0;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isKnockedOut() || action() == DinosaurAction.ROOST ? null : kind().voice().ambient();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind().voice().hurt();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind().voice().death();
    }

    @Override
    public float getVoicePitch() {
        return ((random.nextFloat() - random.nextFloat()) * 0.1F + kind().voice().pitch()) * growth().pitch();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
