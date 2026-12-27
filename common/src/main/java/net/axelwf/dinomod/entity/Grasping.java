package net.axelwf.dinomod.entity;

import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.registry.ModEffects;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Taking something into the claws in the air and flying off with it, lifting it up from the ground and hurling it away, or keeping hold of it
 * with the jaws. {@link Grasp} says how. Whatever it carries rides along like a passenger, so every side knows about it. With claws a rider
 * carries animals home unharmed, but without one it kills what it caught. What jaws do with their prey is up to {@link Drowning}.
 */
public final class Grasping {
    static final int NOBODY = -1;
    /** Ticks into {@link DinosaurAction#GRAB} in which the claws are open in front of it. */
    private static final int FIRST_TICK = 5;
    private static final int LAST_TICK = 10;
    /** The one at which a trunk closes. */
    public static final int CLOSING_TICK = 8;
    /** Ticks into {@link DinosaurAction#DROP} at which they spring open, and into {@link DinosaurAction#THROW} at which it lets go. */
    private static final int RELEASE_TICK = 3;
    private static final int HURL_TICK = 9;
    private static final int SQUEEZE_INTERVAL = 20;
    /** How far around the claws something may be, and how far below them, in blocks at scale 1. */
    private static final double MARGIN = 1.2;
    private static final double DEPTH = 1.6;
    /** How far around the end of a trunk. */
    private static final double TRUNK_MARGIN = 1.4;
    /** How much of its own height prey hangs below the claws. */
    private static final double HANGING = 0.85;
    private static final double LIFT_STEP = 0.25;
    /** Share of the speed something keeps when it is let go. */
    private static final double MOMENTUM = 0.6;
    /** Ticks between two grabs with a trunk. */
    private static final int COOLDOWN = 60;
    /** When it could not throw what it holds for this long, it just lets go. */
    private static final int PATIENCE = 40;
    /** Steps on the way back to its own body in which it looks for room for what it holds. */
    private static final int ROOM_STEPS = 5;
    /** How long nobody holds the same prey again after it came out of a mouth. */
    private static final int RESPITE_TICKS = 200;
    /** How far beside the jaws the eyes of a player are, or he would see nothing but teeth, and how high above his feet while he lies. In blocks. */
    private static final double EYES_ASIDE = 1.5;
    /** That much further aside while it rolls, or the head would turn through his eyes. */
    private static final double ROLL_ASIDE = 0.8;
    /** To the side with which it lets go of prey, in blocks per tick. */
    private static final double SPIT_SPEED = 0.5;
    /** Out of the ground a player in the jaws is lifted up to this far, in blocks. */
    private static final double MOST_LIFT = 3.0;
    private static final double LYING_EYES = 0.4;
    /** Where the jaws have prey: this much of the height above its feet, for those who stand upright like a player, and for all others. */
    private static final double UPRIGHT_GRIP = 0.44;
    private static final double GRIP = 0.72;
    /** Whoever is this many times as high as wide stands upright, unless it is a dinosaur. */
    private static final float UPRIGHT = 1.6F;
    /** How somebody lies across the mouth, with his head on its left. In radians. */
    private static final Quaternionf ACROSS_UPRIGHT = new Quaternionf().rotationZYX(-84.0F * Mth.DEG_TO_RAD, -86.0F * Mth.DEG_TO_RAD, 0.0F);
    /** The same for an animal, with its legs in front of the snout. */
    private static final Quaternionf ACROSS = new Quaternionf().rotationX(Mth.HALF_PI).rotateY(Mth.HALF_PI);
    /** How far the jaws are apart around something thin, how much further for every pixel, and what counts as thin. In degrees and pixels. */
    private static final float GAPE = 5.0F;
    private static final float GAPE_PER_PIXEL = 0.9F;
    private static final float THIN = 4.0F;
    private static final float GAPE_SPEED = 0.25F;

