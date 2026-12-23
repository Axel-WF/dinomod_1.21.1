package net.axelwf.dinomod.roster;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.EntityType;

/**
 * What a list remembers about a tame dinosaur, so that it can show it even while it is not loaded.
 *
 * @param grown from 0 to 1
 */
public record Member(UUID id, UUID owner, EntityType<?> species, Map<Integer, DinosaurColor> colors, float grown, boolean female, Component name) {
    public static final Codec<Member> CODEC = RecordCodecBuilder.create(member -> member.group(
        UUIDUtil.CODEC.fieldOf("id").forGetter(Member::id),
        UUIDUtil.CODEC.fieldOf("owner").forGetter(Member::owner),
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(Member::species),
        DinosaurEgg.COLORS_CODEC.fieldOf("colors").forGetter(Member::colors),
        Codec.floatRange(0.0F, 1.0F).fieldOf("grown").forGetter(Member::grown),
        Codec.BOOL.fieldOf("female").forGetter(Member::female),
        ComponentSerialization.CODEC.fieldOf("name").forGetter(Member::name)
    ).apply(member, Member::new));

    public Member {
        colors = Map.copyOf(colors);
    }

    /** @param dinosaur a tame one */
    public static Member of(DinosaurEntity dinosaur) {
        Map<Integer, DinosaurColor> colors = new HashMap<>();
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (dinosaur.palette().uses(region)) {
                colors.put(region, dinosaur.color(region));
            }
        }
        return new Member(dinosaur.getUUID(), dinosaur.getOwnerUUID(), dinosaur.getType(), colors, dinosaur.growth().share(), dinosaur.isFemale(), dinosaur.getName());
    }
}
