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
- In 8 of 10 new squares lives a group of small ones, in 4 of 10 one of tiny ones, in every third one of medium size, and in every eighth one or a few large ones, as long as there is [room](#how-many) around the player. Who it is decide the weights of the biome in its middle. Rare ones stay rare, because there is only one pick. The land next to him comes first.
- It appears as soon as the whole square is loaded. With a view distance of 12 that is further away than dinosaurs can be seen. With less it looks for a hidden place first, and otherwise takes any that is 48 blocks away, because the land was not there a moment before either.
- Not during world generation like cows: that only sees a few chunks at a time, which is too small for a herd of giants.
- On a trip of 2 km nobody was within 128 blocks about 8% of the time.

### More of them

One look every 2 seconds per player, instead of vanilla's look into every chunk in every tick (`DinosaurSpawner`). A look costs about 0.3 ms.

1. **Whose turn is it?** Every second look a group of small ones may come, every fifth one of tiny ones, every fourth one of medium size, and one in 50 a large one (`SpawnRule.Realm`). So who kills a large one waits a while for the next. Once half of their room is taken, all of them come ten times less often.
2. **Is there room?** `Census` counts the wild ones around the player.
3. **Pick a place,** 12 tries. Half of them are up to 16 blocks beyond sight, the other half closer by but hidden. For somebody who is travelling only ahead of him.
4. **Pick a species** that lives in that biome, by weight.
5. **Does it fit?** Natural ground (`dinomod:dinosaurs_appear_on`), no light from torches, room for its movement box, and even ground from head to tail (`SpawnPlaces`). Water close by for those at the shore, and `sea` and `sea_floor` for [the sea](#the-sea). `shallows` is for those that live in rivers and swamps: at least 2 blocks of water at any depth, and nothing but water or a low bank from head to tail. `open` is for giants: natural ground from head to tail that slopes by a few blocks at most, no giant tree, water or building there, nobody else that close, and never closer than 64 blocks to a player. Small trees do not matter, they fall as soon as he is there. The members of such a herd stand 22 to 38 blocks from the first one.
6. **Place the group,** one animal per tick, in shoals six, so that a herd never causes a stutter (`ArrivingGroup`). From the third on, one in four is young, unless the rule says who comes with a [pair](#who-lives-where).

- **Out of sight** means more than 160 blocks away (192 for the Argentavis and the Brachiosaurus, 224 for the Quetzalcoatlus, 96 for the Compsognathus), because the game does not show our dinosaurs any further, or outside of the view, or behind something. Never closer than 48 blocks.
- **Only beyond sight ahead of a traveller.** Where he cannot see them alone would mostly be behind him, and then on a trip of 2 km nobody is around half of the time.
- **Caves have a search of their own,** for as long as the player is somewhere without any daylight. Every second look goes there, with 60 tries instead of 12, because only 2 to 7 of 100 places in a cave fit: 24 to 72 blocks away, up to 24 higher or lower than him, completely dark, a natural floor (`dinomod:cave_dinosaurs_appear_on`), and a block of room on all sides. The other half keeps the land above alive.
- It respects `doMobSpawning`, and works the same with the vanilla mobs on or off.

### How many

**About 20 small ones for 5 of medium size and one large one.** Decided by the owner: small animals everywhere, and a large one is an event. Each size has room of its own around a player (`SpawnRule.Realm`), so the ratio holds by itself, whoever lives in a biome. `world.dinosaurs` in the [config](../README.md#settings) multiplies it.

| `realm` | Room | Groups of a kind | Who |
|---|---|---|---|
| `tiny` | 40 | 3 | Meganeura, Kalligramma, Protoluciola, Anurognathus, Titanomyrma |
| `small` | 120 | 5 | All other [small animals](../README.md#small-animals), Dodo, Compsognathus |
| `medium` | 28 | 3 | Utahraptor, Pachycephalosaurus, Smilodon, Megaloceros, Doedicurus, Parasaurolophus, Ankylosaurus, Pteranodon, Argentavis, Deinosuchus, Pulmonoscorpius |
| `large` | 6 | 1 | Triceratops, Stegosaurus, Allosaurus, Tyrannosaurus, Spinosaurus, Brachiosaurus, Mammoth, Quetzalcoatlus, Megalodon, Mosasaurus |
| `caves` | 6 | any | Chimerarachne, Pulmonoscorpius |

- **Rivers and swamps have room of their own,** half as much for each size (`place` is `shallows`), and [the sea](#the-sea) has numbers of its own. So at a coast nobody takes the place of the others.
- **Tiny ones come closer,** from 24 blocks on instead of 48, because nobody sees them from far away. There are always at least 12 within 48 blocks.
- **Everybody counts as one.** There are no numbers per species: a new one only says in its file which of these it is, and everything else follows.
- **No kind should take more than a third of a size** where at least four live: a shoal or a herd is many at once, so it needs a smaller weight than loners. The share is about the weight times the middle of the group.
- **At most that many groups of a kind** (counted in the smallest size of its group). Otherwise the taiga slowly fills up with whoever lives there almost alone. Caves are the exception: there is rock between them, so one of them somewhere does not mean that anybody ever meets it.
- **Families of a nest count as well.** Those of large ones are the two parents and at most one more.
- Where few species live, like in deserts and snow, there is less of everything.
- The census goes 192 blocks far, more than what is loaded. With 128 herds walked out of it, others took their place, and then they came back.
- There can be a few more for a while: calves come on top of the room for their parents.
- Two players next to each other share most of the room, but together they load more land, so there are up to one and a half times as many.
- Tame ones and [carcasses](../README.md#loot) do not count.
- **Measured** in 11 biomes after 10 minutes, with time only 7 times slower: 59 to 121 small ones, 3 to 29 of medium size, and up to 6 large ones. Before, it was 24 to 77, 3 to 29 and up to 19.
- **There are always small ones near a player,** also at a base. With fewer than 30 within 96 blocks the next group appears 48 to 96 blocks from him, out of sight, also when the room is full. Then as many leave that are more than 128 blocks from everybody and came by themselves (`Census.sendAway`).
- **To see one of each large kind** takes somebody who walks through its land at most 20 minutes in plains, where they are all together (Triceratops 2, Stegosaurus and Tyrannosaurus 5, Quetzalcoatlus 11, Brachiosaurus 20), and 6 in savannas, redwood forests and swamps. The Spinosaurus in a jungle takes longest. `HitTest_walk.java` measures that, `HitTest_ratio.java` counts them by size.

### The sea

**Decided by the owner:** about ten times as much life as before, above all in the upper water, also if it costs the server more. What counts is what somebody sees from a boat or while diving, not how many there are.

| `SeaCrowd` | `realm` and `place` | Room | Counted within | Who |
|---|---|---|---|---|
| `SMALL` | `small`, `sea` | 450 | 72 blocks | Leptolepis, Passaloteuthis, Dactylioceras, Stethacanthus, Anomalocaris, Keichousaurus |
| `FLOOR` | `small`, `sea_floor` | 30 | 72 | Walliserops, Opabinia, Macropoma, Eurypterus |
| `MEDIUM` | `medium`, `sea` | 14 | 192 | Ichthyosaurus, Archelon, Dunkleosteus |
| `LARGE` | `large`, `sea` | 3 | 192 | Megalodon, Mosasaurus, Elasmosaurus |

- **The room is for a player with nothing but sea around him.** At a coast there are as many fewer as there is less sea (`Census.seaAround`), so they are never all in one bay. Beaches count as sea where there is water.
- **All small ones are close to the player and go along with him,** because nobody sees a small fish from more than 48 blocks away. New ones appear ahead of a boat, and those behind it are gone after 10 seconds without a player within 80 blocks.
- **They are fleeting** (`Crowd.isFleeting`): nothing of them is saved, and new ones are there within seconds when somebody comes back. Whoever is fed, tamed, named or hurt by a player stays like everybody else.
- **Many small groups instead of a few big ones.** Up to 12 of a kind.
- **They come to whoever is there.** Every second way of a shoal leads past the closest player within 64 blocks, 2 to 14 blocks beside him, and then on into the open (`ShoalGoal`). Without that they would be spread evenly, and nearly always too far away to be noticed.
- **`depth`** in a rule says how far below the surface it appears and swims around, in blocks from the middle of its body. Where the water is not that deep it stays as deep as it can. Without it all depths are fine. From a boat only the upper 2 blocks count, the water hides everything else.
- **Rings and drops show where a shoal is** (`Ripples`): whoever is right under the surface makes some, and those with `skips()` jump out of the water now and then. A big one that leaps throws up a column of spray, foam and rings where its body goes through the surface (`Splashes`), at most 40 particles.
- **Whoever swims into a cave takes no room,** and is gone after 10 seconds when nobody is within 40 blocks. Shoals and the Megalodon do not pick ways under rock (`SwimRoute`).

Each kind of sea has a character of its own. A species can have several files, and weights add up:

| | Common | Seldom |
|---|---|---|
| Everywhere | Leptolepis in shoals of 15 to 30, Anomalocaris, Stethacanthus | |
| Warm, lukewarm and shallow sea | Dactylioceras in groups of up to 14, Keichousaurus | |
| Cold and frozen sea | Passaloteuthis in shoals of up to 24, Stethacanthus in packs of up to 9 | Dactylioceras |
| Deep sea | Leptolepis in shoals of up to 40, on the ground Macropoma and Opabinia | |
| Coasts | Leptolepis, Keichousaurus | |

**A new one** only needs its file, for example `ichthyosaurus.json`, here without its young:

```json
{
  "species": "dinomod:ichthyosaurus",
  "biomes": ["minecraft:ocean", "minecraft:warm_ocean", "dinomod:shallow_sea"],
  "weight": 8,
  "group": {"min": 4, "max": 8},
  "realm": "medium",
  "place": "sea",
  "depth": {"min": 1.5, "max": 6}
}
```

`HitTest_sealife.java` counts who is there and in sight and what it costs, and `ClientShow_sealife.java` takes pictures at random places.

The room for the next ones is there. What they should get:

| Species | `realm` | Weight | Group | `young` | `depth` | Biomes |
|---|---|---|---|---|---|---|
| Ichthyosaurus, in the mod | `medium` | 8 | 4 to 8 | with 3 of 4 groups, 1 to 2 | 1.5 to 6 | all but the frozen oceans |
| Dunkleosteus, in the mod | `medium` | 5 | 1 to 2 | none, it nests | 4 to 20 | all oceans but the shallow sea |
| Archelon, in the mod | `medium` | 5 | 1 to 2 | none, it nests | 1 to 10 | all but the frozen oceans, `dinomod:shallow_sea`, `minecraft:beach` |
| Elasmosaurus, in the mod | `large` | 3 | 1 to 2 | always 1 | 3 to 18 | all but the frozen oceans |
| Megalodon and Mosasaurus, their pups, in the mod | `medium` | 2 each | 1 | it is one | 1.5 to 8 | all but the frozen oceans and the deep ones, beaches, `dinomod:shallow_sea`, only at the `coast` |
| Mosasaurus, in the mod | `large` | 2 | 1 | its pups, above | 5 to 40 | `#minecraft:is_deep_ocean` |

Together the weights of the medium ones are 22 with the pups, and 20 are enough for somebody to nearly always come. Those of the large ones with the Megalodon (3) are 8 of 8.

**Young ones at sea** (decided by the owner on 27.12.2026, built for all four). Players feed the young of these four by hand, so there have to be some in the wild:

- **Ichthyosaurus and Elasmosaurus** bring them along. `young` in the rule does that already: `{"chance": 0.5, "count": {"min": 1, "max": 2}, "youngest": 0.1, "oldest": 0.4}`. It takes a group of at least two, or `"single": true` for a mother who may come alone with them, and `oldest` has to stay under 0.5.
- **Megalodon and Mosasaurus:** their young live alone at the coast. They have a second file (`megalodon_pup.json`, `mosasaurus_pup.json`):
  1. **`grown`** says how far everybody in the group is grown: `{"min": 0.02, "max": 0.15}`. Then `depth` and the way of the grown ones come from the other rule.
  2. **`"place": "coast"`** is sea with at most 12 blocks of water and land within 24 blocks.
  3. **Room:** they are `medium`, so they never take the place of a grown one. `Census.home` asks whether somebody is less than half grown, and gives him the rule with `grown` if his species has one.
  - One that somebody has fed stays for as long as it trusts him. Once it has forgotten him it leaves like all the others (`Visit.interrupt`, `resume`).
  - `withVisits()` on the `Mammal` brings [the mother back](../README.md#pups-at-the-coast) every 3 to 4 meals. `MotherVisits` looks for a way for her: sea that is deep enough all along, 44 to 80 blocks, and nobody who sees her appear. At the coast near the spawn of seed 335 that works for 39 of 42 places, and without one she does not come. She is a real animal, of which nothing is saved.
- `LostGoal` lets those of the sea drift instead of standing, and `SwimForFoodGoal` brings them to whoever holds their food. Whose grown ones do not mind says `trusting()` on its `Mammal`.
- **Nests:** the Dunkleosteus lays on the sea floor, see [In the sea](#in-the-sea). The Archelon has [nests of its own](#nests-in-the-sand).

### What they cost

- **Where nobody looks, time runs 15 times slower** for calm wild ones (`DinosaurEntity.skipsTick`): further away than the game shows them, 96 blocks for small ones and 160 for most others. They walk, graze and get hungry at that pace, and wake up as soon as somebody comes within 24 blocks of seeing them, or somebody hurts or hunts them.
- Their hit boxes are only worked out now and then as well, see [CODE_GUIDE.md](CODE_GUIDE.md#traps).
- **Measured** in 11 biomes with everybody around one player: 2.7 ms per tick before there were three times as many small ones, and 3.0 with them, then with time only 7 times slower. A biome costs between 1 and 5 ms, mostly for those of medium size and the large ones. A loaded computer makes that three times as much, so only compare runs with the same value for the empty land.
- **The full sea** costs between 3 and 7 ms per tick on a computer that is busy with other things (an empty one takes 0.6 to 1.8 there), and the slowest of 100 ticks takes 10 to 14. The owner's limit is 8 ms with everybody, so 1 to 2 ms are left for the medium and large ones. 700 small ones would have cost about 15. The shallow sea with two groups of 8 Ichthyosaurus and a Megalodon takes 5.6 to 6.6 ms, 0.8 of that without any animals, and 10 to 12 for the slowest of 100. A pair of Elasmosaurus with their calf adds about 0.4 ms, and up to 1 ms while they hunt.

### Small animals

A land in which everything that comes is a giant does not feel real, so there are always some of these around.

| Biomes | Small ones |
|---|---|
| Plains, fern prairie, savannas | Dodo, Aurochs, Lystrosaurus, Ceratogaulus. In the araucaria highlands the Myotragus as well |
| Forests, ginkgo grove | Dodo, Aurochs, Leptictidium, Ailuravus, Nuralagus |
| Jungles, misty valley | Dodo, Leptictidium, Ailuravus, Geiseltaliellus |
| Redwood forest | Dodo, Ailuravus, Myotragus, Nuralagus |
| Taigas, hot springs | Ailuravus, Myotragus, Nuralagus |
| Swamps, mangroves, rivers | Geiseltaliellus, Diplocaulus, Leptolepis. In swamps the Leptictidium, and in the floodplain the Aurochs as well |
| Meadow | Aurochs, Ceratogaulus, Myotragus, Nuralagus |
| Cherry grove, slopes, peaks | Ceratogaulus, Myotragus, Nuralagus. The grove counts as a forest as well |
| Windswept hills, stony shore | Ceratogaulus, Myotragus |
| Snowy plains, ice spikes | Myotragus, Nuralagus |
| Deserts, bone desert, tar pits, badlands, volcanic land | Lystrosaurus, Priosphenodon |
| Beaches | Dodo, Priosphenodon, Leptolepis. On snowy ones Nuralagus, Leptolepis |
| Mushroom islands | Dodo, Nuralagus |
| Oceans, shallow sea | Leptolepis, see [the sea](#the-sea) |

The [critters](../README.md#critters) are all in these lists as well:

| Biomes | On land and in the air | In the water |
|---|---|---|
| Plains, meadow, flower forest | Kalligramma, Titanomyrma. In the meadow Protoluciola | |
| Forests, ginkgo grove | Confuciusornis, Protoluciola, Anurognathus, Titanomyrma. In the dark forest Deinogalerix and Arthropleura | |
| Cherry grove | Confuciusornis, Kalligramma, Protoluciola | |
| Redwood forest | Confuciusornis, Arthropleura, Protoluciola, Anurognathus, Titanomyrma, Deinogalerix | |
| Taigas, grove | Confuciusornis, Deinogalerix, Protoluciola, Anurognathus | |
| Hot springs | Confuciusornis, Deinogalerix, Protoluciola, Anurognathus | Keichousaurus |
| Jungles, misty valley | Beelzebufo, Arthropleura, Meganeura, Titanomyrma | |
| Swamps, floodplain | Beelzebufo, Arthropleura, Meganeura, Protoluciola, Anurognathus. In the floodplain Proganochelys | Cephalaspis, Eurypterus, Keichousaurus |
| Rivers | Meganeura, Anurognathus, Protoluciola | Cephalaspis, Eurypterus, Keichousaurus |
| Savannas, araucaria highlands | Proganochelys, Titanomyrma. In the highlands Confuciusornis | |
| Deserts, bone desert, tar pits | Proganochelys | |
| Badlands | Titanomyrma | |
| Beaches | Proganochelys | Keichousaurus |
| Oceans, shallow sea | | Walliserops, Dactylioceras, Passaloteuthis, Anomalocaris, Stethacanthus. In deep and cold ones Opabinia, in deep ones Macropoma. In the shallow sea Eurypterus and Keichousaurus |

1 in 8 Titanomyrma is a queen (`withFemales` in `Sexes`), in the wild as well as when they are born.

### Coming and going

- Vanilla never removes our animals, because they count as animals like cows. `Visit` does it for those the spawner brought.
- One that comes back into a loaded chunk after more than one day in the game goes away, and new ones take its place. The same after 5 minutes without a player within 192 blocks.
- It stays for good when it is tame, has a name, or was hurt by a player, and as long as it is knocked out. Those from spawn eggs, commands and eggs always stay.

### Who lives where

One file per species in `data/dinomod/spawns/` (`SpawnRule`), so that data packs can change it. The Pulmonoscorpius has two, because it lives in deserts and in caves. The census counts each one where it is: without any daylight it takes room in the caves (`Census.home`). A weight of 0 turns a species off. It only counts among those of the same [size](#how-many). In a biome where the weights of a size together are less than 20, or 8 for the large ones, the rest is the chance that nobody comes, so rare ones stay rare there.

| Species | Biomes | Group | Weight |
|---|---|---|---|
| Parasaurolophus | Plains, forests, swamps, taigas | 4 to 8 | 10 |
| Triceratops | Plains, savannas, meadows | 2 to 3 | 10 |
| Pteranodon | Beaches, stony shores, windswept hills | 2 to 5 | 10 |
| Utahraptor | Forests, savannas, badlands, jungles, taigas | 3 to 5 | 5 |
| Compsognathus | Forests, jungles, redwood forests | 6 to 10 | 8 |
| Dodo ([small](#small-animals)) | See [the table of the small ones](#small-animals), for all of these | 5 to 9 | 8 |
| Leptolepis | | 6 to 12 in rivers and swamps, 15 to 30 [in the sea](#the-sea) | 3 |
| Priosphenodon | | 4 to 7 | 8 |
| Diplocaulus | In the water | 3 to 6 | 6 |
| Lystrosaurus | | 5 to 8 | 7 |
| Myotragus | | 5 to 9 | 5 |
| Leptictidium, Geiseltaliellus | | 4 to 7 | 7 |
| Ailuravus | | 3 to 6 | 7 |
| Aurochs | | 5 to 9 with one bull, from 6 on sometimes two | 6 |
| Ceratogaulus, Nuralagus | | 3 to 6 | 6 |
| Smilodon | Snowy plains, taigas, ice spikes, groves, slopes, peaks, windswept hills | 1 or 2, and a cub with every third pair | 6 |
| Mammoth | Snowy plains, taigas, ice spikes, groves | 2 to 3, and 1 or 2 calves with every third herd | 6 |
| Megaloceros | Snowy plains, all taigas and forests, redwood forests as well (as tags, so those of other mods as well) | 3 to 6 with one stag, from 5 on sometimes two, and 1 or 2 calves with every second herd | 6 |
| Pachycephalosaurus | Forests, windswept hills, meadows, araucaria highlands | 3 to 5 | 6 |
| Doedicurus | Plains, savannas, light forests, windswept hills, wooded badlands | 1 or 2, and a young one with 6 of 10 pairs | 7 |
| Stegosaurus | Plains, forests, savannas, redwood forests | 2 to 3 | 5 |
| Ankylosaurus | Savannas, badlands, windswept hills, stony shores | 1 | 5 |
| Pulmonoscorpius | Deserts, badlands | 1 | 8 |
| Chimerarachne | Caves in every biome, only in the dark | 1 | 5 |
| Allosaurus | Savannas, forests, jungles, badlands, redwood forests | 2 to 3 | 3 |
| Argentavis | Mountains, meadows, windswept hills | 1 to 2 | 3 |
| Quetzalcoatlus | Plains, savannas, swamps, beaches, rivers, only in open land | 1 to 2 | 2 |
| Spinosaurus | Swamps, mangroves, jungles, rivers | 1 | 3 |
| Elasmosaurus | All oceans but the frozen ones, shallow sea | 1 to 2, always with a calf | 3 |
| Dunkleosteus | All oceans but the frozen ones | 1 to 2 | 5 |
| Ichthyosaurus | All oceans but the frozen ones, shallow sea | 4 to 8, and 1 or 2 young ones with 3 of 4 groups | 8 |
| Archelon | All oceans but the frozen ones, shallow sea, the water at beaches | 1 to 2 | 5 |
| Megalodon | Deep oceans, shallow sea | 1 | 3 |
| Mosasaurus | Deep oceans | 1 | 2 |
| Megalodon and Mosasaurus, a pup | Coasts of all seas but the frozen ones | 1, at most 15 % grown | 2 each |
| Deinosuchus | Swamps, mangroves, rivers, in the water | 1 | 2 |
| Tyrannosaurus | Forests, taigas, plains | 1, seldom 2 | 2, and 4 in redwood forests (a second file, weights add up) |
| Brachiosaurus | Plains, savannas | 2 to 3, and a young one with every third herd | 1 |
| Pulmonoscorpius | Caves in every biome, only in the dark | 1 | 1 |

- **The Brachiosaurus is rare on purpose,** even among the large ones.
- Small groups are more likely than big ones. With `"even": true` in the group every size is as likely as the others.
- **Pairs with young ones:** `young` in a rule says with which `chance` a group of at least two has some, how many (`count`), and between which shares they are grown (`youngest`, `oldest`). They come on top of the group. Then nobody else in it is young, and the first two are male and female. For mammals, `oldest` has to stay under 0.5, or nobody can feed them.
- **Herds with one male:** `males` says how many of the grown ones are male (`count`), and with which `chance` groups of at least `crowd` have one more. All others are female.
- **The redwood forests (old growth taigas in vanilla's world types) are the most prehistoric place,** so they have as many species as a forest. The snowy taiga belongs to the animals of the ice age and the Tyrannosaurus.
- **Jungles belong to the small ones.** The Compsognathus, the Utahraptor and four [small animals](#small-animals) live between the trees. There is room for large ones: 10 to 15 of 100 places fit an Allosaurus or a Spinosaurus, but only 2 are next to water as well. So the Allosaurus lives there too, and for whoever needs a shore the spawner tries 40 places in a square of land instead of 12.
- Who lives in the new biomes of our land is in [WORLD.md](WORLD.md#new). `HitTest_biomes.java` measures for every biome how often each species finds a place there.
- To try it: `/dinomod wildlife` counts them. `HitTest_forest.java` measures how far they walk in forests. `HitTest_spawner.java` visits 13 biomes, `HitTest_caves.java` three caves, `HitTest_visit.java` tests the limits and the leaving, and `HitTest_trip.java` the trip and the cost. All but the one for the limits need `DINO_LEVEL=normal`.

On mushroom islands there are only small ones. In deserts the only big ones are [buried](../README.md#scorpions) by day. Without monsters nights are safe, so the Velociraptor (night packs) should be among the next animals.

## Nests

### The three sizes

| | Width | Eggs | For |
|---|---|---|---|
| `nest_small` | 2.7 blocks | 10 pixels high | Utahraptor, Pachycephalosaurus, Pteranodon, Chimerarachne, Pulmonoscorpius, Compsognathus, Dodo, Geiseltaliellus, Priosphenodon, Diplocaulus, Confuciusornis, Beelzebufo, Proganochelys, later the Velociraptor |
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
- It needs level ground under all of its parts (`fits`), and no water there, or for one in the sea nothing but water. `build` puts it down without asking.
- **Sneak and right-click with both hands empty** takes the egg you look at. Into a large one you have to climb for that, it is too wide to reach the eggs from outside.
- **Right-click with an egg** puts it into the closest free spot, if it has the size of the nest. Eggs keep their care in there and do not get older.
- The first egg or `setSpecies` decides whose nest it is. Only then old eggshells lie around it, and bones at those of meat eaters.
- Breaking one takes 9 seconds by hand and 1.5 with an iron axe. It drops sticks, and the eggs in it are lost.

### In the sea

- Two more blocks of the medium size, `nest_sea` with rocks and kelp and `nest_reef` with corals (`NestLook`). They are always full of water, and take only eggs that belong there. `NestScenery.underWater` says which one a biome gets: corals in the warm and the lukewarm ocean and the shallow sea, rocks everywhere else.
- `NestPiece` builds rocks, kelp and seagrass or lumps of coral around it, and sea pickles, because it is dark down there.
- The parents appear in the water above it (`WildNest.hover`). The guard circles 4 blocks above the ground (`CircleNestGoal`), the other one stays within the same 32 blocks as on land (`Nesting.mayGoTo`).

### In the world

Built. Each species has a file in `data/dinomod/worldgen/structure` (`NestStructure`), all written by `world/nests.py` in the tools folder. A new species is one line there.

- **All nests share one grid** of 32 x 32 chunks (`structure_set/nests`), with at most one nest per cell. In our land about half of the cells have one, and the next one is about 450 blocks away, never closer than 200. Those in caves have a grid of their own.
- The weights decide who gets a cell. In biomes where nobody else nests that does not make a species rare, so some also have a `chance`.
- Not near villages, and giant trees, volcanoes, pools and skeletons keep away (`Landmark.isNear`).

| Spot | Where | Species |
|---|---|---|
| `open` | Flat and dry, with worn ground around it | Triceratops, Parasaurolophus, Stegosaurus, Brachiosaurus, Tyrannosaurus, Quetzalcoatlus, Dodo |
| `hidden` | Behind a hollow trunk and bushes | Utahraptor, Compsognathus, Geiseltaliellus, Confuciusornis |
| `rocks` | Next to boulders. In hot springs next to a warm pool, in the bone desert between the ribs of a giant | Ankylosaurus, Pachycephalosaurus, Allosaurus, Pulmonoscorpius, Priosphenodon, Proganochelys, Stegosaurus in hot springs |
| `waterside` | On the bank of a river or a swamp, at most 3 blocks above the water, with sugar cane and driftwood | Spinosaurus, Deinosuchus, Diplocaulus, Beelzebufo |
| `high` | The highest place around, at least 40 blocks above the sea, with big branches | Argentavis |
| `cliff` | At an edge of at least 10 blocks | Pteranodon |
| `seabed` | On the bottom of the sea, at least 6 blocks deep, see [below](#in-the-sea) | Dunkleosteus |
| `cave` | On a dry floor in the dark, with webs | Chimerarachne, seldom the Pulmonoscorpius |

| Biomes | Nests |
|---|---|
| Plains, fern prairie | Triceratops, Parasaurolophus, Stegosaurus, Brachiosaurus, Tyrannosaurus, Quetzalcoatlus, Dodo |
| Forests, ginkgo grove | Parasaurolophus, Pachycephalosaurus, Stegosaurus, Utahraptor, Compsognathus, Allosaurus, Tyrannosaurus, Dodo, Confuciusornis |
| Redwood forest | The same without the Compsognathus and the Pachycephalosaurus, and the Tyrannosaurus is common |
| Taiga | Parasaurolophus, Utahraptor, Tyrannosaurus, Confuciusornis |
| Snowy taiga, grove, snowy plains, ice spikes | None. Most who live in the snow are mammals, and the Tyrannosaurus does not nest there. One from the biome next to it may stand at the edge |
| Savannas | Triceratops, Stegosaurus, Ankylosaurus, Allosaurus, Utahraptor, Brachiosaurus, Quetzalcoatlus, Dodo, Proganochelys |
| Araucaria highlands | Argentavis, Pachycephalosaurus, Stegosaurus, Allosaurus, Confuciusornis |
| Jungles | Utahraptor, Compsognathus, Dodo, Geiseltaliellus, Spinosaurus at rivers |
| Beaches | Dodo, Proganochelys |
| Misty valley | Pteranodon, Utahraptor |
| Swamps, floodplain | Spinosaurus, Deinosuchus, Parasaurolophus, Quetzalcoatlus, Geiseltaliellus, Diplocaulus, Beelzebufo |
| Rivers | Spinosaurus, Deinosuchus and Diplocaulus, on the bank of any other biome |
| Stony shore | Pteranodon |
| Windswept hills, volcanic land | Argentavis, Pteranodon, Ankylosaurus, the Pachycephalosaurus in the hills and the Priosphenodon in volcanic land |
| Meadow, cherry grove, peaks | Argentavis, and the Triceratops in the meadow |
| Hot springs | Ankylosaurus, Stegosaurus |
| Tar pits, badlands, bone desert | Allosaurus. Utahraptor in the tar pits, Ankylosaurus and Pulmonoscorpius in the badlands, Priosphenodon in the badlands and the bone desert |
| Desert | Pulmonoscorpius, Priosphenodon |
| All oceans but the frozen ones, shallow sea | Dunkleosteus |
| Snow lands, mushroom fields, frozen oceans | None. The snow is kept for mammals, and later the Yutyrannus |

- **How a spot is found** (`NestSpot`, `NestLand`): it searches up to 72 blocks around the point of the grid, before that land exists. Never ask vanilla for the height of a place in a loop: `getBaseHeight` copies the whole formula of the terrain each time, which takes 0.1 seconds in our land. `NestLand` asks the formula itself. Only the last question goes to vanilla: the exact height, and whether there is water, because some land below the sea is dry.
- **What is around it** (`NestPiece`) is built chunk by chunk, so every random number has to come from the place of the nest. The colors of the ground come from the ground that is there.
- **To see one:** `/dinomod nest find <species>` gives its place to click on. `/locate` only knows the chunk where the search began, up to 100 blocks away.
- `HitTest_nest_places.java` counts all nests of 30 x 30 km and checks some of each kind, `ClientShow_wild_nests.java` makes pictures. Test servers need `DINO_STRUCTURES=true`.

### The family

Built (`WildNest`, `WildNests`, and `Nesting` for each dinosaur).

- It appears as soon as the nest is loaded, further away than anybody can see: the two parents, and for herds a few more of different ages. The eggs are theirs. Nobody comes with `doMobSpawning` off or `world.dinosaurs` at 0.
- **A list in the world's save data knows every nest and its family,** not the nest itself. A nest cannot tell whether a missing parent is dead or just not loaded. If it guessed, it would either make a second family or none at all. Whoever dies, gets tamed or disappears is crossed off that list, and so is anybody who has not been seen for a day while the nest was loaded.
- They stay within 32 blocks of the nest, and walk or fly home when they got further away (`HomeGoal`, `HerdGoal`, `SoarGoal`).
- **One parent guards** within 12 blocks and does not hunt, while the other one looks for food. After 5 minutes they change places, if both are at home.
- **Whoever comes closer than 14 blocks gets a roar** and has 4 seconds to leave. Closer than 4 blocks they attack right after it (`GuardNestGoal`). Sneaking helps on the way there.
- **Whoever takes an egg or breaks the nest is attacked at once** by both parents, if they are within 64 blocks. From the Compsognathus the whole swarm comes, and the family of a Dodo only comes to stare (`NestDefence`). The long hunt for the thief is not built yet, see [TAMING.md](TAMING.md#the-hunt-for-the-thief).
- They count for the [limit](#how-many) like everybody else, so there are fewer others of their size around a nest.

### New eggs

- Every 5 minutes a nest with fewer than 3 eggs has a chance of 25% for a new one. That is about 20 minutes per egg, and an hour from empty to full.
- Both parents have to be at home, awake and calm. When one dies, a grown one of the family takes its place.
- **The egg is their child.** Each color comes from one of them at random, and so do the points of each [stat](STATS.md).
- No [mutations](TAMING.md#breeding-and-mutations) in the wild. Those stay the reward for breeding.
- While nobody is near, the nest does nothing. When it loads again, it catches up on the time that passed, up to 2 hours. That costs nothing and rewards coming back later.
- When somebody of the family is missing, the oldest egg hatches instead. So losses come back slowly, and a family never grows past its first size.
- With fewer than two grown ones left there are no eggs. After 3 days in the game without a player within 64 blocks, a new family moves in.

### Breaking a nest

- Players can break it, slowly and with the whole family after them. Eggs that are still inside are lost, so take them out first.
- Dinosaurs never break one, and neither does their tree breaking.
- It is struck off the list in the save data. Nothing lays, hatches or moves in there any more, and whoever is left of the family becomes an ordinary wild one: it may leave, like those from the spawner.
- New nests only come with new terrain. Whoever breaks all of them around his base has to travel for eggs.

### Nests in the sand

Built (`BeachNights`), for the Archelon. What the player sees is in the [README](../README.md#a-night-on-the-beach). They are not made with the land, because they have to come again and again, and because she is only there for two minutes.

- **The world is divided into squares of 96 blocks.** Whether somebody comes there in a night (4 of 10), when (between half a minute and 4 minutes after dusk) and where follows from the seed, the square and the night. So it is the same with and without a player.
- **With a player within 80 blocks of the nest she really comes** (`NestAshoreGoal`): the closest wild female in the sea there, or a new one that nobody sees appear.
- **Without one, the nest and the track are put there later,** in the morning or whenever somebody comes, as old as they should be by then, and never in sight. That goes back two nights. Whoever sleeps through the night finds it when he wakes up.
- Afterwards nobody comes to that square for three nights.
- **The way** (`BeachRoute`): 7 to 20 blocks of beach without a step higher than one block, deep sea in front of it, and nothing but nature around the nest. If a square has none, nothing happens there that night.
- **The nest** is a `NestBlockEntity` of its own kind (`TurtleNestBlock`), 2 x 2 blocks. It has no family, nobody lays in it a second time, and it is gone after the second night, when the young ones have hatched. When nobody is within 64 blocks they do not appear at all.
- **Tracks** (`TurtleTrackBlock`) have no hit box and drop nothing. `BeachNights` knows where they are, and the wind goes over them every 5 seconds, only where the land is loaded.
- **Cost:** too little to measure. The look at the beaches takes 0.08 ms every 5 seconds.
- `HitTest_beach_night.java` tests all of that on a beach on flat land.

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
