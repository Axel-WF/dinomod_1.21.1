package net.axelwf.dinomod.entity;

import java.util.Set;
import net.axelwf.dinomod.entity.hitbox.HitRegion;

/** One-off animations that play over standing, walking, running or sleeping. */
public enum DinosaurAction {
    NONE("none", false),
    ROAR("roar", true),
    /** At head height, for big targets. */
    BITE("bite", true, 8, 11),
    /** Down to the ground, for small ones. */
    BITE_LOW("bite_low", true, 8, 11),
    /** Down to the ground without slowing down, for targets that run. Only moves the front of the body. */
    BITE_RUN("bite_run", false, 6, 9),
    /** Only moves the jaw, so it can do it lying down too. */
    EAT("eat", false),
    /** Passing out. Ends lying on its side. */
    FALL("fall", true),
    /** Coming to. Ends standing. */
    WAKE("wake", true),
    /** Crouching and leaping. Lasts until it touches down or hits something, see {@link Pouncing}. */
    POUNCE("pounce", true),
    LAND("land", true),
    /** Holding prey, see {@link Holding}. */
    PIN("pin", true),
    /** Vaulting into the air. */
    TAKE_OFF("take_off", true),
    /** Coming down on its feet. */
    TOUCH_DOWN("touch_down", true),
    /** Diving into the ground. */
    SLAM("slam", true),
    /** Like {@link #BITE_RUN}, in the air. */
    BITE_FLY("bite_fly", false, 6, 9),
    /** Like {@link #BITE_RUN}, in the water, sweeping from one side to the other. */
    BITE_SWIM("bite_swim", false, 6, 9),
    /** Throwing its prey from side to side. */
    THRASH("thrash", false),
    /** Leaping out of the water, see {@link Diving}. */
    BREACH("breach", false),
    /** Its roar in the air, for which it cannot stand up. */
    CALL("bite_fly", false),
    /** Falling out of the sky unconscious, until it hits the ground. */
    TUMBLE("tumble", true),
    /** Hitting the ground after that. The end of {@link #FALL}. */
    CRASH("fall", true),
    /** Sweeping its horns up from the ground, for targets of any size. */
    UPPERCUT("uppercut", true, 8, 11),
    /** Like {@link #BITE_RUN}, with its horns. */
    UPPERCUT_RUN("uppercut_run", false, 6, 9),
    /** Digging up the ground with a foot before it runs off, see {@link Charging}. */
    SCRAPE("scrape", true),
    /** Throwing something out of its way without stopping. */
    TOSS("toss", false),
    /** Reeling after running into a wall. */
    DAZED("dazed", true),
    /** Rearing up and coming down on something with both front feet. */
    STOMP("stomp", true, 8, 11),
    /** Sweeping its tail over whatever is behind it. */
    TAIL_WHIP("tail_whip", true, 8, 11),
    /** The same without slowing down. Only moves the tail. */
    TAIL_WHIP_RUN("tail_whip_run", false, 6, 9),
    /** Hooting to warn of danger. Only moves the neck and the head, so it can do it while it runs. */
    WARN("warn", false),
    /** Pulling up some grass and chewing it. */
    GRAZE("graze", true),
    /** Turning around on the spot, so that its tail hits what was in front. See {@link net.axelwf.dinomod.animation.Animation#turn}. */
    SPIN("spin", true, 10, 13),
    /** Reaching for something with its claws in the air, or with its trunk. Only moves those, and the next one only the legs. See {@link Grasping}. */
    GRAB("grab", false),
    /** Letting go of it. */
    DROP("drop", false),
    /** Bending its abdomen over its back to shoot silk ahead. */
    SILK("silk", true),
    /** The same as far as a rider leaves room for it. Only moves the abdomen, so it can do it while it runs. */
    SILK_RUN("silk_run", false),
    /** Holding its tail up to feel who walks nearby. */
    SENSE("sense", false),
    /** Reaching out for prey, which {@link #PIN} then holds. */
    SEIZE("seize", true),
    /** Coming down on something with its needle, see {@link Stinging}. */
    STING("sting", true, 10, 12),
    /** Digging itself in, see {@link Hiding}. */
    DIG_IN("dig_in", true),
    BURIED("buried", true),
    /** Bursting out of the ground. */
    DIG_OUT("dig_out", true),
    /** The same as {@link #WARN}, but sitting on the shoulder of its owner, see {@link Perching}. */
    WARN_FROM_SHOULDER("shoulder_call", false),
    /** A quiet warning before it sneaks up on somebody. Only moves the neck and the head. */
    GROWL("growl", false),
    /** Taking something from the ground with its mouth, for species that hit with something else. */
    PICK_UP("pick_up", true),
    /** Hurling away what it holds in its trunk. */
    THROW("throw", true),
    /** Getting used to being shorn. */
    SHAKE("shake", true),
    /** Pushing a tree over, see {@link net.axelwf.dinomod.entity.ai.FellChore}. */
    FELL("fell", true),
    /** Picking a log up to carry it, and laying it down again. */
    LOAD("load", true),
    UNLOAD("unload", true),
    /** Hitting the ground with a hoof, as the last warning. */
    STAMP("stamp", true),
    /** Shaking off what falls off now and then, see {@link Shedding}. */
    SHED("shed", true),
    /** A young one jumps for joy. */
    LEAP("leap", true),
    /** Two of them measure their strength, see {@link net.axelwf.dinomod.entity.ai.SparGoal}: they run into each other, push, and let go. */
    SPAR_START("spar_start", true),
    SPAR("spar", true),
    SPAR_END("spar_end", true),
    /** Throwing itself at prey with open jaws, and out of the water if it has to, see {@link Lunging}. */
    LUNGE("lunge", true),
    /** The end of that when there was nothing to hold. */
    LUNGE_MISS("lunge_miss", true),
    /** Rolling over with prey in its jaws, once each, and the one in the middle as often as it takes. See {@link Drowning}. */
    DEATH_ROLL_START("death_roll_start", true),
    DEATH_ROLL("death_roll", true),
    DEATH_ROLL_END("death_roll_end", true),
    /** Snapping at whoever is beside it, see {@link Blow}. */
    SNAP_LEFT("snap_left", true, 7, 10),
    SNAP_RIGHT("snap_right", true, 7, 10),
    /** Like {@link #TAIL_WHIP}, to one side only. */
    TAIL_WHIP_LEFT("tail_whip_left", true, 8, 11),
    TAIL_WHIP_RIGHT("tail_whip_right", true, 8, 11),
    /** Lying on its belly, in the sun or in shallow water. */
    SUNBATHE("sunbathe", true),
    /** Rearing up and coming down so hard that the ground shakes, see {@link Blow}. */
    QUAKE("stomp", true, 36, 36),
    /** The same as far as those on its back can hold on. */
    QUAKE_RIDDEN("stomp_ridden", true, 36, 36),
    /** Sweeping a long neck over the ground to one side. */
    NECK_SWEEP_LEFT("neck_sweep_left", true, 14, 22),
    NECK_SWEEP_RIGHT("neck_sweep_right", true, 14, 22),
    /** Like {@link #GRAZE}, for those whose animation of that name is for treetops. */
    GRAZE_LOW("graze_low", true),
    /** Tearing leaves out of a treetop, see {@link Browsing}. */
    BROWSE("graze", true),
    /** Taking something small into its mouth, and letting it slide down its throat. See {@link Swallowing}. */
    PECK_UP("peck_up", true),
    SWALLOW("swallow", true),
    /** Reaching for the ropes of its net in the air, and letting go of them. Only moves the legs. See {@link Slinging}. */
    NET_GRAB("net_grab", false),
    NET_DROP("net_drop", false),
    /** Knocking away whoever stands at its feet with a folded wing, see {@link Blow}. */
    WING_BLOW("wing_blow", true, 8, 11),
    /** Swinging a head as hard as a hammer at whatever is in front of it. */
    HEADBUTT("headbutt", true, 8, 11),
    /** Like {@link #BITE_RUN}, with that head. */
    HEADBUTT_RUN("headbutt_run", false, 6, 9),
    /** The same at whoever is beside it, see {@link Blow}. */
    SIDE_BUTT_LEFT("side_butt_left", true, 7, 10),
    SIDE_BUTT_RIGHT("side_butt_right", true, 7, 10),
    /** The end of a charge at something that is too big to move. */
    RAM("ram", true),
    /** Ramming a tree so that something falls out of it, see {@link Shaking}. */
    RAM_TREE("ram_tree", true),
    /** Rolling itself up, being a ball, and opening up again, see {@link Rolling}. */
    CURL("curl", true),
    ROLL("roll", true),
    UNCURL("uncurl", true),
    /** Pulling everything under its shell, staying there, and looking out again, see {@link Sheltering}. */
    HIDE_START("hide_start", true),
    HIDE("hide", true),
    HIDE_END("hide_end", true),
    /** Breaking stone, see {@link Mining}: at its feet, in front of its head, above it, and with its tail. */
    MINE_LOW("mine_low", true),
    MINE_MID("mine_mid", true),
    MINE_HIGH("mine_high", true),
    MINE_CLUB("mine_club", true),
    /** A young one rolls over its head for fun. */
    SOMERSAULT("somersault", true),
    /** Looking at somebody with its head to one side, see {@link net.axelwf.dinomod.entity.ai.CuriousGoal}. */
    STARE("stare", true),
    /** Falling over its own feet and getting up again, see {@link net.axelwf.dinomod.entity.ai.StumbleGoal}. */
    TRIP("trip", true),
    /** Hopping from one foot to the other for food. */
    DANCE("dance", true),
    SIT("sit", true),
    /** Sleeping at night. {@link #FALL} and what follows it are for those that are knocked out. */
    ROOST("roost", true),
    /** Sitting or hanging where nothing solid holds it, see {@link Flitting}. */
    PERCH("perch", true),
    /** Pulling its head in and biting whoever stands right in front of its toes. */
    BITE_NEAR("bite_near", true, 8, 11),
    /** Turning all the way around with its tail over the ground, see {@link Blow.Sweep}. */
    TAIL_SPIN("tail_spin", true, 11, 27),
    /** A young one takes food out of a hand, see {@link HandFeeding}. */
    TAKE_FOOD("take_food", true),
    /** A young one backs off from somebody it does not trust yet, and peeks at him. */
    SHY("shy", true),
    /** A turtle comes ashore to lay her eggs: digging a hole behind her, laying them, and pushing the sand back over them. See {@link net.axelwf.dinomod.entity.ai.NestAshoreGoal}. */
    DIG("dig", true),
    LAY("lay", true),
    COVER("cover", true),
    /** Catching her breath on the way there and back. */
    PANT("pant", true),
    /** Calling for its parents. Only moves the neck and the head. */
    WHIMPER("whimper", false),
    /** Looking around for whoever is with its young one. Only moves the front of the body. */
    SEARCH("search", false),
    /** Seizing prey under water and shaking it, see {@link Mauling}. */
    MAUL("seize", true),
    /** Coming straight up out of the deep with open jaws, see {@link net.axelwf.dinomod.entity.ai.StrikeFromBelowGoal}. */
    AMBUSH("ambush", true),
    /** Fighting a rival in the sea, see {@link Duel}: around each other, into each other, biting and being bitten. */
    DUEL_CIRCLE("duel_circle", true),
    DUEL_RAM("duel_ram", true),
    DUEL_BITE("duel_bite", true),
    DUEL_HIT("duel_hit", true);

