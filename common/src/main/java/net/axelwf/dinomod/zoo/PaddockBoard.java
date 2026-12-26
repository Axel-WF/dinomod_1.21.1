package net.axelwf.dinomod.zoo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.entity.Diet;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.roster.Member;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/** What the board on a paddock station says, page by page. The first line of each page is its title. */
final class PaddockBoard {
    private static final String KEY = "zoo.dinomod.sign.";

    private PaddockBoard() {
    }

    /** One for each species, followed by those of its kind that a player gave a name. */
    static List<List<Component>> pages(List<Member> members) {
        if (members.isEmpty()) {
            return List.of(List.of(Component.translatable(KEY + "title"), Component.translatable(KEY + "empty")));
        }
        Map<EntityType<?>, List<Member>> kinds = new LinkedHashMap<>();
        members.forEach(member -> kinds.computeIfAbsent(member.species(), species -> new ArrayList<>()).add(member));
        List<List<Component>> pages = new ArrayList<>();
        kinds.forEach((species, residents) -> {
            pages.add(kind(species, residents));
            for (Member resident : residents) {
                if (!resident.name().equals(species.getDescription())) {
                    pages.add(List.of(resident.name(), species.getDescription(), Component.translatable(KEY + (resident.female() ? "female" : "male"),
                        Component.translatable("growth.dinomod.stage." + GrowthStage.of(resident.grown()).getSerializedName()))));
                }
            }
        });
        return pages;
    }

    private static List<Component> kind(EntityType<?> species, List<Member> residents) {
        int males = 0;
        int females = 0;
        for (Member resident : residents) {
            if (GrowthStage.of(resident.grown()) == GrowthStage.ADULT) {
                if (resident.female()) {
                    females++;
                } else {
                    males++;
                }
            }
        }
        int young = residents.size() - males - females;
        List<Component> lines = new ArrayList<>();
        lines.add(species.getDescription());
        lines.add(count("residents", residents.size()));
        if (males > 0 && females > 0) {
            lines.add(Component.translatable(KEY + "both", count("males", males), count("females", females)));
        } else if (males + females > 0) {
            lines.add(males > 0 ? count("males", males) : count("females", females));
        }
        // On a line of their own, or the letters get too small to read.
        if (young > 0) {
            lines.add(count("young", young));
        }
        BuiltInRegistries.ITEM.getOrCreateTag(Diet.favorites(BuiltInRegistries.ENTITY_TYPE.getKey(species).getPath())).stream().findFirst()
            .ifPresent(food -> lines.add(Component.translatable(KEY + "food", food.value().getDescription())));
        return lines;
    }

    private static Component count(String what, int number) {
        return Component.translatable(KEY + what + (number == 1 ? ".one" : ""), number);
    }
}
