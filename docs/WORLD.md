# World

**Status:** the land is built, as the world type "DinoMod" (`dinomod:land`), with 33 biomes of our own, giant and medium trees for all of them, and falling trees.

Vanilla's land is too small and too crowded for giants. A normal forest tries to place 10 trees in every chunk, and a Tyrannosaurus is 22 blocks long. So the mod gets land of its own.

## Decided by the owner

- Larger biomes, flatter land, and more room to roam. Large continents and rivers, and mountains that are rare but majestic.
- **Every vanilla biome stays.** We rework them, and add our own later.
- Less desert than in vanilla's "Large Biomes".
- **Snow lands have to be large,** because most mammals of the ice age will live there. They may be far away.
- Fewer trees, but large and thick prehistoric ones.
- They are made of vanilla blocks, not of new models.
- **They fall when they are chopped:** they tip over and lie there as normal logs. See [falling trees](#falling-trees).
- Small vanilla trees and bushes made of leaves stand between them, so that the forest is not empty.
- **Every tree has a medium version,** between vanilla's and the giant. About half of the large ones are medium.
- **3 x 3 saplings grow into a giant or a medium one.** Every wood has its own.
- **A Tyrannosaurus only knocks down small trees.** Giant ones stop everybody, so a thick trunk is a place to hide.

## The trees

| Tree | Wood | Large | Medium | Where |
|---|---|---|---|---|
| Redwood | Spruce | 42 to 62 | 24 to 32 | Redwood forest |
| Giant spruce | Spruce | 42 to 62 | 24 to 32 | Taigas and groves. As high as a redwood, but slender |
| Ancient oak | Oak | 26 to 33 | 14 to 18 | Forest, flower forest, single ones on plains |
| Giant birch | Birch | 34 to 44 | 18 to 24 | Birch forests |
| Giant dark oak | Dark oak | 23 to 29 | 13 to 16 | Dark forest |
| Araucaria | Acacia | 31 to 40 | 17 to 22 | Savannas, araucaria highlands |
| Jungle giant | Jungle | 44 to 58 | 24 to 32 | Jungles, misty valley |
| Swamp cypress | Mangrove | 29 to 37 | 16 to 21 | Swamps, floodplain. Stands in up to 4 blocks of water |
| Giant cherry | Cherry | 22 to 28 | 16 to 19 | Cherry grove. The crown is up to 31 blocks wide on 3 to 5 limbs, with room to ride below |
| Ginkgo | Birch with oak leaves | 26 to 34 | 15 to 19 | Ginkgo grove. Its color comes from the biome, so oak saplings only become one there |

- **Room to others** (`apart`): above 16 blocks every thin trunk counts, for wide crowns like the cherry's. Below that the search skips every second block and overlooks some thin ones.
- **`litter`** is what lies below a tree in new land, in drifts: petals under the cherries.
- **Small ones between them:** tree ferns, cycads, vanilla's trees, and bushes with one log. None of them fall.
- **One feature for all** (`GiantTreeFeature`). Its shape is in `GiantShapes`, everything else is data: wood, leaves, height, room to other giants, how deep in water.
- `GiantTree` puts a tree together in memory first, and tells every leaf how far it is from a log. Leaves further away than 6 would decay, so they are left out. They must not be `persistent`, or dinosaurs cannot walk through them.
- **None may reach further than 16 blocks to the sides,** because a feature may not change more than that.
- **What a giant is:** a trunk with a log that has logs on all eight sides (`GiantTree.isThick`). Only those fall, and no dinosaur breaks them. No tree or wall of vanilla has that.
- Only trunks have upright logs, and branches never. That is how a falling tree knows what belongs to it.
- **Saplings** (`GiantSaplings`): large or medium by chance. If there is no room for a large one, it tries the medium one, and then vanilla's.
- `tree_lab.py` in the tools folder draws all shapes without the game, next to a Tyrannosaurus. `HitTest_all_trees.java` grows, chops and counts all of them.

## The land

Vanilla's generator with other numbers, made and tested outside of the game with `world/world_lab.py` in the tools folder. It runs Minecraft's own generator, so its maps are what the game would make. The pictures are in `world previews`.

| Average of four worlds, 16 x 16 km each | Vanilla | Ours |
|---|---|---|
| Flat land: at most 8 blocks up and down within 128 | 1% | 25 to 32% |
| Width of rivers | 18 | About 100 |
| Width of a biome | 340 | 1100 to 2100 |
| Highest peaks | Up to 256 | Up to 312 |

- **To change it:** run `world/biomes.py` after editing `RULES` or `NEAR_SEAS` in `world_lab.py`, and all files in `data/dinomod/worldgen` are written again. `HitTest_land.java` checks that the game makes the land from the maps.
- **Never change what existing worlds use,** or they get walls where old and new land meet. That is `LAND`, and since 26.12.2026 also `NEAR_SEAS`, as soon as somebody plays with it. The next change needs settings of its own, like [the seas](#the-seas).
- **Rivers** follow the valleys of the ridge noise. That one is five times as wide as in vanilla in flat land, and only twice as wide in the mountains, or they would be gentle hills.
- **Flat land** comes from bending the erosion noise, and from a higher `factor`, which makes the ground follow the 3D noise less.
- **Peaks:** vanilla fades everything into air between 240 and 256, ours between 296 and 312.
- **Biomes** use vanilla's table with changes: hot and damp land becomes savanna or jungle instead of desert, half of the damp taiga is redwood forest, ice spikes do not need it as dry, and `ours` puts in the new biomes. Many of those start at a river, because the noise for rivers has another sign on each side.
- **Snow:** the temperature noise is bent, so that about 16% of the land is flat land with snow. A typical snow land is 13 km wide, measured in eight worlds of 49 x 49 km (`lands` in the script). Every one of them had some, between 9 and 24%.
- **Water:** `river` and `stream` say how far a place is from the middle of one, and `offset` never lets the ground be higher than their bed there. Large rivers go right through mountains, as deep valleys. Small ones of about 30 blocks are only in low land, or they would cut the mountains to pieces. Where `lake` is high, a large river gets wide.
- The river biome comes from `biome_erosion` and `biome_ridges`, which only choose the biome. Otherwise a river in the mountains would have the biome of a peak.
- Rivers this wide need dinosaurs that swim across.
- All water is at sea level. Lakes and waterfalls high up would have to be features, like trees.

## The seas

**Decided by the owner:** the sea has to be in reach, with land that is still much larger than vanilla's.

| 20 worlds, in blocks from the spawn | Before | Now | Vanilla |
|---|---|---|---|
| Nearest sea: typical, and in the worst world | 1400, 5600 | 1000, 3700 | 150, 800 |
| Nearest deep sea: typical, and in the worst world | 3300, 13100 | 1800, 8600 | 400, 2200 |
| Kinds of sea within 6400, of 10 | 4 to 5 | 8 | 9 of 9 |
| Width of the land, times vanilla's | 3.7 | 2.9 | 1 |

- **How:** the continents are smaller (0.062 instead of 0.042), and the ground falls faster below the coast, so more of the sea is deep. The biomes on land are as wide as before: a random place lies in one of about 1100 blocks.
- **The sea has a temperature of its own** that changes faster than the one on land. Before, a whole part of the world had only one kind of sea. So now and then there is ice not far from a jungle: 3% of the frozen sea is within 400 blocks of hot land.
- **Only new worlds have them.** A world saves the name of its settings. Old ones say `dinomod:land` and stay as they were, new ones say `dinomod:near_seas`. In the menu both are the world type DinoMod.
- `near_seas` only has files for what depends on the continents. The rest, like rivers and hills, it takes from `land`, so **`land` must never be deleted or changed**.
- The numbers and maps come from `world/ocean` in the tools folder. `HitTest_seas.java` checks a new world, and `HitTest_edges.java` with `compare.py` checks that an old one goes on without walls.

## The biomes

- **All of them are in `world/biomes.py`** in the tools folder: what vanilla's version loses, what grows there and how often, colors, ground, tags and names. Change it there and run it. It writes all files again.
- Vanilla's biomes stay as they are in vanilla's world types. The reworked ones are copies with the same name in our namespace, like `dinomod:forest`, with the ground, structures and mobs of the original.
- **To see one:** `/locate biome dinomod:hot_springs`. In the world type DinoMod with seed 2024, 25 of the first 27 are within 12 km.

### Reworked

| Biomes | What is different |
|---|---|
| Redwood forest | In the places of the two old growth taigas. Moss, ferns, boulders, hollow fallen trunks |
| Taiga, snowy taiga, grove | Giant spruces instead of ten small trees per chunk, with the same room between them as in the redwood forest (`redwoods` in the script holds the numbers for all). Birches, ferns and white flowers in the taiga, snow in the two cold ones |
| Windswept forest | Giant spruces far apart, fewer where it is steep, and boulders |
| Cherry grove | Giant cherry trees whose crowns nearly touch, petals in drifts below them, open grass between, a few small ones with bees |
| Wooded badlands | A few medium oaks and dry cycads on open red ground |
| Forest, flower forest | Ancient oaks with room below instead of ten trees per chunk |
| Plains, sunflower plains | Ferns, and now and then a single ancient oak |
| Birch forest, old growth birch forest | Giant birches like pillars |
| Dark forest | Giant dark oaks, moss, huge mushrooms |
| Savanna, savanna plateau, windswept savanna | Araucarias and dry cycads |
| Jungle, sparse jungle, bamboo jungle | Jungle giants and tree ferns. Bamboo only grows in clumps, with wide paths between them |
| Swamp, mangrove swamp | Cypresses, also in the water |
| Mushroom fields | Prototaxites: fungus towers, which really existed before there were trees |

### New

| Biome | What it is | Dinosaurs |
|---|---|---|
| Fern prairie | Endless ferns, cycads, boulders | Large herds, Tyrannosaurus |
| Floodplain | Mud, sand banks, pools, a few cypresses | Spinosaurus, Parasaurolophus, Pteranodon |
| Araucaria highlands | Dry hills under umbrella trees | Stegosaurus, Allosaurus, Argentavis |
| Volcanic land | Basalt, burnt trees, small volcanoes with lava, ash in the air | Few: Pteranodon, Argentavis, Ankylosaurus |
| Hot springs | Colorful pools and geysers. Warm for [eggs](EGGS.md) | Ankylosaurus, Stegosaurus, Parasaurolophus |
| Tar pits | Black pools and dead trees | Allosaurus, Utahraptor, Ankylosaurus |
| Bone desert | Giant skeletons, with finds in suspicious sand around them | Argentavis, Allosaurus, Ankylosaurus |
| Ginkgo grove | Golden trees, rare | Like a forest |
| Misty valley | Between steep mountains, with thick fog at the bottom (`MistyValleyFog`) | Utahraptor, Pteranodon, Parasaurolophus |
| Shallow sea | Warm and bright, with reefs | Megalodon, Ichthyosaurus, Archelon, Elasmosaurus, and nests of the Dunkleosteus |

- **Pools** of all kinds are one feature (`PoolFeature`): a liquid, a floor and rings around it.
- **Tar** (`TarBlock`) holds everybody who steps in and chokes those whose head is below. Nobody walks into it on purpose. A Tyrannosaurus gets out when it pulls, for example with a rider.
- **Geysers** (`GeyserBlock`) erupt now and then, and throw up whoever stands on them. They warm eggs.
- `HitTest_biomes.java` visits every biome: what grows, whether leaves last, which dinosaurs find a place, and how long it takes. New land takes about 62 ms per chunk, vanilla's 55. `ClientShow_tour.java` makes pictures.

## Falling trees

Vanilla's trees are chopped as always.

- **Which:** all in the [table](#the-trees), large and medium.
- **When:** nothing connects the trunk to the ground anymore. A single log is enough to hold it, even if it only touches diagonally, and so is anything solid that somebody puts under it, so players can live inside of a trunk. The cut does not have to be even.
- **Where:** away from whoever chopped it.
- **How** (`FallingTree`, about 6 seconds):
  1. A `FallingTreeEntity` appears that looks exactly like the tree. Behind it the real blocks disappear. All of that in one tick is fine: 2000 blocks take 10 to 33 ms.
  2. The copy tips over. Only the players' computers draw that, for the server it is a single entity that does nothing.
  3. All logs are put on the ground at once, in the same shape. The trunk is always straight: it lies level, or follows the ground if that slopes by more than 5 blocks, rests on the high places and leaves hollows open. Short bumps and walls stick into it instead of lifting it. Its thick foot sinks into the ground, or it would hold up the rest.
- **Leaves** become items in up to 16 piles of each kind around the upper part, with their saplings and sticks.
- **The ground is what is below all wood.** Otherwise the trunk would rest on the roots and branches of other trees, or on its own stump. It merges into trees in its way.
- Logs without a place, because of a house, another trunk or a dinosaur, lie at the stump as items. In the redwood forest that is about 2 to 4 %, and more if another giant is in the way.
- If the server stops during a fall, the rest happens at once, so nothing gets lost.
- **It touches nothing on its way.** It goes through other trees, and hurts nobody.
- A tree house made of the same logs falls as well, if it hangs on the trunk.

`HitTest_falling.java` tests the rules, `HitTest_fell_forest.java` fells trees in the real forest, and `ClientShow_falling.java` makes pictures of the fall.

## Order

1. **Larger biomes and flatter land.** Vanilla's "Large Biomes" is a good start: the same land with noises that are four times as wide.
2. **The giant trees,** and fewer of the small ones.
3. **Falling trees.** Done.
4. Biomes of our own. Done.
5. [Wild nests](SPAWNING.md#in-the-world) with parents that guard them. Done.

A change of the land needs settings of its own, so that worlds that already exist stay as they are. See [the seas](#the-seas).
