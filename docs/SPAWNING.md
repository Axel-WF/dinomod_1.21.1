# Spawning

**Status:** the [switch for vanilla mobs](#vanilla-mobs) and the [nest as a block](#the-block) work. The spawner and the nests in the world are planned, nothing of them is built yet.

The Overworld belongs to the dinosaurs. Our own spawner replaces vanilla's, with a list of species per biome like in Cobblemon. Rare nests hold a family and its eggs.

## Decided by the owner

- No vanilla mobs in the Overworld, villagers included. Prehistoric versions of cows, pigs, chickens and so on come later, see [ANIMALS.md](ANIMALS.md#remade-vanilla-animals).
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

The game rule `dinomodVanillaMobs` turns them off, see the [README](../README.md#vanilla-mobs). It is on for now, because nothing of ours spawns yet. **Change its default in `ModGameRules` once all of this is true:**
  - Step 2 below works.
  - String and wool have [a source](LOOT.md#not-from-dinosaurs).
  - There is small prey. Hungry wild Tyrannosaurus, Utahraptor and Spinosaurus live on `Animal`s within 32 blocks (`HuntPreyGoal`), and a Tyrannosaurus eats about 4 the size of a cow per hour. Without any they stay hungry and attack every player they see.

- `VanillaMobs` decides, and the mixins in `mixin/spawning` ask it. Almost all of them stop vanilla before it looks for a place, so what is off costs nothing.
- Our spawner must not use vanilla's lists per biome (`BiomeModifications`), because nobody reads them with the rule off.
- Structures without a dinosaur in them stay empty. Only creatures of the mod get through.
- Trial spawners sleep completely. To use them for our animals, `TrialSpawnerMixin` has to look at what is inside, like `BaseSpawnerMixin` does.

## The spawner

One look every 2 seconds per player, instead of vanilla's look into every chunk in every tick:

1. **Is there room?** Count the dinosaurs around the player with `DinosaurTracker`, which already has the list. No room, nothing more to do.
2. **Pick a place** 48 to 112 blocks away in a loaded chunk, where the player cannot see it: behind him, or behind a hill or trees. After 8 tries it gives up until the next look.
3. **Pick a species** from those that live in this biome, by weight.
4. **Check the ground:** level enough and free for the whole body, not only for the movement box. Deep enough water for swimmers.
5. **Place the group,** one animal per tick, so that a herd never causes a stutter.

It respects `doMobSpawning`, and works the same with the vanilla mobs on or off.

### How many

Each species costs points, and each player has room for 16 on land, 6 in the sea and 6 in the air. Players close to each other share.

| | Points each |
|---|---|
| Tyrannosaurus, Spinosaurus, Megalodon | 3 |
| Triceratops, Ankylosaurus, Stegosaurus, Allosaurus, Argentavis | 2 |
| Parasaurolophus, Utahraptor, Pteranodon, Chimerarachne | 1 |

- Tame ones, families of a nest and [carcasses](../README.md#loot) do not count. Otherwise a big base would empty the land around it.
- The remade small animals get room of their own, or a herd of cows would keep the dinosaurs away.
- **Measure before choosing the final numbers.** A dinosaur costs far more than a cow. Compare the time per tick with 10, 20 and 40 of them, for one and for four players.

### Coming and going

- Vanilla never removes our animals, because they count as animals like cows. Without a rule of our own they would pile up.
- A wild one that comes back into a loaded chunk after more than one day in the game goes away, and new ones take its place.
- It stays for good when it is tame, belongs to a nest, has a name, is knocked out, or was hurt by a player.

### Who lives where

One file per species in `data/dinomod/spawns/`, so that data packs can change it: biomes, weight, group size, points, and whether it needs land, water or a coast.

| Species | Biomes | Group | How common |
|---|---|---|---|
| Parasaurolophus | Plains, forests, swamps | 4 to 8 | Common |
| Triceratops | Plains, savannas, meadows | 3 to 7 | Common |
| Utahraptor | Forests, savannas, badlands | 3 to 5 | Uncommon |
| Ankylosaurus | Savannas, badlands, stony hills | 1 | Uncommon |
| Stegosaurus | Plains, forests, savannas | 2 to 4 | Uncommon |
| Allosaurus | Savannas, forests, badlands | 2 to 3 | Rare |
| Argentavis | Mountains, windswept hills, meadows | 1 to 2 | Rare |
| Pteranodon | Beaches, stony shores, windswept hills | 2 to 5 | Common |
| Chimerarachne | Caves in every biome, only in the dark | 1 | Uncommon |
| Tyrannosaurus | Forests, taigas, plains | 1, seldom 2 | Rare |
| Spinosaurus | Swamps, mangroves, jungles, rivers | 1 | Rare |
| Megalodon | Deep oceans | 1 | Rare |

Deserts, snow and mushroom islands have nobody yet. Without monsters nights are safe, so the Velociraptor (night packs) should be among the next animals. Caves need places in the dark below the surface, so the Chimerarachne cannot use the search for the others.

## Nests

### The three sizes

| | Width | Eggs | For |
|---|---|---|---|
| `nest_small` | 2.7 blocks | 10 pixels high | Utahraptor, Pteranodon, later the Velociraptor |
| `nest_medium` | 4.6 blocks | 15 pixels | Parasaurolophus, Triceratops, Ankylosaurus, Stegosaurus, Allosaurus, later the Carnotaurus |
| `nest_large` | 7 blocks | 22 pixels | Tyrannosaurus, Spinosaurus, later the Giganotosaurus and the Brachiosaurus |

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
- They stay around the nest: `HerdGoal` and `StrollGoal` get a home that they do not leave by more than about 32 blocks. One parent guards while the other hunts.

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
2. **The spawner** with the table above.
3. **Nests in the world,** with family and new eggs.
4. Stealing, the hunt for the thief and hatching, see [TAMING.md](TAMING.md).

[Loot](LOOT.md) and [growing](GROWING.md) are built.

The work is split between two sessions: this one does the nest, the spawner, the family, laying, guarding and the hunt for the thief. The other one does the egg itself: item, block, warmth, hatching and breeding. Both use one record for what is in an egg.

## Checks

- Fly around for 20 minutes: never more than the points allow, and never fewer than half of them where somebody lives.
- Nobody appears in view, in a wall, on a tree or on a slope.
- Time per tick with the vanilla mobs on, off, and with our spawner.
- Leave a nest and come back 20 times, with parents far away, dead and asleep: always one family.
- An egg laid by an orange and a grey parent only has colors of those two.
- Break a nest while its family is not loaded, then come back after 3 days: nobody new, and the old ones are ordinary wild ones.
- Two players at one nest, on a server, on Fabric and NeoForge.

## Open questions for the owner

- Can wild eggs be farmed by waiting next to a nest? With the numbers above that is 3 per hour, with angry parents. If it is too easy, make the chance smaller first.
