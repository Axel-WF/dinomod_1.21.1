package net.axelwf.dinomod.entity;

/**
 * What the needle of a species does, see {@link Stinging}.
 *
 * @param needle the bone at the tip of it
 * @param damage what a sting costs, which is little
 * @param dose torpor it adds to other dinosaurs. A tranquilizer arrow has 30
 */
public record Sting(String needle, float damage, float dose) {
}
