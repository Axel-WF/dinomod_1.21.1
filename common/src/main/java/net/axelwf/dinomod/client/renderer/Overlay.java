package net.axelwf.dinomod.client.renderer;

import java.util.function.Predicate;
import net.axelwf.dinomod.entity.DinosaurEntity;

/**
 * A picture over the skin of a species that only shows now and then, like the spots of a calf. It is in
 * {@code textures/entity/<species>_<name>.png}, laid out like the skin, and keeps its painted colors.
 *
 * @param bones which ones it covers, by the start of their names. Empty for the whole body
 * @param shows when it shows
 */
public record Overlay(String name, String bones, Predicate<DinosaurEntity> shows) {
}
