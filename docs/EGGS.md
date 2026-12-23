# Eggs and hatching

**Status:** planned with the owner. Only `DinosaurEgg` is built, which knows who is inside: species, colors and size. Nests in the world, the parents and the theft are a separate part, see [TAMING.md](TAMING.md).

An egg has two numbers, **warmth in °C** and **moisture in %**, and each species has a range it likes for both. Nobody can place an egg and forget it until the endgame. All numbers are first values, worked out on paper, to tune by playing.

## Decided by the owner

- Only warmth and moisture matter. No egg thieves, no noise.
- Large dinosaurs take 1 hour to hatch, small ones 30 minutes.
- A large egg is about 5 small jobs in that hour.
- Signs on the egg show how it is doing, and a craftable thermometer shows the numbers.
- Warmth decides between male and female.
- A smart incubator that needs no care comes in the endgame.

## Warmth

The surroundings are a sum:

| What | Degrees |
|---|---|
| Biome | `10 + 12.5 * temperature`: snowy plains 10, plains 20, desert 35 |
| Night, also indoors and in caves | -8 |
| Rain without a roof | -4 |
| Campfire 1, 2 or 3 blocks away | +15, +10, +5 |
| Covered with straw | +5 |

- The egg follows that sum by 1° every 30 seconds.
- The range is 6° wide, for most species 27 to 33. **Night takes more than that**, so a campfire alone is never right all day. Keep it that way when tuning.
- Straw only lasts 10 minutes, one night. So it is one job every evening and none in the morning.

Plains with a campfire 2 blocks away: 30 by day, 22 at night, 27 at night with straw.

## Moisture

- Most species like 40 to 70%. The Spinosaurus and the Pteranodon like it wetter, the Utahraptor drier.
- With that campfire a large egg loses 1.5% per minute and a small one 3%. Without a fire it is a third of that. Small eggs dry out faster because they have more shell for what is inside.
- A water bottle gives 30%. Rain without a roof gives 5% per minute.

So a large egg needs 2 bottles and straw on 3 evenings, a small one 2 bottles and straw on 1 or 2.

## Health and bonus

- An egg has 100 health. Every minute it loses 1 for each degree outside the range, and 1 for each 5% of moisture outside. When both are right it heals 2.
- One forgotten night costs a large egg about 35. With a campfire and no care at all, a large egg dies a bit after half its time, and a small one shortly before it would hatch.
- **No dice:** every loss has a reason that the player could see.
- The bonus is the share of time in which both were right: always gives 10% better stats, half of the time 5%. Every setup can reach the full bonus, or everyone would keep their eggs until they own the best one.

## Male or female

By the average warmth over the whole time. The middle of the range gives as many males as females, the cool end mostly females, the warm end mostly males.

## Setups

| Setup | What it does |
|---|---|
| Hay nest and campfire | Everything above |
| Rotting plants | +10°, night only takes 3°, does not dry the egg. New plants every 20 minutes |
| Tame adult | Always 30°. Only needs water, but the adult cannot do anything else and has to eat |
| Redstone incubator | Holds the degrees the player sets. Fuel and water every 20 minutes |
| Smart incubator | Keeps both right by itself, and shows stats and sex |

## Signs

Frost for too cold, steam for too hot, fine cracks for too dry, moss for too wet. A lantern behind the egg shows the baby inside.

## Open

- **Progression:** when the player gets which setup, the thermometer and the lantern trick, and what they cost. It has to fit nests, loot and saddles, so plan it for the whole mod.
- The range of every species.
- What happens to an egg while nobody is near. Suggestion: nothing, like with growing.
