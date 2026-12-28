package net.axelwf.dinomod.compendium.goal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.axelwf.dinomod.compendium.Compendium;
import net.axelwf.dinomod.compendium.Moment;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.herd.Herds;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** What a player has to have done for a {@link Goal} or a {@link Stage}. The game remembers all of it anyway, so old worlds and players know it as well. */
public interface Requirement {
    Codec<Requirement> CODEC = Codec.lazyInitialized(() -> StringRepresentable.fromEnum(Kind::values).dispatch("type", Requirement::kind, kind -> kind.codec));

    boolean isMet(ServerPlayer player, Compendium compendium);

    Kind kind();

    enum Kind implements StringRepresentable {
        ADVANCEMENT(Advancement.CODEC),
        ITEM(Had.CODEC),
        STEP(Reached.CODEC),
        MOMENT(Watched.CODEC),
        RIDDEN(Ridden.CODEC),
        SKULL(Skulls.CODEC),
        HERD(InHerd.CODEC),
        ALL(All.CODEC),
        ANY(Any.CODEC);

        private final MapCodec<? extends Requirement> codec;

        Kind(MapCodec<? extends Requirement> codec) {
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Has this one, of vanilla or of anybody else. */
    record Advancement(ResourceLocation id) implements Requirement {
        static final MapCodec<Advancement> CODEC = ResourceLocation.CODEC.fieldOf("id").xmap(Advancement::new, Advancement::id);

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            AdvancementHolder advancement = player.server.getAdvancements().get(id);
            return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
        }

        @Override
        public Kind kind() {
            return Kind.ADVANCEMENT;
        }
    }

    /** Has made, picked up or used one of these at any time, or carries it. */
    record Had(List<ExtraCodecs.TagOrElementLocation> items) implements Requirement {
        static final MapCodec<Had> CODEC = ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().fieldOf("items").xmap(Had::new, Had::items);

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            ServerStatsCounter stats = player.getStats();
            return items.stream().flatMap(Had::find).anyMatch(item -> stats.getValue(Stats.ITEM_CRAFTED, item) > 0 || stats.getValue(Stats.ITEM_PICKED_UP, item) > 0 || stats.getValue(Stats.ITEM_USED, item) > 0
                || player.getInventory().hasAnyMatching(stack -> stack.is(item)));
        }

        private static Stream<Item> find(ExtraCodecs.TagOrElementLocation name) {
            return name.tag() ? BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, name.id())).stream().flatMap(tag -> tag.stream()).map(Holder::value) : BuiltInRegistries.ITEM.getOptional(name.id()).stream();
        }

        @Override
        public Kind kind() {
            return Kind.ITEM;
        }
    }

    /** Which pages count, all of them if nobody is named, and how many it takes. */
    record Among(List<EntityType<?>> species, int count) {
        static final MapCodec<Among> CODEC = RecordCodecBuilder.mapCodec(among -> among.group(
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf().optionalFieldOf("species", List.of()).forGetter(Among::species),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Among::count)
        ).apply(among, Among::new));

        private boolean has(Compendium compendium, Predicate<Page> wanted) {
            return has(compendium, (type, page) -> wanted.test(page));
        }

        private boolean has(Compendium compendium, BiPredicate<EntityType<?>, Page> wanted) {
            return compendium.pages().entrySet().stream().filter(page -> (species.isEmpty() || species.contains(page.getKey())) && wanted.test(page.getKey(), page.getValue())).limit(count).count() == count;
        }
    }

    record Reached(Step step, Among among) implements Requirement {
        static final MapCodec<Reached> CODEC = RecordCodecBuilder.mapCodec(reached -> reached.group(Step.CODEC.fieldOf("step").forGetter(Reached::step), Among.CODEC.forGetter(Reached::among)).apply(reached, Reached::new));

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return among.has(compendium, page -> page.has(step));
        }

        @Override
        public Kind kind() {
            return Kind.STEP;
        }
    }

    record Watched(Moment moment, Among among) implements Requirement {
        static final MapCodec<Watched> CODEC = RecordCodecBuilder.mapCodec(watched -> watched.group(Moment.CODEC.fieldOf("moment").forGetter(Watched::moment), Among.CODEC.forGetter(Watched::among)).apply(watched, Watched::new));

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return among.has(compendium, page -> page.moments().contains(moment));
        }

        @Override
        public Kind kind() {
            return Kind.MOMENT;
        }
    }

    record Ridden(Among among) implements Requirement {
        static final MapCodec<Ridden> CODEC = Among.CODEC.xmap(Ridden::new, Ridden::among);

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return among.has(compendium, Page::ridden);
        }

        @Override
        public Kind kind() {
            return Kind.RIDDEN;
        }
    }

    /** @param metal 1 for copper, 2 for silver, 3 for gold */
    record Skulls(int metal, Among among) implements Requirement {
        static final MapCodec<Skulls> CODEC = RecordCodecBuilder.mapCodec(skulls -> skulls.group(Codec.intRange(1, 3).fieldOf("metal").forGetter(Skulls::metal), Among.CODEC.forGetter(Skulls::among)).apply(skulls, Skulls::new));

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return among.has(compendium, (type, page) -> page.skulls(DinosaurSpecies.of(type)) >= metal);
        }

        @Override
        public Kind kind() {
            return Kind.SKULL;
        }
    }

    /** Leads at least this many. */
    record InHerd(int count) implements Requirement {
        static final MapCodec<InHerd> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("count").xmap(InHerd::new, InHerd::count);

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return Herds.of(player.server).herd(player.getUUID()).members().size() >= count;
        }

        @Override
        public Kind kind() {
            return Kind.HERD;
        }
    }

    record All(List<Requirement> of) implements Requirement {
        static final MapCodec<All> CODEC = Requirement.CODEC.listOf().fieldOf("of").xmap(All::new, All::of);

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return of.stream().allMatch(one -> one.isMet(player, compendium));
        }

        @Override
        public Kind kind() {
            return Kind.ALL;
        }
    }

    record Any(List<Requirement> of) implements Requirement {
        static final MapCodec<Any> CODEC = Requirement.CODEC.listOf().fieldOf("of").xmap(Any::new, Any::of);

        @Override
        public boolean isMet(ServerPlayer player, Compendium compendium) {
            return of.stream().anyMatch(one -> one.isMet(player, compendium));
        }

        @Override
        public Kind kind() {
            return Kind.ANY;
        }
    }
}
