# World

**Status:** the land is built, as the world type "DinoMod" (`dinomod:land`). The [redwood forest](#the-redwood-forest) is built as well. Everywhere else still grow vanilla's trees.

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
- **3 x 3 saplings grow into a giant.**
- **A Tyrannosaurus only knocks down small trees.** Giant ones stop everybody, so a thick trunk is a place to hide.

## The trees

| Tree | Blocks | Height | Width | Leaves from | For |
|---|---|---|---|---|---|
| Redwood | Spruce | 57 | 19 | 20 | Taigas, large forests |
| Araucaria | Dark oak | 37 | 26 | 21 | Dry land, hills |
| Ancient oak | Oak | 31 | 37 | 17 | Forests, plains |
| Swamp cypress | Mangrove | 33 | 27 | 17 | Swamps |
| Tree fern | Jungle | 11 | 7 | 9 | Between the giants |

- The shapes come from `design_trees.py` in the tools folder, which also draws the pictures in `tree previews`. The owner likes them. Only the tree fern needs another round.
- A Tyrannosaurus is about 11 blocks high, so it fits under all but the tree fern.
- **Leaves decay when they are more than 6 blocks away from a log,** counted from side to side and never across a corner. The script leaves those out. They must not be `persistent`, or dinosaurs cannot walk through them.
- About one giant tree per two chunks leaves enough room.
- `TreeBreaker` calls everything with at least 256 connected logs a giant, and nobody breaks those.

## The land

Vanilla's generator with other numbers, made and tested outside of the game with `world/world_lab.py` in the tools folder. It runs Minecraft's own generator, so its maps are what the game would make. The pictures are in `world previews`.

| Average of four worlds, 16 x 16 km each | Vanilla | Ours |
|---|---|---|
| Flat land: at most 8 blocks up and down within 128 | 1% | 25 to 32% |
| Width of rivers | 18 | About 100 |
| Width of a biome | 340 | 1100 to 2100 |
| Highest peaks | Up to 256 | Up to 312 |

- **To change it:** edit `LAND` or `RULES` in the script, run `world_lab.install()`, and all files in `data/dinomod/worldgen` are written again. `HitTest_land.java` checks that the game makes the land from the maps. Worlds that exist already get walls where old and new land meet.
- **Rivers** follow the valleys of the ridge noise. That one is five times as wide as in vanilla in flat land, and only twice as wide in the mountains, or they would be gentle hills.
- **Flat land** comes from bending the erosion noise, and from a higher `factor`, which makes the ground follow the 3D noise less.
- **Peaks:** vanilla fades everything into air between 240 and 256, ours between 296 and 312.
- **Biomes** use vanilla's table with three changes: hot and damp land becomes savanna or jungle instead of desert, half of the damp taiga is old growth, and ice spikes do not need it as dry.
- **Snow:** the temperature noise is bent, so that about 16% of the land is flat land with snow. A typical snow land is 13 km wide, measured in eight worlds of 49 x 49 km (`lands` in the script). Every one of them had some, between 9 and 24%.
- **Water:** `river` and `stream` say how far a place is from the middle of one, and `offset` never lets the ground be higher than their bed there. Large rivers go right through mountains, as deep valleys. Small ones of about 30 blocks are only in low land, or they would cut the mountains to pieces. Where `lake` is high, a large river gets wide.
- The river biome comes from `biome_erosion` and `biome_ridges`, which only choose the biome. Otherwise a river in the mountains would have the biome of a peak.
- Rivers this wide need dinosaurs that swim across.
- All water is at sea level. Lakes and waterfalls high up would have to be features, like trees.

## The redwood forest

A biome of our own (`dinomod:redwood_forest`), in the places of vanilla's two old growth taigas. Those still exist in vanilla's world types. `RENAMED` in `world_lab.py` does that, and `ground` gives it its podzol and moss.

| Per chunk | How many |
|---|---|
| Giant redwoods, 42 to 62 blocks high (`RedwoodFeature`) | About 1 in 4 or 5 chunks, because they need even ground and 12 blocks between them |
| Small spruces and pines | 2 tries, vanilla has 10. With 4 the forest felt tight |
| Bushes, one log with leaves around it | 3 tries, in three kinds, mostly the smallest |
| Fallen trunks (`FallenTrunkFeature`), hollow and just wide enough for a player | 1 try in 7 chunks |
| Patches of large ferns | 3 in 4 chunks, and half a patch of moss carpet |

- How many is in `data/dinomod/worldgen/placed_feature`, so numbers can change without code.
- `GiantTree` puts a tree together in memory first, and tells every leaf how far it is from a log. All other giant trees should use it.
- **Trees reach into the chunks around them.** A feature may only change blocks up to 16 away from its own chunk, so no giant can be wider than about 32 blocks from the middle of a chunk's edge. The ancient oak with its 37 needs to be a bit smaller.
- **Saplings:** 3 x 3 spruce saplings become a redwood if there is room (`TreeGrowerMixin`). If a house, a roof or another giant is in the way, they grow like in vanilla.
- `HitTest_redwood.java` counts what grows, looks for leaves that would decay, and measures how far dinosaurs walk. A Tyrannosaurus got 160 blocks far in 4 minutes. `HitTest_sapling.java` tests the saplings.

## Falling trees

Only giants fall. Vanilla's trees are chopped as always.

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

## Reworking vanilla's biomes

| Biomes | What changes |
|---|---|
| Old growth taigas | Done, they are the redwood forest |
| Forest, birch and dark forest | Ancient oaks with clearings instead of ten trees per chunk |
| Plains | Ferns instead of grass, single ancient oaks |
| Savanna | Araucarias and cycads |
| Jungles | Tree ferns and giant trees, open ground below |
| Swamp and mangrove swamp | Giant cypresses, more solid ground between the water |
| Mushroom fields | Prototaxites: giant fungus towers, which really existed before there were trees |

## New biomes

| Biome | What it is | For |
|---|---|---|
| Fern prairie | Endless ferns without trees | Large herds |
| Cretaceous floodplain | Braided rivers, sand banks, mud | Spinosaurus, Parasaurolophus |
| Araucaria highlands | Dry hills under umbrella trees | Stegosaurus, Allosaurus |
| Volcanic land | Black ash, basalt, burnt trunks, lava streams | Few animals, rare ores |
| Hot springs | Steam, colorful pools, geysers | Warm ground for [eggs](EGGS.md) |
| Tar pits | Black pools that hold whoever steps in | Traps, bones |
| Bone desert | Giant skeletons half buried in the sand | Fossils |
| Ginkgo grove | Golden trees and leaves on the ground | A rare, beautiful one |
| Misty valley | Deep, green and foggy, between steep mountains | Rare nests |
| Shallow inland sea | Warm, bright, with reefs | Small sea life, Megalodon |

## Order

1. **Larger biomes and flatter land.** Vanilla's "Large Biomes" is a good start: the same land with noises that are four times as wide.
2. **The giant trees,** and fewer of the small ones.
3. **Falling trees.** Done.
4. Biomes of our own, like fern plains.

All of this only changes new land. A world that already exists would get walls where old and new land meet, so it needs a world type of its own.