    private final DinosaurEntity dinosaur;
    /** Null for species that cannot do this. */
    private final @Nullable Grasp grasp;
    /** Where it holds things if that is a mouth. */
    private final @Nullable Grasp.Mouth mouth;
    /** The feet with the claws, or the piece of the trunk. */
    private final int[] bones;
    /** The lower one, or -1. */
    private final int jaw;
    private int heldTicks;
    private int readyAt;
    private float pain;
    /** How much its jaws are around something, from 0 to 1, and how far apart they are for it, in radians. */
    private float bite;
    private float biteO;
    private float gape;
    /**
     * A player it let go of in the last tick, and how fast. His own game moves him, so it has to hear about this, but only now:
     * vanilla tells him first where he got off, and that stops him.
     */
    private @Nullable ServerPlayer released;
    private Vec3 push = Vec3.ZERO;

    Grasping(DinosaurEntity dinosaur, @Nullable Grasp grasp) {
        this.dinosaur = dinosaur;
        this.grasp = grasp;
        this.bones = (grasp == null ? List.<String>of() : grasp.trunk() != null ? List.of(grasp.trunk().bone()) : grasp.jaws() != null ? List.of(grasp.jaws().bone()) : List.of("left_foot", "right_foot"))
            .stream().mapToInt(dinosaur.species().skeleton()::index).toArray();
        this.mouth = grasp == null ? null : grasp.mouth();
        this.jaw = mouth == null ? -1 : dinosaur.species().skeleton().index(mouth.jaw());
    }

    /** What it holds things with if that is its mouth, or null. */
    @Nullable Grasp.Jaws jaws() {
        return grasp == null ? null : grasp.jaws();
    }

    /** Where prey is in its mouth, or null. For drawing it. */
    public @Nullable Grasp.Mouth inMouth() {
        return mouth;
    }

    /** What it has in its claws or its trunk. */
    public @Nullable LivingEntity prey() {
        for (Entity passenger : dinosaur.getPassengers()) {
            if (holds(passenger)) {
                return (LivingEntity) passenger;
            }
        }
        return null;
    }

    /** Whether this passenger hangs in its claws or its trunk, instead of sitting on its back. */
    public boolean holds(Entity passenger) {
        return grasp != null && passenger instanceof LivingEntity && !dinosaur.slinging().holds(passenger) && (!(passenger instanceof Player) || passenger.getId() == dinosaur.carried());
    }

    /** Whether it holds this one upright around the middle. Then his legs dangle, and he cannot just get off. */
    public boolean holdsUpright(Entity passenger) {
        return grasp != null && grasp.trunk() != null && mouth == null && holds(passenger);
    }

    /** Whether it has this one between its jaws, or in its beak. */
    public boolean holdsInJaws(Entity passenger) {
        return mouth != null && holds(passenger);
    }

    /** Whether somebody has this one between his jaws. */
    public static boolean isInJaws(Entity entity) {
        return entity.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.grasping().holdsInJaws(entity);
    }

    /** What it holds things with. */
    public int bone() {
        return bones[0];
    }

    /** The animation while it holds something, or null for those that drag it. */
    @Nullable String pose() {
        return jaws() != null ? null : grasp != null && grasp.trunk() != null ? "hold" : "carry";
    }

    /** Reaches for whatever is in front of it, or lets go of what it has. */
    void toggle() {
        if (grasp == null) {
            return;
        }
        if (dinosaur.mauling().isAble()) {
            dinosaur.mauling().startWithRider();
        } else if (grasp.jaws() != null) {
            dinosaur.drowning().act();
        } else if (grasp.trunk() != null) {
            if (prey() == null) {
                reachOut();
            } else {
                dinosaur.perform(DinosaurAction.THROW);
            }
        } else if (dinosaur.isAirborne()) {
            dinosaur.perform(prey() == null ? DinosaurAction.GRAB : DinosaurAction.DROP);
        }
    }

    /** Reaches out with its trunk, unless it did so a moment ago. */
    public boolean reachOut() {
        if (!isReady() || !dinosaur.perform(DinosaurAction.GRAB)) {
            return false;
        }
        readyAt = dinosaur.tickCount + COOLDOWN;
        return true;
    }

    /** Whether its trunk is free and it stands on the ground. */
    public boolean isReady() {
        return grasp != null && grasp.trunk() != null && prey() == null && dinosaur.tickCount >= readyAt && dinosaur.haul().isEmpty() && !dinosaur.isAfloat();
    }

