package net.axelwf.dinomod.compendium;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/** Everything one player knows. It is his and not that of the book, so it is still there when he dies or loses that. */
public final class Compendium {
    private final Compendiums all;
    private final UUID owner;
    private final Map<EntityType<?>, Page> pages = new HashMap<>();
    /** Whether what he had before there was a compendium is in it. */
    private boolean caughtUp;

    /** How it is saved. */
    record Saved(UUID owner, boolean caughtUp, Map<ResourceLocation, Page> pages) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(saved -> saved.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Saved::owner),
            Codec.BOOL.fieldOf("caught_up").forGetter(Saved::caughtUp),
            Codec.unboundedMap(ResourceLocation.CODEC, Page.CODEC).fieldOf("pages").forGetter(Saved::pages)
        ).apply(saved, Saved::new));
    }

    Compendium(Compendiums all, UUID owner) {
        this.all = all;
        this.owner = owner;
    }

    public UUID owner() {
        return owner;
    }

    /** Only the species he knows anything about. */
    public Map<EntityType<?>, Page> pages() {
        return pages;
    }

    public Page page(EntityType<?> species) {
        return pages.getOrDefault(species, Page.EMPTY);
    }

    void change(EntityType<?> species, UnaryOperator<Page> change) {
        Page before = page(species);
        Page after = change.apply(before);
        if (!after.equals(before)) {
            pages.put(species, after);
            all.changed(this, species, before, after);
        }
    }

    boolean isCaughtUp() {
        return caughtUp;
    }

    void setCaughtUp() {
        caughtUp = true;
        all.setDirty();
    }

    Saved save() {
        Map<ResourceLocation, Page> saved = new HashMap<>();
        pages.forEach((species, page) -> saved.put(BuiltInRegistries.ENTITY_TYPE.getKey(species), page));
        return new Saved(owner, caughtUp, saved);
    }

    static Compendium load(Compendiums all, Saved saved) {
        Compendium compendium = new Compendium(all, saved.owner);
        saved.pages.forEach((id, page) -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(species -> compendium.pages.put(species, page)));
        compendium.caughtUp = saved.caughtUp;
        return compendium;
    }
}
