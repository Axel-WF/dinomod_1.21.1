package net.axelwf.dinomod.entity;

import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.animation.Winding;
import net.axelwf.dinomod.entity.SimpleAnimal.Habit;
import net.axelwf.dinomod.entity.ai.AlarmGoal;
import net.axelwf.dinomod.entity.ai.BaskGoal;
import net.axelwf.dinomod.entity.ai.ComeForFoodGoal;
import net.axelwf.dinomod.entity.ai.CrawlGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FlitGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.Haunt;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.LineGoal;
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
import net.axelwf.dinomod.entity.ai.SwimHuntGoal;
import net.axelwf.dinomod.entity.ai.TakeCoverGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.item.Items;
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
    /** The same for one that would rather stay on the ground of the water. */
    private static final double ASHORE = 1.0;
    /** Of birds. */
    private static final AlarmGoal.Shyness SHYNESS = new AlarmGoal.Shyness(9.0, 4.5, 1.5);
    /** Particles in a cloud of ink. */
    private static final int INK = 30;
    /** Length of each part of those that wind, in blocks at scale 1. */
    private static final float SEGMENT = 0.375F;
    private static final float TINY_VOLUME = 0.15F;
    /** From how many blocks away players see a tiny one, and one that glows. */
    private static final double TINY_SEEN = 40.0;
    private static final double GLOW_SEEN = 64.0;
    /** The same for small ones in the water. In a shoal they are worth seeing from far away, but there are a lot of them. */
    private static final int SWIMMER_SEEN = 48;

    /** Asked for long before the constructor of this class runs, so it must have no value here. */
    private @Nullable SimpleAnimal kind;
    private final @Nullable Winding winding;

    public SimpleAnimalEntity(EntityType<? extends SimpleAnimalEntity> type, Level level) {
        super(type, level, SimpleAnimals.of(type).species());
        Skeleton skeleton = kind().species().skeleton();
        int[] segments = IntStream.range(0, skeleton.bones().size()).filter(bone -> skeleton.bones().get(bone).name().matches("tail_\\d")).toArray();
        winding = habits().has(Habit.WINDS) ? new Winding(segments, SEGMENT) : null;
    }

    private SimpleAnimal kind() {
        if (kind == null) {
            kind = SimpleAnimals.of(getType());
        }
        return kind;
    }

    /** A small swimmer goes into a bucket of water, unless it is somebody else's. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!kind().isSmallSwimmer() || !player.getItemInHand(hand).is(Items.WATER_BUCKET) || !isAlive() || isTame() && !isOwnedBy(player)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide) {
            Bucketing.fill(this, player, hand);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void registerGoals() {
        float run = kind().life().run();
        Dive dive = kind().species().dive();
        if (dive != null) {
            addWaterGoals(run, dive.aquatic());
            return;
        }
        Flit flit = flit();
        if (flit != null) {
            goalSelector.addGoal(1, new FlitGoal(this));
            if (!flit.walks()) {
                return;
            }
            targetSelector.addGoal(0, new AlarmGoal(this, () -> true, SHYNESS));
        }
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, run));
        goalSelector.addGoal(2, habits().has(Habit.SHELTERS) ? new TakeCoverGoal(this, true) : new FleeGoal(this, run, true));
        SimpleAnimal.Fight fight = kind().fight();
        if (fight != null) {
            goalSelector.addGoal(3, new HuntGoal(this, run, fight.reach(), fight.reach(), fight.height(), fight.height()));
            addDefence();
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
            goalSelector.addGoal(8, new BaskGoal(this, BASKING_PAUSE, 0.0, null));
        }
        if (!kind().species().isTiny()) {
            goalSelector.addGoal(8, new PeckGoal(this, GRAZING_PAUSE));
        }
        goalSelector.addGoal(9, habits().has(Habit.MARCHES) ? new LineGoal(this) : new HerdGoal(this, 1.0));
        goalSelector.addGoal(10, new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    /** @param aquatic whether it never leaves the water */
    private void addWaterGoals(float run, boolean aquatic) {
        goalSelector.addGoal(1, habits().has(Habit.SHELTERS) ? new TakeCoverGoal(this, true) : new SwimAwayGoal(this));
        SimpleAnimal.Fight fight = kind().fight();
        if (fight != null) {
            goalSelector.addGoal(2, new SwimHuntGoal(this, run, fight.reach(), fight.reach(), fight.reach(), fight.height(), fight.height()));
            addDefence();
        }
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(5, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(8, new SipGoal(this, GRAZING_PAUSE));
        if (aquatic) {
            goalSelector.addGoal(9, crawls() ? new CrawlGoal(this) : new ShoalGoal(this, habits().has(Habit.STAYS_DEEP), habits().has(Habit.SKIPS)));
            return;
        }
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeGoal(this, run, true));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(6, new ComeForFoodGoal(this, HURRY));
        goalSelector.addGoal(7, new FollowGoal(this));
        Haunt haunt = new Haunt(this);
        if (habits().has(Habit.BASKS)) {
            // On land it is safe nowhere but in the water, so that comes before running.
            goalSelector.addGoal(1, new ReturnToWaterGoal(this, haunt, run, INLAND));
            goalSelector.addGoal(8, new BaskGoal(this, BASKING_PAUSE, INLAND, haunt));
            goalSelector.addGoal(9, new ShoalGoal(this, habits().has(Habit.STAYS_DEEP), false));
        } else {
            goalSelector.addGoal(8, new RiverbedGoal(this));
            goalSelector.addGoal(9, new ReturnToWaterGoal(this, haunt, run, crawls() ? ASHORE : INLAND));
        }
        goalSelector.addGoal(10, crawls() ? new CrawlGoal(this) : new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    private void addDefence() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new JoinPackGoal(this));
    }

    private SimpleAnimal.Habits habits() {
        return kind().habits();
    }

    @Override
    public @Nullable Flit flit() {
        return habits().flit();
    }

    @Override
    public boolean crawls() {
        return habits().has(Habit.CRAWLS);
    }

    @Override
    public boolean isTooBig(LivingEntity other) {
        return habits().has(Habit.SHELTERS);
    }

    @Override
    public float glow(int region, float partialTick) {
        SimpleAnimal.Lantern lantern = lantern();
        return lantern != null && lantern.region() == region ? lantern.brightness(this, partialTick) : 0.0F;
    }

    @Override
    public @Nullable SimpleAnimal.Lantern lantern() {
        return habits().lantern();
    }

    @Override
    public int seenFrom() {
        return kind().isSmallSwimmer() ? SWIMMER_SEEN : super.seenFrom();
    }

    /** By their size alone nobody would see tiny ones and fish from more than a few blocks away. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        if (kind().isSmallSwimmer()) {
            return distance < Mth.square(SWIMMER_SEEN * Math.min(getViewScale(), 1.0));
        }
        double seen = (lantern() != null && Flit.isNight(level()) ? GLOW_SEEN : TINY_SEEN) * getViewScale();
        return kind().species().isTiny() && distance < seen * seen || super.shouldRenderAtSqrDistance(distance);
    }

    /** Whoever has a shell stays where it is. */
    @Override
    public void fleeFrom(LivingEntity threat) {
        if (!habits().has(Habit.SHELTERS)) {
            super.fleeFrom(threat);
        }
    }

    private void leaveInk(ServerLevel level) {
        Vec3 behind = diving().center().subtract(forward().scale(bodyRadius()));
        level.sendParticles(ParticleTypes.SQUID_INK, behind.x, behind.y, behind.z, INK, 0.3, 0.3, 0.3, 0.05);
        playSound(SoundEvents.SQUID_SQUIRT, 0.6F, getVoicePitch());
    }

    @Override
    public void tick() {
        float before = yBodyRot;
        super.tick();
        if (winding != null) {
            winding.tick(Mth.wrapDegrees(yBodyRot - before), (float) moved().horizontalDistance() / getScale(), sheltering().isActive() || isKnockedOut());
        }
    }

    @Override
    protected void adjust(Pose pose, float partialTick) {
        super.adjust(pose, partialTick);
        if (winding != null) {
            winding.apply(pose, partialTick);
        }
    }

    /** Those that run all run together. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && habits().has(Habit.INKS) && isInWater() && level() instanceof ServerLevel level) {
            leaveInk(level);
        }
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

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        // Whoever flies hums, and is quiet while it sits. Hundreds of small ones in the sea say nothing.
        boolean silent = isSmallInWater() || isKnockedOut() || action() == DinosaurAction.ROOST || flit() != null && !flit().walks() && !isAirborne();
        return silent ? null : kind().voice().ambient();
    }

    @Override
    protected float getSoundVolume() {
        return kind().species().isTiny() ? TINY_VOLUME : super.getSoundVolume();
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