    /** Whether it could carry this one, wherever that is now. */
    public boolean canHold(LivingEntity target) {
        return grasp != null && (target instanceof Mob || (grasp.trunk() != null || grasp.jaws() != null) && target instanceof Player)
            && (grasp.jaws() != null ? !Holding.isWary(target) && !ModEffects.isHeld(target) : !(target instanceof DinosaurEntity)) && target.isAlive() && !target.isPassenger() && !target.isVehicle()
            && target.getBbWidth() <= grasp.preyWidth() * dinosaur.getScale() && target.getBbHeight() <= grasp.preyHeight() * dinosaur.getScale();
    }

    /** Where it has to be itself, for its claws to close around this target when it comes from this direction. */
    public Vec3 placeToGrab(LivingEntity target, Vec3 way) {
        Vec3 ahead = way.multiply(1.0, 0.0, 1.0).normalize();
        return target.position().add(0.0, target.getBbHeight() * HANGING + grasp.claws().depth() * dinosaur.getScale(), 0.0).subtract(ahead.scale(grasp.claws().reach() * dinosaur.getScale()));
    }

    /** It was hurt. */
    void hurt(float amount) {
        pain += amount;
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (grasp == null) {
            return;
        }
        if (released != null) {
            released.connection.send(new ClientboundSetEntityMotionPacket(released.getId(), push));
            released = null;
        }
        LivingEntity prey = prey();
        if (grasp.trunk() != null) {
            tickTrunk(grasp.trunk(), prey);
        } else if (grasp.jaws() != null) {
            tickJaws(grasp.jaws(), prey);
        } else {
            tickClaws(prey);
        }
    }

