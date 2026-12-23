package net.axelwf.dinomod.entity;

/**
 * How big a species is and what its body can do. Lengths are in blocks at scale 1.
 *
 * @param hipRadius distance from the centre to each foot, which walks an arc when the body turns
 * @param footReach how far a foot can reach up or down to rest on uneven ground
 * @param lyingHeight height of the movement box while lying down
 * @param mouthSize how far crumbs spread while it eats
 * @param biteMargin how far around the head a bite still hurts
 * @param fightDistance attackers closer than this get bitten, even when it is drugged and would rather run
 * @param paddleDepth deepest water it enters by choice
 * @param swimDepth how high the water reaches when it swims, measured from the feet of the standing model. The swimming animations
 *                  are made for this line. In water less deep than this it stands
 * @param swimAcceleration sets its swimming speed: at 0.13 it is about two thirds of its speed on land
 * @param jumpHeight about how high it jumps, or 0 if it never does
 * @param dust how many bits of ground fly up when it collapses
 * @param breaksTrees whether it runs trees down, instead of going around them
 */
public record Physique(float hipRadius, float footReach, float lyingHeight, float mouthSize, float biteMargin, float fightDistance,
                       float paddleDepth, float swimDepth, float swimAcceleration, float jumpHeight, int dust, boolean breaksTrees, Agility agility) {
    /**
     * How fast it changes where it is going.
     *
     * @param turnSpeed degrees per tick, for the body as well as the head
     * @param turnAcceleration degrees per tick by which its turning speed can change with a rider
     * @param acceleration how much of its speed it gains per tick
     * @param braking how much of its speed it loses per tick
     */
    public record Agility(float turnSpeed, float turnAcceleration, float acceleration, float braking) {
    }
}
