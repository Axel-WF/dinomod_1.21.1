# Eggs and hatching

**Status:** the egg itself works: placing it, warmth, moisture, signs, thermometer and hatching with a campfire. Tame dinosaurs [lay eggs](../README.md#breeding). Still missing are the other [setups](#setups) and the lantern. [Nests](SPAWNING.md#the-block) can be placed and hold eggs. Nests in the world, the parents and the theft are a separate part, see [TAMING.md](TAMING.md).

## How it works in the game

- Place the egg on the ground, 2 blocks from a burning campfire. Whoever places it gets the baby.
- **Straw:** right-click with wheat, grass, fern or a dead bush (`dinomod:straw`). It stays behind when you pick the egg up.
- **Water:** right-click with a water bottle.
- **Checking:** right-click with an empty hand to feel it, or with the thermometer for the numbers. Both also tell how warm it gets in this spot, because the egg only follows slowly, and when to water it: it feels "a bit dry" as soon as a whole bottle does not make it too wet. The thermometer costs a glass bottle, redstone and a copper ingot.
- **Moving it:** sneak and right-click with both hands empty. Breaking it is safe too. Either way it keeps everything it went through, and in an inventory or a chest nothing changes, good or bad.
- When it dies, the chat says why. It rocks when it is about to hatch.
- `/gamerule dinomodHatchingSpeed <percent>` changes how fast eggs get older. Warmth and moisture change at normal speed.

| Species | Egg | Minutes | Moisture |
|---|---|---|---|
| Tyrannosaurus, Brachiosaurus, Quetzalcoatlus | large | 60 | 40 to 70 |
| Spinosaurus | large | 60 | 60 to 90 |
| Deinosuchus | large | 60 | 60 to 90 |
| Triceratops, Ankylosaurus, Stegosaurus | medium | 60 | 40 to 70 |
| Allosaurus, Argentavis | medium | 45 | 40 to 70 |
| Dunkleosteus | medium | 45 | [under water](#under-water) |
| Parasaurolophus | medium | 30 | 40 to 70 |
| Utahraptor | small | 30 | 25 to 55 |
| Pachycephalosaurus | small | 30 | 40 to 70 |
| Pulmonoscorpius | small | 30 | 25 to 55 |
| Archelon | medium, drawn at 0.75 of that | 45 | 25 to 55 |
| Compsognathus | small, drawn at 0.55 of that | 20 | 45 to 75 |
| Dodo | small, drawn at 0.7 of that | 15 | 45 to 75 |
| Geiseltaliellus | small, drawn at 0.6 of that | 15 | 50 to 80 |
| Priosphenodon | small, drawn at 0.6 of that | 15 | 25 to 55 |
| Diplocaulus | small, drawn at 0.6 of that | 15 | 65 to 95 |
| Chimerarachne | small | 30 | 45 to 75 |
| Pteranodon | small | 30 | 60 to 90 |

A dodo egg to eat is an item of its own (`dodo_egg`), and cannot be incubated. See [Dodos](../README.md#dodos).

These numbers are in `EggTraits` of each species, and the rest in `EggCare` and `EggBlockEntity`. Only eggs in loaded chunks change.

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
| Water, ice or snow 1, 2 or 3 blocks away | -5, -3, -2 |

Lava, fire, magma and burning furnaces count like campfires (`dinomod:warms_eggs`), but only the two closest ones. Water, ice and snow only count once (`dinomod:cools_eggs`). They make up for a hot biome.

- The egg follows that sum by 1° every 30 seconds.
- The range is 6° wide, for most species 27 to 33. **Night takes more than that**, so a campfire alone is never right all day. Keep it that way when tuning.
- Straw only lasts 10 minutes, one night. So it is one job every evening and none in the morning.

Plains with a campfire 2 blocks away: 30 by day, 22 at night, 27 at night with straw.

## Moisture

- Most species like 40 to 70%. The Spinosaurus, the Deinosuchus, the Pteranodon, the Chimerarachne, the Compsognathus, the Dodo, the Geiseltaliellus and the Diplocaulus like it wetter, the Utahraptor, the Pulmonoscorpius, the Archelon and the Priosphenodon drier.
- With that campfire an egg that takes an hour loses 1.5% per minute and one that takes half an hour 3%. Without a fire it is a third of that. The shorter an egg takes, the faster it dries: small eggs have more shell for what is inside.
- A water bottle gives 25%, a bit less than the range, so there is time to water the egg without making it too wet. Rain without a roof gives 5% per minute.

So a large egg needs 3 bottles and straw on 3 evenings, a small one 3 bottles and straw on 1 or 2.

## Under water

The egg of a fish, so far only the Dunkleosteus, has to lie in water (`EggTraits.Medium`). Decided by the owner on 27.12.2026.

- **Warmth** works as above, but with magma blocks: +15, +10 or +5 when one is 1, 2 or 3 blocks away. The water around it does not cool it, only ice and snow do. In most seas one magma block 2 blocks away is right by day, and night takes 8 degrees as everywhere.
- **Algae** take the place of moisture. It is the same number with the same signs, only the other way round: it is clean at the lower end of the range, and algae let it rise by 2.4 per minute. After about 12 minutes there are too many. A brush takes all of them off and wears by 1, so that is 3 times until it hatches.
- **On land** it dries out by 6 per minute, gets cracks and is dead after about 16 minutes. Back in the water that is over within 3.
- The thermometer shows the algae in percent of what may be on it, and when to brush it. By hand it feels clean, a bit slimy, overgrown, or as if it is drying out.
- Straw does not hold there, and rain and water bottles do nothing.

## Health and bonus

- An egg has 100 health. Every minute it loses 1 for each degree outside the range, and 1 for each 5% of moisture outside. When both are right it heals 2.
- One forgotten night costs a large egg about 35. With a campfire and no care at all, a large egg dies a bit after half its time, and a small one shortly before it would hatch.
- **No dice:** every loss has a reason that the player could see.
- The bonus is the share of time in which both were right: always gives 10% better stats, half of the time 5%. Every setup can reach the full bonus, or everyone would keep their eggs until they own the best one.

## Male or female

By the average warmth over the whole time. The middle of the range gives as many males as females, the cool end 90% females, the warm end 90% males. A species that says otherwise in its `Sexes` has more or fewer females at every warmth. **Turtles are the other way round:** warm eggs of an Archelon become females, and cool ones males (`withWarmFemales()`). The inventory of a dinosaur shows ♀ or ♂.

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

- What the setups and the lantern trick cost. The stages they belong to are in [PROGRESSION.md](PROGRESSION.md#stages).
- Different degrees for some species. All of them like 27 to 33 so far.