    /** When the body hits the ground while passing out. */
    public static final int FALL_IMPACT_TICK = 31;

    private final String animation;
    private final boolean rooted;
    private final int firstBiteTick;
    private final int lastBiteTick;

    DinosaurAction(String animation, boolean rooted) {
        this(animation, rooted, 0, -1);
    }

    /** The bite ticks run from the jaws reaching the target to them closing. For other attacks they are the ticks in which the head hurts. */
    DinosaurAction(String animation, boolean rooted, int firstBiteTick, int lastBiteTick) {
        this.animation = animation;
        this.rooted = rooted;
        this.firstBiteTick = firstBiteTick;
        this.lastBiteTick = lastBiteTick;
    }

    public String animation() {
        return animation;
    }

    /** Whether the animation moves the whole body, so the dinosaur cannot walk meanwhile. */
    public boolean isRooted() {
        return rooted;
    }

    /** Whether this happens to the dinosaur, instead of it choosing to. It cannot do anything else meanwhile. */
    public boolean isInvoluntary() {
        return this == FALL || this == WAKE || this == TUMBLE || this == CRASH || this == DAZED;
    }

    /** Whether it slides on while its body does this. */
    public boolean keepsMomentum() {
        return this == FALL || this == TOUCH_DOWN || this == SLAM || this == TUMBLE || this == CRASH;
    }

