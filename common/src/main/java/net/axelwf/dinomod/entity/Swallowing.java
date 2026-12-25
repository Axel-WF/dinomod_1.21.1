package net.axelwf.dinomod.entity;

import java.util.Comparator;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Picking up something small with its mouth and swallowing it whole. {@link Gulp} has the numbers of a species, and {@link Grasping} holds the prey meanwhile. */
public final class Swallowing {
    private final DinosaurEntity dinosaur;
    private final @Nullable Gulp gulp;
    /** Whether it has something in its mouth that is on its way down. On the server only. */
    private boolean busy;

    Swallowing(DinosaurEntity dinosaur, @Nullable Gulp gulp) {
        this.dinosaur = dinosaur;
        this.gulp = gulp;
    }

    /** Whether what it has in its mouth goes down, instead of flying away. */
    public boolean isActive() {
        return busy || dinosaur.action() == DinosaurAction.PECK_UP || dinosaur.action() == DinosaurAction.SWALLOW;
    }

    /** Whether this one is small enough. Never pets or who could be one, never what has a name, and nobody eats its own kind or monsters. */
    public boolean canSwallow(LivingEntity target) {
        return gulp != null && target instanceof Mob && !(target instanceof Enemy) && !(target instanceof AbstractVillager) && target.isAlive() && target.getType() != dinosaur.getType() && !target.hasCustomName()
            && !(target instanceof TamableAnimal pet && (pet.isTame() || !(pet instanceof DinosaurEntity))) && !target.isPassenger() && !target.isVehicle()
            && isSmall(target);
    }

    private boolean isSmall(LivingEntity target) {
        return size(target) <= gulp.size() * dinosaur.strength();
    }

    /** Where small prey is in its mouth, or null if this one is held like everybody else. Known on every side. */
    @Nullable Vector3f place(@Nullable LivingEntity prey) {
        return gulp != null && (prey == null ? dinosaur.action() == DinosaurAction.PECK_UP : !(prey instanceof Player) && isSmall(prey)) ? gulp.place() : null;
    }

    /** Blocks of body: 0.1 for a chicken, 0.7 for a pig. The box of a dinosaur says little about that, because its head and tail reach far beyond it. */
    private static float size(LivingEntity target) {
        return target instanceof DinosaurEntity dinosaur ? Slinging.bulk(dinosaur) : target.getBbWidth() * target.getBbWidth() * target.getBbHeight();
    }

    /** Pecks at whatever is in front of it. */
    public boolean start() {
        return gulp != null && dinosaur.grasping().prey() == null && dinosaur.perform(DinosaurAction.PECK_UP);
    }

    /** Ticks until its mouth shuts. */
    public int pickTick() {
        return gulp == null ? 0 : gulp.pickTick();
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (gulp == null) {
            return;
        }
        LivingEntity prey = dinosaur.grasping().prey();
        if (dinosaur.action() == DinosaurAction.PECK_UP) {
            if (dinosaur.actionTicks() == gulp.pickTick() && prey == null) {
                pick();
            }
        } else if (busy && prey == null) {
            busy = false;
        } else if (busy && dinosaur.action() == DinosaurAction.SWALLOW) {
            if (dinosaur.actionTicks() >= gulp.swallowTick()) {
                busy = false;
                dinosaur.chew(new ItemStack(Items.CHICKEN));
                dinosaur.food().feastOn(prey);
                prey.remove(Entity.RemovalReason.KILLED);
            }
        } else if (busy && !dinosaur.perform(DinosaurAction.SWALLOW)) {
            // Something else came in between.
            busy = false;
            prey.stopRiding();
        }
    }

    private void pick() {
        Vec3 mouth = dinosaur.grasping().mouth();
        dinosaur.level().getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(gulp.margin() * dinosaur.getScale()), target -> canSwallow(target) && dinosaur.cover().isInReach(target)).stream()
            .min(Comparator.comparingDouble(target -> target == dinosaur.getTarget() ? -1.0 : target.distanceToSqr(mouth)))
            .filter(dinosaur.cover()::letsHit)
            .ifPresent(target -> busy = dinosaur.grasping().take(target, false));
    }
}
