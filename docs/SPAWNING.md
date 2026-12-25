# Spawning

**Status:** the [switch for vanilla mobs](#vanilla-mobs) and the [nest as a block](#the-block) work. So does the [spawner](#the-spawner). So do the [nests in the world](#in-the-world) with their [families](#the-family). The long hunt for a thief is still missing.

The Overworld belongs to the dinosaurs. Our own spawner replaces vanilla's, with a list of species per biome like in Cobblemon. Rare nests hold a family and its eggs.

## Decided by the owner

- No vanilla mobs in the Overworld, villagers included. [Prehistoric ones](ANIMALS.md#remade-vanilla-animals) have taken the place of the chicken, the cow, the pig, the sheep, the rabbit and the fish.
- The Nether and the End stay as they are.
- Species spawn by biome. Nests are structures of their own.
- Around a nest live the two parents, and more of them for species in herds.
- Nests come in small, medium and large.
- A nest has four modes: empty, 1 egg, 2 eggs and 3 eggs. Every few minutes there is a chance for a new egg, the child of two dinosaurs of that herd.
- Every egg has a slightly different size, by chance.
- **The thrill of stealing has to come from the parents being around.** Climbing into the large nest alone does not feel like anything, and making it bigger is not the answer.
- As long as a nest exists, dinosaurs keep coming back to it. When it is broken, that is over for good, and only the [spawner](#the-spawner) brings new ones to that place.

Everything with a number below is a first value, to tune by playing.

## Vanilla mobs

The game rule `dinomodVanillaMobs` turns them off, see the [README](../README.md#vanilla-mobs). It is off in new worlds, because string and wool have [a source](LOOT.md#not-from-dinosaurs), and there is small prey for the hungry wild ones. A world saves all its rules, so older ones keep what they had. Only a world from before the rule existed gets the new default.

- `VanillaMobs` decides, and the mixins in `mixin/spawning` ask it. Almost all of them stop vanilla before it looks for a place, so what is off costs nothing.
- **None of our animals is in vanilla's lists per biome.** Nobody reads those with the rule off, and with the rule on they would come twice.
- Vanilla animals that have a successor are gone in both cases: `ReplacedAnimals` takes chickens, cows, pigs, sheep, rabbits and fish out of the lists of all Overworld biomes, and `ZombieMixin` keeps small zombies from bringing a chicken. The next one is one more entry there.
- Structures without a dinosaur in them stay empty. Only creatures of the mod get through.
- Trial spawners sleep completely. To use them for our animals, `TrialSpawnerMixin` has to look at what is inside, like `BaseSpawnerMixin` does.

## The spawner

Built, in `spawning/`. It has two parts: new land already has dinosaurs when a player gets there, and after that more of them come now and then.

### New land

- The land is split into squares of 64 blocks. `SettledLand` remembers for one day in the game when each of them was loaded last. A square it does not know is new: nobody has been there yet, or not for so long that others live there now.
- In 3 of 10 new squares lives a group, as long as there is [room](#how-many) around the player, picked by the weights of the biome in its middle. Rare ones stay rare, because there is only one pick.
- It appears as soon as the whole square is loaded. With a view distance of 12 that is further away than dinosaurs can be seen. With less it looks for a hidden place first, and otherwise takes any that is 48 blocks away, because the land was not there a moment before either.
- Not during world generation like cows: that only sees a few chunks at a time, which is too small for a herd of giants.
- On a trip of 2 km nobody was within 128 blocks about 8% of the time.

### More of them

One look every 2 seconds per player, instead of vanilla's look into every chunk in every tick (`DinosaurSpawner`). A look costs about 0.3 ms.

1. **Is there room?** `Census` counts the wild ones around the player. No room, nothing more to do.
2. **Does somebody come this time?** 30% of the looks in an empty land, but only one in 30 once half of the room is taken. So a herd you have killed is not replaced at once.
3. **Pick a place,** 12 tries. Half of them are up to 16 blocks beyond sight, the other half closer by but hidden. For somebody who is travelling only ahead of him.
4. **Pick a species** that lives in that biome, by weight.
5. **Does it fit?** Natural ground (`dinomod:dinosaurs_appear_on`), no light from torches, room for its movement box, and even ground from head to tail (`SpawnPlaces`). Water that is deep enough for swimmers, and water close by for those at the shore. `shallows` is for those that live in rivers and swamps: at least 2 blocks of water at any depth, and nothing but water or a low bank from head to tail. `open` is for giants: natural ground from head to tail that slopes by a few blocks at most, no giant tree, water or building there, nobody else that close, and never closer than 64 blocks to a player. Small trees do not matter, they fall as soon as he is there. The members of such a herd stand 22 to 38 blocks from the first one.
6. **Place the group,** one animal per tick, so that a herd never causes a stutter (`ArrivingGroup`). From the third on, one in four is young, unless the rule says who comes with a [pair](#who-lives-where).

- **Out of sight** means more than 160 blocks away (192 for the Argentavis and the Brachiosaurus, 224 for the Quetzalcoatlus, 96 for the Compsognathus), because the game does not show our dinosaurs any further, or outside of the view, or behind something. Never closer than 48 blocks.
- **Only beyond sight ahead of a traveller.** Where he cannot see them alone would mostly be behind him, and then on a trip of 2 km nobody is around half of the time.
- **Caves have a search of their own,** for as long as the player is somewhere without any daylight. Every second look goes there, with 60 tries instead of 12, because only 2 to 7 of 100 places in a cave fit: 24 to 72 blocks away, up to 24 higher or lower than him, completely dark, a natural floor (`dinomod:cave_dinosaurs_appear_on`), and a block of room on all sides. The other half keeps the land above alive.
- It respects `doMobSpawning`, and works the same with the vanilla mobs on or off.

### How many

Each species costs points, and around each player is room for 48 on land, 18 in the sea, 18 in the air, 6 in caves and 24 for [small animals](#small-animals) (`SpawnRule.Realm`). `world.dinosaurs` in the [config](../README.md#settings) multiplies that.

| | Points each |
|---|---|
| Brachiosaurus | 5 |
| Tyrannosaurus, Spinosaurus, Megalodon, Mammoth, Deinosuchus, Quetzalcoatlus | 3 |
| Triceratops, Ankylosaurus, Stegosaurus, Allosaurus, Argentavis, Smilodon | 2 |
| Megaloceros | 1.5 |
| Parasaurolophus, Pachycephalosaurus, Utahraptor, Pteranodon, Chimerarachne, Pulmonoscorpius, Doedicurus | 1 |
| Aurochs | 1 |
| Compsognathus, Dodo, and all [small animals](#small-animals) without a number of their own here | 0.5 |
| Leptolepis | 0.15 |

- **At most three groups of a kind** (`Census.GROUPS`). Otherwise the taiga slowly fills up with Tyrannosaurus, because nobody else lives there. Caves are the exception: there is rock between them, so one of them somewhere does not mean that anybody ever meets it.
- The census goes 192 blocks far, more than what is loaded. With 128 herds walked out of it, others took their place, and then they came back.
- The owner tried a third of that first, and the land felt empty.
- There can be a few more for a while, when a herd walks in from further away. Calves come on top of the room for their parents.
- Two players next to each other share most of the room, but together they load more land, so there are up to one and a half times as many.
- Tame ones and [carcasses](../README.md#loot) do not count, and families of a nest will not either.
- [Small animals](#small-animals) have room of their own, or a herd of them would keep the big ones away.
- **What they cost:** measured in a savanna, 10 dinosaurs add 1 to 2.5 ms per tick, 20 add 2 to 5, and 40 add 3 to 6.

### Small animals

The Dodo, the Aurochs and the ten [small ones](../README.md#small-animals), with `"realm": "small"` in their file. A land in which everything that comes is a giant does not feel real, so there should nearly always be some of them around.

- **Room of their own:** 24 points that they share with nobody bigger.
- **Chances of their own:** in 3 of 10 new squares lives a group of them, on top of the 3 of 10 with somebody else. The same goes for the looks after that. So they take neither room nor a turn away from the others.
- The weight only counts among them.
- **How many there are:** in new land the first one is within 96 blocks after 19 seconds at the latest, in all 37 biomes that were measured. The mushroom islands are the exception, because the place that was measured is nearly all water. After a minute 8 to 70 of them are loaded, 37 on average, and after 5 minutes 47. About 12 of those are within 96 blocks. `HitTest_small_land.java` counts them.
- **What they cost:** 24 of them add 0.6 ms per tick, and a shoal of 20 Leptolepis 0.3. `HitTest_small_cost.java` measures it.
- Everything else is the same as for the big ones: three groups of a kind at most, out of sight, leaving, and the same with vanilla mobs on or off.

| Biomes | Small ones |
|---|---|
| Plains, fern prairie, savannas | Dodo, Aurochs, Lystrosaurus, Ceratogaulus. In the araucaria highlands the Myotragus as well |
| Forests, ginkgo grove | Dodo, Aurochs, Leptictidium, Ailuravus, Nuralagus |
| Jungles, misty valley | Dodo, Leptictidium, Ailuravus, Geiseltaliellus |
| Redwood forest | Dodo, Ailuravus, Myotragus, Nuralagus |
| Taigas, hot springs | Ailuravus, Myotragus, Nuralagus |
| Swamps, mangroves, rivers | Geiseltaliellus, Diplocaulus, Leptolepis. In the floodplain the Aurochs as well |
| Meadow | Aurochs, Ceratogaulus, Myotragus, Nuralagus |
| Cherry grove, slopes, peaks | Ceratogaulus, Myotragus, Nuralagus. The grove counts as a forest as well |
| Windswept hills, stony shore | Ceratogaulus, Myotragus |
| Snowy plains, ice spikes | Myotragus, Nuralagus |
| Deserts, bone desert, tar pits, badlands, volcanic land | Lystrosaurus, Priosphenodon |
| Beaches | Dodo, Priosphenodon, Leptolepis. On snowy ones Nuralagus, Leptolepis |
| Mushroom islands | Dodo, Nuralagus |
| Oceans, shallow sea | Leptolepis |

### Coming and going

- Vanilla never removes our animals, because they count as animals like cows. `Visit` does it for those the spawner brought.
- One that comes back into a loaded chunk after more than one day in the game goes away, and new ones take its place. The same after 5 minutes without a player within 192 blocks.
- It stays for good when it is tame, has a name, or was hurt by a player, and as long as it is knocked out. Those from spawn eggs, commands and eggs always stay.

### Who lives where

One file per species in `data/dinomod/spawns/` (`SpawnRule`), so that data packs can change it. The Pulmonoscorpius has two, because it lives in deserts and in caves. The census counts each one where it is: without any daylight it takes room in the caves (`Census.home`). A weight of 0 turns a species off. In a biome where all weights together are less than 20, the rest is the chance that nobody comes, so rare ones stay rare there.

| Species | Biomes | Group | Weight |
|---|---|---|---|
| Parasaurolophus | Plains, forests, swamps, taigas | 4 to 8 | 10 |
| Triceratops | Plains, savannas, meadows | 3 to 7 | 10 |
| Pteranodon | Beaches, stony shores, windswept hills | 2 to 5 | 10 |
| Utahraptor | Forests, savannas, badlands, jungles, taigas | 3 to 5 | 5 |
| Compsognathus | Forests, jungles, redwood forests | 5 to 8 | 8 |
| Dodo ([small](#small-animals)) | See [the table of the small ones](#small-animals), for all of these | 4 to 7 | 10 |
| Leptolepis | | 8 to 20 | 10 |
| Priosphenodon | | 2 to 5 | 8 |
| Diplocaulus | In the water | 2 to 4 | 8 |
| Lystrosaurus | | 3 to 6 | 7 |
| Myotragus | | 4 to 7 | 7 |
| Leptictidium, Geiseltaliellus | | 3 to 5 | 7 |
| Ailuravus | | 2 to 4 | 7 |
| Aurochs | | 4 to 7 with one bull, from 6 on sometimes two | 6 |
| Ceratogaulus, Nuralagus | | 2 to 4 | 6 |
| Smilodon | Snowy plains, taigas, ice spikes, groves, slopes, peaks, windswept hills | 1 or 2, and a cub with every third pair | 6 |
| Mammoth | Snowy plains, taigas, ice spikes, groves | 2 to 5, and 1 or 2 calves with every third herd | 6 |
| Megaloceros | Snowy plains, all taigas and forests, redwood forests as well (as tags, so those of other mods as well) | 3 to 6 with one stag, from 5 on sometimes two, and 1 or 2 calves with every second herd | 6 |
| Pachycephalosaurus | Forests, windswept hills, meadows, araucaria highlands | 3 to 5 | 6 |
| Doedicurus | Plains, savannas, light forests, windswept hills, wooded badlands | 1 or 2, and a young one with 6 of 10 pairs | 7 |
| Stegosaurus | Plains, forests, savannas, redwood forests | 2 to 4 | 5 |
| Ankylosaurus | Savannas, badlands, windswept hills, stony shores | 1 | 5 |
| Pulmonoscorpius | Deserts, badlands | 1 | 8 |
| Chimerarachne | Caves in every biome, only in the dark | 1 | 5 |
| Allosaurus | Savannas, forests, badlands, redwood forests | 2 to 3 | 3 |
| Argentavis | Mountains, meadows, windswept hills | 1 to 2 | 3 |
| Quetzalcoatlus | Plains, savannas, swamps, beaches, rivers, only in open land | 1 to 2 | 2 |
| Spinosaurus | Swamps, mangroves, jungles, rivers | 1 | 3 |
| Megalodon | Deep oceans | 1 | 3 |
| Deinosuchus | Swamps, mangroves, rivers, in the water | 1 | 2 |
| Tyrannosaurus | Forests, taigas, plains | 1, seldom 2 | 2, and 4 in redwood forests (a second file, weights add up) |
| Brachiosaurus | Plains, savannas | 2 to 4, and a young one with every third herd | 1 |
| Pulmonoscorpius | Caves in every biome, only in the dark | 1 | 1 |

- **The Brachiosaurus is rare on purpose.** With a weight of 3 there were 6 herds on a walk of 30 minutes through plains and 10 through savannas, and about half of them came within 160 blocks. So 1 should be one herd in 10 to 15 minutes, and one that you see in 20 to 30.
- Small groups are more likely than big ones. With `"even": true` in the group every size is as likely as the others.
- **Pairs with young ones:** `young` in a rule says with which `chance` a group of at least two has some, how many (`count`), and between which shares they are grown (`youngest`, `oldest`). They come on top of the group. Then nobody else in it is young, and the first two are male and female. For mammals, `oldest` has to stay under 0.5, or nobody can feed them.
- **Herds with one male:** `males` says how many of the grown ones are male (`count`), and with which `chance` groups of at least `crowd` have one more. All others are female.
- **The redwood forests (old growth taigas in vanilla's world types) are the most prehistoric place,** so they have as many species as a forest. The snowy taiga belongs to the animals of the ice age and the Tyrannosaurus.
- **Jungles belong to the small ones.** They are too dense for the Spinosaurus, who only finds room at rivers in there. The Compsognathus, the Utahraptor and four [small animals](#small-animals) live between the trees.
- Who lives in the new biomes of our land is in [WORLD.md](WORLD.md#new). `HitTest_biomes.java` measures for every biome how often each species finds a place there.
- To try it: `/dinomod wildlife` counts them. `HitTest_forest.java` measures how far they walk in forests. `HitTest_spawner.java` visits 13 biomes, `HitTest_caves.java` three caves, `HitTest_visit.java` tests the limits and the leaving, and `HitTest_trip.java` the trip and the cost. All but the one for the limits need `DINO_LEVEL=normal`.

On mushroom islands there are only small ones. In deserts the only big ones are [buried](../README.md#scorpions) by day. Without monsters nights are safe, so the Velociraptor (night packs) should be among the next animals.

## Nests

### The three sizes

| | Width | Eggs | For |
|---|---|---|---|
| `nest_small` | 2.7 blocks | 10 pixels high | Utahraptor, Pachycephalosaurus, Pteranodon, Chimerarachne, Pulmonoscorpius, Compsognathus, Dodo, Geiseltaliellus, Priosphenodon, Diplocaulus, later the Velociraptor |
| `nest_medium` | 4.6 blocks | 15 pixels | Parasaurolophus, Triceratops, Ankylosaurus, Stegosaurus, Allosaurus, Argentavis, later the Carnotaurus |
| `nest_large` | 7 blocks | 22 pixels | Tyrannosaurus, Spinosaurus, Deinosuchus, Brachiosaurus, Quetzalcoatlus, later the Giganotosaurus |

- Each is a model of its own (`geo/block`, `textures/block`), made by `build_nest.py` in the tools folder. Scaling one model would make the pixels bigger or smaller than those of the dinosaurs.
- **The four modes** are the bones `egg_1`, `egg_2` and `egg_3`, shown or hidden.
- `meal` holds leftover bones and is only for meat eaters. `shells` are old eggshells.
- **Eggs show who is inside.** Their region map works like that of the dinosaurs: 1 is the shell and 2 the spots. The shell gets the color of the baby's belly and the spots that of its pattern. A thief can pick the egg he likes, and the colors are known before it hatches.
- **Every egg is 90 to 110% as big as its model.** The size is rolled when it is laid and stays with the egg. The renderer sets it on the egg's bone, whose pivot is at the bottom, so the egg stays on the ground of the nest.
- `BedrockGeometry` loads the models as they are.

### The block

- `NestBlock` for each size, crafted from hay bales with sticks or logs. Those that players place have no family. `/dinomod nest <place> <species> <eggs>` builds one with eggs of that species.
- **The block in the middle holds everything and draws everything** (`NestBlockEntity`, `NestRenderer`). Invisible parts around it have the shape of the bowl: 9 for a small one, 21 and 45 for the others. When one of them goes, all go.
- It needs level, dry ground under all of its parts (`fits`). `build` puts it down without asking.
- **Sneak and right-click with both hands empty** takes the egg you look at. Into a large one you have to climb for that, it is too wide to reach the eggs from outside.
- **Right-click with an egg** puts it into the closest free spot, if it has the size of the nest. Eggs keep their care in there and do not get older.
- The first egg or `setSpecies` decides whose nest it is. Only then old eggshells lie around it, and bones at those of meat eaters.
- Breaking one takes 9 seconds by hand and 1.5 with an iron axe. It drops sticks, and the eggs in it are lost.

### In the world

Built. Each species has a file in `data/dinomod/worldgen/structure` (`NestStructure`), all written by `world/nests.py` in the tools folder. A new species is one line there.

- **All nests share one grid** of 32 x 32 chunks (`structure_set/nests`), with at most one nest per cell. In our land about half of the cells have one, and the next one is about 450 blocks away, never closer than 200. Those in caves have a grid of their own.
- The weights decide who gets a cell. In biomes where nobody else nests that does not make a species rare, so some also have a `chance`.
- Not near villages, and giant trees, volcanoes, pools and skeletons keep away (`NestStructure.isNear`).

| Spot | Where | Species |
|---|---|---|
| `open` | Flat and dry, with worn ground around it | Triceratops, Parasaurolophus, Stegosaurus, Brachiosaurus, Tyrannosaurus, Quetzalcoatlus, Dodo |
| `hidden` | Behind a hollow trunk and bushes | Utahraptor, Compsognathus, Geiseltaliellus |
| `rocks` | Next to boulders. In hot springs next to a warm pool, in the bone desert between the ribs of a giant | Ankylosaurus, Pachycephalosaurus, Allosaurus, Pulmonoscorpius, Priosphenodon, Stegosaurus in hot springs |
| `waterside` | On the bank of a river or a swamp, at most 3 blocks above the water, with sugar cane and driftwood | Spinosaurus, Deinosuchus, Diplocaulus |
| `high` | The highest place around, at least 40 blocks above the sea, with big branches | Argentavis |
| `cliff` | At an edge of at least 10 blocks | Pteranodon |
| `cave` | On a dry floor in the dark, with webs | Chimerarachne, seldom the Pulmonoscorpius |

| Biomes | Nests |
|---|---|
| Plains, fern prairie | Triceratops, Parasaurolophus, Stegosaurus, Brachiosaurus, Tyrannosaurus, Quetzalcoatlus, Dodo |
| Forests, ginkgo grove | Parasaurolophus, Pachycephalosaurus, Stegosaurus, Utahraptor, Compsognathus, Allosaurus, Tyrannosaurus, Dodo |
| Redwood forest | The same without the Compsognathus and the Pachycephalosaurus, and the Tyrannosaurus is common |
| Taiga | Parasaurolophus, Utahraptor, Tyrannosaurus |
| Savannas | Triceratops, Stegosaurus, Ankylosaurus, Allosaurus, Utahraptor, Brachiosaurus, Quetzalcoatlus, Dodo |
| Araucaria highlands | Argentavis, Pachycephalosaurus, Stegosaurus, Allosaurus |
| Jungles | Utahraptor, Compsognathus, Dodo, Geiseltaliellus, Spinosaurus at rivers |
| Beaches | Dodo |
| Misty valley | Pteranodon, Utahraptor |
| Swamps, floodplain | Spinosaurus, Deinosuchus, Parasaurolophus, Quetzalcoatlus, Geiseltaliellus, Diplocaulus |
| Rivers | Spinosaurus, Deinosuchus and Diplocaulus, on the bank of any other biome |
| Stony shore | Pteranodon |
| Windswept hills, volcanic land | Argentavis, Pteranodon, Ankylosaurus, the Pachycephalosaurus in the hills and the Priosphenodon in volcanic land |
| Meadow, cherry grove, peaks | Argentavis, and the Triceratops in the meadow |
| Hot springs | Ankylosaurus, Stegosaurus |
| Tar pits, badlands, bone desert | Allosaurus. Utahraptor in the tar pits, Ankylosaurus and Pulmonoscorpius in the badlands, Priosphenodon in the badlands and the bone desert |
| Desert | Pulmonoscorpius, Priosphenodon |
| Snow lands, mushroom fields, oceans | None. The snow is kept for mammals, and later the Yutyrannus |

- **How a spot is found** (`NestSpot`, `NestLand`): it searches up to 72 blocks around the point of the grid, before that land exists. Never ask vanilla for the height of a place in a loop: `getBaseHeight` copies the whole formula of the terrain each time, which takes 0.1 seconds in our land. `NestLand` asks the formula itself. Only the last question goes to vanilla: the exact height, and whether there is water, because some land below the sea is dry.
- **What is around it** (`NestPiece`) is built chunk by chunk, so every random number has to come from the place of the nest. The colors of the ground come from the ground that is there.
- **To see one:** `/dinomod nest find <species>` gives its place to click on. `/locate` only knows the chunk where the search began, up to 100 blocks away.
- `HitTest_nest_places.java` counts all nests of 30 x 30 km and checks some of each kind, `ClientShow_wild_nests.java` makes pictures. Test servers need `DINO_STRUCTURES=true`.

### The family

Built (`WildNest`, `WildNests`, and `Nesting` for each dinosaur).

- It appears as soon as the nest is loaded, further away than anybody can see: the two parents, and for herds a few more of different ages. The eggs are theirs. Nobody comes with `doMobSpawning` off or `world.dinosaurs` at 0.
- **A list in the world's save data knows every nest and its family,** not the nest itself. A nest cannot tell whether a missing parent is dead or just not loaded. If it guessed, it would either make a second family or none at all. Whoever dies, gets tamed or disappears is crossed off that list, and so is anybody who has not been seen for a day while the nest was loaded.
- They stay within 32 blocks of the nest, and walk or fly home when they got further away (`NestHomeGoal`, `HerdGoal`, `SoarGoal`).
- **One parent guards** within 12 blocks and does not hunt, while the other one looks for food. After 5 minutes they change places, if both are at home.
- **Whoever comes closer than 14 blocks gets a roar** and has 4 seconds to leave. Closer than 4 blocks they attack right after it (`GuardNestGoal`). Sneaking helps on the way there.
- **Whoever takes an egg or breaks the nest is attacked at once** by both parents, if they are within 64 blocks. From the Compsognathus the whole swarm comes, and the family of a Dodo only comes to stare (`NestDefence`). The long hunt for the thief is not built yet, see [TAMING.md](TAMING.md#the-hunt-for-the-thief).
- They do not count for the [limit](#how-many).

### New eggs

- Every 5 minutes a nest with fewer than 3 eggs has a chance of 25% for a new one. That is about 20 minutes per egg, and an hour from empty to full.
- Both parents have to be at home, awake and calm. When one dies, a grown one of the family takes its place.
- **The egg is their child.** Each color comes from one of them at random, later the stats too.
- No [mutations](TAMING.md#breeding-and-mutations) in the wild. Those stay the reward for breeding.
- While nobody is near, the nest does nothing. When it loads again, it catches up on the time that passed, up to 2 hours. That costs nothing and rewards coming back later.
- When somebody of the family is missing, the oldest egg hatches instead. So losses come back slowly, and a family never grows past its first size.
- With fewer than two grown ones left there are no eggs. After 3 days in the game without a player within 64 blocks, a new family moves in.

### Breaking a nest

- Players can break it, slowly and with the whole family after them. Eggs that are still inside are lost, so take them out first.
- Dinosaurs never break one, and neither does their tree breaking.
- It is struck off the list in the save data. Nothing lays, hatches or moves in there any more, and whoever is left of the family becomes an ordinary wild one: it may leave, and it counts for the [limit](#how-many).
- New nests only come with new terrain. Whoever breaks all of them around his base has to travel for eggs.

## Order

1. **The nest as a block:** done.
2. **The spawner:** done.
3. **Nests in the world,** with family and new eggs: done.
4. Stealing, the hunt for the thief and hatching, see [TAMING.md](TAMING.md).

[Loot](LOOT.md) and [growing](GROWING.md) are built.

## Checks

`HitTest_nest_family.java` tests these and more on flat ground.

- Leave a nest and come back again and again, with parents far away, dead and asleep: always one family.
- An egg laid by an orange and a grey parent only has colors of those two.
- Break a nest while its family is not loaded, then come back after 3 days: nobody new, and the old ones are ordinary wild ones.
- Two players at one nest, on a server, on Fabric and NeoForge.

## Open questions for the owner

- Can wild eggs be farmed by waiting next to a nest? With the numbers above that is 3 per hour, with angry parents. If it is too easy, make the chance smaller first.