    private void tickClaws(@Nullable LivingEntity prey) {
        int tick = dinosaur.actionTicks();
        if (prey == null) {
            if (dinosaur.action() == DinosaurAction.GRAB && tick >= FIRST_TICK && tick <= LAST_TICK) {
                grab();
            }
            return;
        }
        prey.resetFallDistance();
        if (!prey.isAlive() || !dinosaur.isAirborne() || dinosaur.action() == DinosaurAction.DROP && tick >= RELEASE_TICK) {
            release(prey, dinosaur.moved().scale(MOMENTUM));
        } else if (dinosaur.riding().rider() == null && ++heldTicks % SQUEEZE_INTERVAL == 0) {
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), grasp.squeeze() * dinosaur.might().damage());
        }
    }

    private void grab() {
        double scale = dinosaur.getScale();
        Vec3 claws = claws();
        AABB area = new AABB(claws, claws).inflate(MARGIN * scale).expandTowards(0.0, -DEPTH * scale, 0.0).expandTowards(dinosaur.moved());
        boolean ridden = dinosaur.riding().rider() != null;
        dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, target -> canHold(target) && (ridden || dinosaur.canBite(target)) && dinosaur.cover().isInReach(target)).stream()
            .min(Comparator.comparingDouble(target -> target == dinosaur.getTarget() ? -1.0 : target.distanceToSqr(claws)))
            .filter(dinosaur.cover()::letsHit)
            .ifPresent(target -> take(target, !ridden));
    }

    private void tickTrunk(Grasp.Trunk trunk, @Nullable LivingEntity prey) {
        if (dinosaur.swallowing().isActive()) {
            return;
        }
        int tick = dinosaur.actionTicks();
        if (prey == null) {
            // Not any earlier, because whoever gets off is asked where he hung.
            dinosaur.setCarried(NOBODY);
            if (dinosaur.action() == DinosaurAction.GRAB && tick == CLOSING_TICK) {
                wrap(trunk);
            }
            return;
        }
        prey.resetFallDistance();
        heldTicks++;
        int longest = dinosaur.riding().rider() == null ? trunk.ticks() : trunk.riderTicks();
        if (!prey.isAlive() || !prey.canBeSeenAsEnemy() || pain >= trunk.grip() * dinosaur.strength() || dinosaur.isAfloat() || heldTicks > longest + PATIENCE) {
            release(prey, Vec3.ZERO);
        } else if (dinosaur.action() == DinosaurAction.THROW) {
            if (tick >= HURL_TICK) {
                release(prey, dinosaur.forward().scale(trunk.speed()).add(0.0, trunk.rise(), 0.0));
            }
        } else if (heldTicks >= longest) {
            dinosaur.perform(DinosaurAction.THROW);
        }
    }

    /** Whoever stands where the trunk closes. A shield keeps it off. */
    private void wrap(Grasp.Trunk trunk) {
        double scale = dinosaur.getScale();
        Vec3 end = dinosaur.position().add(dinosaur.forward().scale(trunk.reach() * scale)).add(0.0, trunk.height() * scale, 0.0);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        Player rider = dinosaur.riding().rider();
        List<LivingEntity> around = dinosaur.level().getEntitiesOfClass(LivingEntity.class, new AABB(end, end).inflate(TRUNK_MARGIN * scale),
            target -> canHold(target) && !target.isDamageSourceBlocked(source) && !(rider != null && target instanceof Player other && !rider.canHarmPlayer(other)));
        LivingEntity prey = Victims.pick(dinosaur, around, target -> target.distanceToSqr(end));
        if (prey != null) {
            take(prey, true);
        }
    }

    private void tickJaws(Grasp.Jaws jaws, @Nullable LivingEntity prey) {
        if (prey == null) {
            dinosaur.setCarried(NOBODY);
            return;
        }
        prey.resetFallDistance();
        // What died in its mouth stays there until it is gone.
        boolean lost = prey.isAlive() ? !prey.canBeSeenAsEnemy() || prey instanceof Player && dinosaur.level().getDifficulty() == Difficulty.PEACEFUL : prey instanceof Player;
        if (lost || pain >= jaws.grip() * dinosaur.strength() || !dinosaur.isAlive() || dinosaur.threat() != null || ++heldTicks > jaws.ticks()) {
            letGo(prey);
            dinosaur.perform(DinosaurAction.DROP);
        } else if (dinosaur.action() == DinosaurAction.DROP && dinosaur.actionTicks() >= RELEASE_TICK) {
            letGo(prey);
        }
    }

    /** Lets go of what is in its mouth. */
    void spitOut() {
        LivingEntity prey = prey();
        if (prey != null) {
            letGo(prey);
        }
    }

    /** What being held costs each time. */
    float squeeze() {
        return grasp.squeeze() * dinosaur.might().damage();
    }

    /** Opens its mouth and pushes it aside, or its head would come down on it. Nobody holds this one again for a while. */
    private void letGo(LivingEntity prey) {
        release(prey, Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot - 90.0F).scale(SPIT_SPEED));
        if (prey.isAlive()) {
            prey.addEffect(new MobEffectInstance(ModEffects.wary(), RESPITE_TICKS), dinosaur);
        }
    }

    /** Runs on both sides: its jaws close as far as its prey lets them. */
    void tickBite() {
        LivingEntity prey = mouth == null ? null : prey();
        biteO = bite;
        bite = Mth.approach(bite, prey == null ? 0.0F : 1.0F, GAPE_SPEED);
        if (prey != null) {
            float thickness = isUpright(prey) ? THIN : prey.getBbWidth() * 16.0F / dinosaur.getScale();
            gape = (GAPE + Math.max(thickness - THIN, 0.0F) * GAPE_PER_PIXEL) * Mth.DEG_TO_RAD;
        }
    }

    void openJaws(Pose pose, float partialTick) {
        float weight = Mth.lerp(partialTick, biteO, bite);
        if (weight > 0.0F) {
            float now = pose.xRot(jaw);
            // It opens them on its own when it lets go.
            float wanted = dinosaur.action() == DinosaurAction.DROP || dinosaur.action() == DinosaurAction.THROW || dinosaur.swallowing().isActive() ? Math.max(now, gape) : gape;
            pose.rotate(jaw, (wanted - now) * weight, 0.0F, 0.0F);
        }
    }

    private static boolean isUpright(LivingEntity prey) {
        return !(prey instanceof DinosaurEntity) && prey.getBbHeight() >= prey.getBbWidth() * UPRIGHT || prey instanceof Player;
    }

    /** How prey lies in its mouth, seen from its skull, and which part of it is there: blocks above its feet. For drawing it. */
    public static Quaternionf turn(LivingEntity prey) {
        return isUpright(prey) ? ACROSS_UPRIGHT : ACROSS;
    }

    public static float grip(LivingEntity prey) {
        // A player lies, so his box is lower than he is tall.
        float height = prey instanceof Player ? Player.STANDING_DIMENSIONS.height() * prey.getScale() : prey.getBbHeight();
        return (float) (height * (isUpright(prey) ? UPRIGHT_GRIP : GRIP));
    }

    /** Where this one is in its mouth, from the joint of the skull, in pixels of the resting model. Nobody is there yet if it is null. */
    public Vector3f placeInMouth(@Nullable LivingEntity prey) {
        Vector3f small = dinosaur.swallowing().place(prey);
        return small != null ? small : mouth.place();
    }

    /** Where its jaws are: the middle of whatever is between them. */
    public Vec3 mouth() {
        return dinosaur.point(bones[0], placeInMouth(prey()));
    }

    /** Returns whether it got hold of it. */
    boolean take(LivingEntity prey, boolean hurts) {
        // Whoever gets on after this would sit down on its back otherwise.
        dinosaur.setCarried(prey instanceof Player ? prey.getId() : NOBODY);
        if (!prey.startRiding(dinosaur, true)) {
            dinosaur.setCarried(NOBODY);
            return false;
        }
        heldTicks = 0;
        pain = 0.0F;
        dinosaur.playBiteSound();
        if (hurts) {
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), grasp.squeeze() * dinosaur.might().damage());
        }
        return true;
    }

    private void release(LivingEntity prey, Vec3 speed) {
        prey.stopRiding();
        prey.setDeltaMovement(speed);
        prey.hasImpulse = true;
        if (prey instanceof ServerPlayer player) {
            released = player;
            push = speed;
        }
    }

    /** Between its feet. */
    private Vec3 claws() {
        return dinosaur.joint(bones[0]).lerp(dinosaur.joint(bones[1]), 0.5);
    }

    /** Where something it holds has its feet. */
    Vec3 hangingPlace(Entity prey) {
        return mouth != null ? findRoom(prey, placeInJaws(prey))
            : grasp.trunk() != null ? findRoom(prey, dinosaur.point(bones[0], grasp.trunk().place()).subtract(0.0, prey.getBbHeight() / 2.0, 0.0)) : placeInClaws(prey);
    }

    /** Close to the ground it is pulled up instead of being dragged through. */
    private Vec3 placeInClaws(Entity prey) {
        Vec3 place = claws().subtract(0.0, prey.getBbHeight() * HANGING, 0.0);
        AABB box = prey.getDimensions(prey.getPose()).makeBoundingBox(place);
        for (double lift = 0.0; lift < prey.getBbHeight(); lift += LIFT_STEP) {
            if (dinosaur.level().noBlockCollision(prey, box.move(0.0, lift, 0.0))) {
                return place.add(0.0, lift, 0.0);
            }
        }
        return place.add(0.0, prey.getBbHeight(), 0.0);
    }

    /** A player looks out beside the jaws. That place never turns with them, or he would get sick when they roll. */
    private Vec3 placeInJaws(Entity prey) {
        if (!(prey instanceof Player)) {
            return mouth().subtract(0.0, prey.getBbHeight() / 2.0, 0.0);
        }
        double aside = EYES_ASIDE + ROLL_ASIDE * dinosaur.drowning().rolled();
        Vec3 place = mouth().add(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot - 90.0F).scale(aside)).subtract(0.0, LYING_EYES, 0.0);
        AABB box = prey.getDimensions(prey.getPose()).makeBoundingBox(place);
        for (double lift = 0.0; lift < MOST_LIFT; lift += LIFT_STEP) {
            if (dinosaur.level().noBlockCollision(prey, box.move(0.0, lift, 0.0))) {
                return place.add(0.0, lift, 0.0);
            }
        }
        return place;
    }

    /** Never inside of a block: what is in the way pushes it back towards the place where it stands itself, where there is always room. */
    private Vec3 findRoom(Entity prey, Vec3 place) {
        for (int step = 0; step < ROOM_STEPS; step++) {
            Vec3 closer = place.lerp(dinosaur.position(), (double) step / ROOM_STEPS);
            if (dinosaur.level().noBlockCollision(prey, prey.getDimensions(prey.getPose()).makeBoundingBox(closer))) {
                return closer;
            }
        }
        return dinosaur.position();
    }
}
