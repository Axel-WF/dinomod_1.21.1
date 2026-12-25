package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.animation.SexShape;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Losing antlers and growing new ones, over and over. {@link Shed} has the numbers. Only goes on while it is loaded, and never with a rider. */
public final class Shedding {
    /** Share of the time until it is whole again in which nothing shows yet. */
    private static final float BARE = 0.2F;
    private static final float VARIATION = 0.2F;
    /** Ticks until it tries again when it was busy or got interrupted. */
    private static final int RETRY_INTERVAL = 200;
    /** Before the animation fades out, or the antlers would slide back onto its head. */
    private static final int LAST_TICKS = 6;
    private static final int UNKNOWN = -1;
    private static final String PAUSE_TAG = "ShedPause";
    private static final String REGROWN_TAG = "ShedRegrown";
    /** Whether there is anything to take from its body. For loot tables. */
    private static final String WHOLE_TAG = "Antlers";

    private final DinosaurEntity dinosaur;
    /** Ticks until it loses them, or {@link #UNKNOWN} for a new one, and since it did. */
    private int pause = UNKNOWN;
    private int regrown;

    Shedding(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Known on every side. */
    public boolean isWhole() {
        return dinosaur.shedShare() == 1.0F;
    }

    /** Whether something new is growing, for the first time or again. */
    public boolean isGrowing() {
        float maturity = dinosaur.dimorphism().maturity();
        return dinosaur.dimorphism().shed() != null && size() > 0.0F && maturity > 0.0F && size() * maturity < 1.0F;
    }

    /** Compared to when it is whole, and 0 while it is gone. */
    float size() {
        float share = dinosaur.dimorphism().shed() == null ? 1.0F : dinosaur.shedShare();
        return share < BARE ? 0.0F : Mth.lerp((share - BARE) / (1.0F - BARE), SexShape.SPROUT, 1.0F);
    }

    /** Runs on the server. */
    void tick() {
        Shed shed = dinosaur.dimorphism().shed();
        if (shed == null || !dinosaur.isAlive() || !dinosaur.growth().isAdult()) {
            return;
        }
        if (pause == UNKNOWN) {
            // Nobody knows how long ago the last time was.
            pause = dinosaur.getRandom().nextInt(shed.pause());
        }
        if (!isWhole()) {
            dinosaur.syncShed(Math.min((float) ++regrown / shed.regrowth(), 1.0F));
        } else if (dinosaur.action() == DinosaurAction.SHED) {
            if (!isCalm()) {
                dinosaur.stopIdling();
            } else if (dinosaur.actionTicks() >= dinosaur.actionLength() - LAST_TICKS) {
                lose(shed);
            }
        } else if (pause > 0) {
            pause--;
        } else if (!isCalm() || dinosaur.isActing() || !dinosaur.perform(DinosaurAction.SHED)) {
            pause = RETRY_INTERVAL;
        }
    }

    private boolean isCalm() {
        return dinosaur.riding().rider() == null && dinosaur.getTarget() == null && dinosaur.threat() == null && dinosaur.hurtTime == 0
            && !dinosaur.isKnockedOut() && dinosaur.onGround() && !dinosaur.isInWater();
    }

    private void lose(Shed shed) {
        int root = dinosaur.species().skeleton().index("root");
        for (Vector3f place : shed.places()) {
            Vec3 point = dinosaur.point(root, place);
            ItemEntity item = new ItemEntity(dinosaur.level(), point.x, point.y, point.z, new ItemStack(shed.item().get()), 0.0, 0.0, 0.0);
            item.setDefaultPickUpDelay();
            dinosaur.level().addFreshEntity(item);
        }
        regrown = 0;
        pause = Math.round(shed.pause() * Mth.nextFloat(dinosaur.getRandom(), 1.0F - VARIATION, 1.0F + VARIATION));
        dinosaur.syncShed(0.0F);
    }

    void save(CompoundTag tag) {
        if (dinosaur.dimorphism().shed() != null) {
            tag.putInt(PAUSE_TAG, pause);
            tag.putInt(REGROWN_TAG, isWhole() ? -1 : regrown);
            tag.putBoolean(WHOLE_TAG, dinosaur.dimorphism().isArmed());
        }
    }

    /** Has to run once its sex is known. */
    void load(CompoundTag tag) {
        Shed shed = dinosaur.dimorphism().shed();
        if (shed == null || !tag.contains(PAUSE_TAG)) {
            return;
        }
        pause = tag.getInt(PAUSE_TAG);
        regrown = tag.getInt(REGROWN_TAG);
        dinosaur.syncShed(regrown < 0 ? 1.0F : Math.min((float) regrown / shed.regrowth(), 1.0F));
    }
}