    /** Whether it goes on until something else happens. */
    public boolean isEndless() {
        return this == TUMBLE || this == BURIED || this == SPAR || this == DEATH_ROLL || this == SUNBATHE || this == ROLL || this == HIDE || this == DANCE || this == SIT || this == ROOST || this == PERCH
            || this == DIG || this == LAY || this == COVER || this == DUEL_CIRCLE;
    }

    /** Whether another one follows that starts in its last pose. */
    public boolean leadsOn() {
        return this == SEIZE || this == DIG_IN || this == SPAR_START || this == LUNGE || this == DEATH_ROLL_START || next() != NONE;
    }

    /** What always follows once it is over. */
    DinosaurAction next() {
        return this == CURL ? ROLL : this == HIDE_START ? HIDE : NONE;
    }

    /** Whether its animation is only the first pose, and what moves in it goes by the distance. */
    public boolean isPose() {
        return this == ROLL;
    }

    /** The tick of the animation it starts at. */
    public int firstTick() {
        return this == CRASH ? FALL_IMPACT_TICK : this == LUNGE_MISS ? Lunging.CLOSING_TICK : 0;
    }

    /** Whether it stops doing this for anything else. */
    public boolean isIdle() {
        return this == GRAZE || this == SHED || this == LEAP || this == SPAR_START || this == SPAR || this == SPAR_END || this == SUNBATHE || this == GRAZE_LOW || this == BROWSE || this == SOMERSAULT
            || this == STARE || this == DUEL_CIRCLE || this == SHY || this == WHIMPER || this == DANCE || this == SIT || this == ROOST || this == PERCH || this == DIG || this == LAY || this == COVER || this == PANT;
    }

