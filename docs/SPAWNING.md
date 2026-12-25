# Spawning

**Status:** the [switch for vanilla mobs](#vanilla-mobs) and the [nest as a block](#the-block) work. So does the [spawner](#the-spawner). The nests in the world are planned, nothing of them is built yet.

The Overworld belongs to the dinosaurs. Our own spawner replaces vanilla's, with a list of species per biome like in Cobblemon. Rare nests hold a family and its eggs.

## Decided by the owner

- No vanilla mobs in the Overworld, villagers included. The chicken is a [dodo](#remade-animals) already. Prehistoric versions of cows, pigs and so on come later, see [ANIMALS.md](ANIMALS.md#remade-vanilla-animals).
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

The game rule `dinomodVanillaMobs` turns them off, see the [README](../README.md#vanilla-mobs). It is on for now. **Change its default in `ModGameRules` once all of this is true:**
  - String and wool have [a source](LOOT.md#not-from-dinosaurs).
  - There is small prey. Hungry wild Tyrannosaurus, Utahraptor and Spinosaurus live on `Animal`s within 32 blocks (`HuntPreyGoal`), and a Tyrannosaurus eats about 4 the size of a cow per hour. Without any they stay hungry and attack every player they see.

- `VanillaMobs` decides, and the mixins in `mixin/spawning` ask it. Almost all of them stop vanilla before it looks for a place, so what is off costs nothing.
- Our spawner must not use vanilla's lists per biome (`BiomeModifications`), because nobody reads them with the rule off. `Replacements` changes them only for the time when it is on.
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

- **Out of sight** means more than 160 blocks away (192 for the Argentavis and the Brachiosaurus, 96 for the Compsognathus), because the game does not show our dinosaurs any further, or outside of the view, or behind something. Never closer than 48 blocks.
- **Only beyond sight ahead of a traveller.** Where he cannot see them alone would mostly be behind him, and then on a trip of 2 km nobody is around half of the time.
- **Caves have a search of their own,** for as long as the player is somewhere without any daylight. Every second look goes there, with 60 tries instead of 12, because only 2 to 7 of 100 places in a cave fit: 24 to 72 blocks away, up to 24 higher or lower than him, completely dark, a natural floor (`dinomod:cave_dinosaurs_appear_on`), and a block of room on all sides. The other half keeps the land above alive.
- It respects `doMobSpawning`, and works the same with the vanilla mobs on or off.

### How many

Each species costs points, and around each player is room for 48 on land, 18 in the sea, 18 in the air and 6 in caves (`SpawnRule.Realm`). `world.dinosaurs` in the [config](../README.md#settings) multiplies that.

| | Points each |
|---|---|
| Brachiosaurus | 5 |
| Tyrannosaurus, Spinosaurus, Megalodon, Mammoth, Deinosuchus | 3 |
| Triceratops, Ankylosaurus, Stegosaurus, Allosaurus, Argentavis, Smilodon | 2 |
| Megaloceros | 1.5 |
| Parasaurolophus, Utahraptor, Pteranodon, Chimerarachne, Pulmonoscorpius | 1 |
| Compsognathus | 0.5 |

- **At most three groups of a kind** (`Census.GROUPS`). Otherwise the taiga slowly fills up with Tyrannosaurus, because nobody else lives there. Caves are the exception: there is rock between them, so one of them somewhere does not mean that anybody ever meets it.
- The census goes 192 blocks far, more than what is loaded. With 128 herds walked out of it, others took their place, and then they came back.
- The owner tried a third of that first, and the land felt empty.
- There can be a few more for a while, when a herd walks in from further away.
- Two players next to each other share most of the room, but together they load more land, so there are up to one and a half times as many.
- Tame ones and [carcasses](../README.md#loot) do not count, and families of a nest will not either.
- [Remade animals](#remade-animals) have room of their own, or a herd of cows would keep the dinosaurs away.
- **What they cost:** measured in a savanna, 10 dinosaurs add 1 to 2.5 ms per tick, 20 add 2 to 5, and 40 add 3 to 6.

### Remade animals

They take the place of vanilla's animals, and there is always exactly one way in which they come:

- **Vanilla mobs on:** vanilla's way. `Replacements` puts the dodo wherever a biome lists the chicken, as often as that, in groups of 3 to 5, and also on beaches. A small zombie that brings a chicken to ride on gets a dodo (`ZombieMixin`). Vanilla's limits count.
- **Vanilla mobs off:** nobody reads those lists, so the spawner brings them by their file in `data/dinomod/spawns`, with `"realm": "small"`. That is room for 24 points that they share with nobody, and a dodo costs 1. The spawner looks for them after it has looked for dinosaurs, so they never take a turn away from those. No more than three groups of a kind, like everybody else.
- `Census` only counts those that came this way and have not got to know a player. A farm full of dodos keeps nobody away.
- They leave like dinosaurs (`Visit`), but whoever was fed, led on a lead, lured with food, hurt by a player or got a name stays for good. Those that vanilla brings never leave.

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
| Dodo (`small`, only with vanilla mobs off) | Plains, savannas, forests, jungles, redwood forests, beaches | 3 to 5 | 10 |
| Smilodon | Snowy plains, taigas, ice spikes, groves, slopes, peaks, windswept hills | 1 or 2, and a cub with every third pair | 6 |
| Mammoth | Snowy plains, taigas, ice spikes, groves | 2 to 5, and 1 or 2 calves with every third herd | 6 |
| Megaloceros | Snowy plains, all taigas and forests, redwood forests as well (as tags, so those of other mods as well) | 3 to 6 with one stag, from 5 on sometimes two, and 1 or 2 calves with every second herd | 6 |
| Stegosaurus | Plains, forests, savannas, redwood forests | 2 to 4 | 5 |
| Ankylosaurus | Savannas, badlands, windswept hills, stony shores | 1 | 5 |
| Pulmonoscorpius | Deserts, badlands | 1 | 8 |
| Chimerarachne | Caves in every biome, only in the dark | 1 | 5 |
| Allosaurus | Savannas, forests, badlands, redwood forests | 2 to 3 | 3 |
| Argentavis | Mountains, meadows, windswept hills | 1 to 2 | 3 |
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
- **Jungles are nearly empty.** They are too dense for the Spinosaurus, who only finds room at rivers in there. The Compsognathus is the first small one there. They need more.
- To try it: `/dinomod wildlife` counts them. `HitTest_forest.java` measures how far they walk in forests. `HitTest_spawner.java` visits 13 biomes, `HitTest_caves.java` three caves, `HitTest_visit.java` tests the limits and the leaving, and `HitTest_trip.java` the trip and the cost. All but the one for the limits need `DINO_LEVEL=normal`.

Mushroom islands have nobody yet, and in snowy plains there are only the Smilodon, the Mammoth and the Megaloceros. Deserts look empty by day, because the only ones who live there are [buried](../README.md#scorpions). Without monsters nights are safe, so the Velociraptor (night packs) should be among the next animals.

## Nests

### The three sizes

| | Width | Eggs | For |
|---|---|---|---|
| `nest_small` | 2.7 blocks | 10 pixels high | Utahraptor, Pteranodon, Chimerarachne, Pulmonoscorpius, Compsognathus, later the Velociraptor |
| `nest_medium` | 4.6 blocks | 15 pixels | Parasaurolophus, Triceratops, Ankylosaurus, Stegosaurus, Allosaurus, Argentavis, later the Carnotaurus |
| `nest_large` | 7 blocks | 22 pixels | Tyrannosaurus, Spinosaurus, Deinosuchus, Brachiosaurus, later the Giganotosaurus |

- Each is a model of its own (`geo/block`, `textures/block`), made by `build_nest.py` in the tools folder. Scaling one model would make the pixels bigger or smaller than those of the dinosaurs.
- **The four modes** are the bones `egg_1`, `egg_2` and `egg_3`, shown or hidden.
- `meal` holds leftover bones and is only for meat eaters. `shells` are old eggshells.
- **Eggs show who is inside.** Their region map works like that of the dinosaurs: 1 is the shell and 2 the spots. The shell gets the color of the baby's belly and the spots that of its pattern. A thief can pick the egg he likes, and the colors are known before it hatches.
- **Every egg is 90 to 110% as big as its model.** The size is rolled when it is laid and stays with the egg. The renderer sets it on the egg's bone, whose pivot is at the bottom, so the egg stays on the ground of the nest.
- `BedrockGeometry` loads the models as they are.

### The block

- `NestBlock` for each size, in the creative tab. `/dinomod nest <place> <species> <eggs>` builds one with eggs of that species.
- **The block in the middle holds everything and draws everything** (`NestBlockEntity`, `NestRenderer`). Invisible parts around it have the shape of the bowl: 9 for a small one, 21 and 45 for the others. When one of them goes, all go.
- It needs level, dry ground under all of its parts (`fits`). `build` puts it down without asking.
- **Sneak and right-click with both hands empty** takes the egg you look at. Into a large one you have to climb for that, it is too wide to reach the eggs from outside.
- **Right-click with an egg** puts it into the closest free spot, if it has the size of the nest. Eggs keep their care in there and do not get older.
- The first egg or `setSpecies` decides whose nest it is. Only then old eggshells lie around it, and bones at those of meat eaters.
- Breaking one takes 9 seconds by hand and 1.5 with an iron axe. It drops sticks, and the eggs in it are lost.

### In the world

- One structure per species in the biomes of that species, placed by vanilla's `random_spread`. That keeps them apart, and `/locate` finds them.
- Small and medium ones about every 40 chunks, those of the Tyrannosaurus and the Spinosaurus about every 64. For comparison, villages are about 34 chunks apart.
- The structure flattens the ground and adds the clues from [TAMING.md](TAMING.md#nests): tracks, eggshells and bones on the way there.
- Not from this: Pteranodons need a cliff, and the Megalodon has no nest.

### The family

- It appears the first time a player comes within 128 blocks: the two parents, and for herds 2 to 5 more of different ages.
- **A list in the world's save data knows every nest and its family** (`SavedData`), not the nest itself. A nest cannot tell whether a missing parent is dead or just not loaded. If it guessed, it would either make a second family or none at all. Whoever dies crosses itself off that list.
- They stay around the nest: `HerdGoal` and `StrollGoal` get a home that they do not leave by more than about 32 blocks. One parent guards while the other hunts. **`GuardNestGoal` exists already:** whoever comes close to a nest of its species is warned with a hiss or a roar, and attacked if he stays. Sneaking does not help there. The Deinosuchus uses it, and any other species can: add the goal to its target goals. It finds the nest by itself, also one a player has built.

### New eggs

- Every 5 minutes a nest with fewer than 3 eggs has a chance of 25% for a new one. That is about 20 minutes per egg, and an hour from empty to full.
- It needs two grown ones of the family that are at home, awake and calm. The parents of the nest are the first choice, in a herd it can be any two. Once there are males and females, one of each. The egg itself has no sex, that is decided when it hatches.
- **The egg is their child.** It remembers both, and takes each color from one of them at random, later the stats too. That happens when it is laid, so it stays the same when a parent dies.
- No [mutations](TAMING.md#breeding-and-mutations) in the wild. Those stay the reward for breeding.
- While nobody is near, the nest does nothing. When it loads again, it catches up on the time that passed, up to 2 hours. That costs nothing and rewards coming back later.
- After a theft the parents are on the hunt and not at home, so there is no new egg until they have calmed down.
- When somebody of the family is missing, the oldest egg hatches at the next chance instead. So losses come back slowly, and a family never grows past its first size.
- When fewer than two grown ones are left, no eggs come any more. After 3 days in the game without a player within 64 blocks, a new family moves in.

### Breaking a nest

- Players can break it, slowly and with the whole family after them. Eggs that are still inside are lost, so take them out first.
- Dinosaurs never break one, and neither does their tree breaking.
- It is struck off the list in the save data. Nothing lays, hatches or moves in there any more, and whoever is left of the family becomes an ordinary wild one: it may leave, and it counts for the [limit](#how-many).
- New nests only come with new terrain. Whoever breaks all of them around his base has to travel for eggs.

## Order

1. **The nest as a block:** done.
2. **The spawner:** done.
3. **Nests in the world,** with family and new eggs.
4. Stealing, the hunt for the thief and hatching, see [TAMING.md](TAMING.md).

[Loot](LOOT.md) and [growing](GROWING.md) are built.

## Checks

- Leave a nest and come back 20 times, with parents far away, dead and asleep: always one family.
- An egg laid by an orange and a grey parent only has colors of those two.
- Break a nest while its family is not loaded, then come back after 3 days: nobody new, and the old ones are ordinary wild ones.
- Two players at one nest, on a server, on Fabric and NeoForge.

## Open questions for the owner

- Can wild eggs be farmed by waiting next to a nest? With the numbers above that is 3 per hour, with angry parents. If it is too easy, make the chance smaller first.