    /** Whether it turns its body around its own length. */
    public boolean isRoll() {
        return this == DEATH_ROLL_START || this == DEATH_ROLL || this == DEATH_ROLL_END;
    }

    /** Whether it can do this under water, although it moves its whole body. */
    boolean worksUnderWater() {
        return isRoll() || this == LUNGE || this == LUNGE_MISS || this == SUNBATHE || this == MAUL || this == AMBUSH || this == DUEL_CIRCLE || this == DUEL_RAM || this == DUEL_BITE || this == DUEL_HIT;
    }

    /** Whether its animation tilts the whole body, so the way it moves in the water does not. */
    boolean tiltsItself() {
        return this == AMBUSH || this == DUEL_RAM || this == DUEL_BITE || this == DUEL_HIT;
    }

    /** Ticks in which it pulls something off and chews it. */
    Set<Integer> chewTicks() {
        return switch (this) {
            case GRAZE -> Set.of(31, 53, 75);
            case GRAZE_LOW -> Set.of(66, 90);
            case BROWSE -> Set.of(35, 48);
            default -> Set.of();
        };
    }

    /** When the last bite of those goes down. */
    public int swallowTick() {
        return this == GRAZE_LOW ? 90 : this == BROWSE ? 48 : 75;
    }

    /** Whether it chirps, hoots or growls to warn somebody. */
    boolean isWarning() {
        return this == WARN || this == WARN_FROM_SHOULDER || this == GROWL || this == STAMP;
    }

    /** Whether it hits what is behind it instead of what is in front. In a spin, that is what was in front before. */
    public boolean isWhip() {
        return this == TAIL_WHIP || this == TAIL_WHIP_RUN || this == SPIN || this == TAIL_WHIP_LEFT || this == TAIL_WHIP_RIGHT || this == TAIL_SPIN;
    }

    /** Whether this part of its body hurts what it touches. */
    public boolean strikesWith(HitRegion region) {
        return isWhip() ? region == HitRegion.TAIL : this == STOMP ? region == HitRegion.LEG : region.strikes();
    }

    /** Whether it goes for a target with this. */
    public boolean isAttack() {
        return lastBiteTick > 0 || this == POUNCE || this == LAND || this == PIN || this == SILK || this == SILK_RUN || this == SEIZE || this == LUNGE || this == LUNGE_MISS || this == MAUL || this == AMBUSH;
    }

    /** How old it has to be to do this by itself. */
    public GrowthStage from() {
        return switch (this) {
            case ROAR, CALL, POUNCE, TAKE_OFF, SCRAPE, GRAB, SILK, SILK_RUN, SEIZE, DIG_IN, LUNGE, DEATH_ROLL_START, RAM_TREE, TAIL_SPIN, MAUL, AMBUSH -> GrowthStage.ADOLESCENT;
            default -> isAttack() ? GrowthStage.JUVENILE : GrowthStage.BABY;
        };
    }

    public int firstBiteTick() {
        return firstBiteTick;
    }

    /** The tick the jaws close, or -1 if this is not a bite. */
    public int lastBiteTick() {
        return lastBiteTick;
    }
}
