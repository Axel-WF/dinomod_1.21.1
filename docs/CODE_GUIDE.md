# Getting a dinosaur into the game

The step after [MODEL_GUIDE.md](MODEL_GUIDE.md): model, skin, animations and saddle are approved. The [README](../README.md) explains what every system does. This is about how to add a species, and what goes wrong.

## An animal is finished when

**It is plugged into every system of the mod, completely, end to end.** Go through every line. Leaving a system out, like work or a saddle, is the owner's decision, never something for later. For what it does that others can as well, look into [the shared systems](#shared-systems-who-uses-what) first.

Copy the species that is closest: `TyrannosaurusEntity` for a hunter on its own, `UtahraptorEntity` for a pack, `TriceratopsEntity` for a plant eater that fights, `AllosaurusEntity` for a pack without the pounce, `AnkylosaurusEntity` for a loner that warns first and fights with its tail, `ParasaurolophusEntity` for one that runs away, `SpinosaurusEntity` for a swimmer, `PteranodonEntity` for a flyer, `ArgentavisEntity` for a flyer that hunts from above, `MegalodonEntity` for the sea, `MosasaurusEntity` for one there that strikes from below and seizes its prey, `IchthyosaurusEntity` for a group there that flees and leaps, `ArchelonEntity` for a slow one that breathes air and comes ashore for her eggs, `ElasmosaurusEntity` for a giant there with a long neck that guards its young, `DunkleosteusEntity` for a fish with a nest on the bottom of the sea, `ChimerarachneEntity` for many legs, no neck, and shooting, `PulmonoscorpiusEntity` for one that hides, holds its prey or stings, `CompsognathusEntity` for a tiny one that nobody rides, `SmilodonEntity` for an ambusher, `BrachiosaurusEntity` for a giant with blows instead of bites and stations on its saddle, `MammothEntity` for a mammal that grazes, a herd that shields its young, a trunk, two riders, wool or wood, `MegalocerosEntity` for a shy herd, and for males and females that look different, `PachycephalosaurusEntity` for a hot-headed one with two sexes that lays eggs, `DeinosuchusEntity` for one that lurks in the water, drags its prey in, or guards a nest. `QuetzalcoatlusEntity` for a flyer with several seats, a net, a beak that swallows and throws, and two sexes.

| Done | Connected in | Example |
|---|---|---|
| Registered as a dinosaur | `entity/<Species>Entity.java` with `SPECIES`, `ModEntityTypes` (type, attributes, `dinosaurs()`), `DinoModClient` (renderer) | all |
| Spawn egg in the creative tab | `ModItems` with `arch$tab`, `models/item/<species>_spawn_egg.json`. The egg of an egg layer gets into the tab by itself | all |
| Language | `lang/en_us.json`: animal, spawn egg, saddle, trophy | all |
| Colors | `_regions.png` and the palette in `SPECIES`. Colors that only go together: `ColorPalette.oneOf`, or a wild one mixes them | Compsognathus, Mammoth |
| Wounds | `textures/entity/<species>_wounds.png`, or the game stops while loading | all |
| Hit regions | the regions in `DinosaurSpecies.load` | Triceratops |
| Torpor | the maximum in `load`, and the animations `fall`, `sleep`, `wake`, `stir`, `groggy` | all |
| Attacks | `Attacks`, see [below](#attacks) | Triceratops, Utahraptor |
| Eggs and incubating | `EggTraits` in `load`, with one of three sizes and `underWater()` for those of a fish, or a `Gestation` if it lays none. Color region 2 is the belly and 3 the pattern, because the egg shows them | Triceratops |
| Growing | growth minutes and the shape of its babies in `load`, see [BABY_GUIDE.md](BABY_GUIDE.md) | Utahraptor |
| Skeleton for the museum stand | `<species>_skeleton` model and texture, see [MODEL_GUIDE.md](MODEL_GUIDE.md#skeleton) | all |
| Fossil | its icon `textures/item/fossil_<species>.png`, and one word in `LANDS` of `world/dig_sites.py` in the tools folder. Run that once the skeleton is there | all |
| Males and females | `Sexes.of(male, female)` as the last argument of `load`: scale, sizes of bones, what one of them does not have. Health and damage follow the scale. Colors of their own: `.hers(region, ...)` behind the palette, or `.his` if it lists those of females | Triceratops, Tyrannosaurus |
| Young, breeding and mutations | `EggTraits` if it lays eggs. A mammal ends its `Mammal` with `new Gestation(minutes, twins)`: 30 minutes for a small one, 45 for a medium one, 60 for a giant. Others without eggs could pass the `Gestation` to `load` instead of the eggs. Breeding, birth, colors, the inventory and the command then work by themselves | Utahraptor, Mammoth, Mosasaurus |
| Taming: egg layer | 0 meals in `load`, so it only comes from eggs | Compsognathus |
| Taming: mammal | a `Mammal` instead of eggs and meals, `LostGoal`, social, `HurtByTargetGoal` and `JoinPackGoal`, so the grown ones defend their young. [Fed by hand](PROGRESSION.md#hand-feeding) | Smilodon |
| Food: what it eats | item tags `<species>_favorites` and `<species>_foods`, `ScavengeGoal` twice (once for staying). Plant eaters `GrazeGoal` twice, hunters `HuntPreyGoal` | Triceratops, Smilodon |
| Food: who eats it | its loot drops the mod's meat, which the meat eaters' tags take. `dinomod:easy_prey` if even a Compsognathus dares | all |
| Fear and rivals | `Attacks.BITES` makes plant eaters run from it. `AlarmGoal` and `FleeGoal` for the shy, `RivalGoal` with `<species>_rivals`, in the sea the `DuelGoal`, `quietness()` for who treads softly | Parasaurolophus, Deinosuchus |
| Water and terrain | `swim`, `swim_idle` and the swimming numbers, `Dive` and the tag `can_breathe_under_water` for divers, `LeaveWaterGoal`; for the big ones `TreeBreaker`, `tramples()`, `bellyHeight()` | Spinosaurus, Brachiosaurus |
| Flying | `Flight` in `load` | Pteranodon, Argentavis, Quetzalcoatlus |
| Sounds | `DinosaurSounds` in `load` | Compsognathus |
| Spawner | `data/dinomod/spawns/<species>.json`: biomes, weight, group, young, `place`, and `realm`, which is its size and decides how many there are. In the sea `"place": "sea"` and a `depth`, see [SPAWNING.md](SPAWNING.md#the-sea). One more file if it also lives in caves, see [SPAWNING.md](SPAWNING.md#who-lives-where). Rivers and swamps need `"place": "shallows"`. **No animal ever uses vanilla's spawning:** no spawn placement, no biome spawns | Tyrannosaurus, Deinosuchus |
| Biomes of `dinomod:land` | the spawn rule and the nests name the mod's own biomes, or tags that have them | Tyrannosaurus |
| Wild nests and families | egg layers: one line in `NESTS` of `world/nests.py` in the tools folder, which writes the structure, its biome tag and its weight. Parents, new eggs and `GuardNestGoal` come by themselves. Those that bury their eggs in beaches say `inSand()` on their `EggTraits` instead, see [nests in the sand](SPAWNING.md#nests-in-the-sand). A fish takes the spot `seabed` and the `CircleNestGoal` | Utahraptor, Archelon |
| Herd | social if it lives in packs. Herd points come from the egg size or the `Mammal`, and the party screen and herd station take it by themselves. Goals `FollowGoal`, `HerdGoal`, `StrollGoal`, `SitWhenOrderedToGoal` | Compsognathus, Smilodon |
| Work | `withJob(...)` behind `DinosaurSpecies.load`, and a `WorkGoal`, see [work antennas](PROGRESSION.md#how-to-build-it). Work of a new kind is a `Chore` | Parasaurolophus, Mammoth |
| Inventory | there by itself, `withPockets(...)` behind `DinosaurSpecies.load` for fewer slots without a saddle | Compsognathus |
| Levels and stats | there by itself. `DinosaurSpecies.stats()` leaves out what it does not use: no attack without `Attacks`, no stamina without seats, no work without a job, no carrying without an inventory | all |
| Saddle and seats | `<species>_saddle` model and texture, the item in `ModItems` with its model, recipe **and** advancement (or the recipe book never shows it), seats and bite area in `Mount`, `pounce()` for the key G | Triceratops, Mammoth |
| Stations | `saddleStations()` | Brachiosaurus |
| Loot and trophy | `loot_table/entities/<species>.json` and the trophy, see [LOOT.md](LOOT.md#a-new-species). Carcass and remains come by themselves | Triceratops |
| Compendium | its page is there by itself. Three texts in `lang/en_us.json`, and its trophy in one of the tags `dinomod:trophies/...`, see [COMPENDIUM.md](COMPENDIUM.md#the-book-as-it-is-built) | all |
| Config | the factors work by themselves. Damage of a special move is multiplied with `might().damage()`, see [Traps](#traps) | `Pouncing`, `Charging` |
| Commands | `/dinomod egg`, `skull`, `nest`, `tame`, `growth`, `animate` and `wildlife` take it from `dinosaurs()`, its actions and its spawn rule. Try each | all |
| Tests | `HitTest_<species>.java`. The rest runs [at the end](#testing) | Compsognathus |
| Docs | README, `ANIMALS.md` "(in the mod)", `SPAWNING.md`, `TAMING.md`, `LOOT.md`, `BABY_GUIDE.md`, `KNOWN_ISSUES.md`, and `blockbench/<species>.bbmodel` | all |

## The next remade animal

For small ones that replace one of vanilla's or only give a land some life. They are dinosaurs like all others, so the checklist above is theirs as well.

**Without abilities of its own it is only data,** like the Aurochs and ten more:

1. Model, textures, wounds and animations at the usual places.
2. One entry in `SimpleAnimals`, with a line in `ALL`. `SimpleAnimal.Builder` says what it takes. `SimpleAnimalEntity`, the entity type, the renderer and the spawn egg then come by themselves.
3. One line in `world/simple_animals.py` in the tools folder. It writes the loot table, the spawn rule, the food tags, the name and the model of the spawn egg, and checks that all bones and animations are there.
4. One that lays eggs gets a line in `world/nests.py`, one with a saddle the item with its recipe.

What it does depends on its data. With `fights` it hits back, otherwise it runs, and with `shelters` it rolls up. With `carries` somebody can ride it. With `dives` it lives in the water, and an `aquatic` one in shoals, close to the ground with `staysDeep`. With `crawls` it walks on the ground of the water. `flits` lets it fly, `marches` walk in lines, `glows` shine by night, and `inks` leave a cloud behind. **An insect says `tiny` instead of `life`,** and gets [the answers for all of them](../README.md#critters). An animation `roost` makes it sleep at night, `sunbathe` lie in the sun, and `leap` lets the young play. `gives` takes `Harvest.ofFemales` for milk and `Harvest.ofWool` for shears.

**With a character of its own** it gets a class. `DodoEntity` is the example:

- **Peaceful:** `Attacks.NONE`, `Mount.none` and no saddle files. Then it never attacks, nobody rides it, and its inventory has no slot for a saddle.
- **Hands instead of torpor:** `handTaming()` with `atAnyAge`, and 0 meals in `load`.
- **One line each** in `registerGoals`: `CuriousGoal`, `GawkGoal`, `StumbleGoal`, `NightRestGoal`, `SitDownGoal`, `PeckGoal`, `ComeForFoodGoal`, and `CirclingPanicGoal` instead of the `FleeGoal`. The comment of each says which animation it needs. Those come after what is more important: a hunter before a walk, sleeping before a hunter.
- **Food eggs:** `foodEggs()` with an item. `FoodEggItem` makes it one that can be thrown. **Nest:** `nestDefence()`.

For both:

- **Spawner:** `"realm": "small"`, see [SPAWNING.md](SPAWNING.md#small-animals).
- **The old animal goes:** one more entry in `ReplacedAnimals`, and vanilla code that makes one without asking the biome needs a mixin like `ZombieMixin`.
- **Loot:** vanilla's items where they fit, so all recipes and the meat eaters know them. Meat of its own goes next to that of the old animal in all `<species>_foods` and `minecraft:meat`, and whatever takes a product of the old one gets a second recipe, with its advancement.

## Shared systems: who uses what

One system, one file, one test. The class of an animal only says what it uses, with its own numbers. **No shared class asks which species it is.** If something is missing, extend the system. Its test shows [at the end](#testing) that the others did not change.

| System | What it does | Numbers | Who |
|---|---|---|---|
| `Pouncing` | Leaping at prey | `Pounce` in `load` | Utahraptor, Chimerarachne, Compsognathus, Smilodon |
| `Holding` | Holding prey after a leap or with `SEIZE`, with strikes at fixed ticks | `hold()` | Utahraptor, Pulmonoscorpius, Smilodon |
| `Stinging`, `Venom` | A needle: torpor for dinosaurs, effects for everybody else | `sting()` | Pulmonoscorpius |
| `Hiding` | Staying hidden until prey is close: in the ground with the `BurrowGoal`, sneaking up on it with the `StalkGoal`, or in the water with the `AmbushGoal` | `hide()`, with a `Burrow`, a `Stalk` or a `Lurk` | Pulmonoscorpius; Smilodon; Deinosuchus |
| `Noticing` | How close somebody who treads softly has to come until a wild one notices him. All goals that look for players, prey or danger ask it | `quietness()` | Smilodon, Deinosuchus |
| `HandFeeding`, `LostGoal` | Winning over the wild young of mammals, and how those behave without their parents. With `atAnyAge` it works for grown ones too | `Mammal` in `load`, with `trusting()` if its grown ones only watch, or `handTaming()` | Smilodon, Mammoth, Megaloceros, Doedicurus, Ichthyosaurus, Elasmosaurus; Dodo and all `SimpleAnimals` |
| `SwimForFoodGoal` | The same under water: comes to the hand that holds its food and waits in front of it. With the animations `take_food` and `shy` it takes the food itself, and shies away from strangers | none | Ichthyosaurus, Elasmosaurus |
| `MotherVisits`, `SearchYoungGoal` | The mother of a young one that lives alone comes back every few meals, looks for whoever is with it, and leaves again | `withVisits()` on the `Mammal`, a spawn rule with `grown`, the goal before the one for hunting. Animation `search`, or `roar` | Megalodon, Mosasaurus |
| `GuardYoungGoal` | A mother in the water comes between her young and whoever gets near it, and holds that place, warns, roars, and then goes for him if he stays. Says itself when that is over, so it has to come before the hunting goal | how close to the young one he may come before she warns, and before she attacks | Elasmosaurus |
| `LeapTogetherGoal` | A group shoots out of the water one after another. The first one of its `Shoal` picks the way, past whoever can see it. How high a rider gets is `leap` in `Dive`, and `BREACH` plays by the share of the flight, so its highest point is always in the middle | none | Ichthyosaurus, Elasmosaurus |
| `Sexes`, `Dimorphism` | How males and females look, how strong they are and how they attack. `Dimorphism` is asked by growing, stamina, attacks, charging and hit boxes, so nobody else has to know about it | last argument of `load`, a `Look` for each. Ask `DinosaurEntity.strength()` and not `growth().strength()` for how strong one is | nearly everybody |
| `Shedding` | Losing something and growing it back | `Shed` in a `Look` of `Sexes` | Megaloceros stag |
| `Overlay` | A picture over the skin under a condition | in `DinoModClient` | Megaloceros: spots, velvet; Archelon: barnacles |
| `RearguardGoal`, `DefendYoungGoal` | For a herd that runs: one covers it, and some fight for the young | when he is brave, how close is too close | Megaloceros |
| `SparGoal`, `PlayGoal` | Two measure their strength; the young jump or roll over | `SparGoal`: who is ready, and how far beside their line they stand, 0 when their heads meet, more for antlers. `PlayGoal`: which action | Megaloceros, Pachycephalosaurus; only the young: Doedicurus, Ichthyosaurus, Archelon, Elasmosaurus |
| `PackHunt`, `ShieldYoungGoal` | Who of a herd attacks, and who stands around the young. The goal comes right before the one that attacks | how many attack, how far apart they stand | Mammoth, Brachiosaurus. `PackHunt` also for all packs |
| `Victims` | Who a leap, a grab or a sting gets, and who is never one | none | everybody with one of those |
| `Harvesting` | Something from a tame one, for a tool, with a pause, shorter for those that are well fed if it `needsFood` | `harvest()` | Pulmonoscorpius, Mammoth, Aurochs, Myotragus |
| `Work`, `WorkGoal` | A job at the work antenna. What it does there is one `Chore` each: `DigChore`, `CollectChore`, `FellChore`, `MineChore` | `withJob(...)`, and a `Haul` for what it carries in sight | Parasaurolophus; Compsognathus; Mammoth; Doedicurus |
| `TreeBreaker` | What belongs to a tree, and breaking it, with the logs for the inventory if it `gathersWood` | `breaksTrees`, `gathersWood()`, `tramples()` for those that walk small ones down all the time | everybody big; Mammoth; Brachiosaurus |
| `Riding` | Who sits where, who may get on, and who steers | list of seats in `Mount` | everybody; two on the Mammoth, three on the Quetzalcoatlus, each on a bone of its own (`seatBones`), four on the Brachiosaurus |
| `Collecting` | Finding things that lie around, claiming and picking them up. For the antenna and for the herd (`CollectGoal`) | reach of its mouth | Compsognathus |
| `Stealing` | Food out of a player's inventory with a leap, and what is in its mouth | `steal()` | Compsognathus |
| `Perching` | Sitting on the shoulder of its owner | `perch()` | Compsognathus |
| `AlarmGoal` | Noticing danger: a wild one calls its herd, a tame one warns its owner, from the ground, with a rider or from a shoulder | when it is awake, and a `Shyness` if it also runs from players | Parasaurolophus, Compsognathus, Megaloceros, Ichthyosaurus |
| `Pockets` | The inventory, with fewer slots without a saddle, and more with points | `withPockets(...)` | Compsognathus, Dodo, `SimpleAnimals` |
| `Levels`, `Talents`, `Nature` | Level, points and experience. A maximum or a speed that is no attribute asks `levels().factor(Stat)`. How big somebody is goes by `might().naturalHealth()`, which knows no points. Something new it learns from calls `levels().learn` with an amount beside 5 for a zombie, and has to be useless when somebody repeats it without effort | none | everybody but the tiny ones |
| `Grasping`, `GrabGoal` | Carrying prey: through the air in claws, in a trunk that throws it, or in the jaws | `grasp()`, with `Claws`, a `Trunk` (or a beak, with a `jaw`) or `Jaws` | Argentavis; Mammoth, Quetzalcoatlus; Deinosuchus, Mosasaurus |
| `Slinging`, `SlingLayer` | Tame dinosaurs in a net under it. They are passengers, so they are saved, unloaded and sent along with it, and sleep in there (`isBundled`). Whatever happens to it, they end up where there is room | `Sling` in `grasp()`, a model `<species>_net` | Quetzalcoatlus |
| `Swallowing`, `SwallowGoal`, `SmallPreyGoal` | Picking up small prey and swallowing it whole | `gulp()` | Quetzalcoatlus |
| `Lunging`, `LungeGoal` | Throwing itself at prey with its jaws, out of the water or on land, and seizing it | `Jaws` in `grasp()` | Deinosuchus |
| `Drowning`, `DrownGoal` | What happens to prey in the jaws: dragging it into the water, rolling with it, shaking it, letting go or eating it | `DeathRoll` in `Jaws` | Deinosuchus |
| `Mauling` | Seizing prey under water, shaking it and flinging it away. `SeaHuntGoal` and the rider's key start it instead of a bite, when the prey is small enough | `Jaws` without a `DeathRoll`, animation `seize` | Mosasaurus |
| `StrikeFromBelowGoal` | Going down below its target, warning with growls and bubbles, and coming straight up with open jaws. The goal carries it up, because nothing in the animation does | where its jaws are when they shut, animation `ambush`, the goal before `SeaHuntGoal` | Mosasaurus |
| `PreyGoal` | What all goals that pick prey share: a chase that gets nowhere ends, and the nearest other prey is next. Never players. A goal that does not come closer on purpose has to say so in `PreyGoal.isPreparing` | extend it and say who is prey | `HuntPreyGoal`, `SmellPreyGoal`, `SmallPreyGoal`, `FishGoal` |
| `SeaPilot` | Gets a big swimmer going again that is stuck between shallows: it searches a map of the bottom for a way for its whole body. Only runs while it gets no further | nothing, `SeaHuntGoal` and `SearchYoungGoal` use it | All that hunt with `SeaHuntGoal`, mothers of pups |
| `DuelGoal`, `Duel` | Two giants of the sea that meet circle around each other, ram each other and bite until one flees. Both animations of a round start in the same tick, and both are moved to where they fit together | `duelStyle()`, the tag `<species>_rivals`, animations `duel_circle`, `duel_ram`, `duel_bite`, `duel_hit` with the same times as those of the rival | Megalodon, Mosasaurus |
| `RivalGoal` | Two species that fight when they meet, until one gives up | entity type tag `<species>_rivals`, and how close | Spinosaurus, Deinosuchus |
| `GuardNestGoal` | Warning, and then attacking, whoever stays at its [wild nest](SPAWNING.md#the-family) | none | All, added by `DinosaurEntity` |
| `CircleNestGoal` | A fish circles above its nest, comes back when it is too far away, and turns towards whoever comes near while `GuardNestGoal` warns him | none | Dunkleosteus |
| `BaskGoal`, `ReturnToWaterGoal`, `Shore` | Lying in the sun at the bank, going back into the water, and finding it | how far it goes, and how often | Deinosuchus; Diplocaulus; Priosphenodon anywhere; Keichousaurus, who swims ashore for it |
| `Residing`, `Pen`, `PaddockStationBlockEntity` | In which pen it lives. `Pen` spreads over the ground behind the station until something is 3 blocks high. `PaddockHomeGoal` brings it back, `TroughGoal` feeds it. Ask `residing().mayGoTo(place)` before a calm one goes somewhere, and `roams()` instead of `!isTame()`. Also where one wanders that was [told to](../README.md#everyone-else), and where one that stays goes back to after an attack. Every call of `setOrderedToSit` ends both | none | everybody |
| `Exhibit`, `StandPose`, `StandFigure` | Somebody on a [skeleton stand](ZOO.md#skeleton-stand). `Likeness` makes a dinosaur that is only drawn, and `holdStill` keeps it in one pose | none: its animations, and the files `<species>_skeleton` | everybody |
| `Everyone`, `Herd`, `Audience` | Orders from the wheels: for the herd, and for everyone else. What a tame one can be told to do: follow, stay (`isOrderedToSit`), go home (`Herding.isHomeBound`), wander (`Residing.isWandering`), work, or live in a pen. `followsOwner()` knows all of them. `HomeGoal` brings back whoever is too far from its nest or its spot | none | everybody but the tiny ones |
| `Elbowroom`, `Bends` | Neck and tail bend away from walls, and where it has to stop to have room for its head. `Bends` works out once per species where its boxes are for each angle, from bones named `tail_1`, `tail_2` and so on and from `neckBones()` | none | everybody but the tiny ones |
| `Cover` | Whether something solid is in the way, and smashing glass. **Everything that hurts somebody asks `letsHit` right before it does,** and only then, because it breaks glass. Goals ask `isExposed`. `HuntGoal` and `Victims` do both for whoever uses them | none, the size of its body decides who smashes glass | everybody |
| `Searching`, `SearchGoal` | Looking for a player it has lost | none | all wild meat eaters, added by `DinosaurEntity` |
| `Striking`, `BlowGoal` | Blows that hit everything in an area once: arcs of a neck, jaws or a tail in any direction, rings around the feet, or a part of the body that sweeps around with the animation (`Blow.Sweep`, measured like the bites). `Striking.start` takes whatever reaches a target, and a rider swings to where he looks. The goal is for those that have nothing else, all others call `start` in their own | `blows()`, with damage as a multiple of its attack damage, and `Ticks` if the same animation hits at another moment, and a pause for those that should be rare | Brachiosaurus; Deinosuchus; Elasmosaurus, whose `SeaHuntGoal` stops and turns its side to whoever is too close for a bite; Tyrannosaurus, whose tail spin `HuntGoal` starts; Pachycephalosaurus, who only has them for whoever stands beside him |
| `Browsing`, `BrowseGoal` | Eating leaves from treetops, and bending the neck for each height. `NeckReach` measures where the mouth gets to | `browse()`, `neckBones()` | Brachiosaurus |
| `Stations` | Chest, crafting table, furnace and bed on a saddle, and changing seats: what somebody looks at, using, saving and dropping it. `StationAim` is the player's side | `saddleStations()`, and `saddleLid()` for a bone that opens while somebody looks into the chest | Brachiosaurus, Quetzalcoatlus (chest), Archelon (chest with a lid) |
| `SaddleLayer` | What shines on a saddle, also at night | a picture `<species>_saddle_glow.png` next to its texture, and `saddleEmbers()` for bones that only glow while the furnace burns | Brachiosaurus |
| `Charging` | Running things over. Those with an animation `ram` play it when they hit a giant. `ChargeGoal` has the run-up they need | `Charge` in `load` | Triceratops, Megaloceros stag, Pachycephalosaurus male |
| `Ramming` | Who gets hurt by somebody who runs into him, how much, and where he flies. Also what running into a wall does (`crash`), and how much speed a hit costs | top speed, damage and force | everybody with `Charging` or `Rolling` |
| `Concussion`, `Dizziness` | What a hard head does besides hurting: dizziness for everybody but giants, torpor for dinosaurs, by the damage of the blow. Counts for every attack, also a charge. Whoever runs into a wall himself plays `DAZED` instead | `concussion()` | Pachycephalosaurus |
| `Shaking`, `ShakeTreeGoal` | Ramming a tree until its leaves drop what they always drop, with a pause for each tree. The animation and its tick are numbers, so a Mammoth could do it with `fell` | `shake()` | Pachycephalosaurus |
| `Rolling`, `Roll` | A ball: speed, slopes, walls, pins, and a rider on top (`BallRunner`). The rider's game moves it, the server measures and decides about walls. `RollCycle` turns the model with the distance | `roll()`, with circumference, height and top speed | Doedicurus |
| `Sheltering`, `TakeCoverGoal` | Ducking under a shell, and running or rolling from whoever is too big | `isTooBig()`, hit region `SHELL` | Doedicurus; from everybody: Walliserops, Arthropleura, Proganochelys |
| `Mining`, `MineChore`, `Pits` | Breaking blocks with swings at fixed ticks, for a rider or at the antenna in pits. `OutOfReach` remembers what nobody gets to | `mine()`, two block tags | Doedicurus |
| `SaddleLight` | A lamp that gives light, only in the game of whoever sees it | `saddleLight()` | Doedicurus, Archelon |
| `Bleeding` | Wounds that go on bleeding | called in `afterStrike` | Allosaurus, Smilodon |
| `CuriousGoal`, `GawkGoal`, `StumbleGoal`, `NightRestGoal`, `SitDownGoal`, `PeckGoal`, `ComeForFoodGoal`, `CirclingPanicGoal` | What small peaceful ones do all day, see [the next remade animal](#the-next-remade-animal) | how fast, and how often | Dodo; `SimpleAnimals` the plain ones |
| `SimpleAnimal`, `SimpleAnimalEntity` | A whole animal as data, see [the next remade animal](#the-next-remade-animal) | an entry in `SimpleAnimals` | Aurochs, ten small ones and the 20 critters |
| `Flitting`, `FlitGoal` | Flying for small ones, without looking for ways: from place to place in sight, resting on plants, leaves and trunks, sleeping, coming for food, getting away | `Flit`: how fast, how high, by day or by night, where it rests | Meganeura, Kalligramma, Protoluciola, Anurognathus; Confuciusornis, who walks and only flies up |
| `isTiny`, `Territory` | One answer for all insects: no torpor, hunger, orders, herd and nests, and hardly any work per tick. A tame one stays around one place | `tiny` in the builder, which is a torpor of 0 | the five of them |
| `crawls`, `CrawlGoal` | Walking on the ground of the water like on land, and swimming only to get away | `crawls()`, and a `Dive` | Walliserops, Eurypterus, Cephalaspis |
| `Lantern`, `HaloLayer` | A part that pulses by night, with a halo that always faces the camera. One picture each, no light and no particles | `glows(...)`: region, bone, width of the halo, time of a pulse | Protoluciola |
| `LineGoal` | Walking behind each other | none | Titanomyrma |
| `Winding` | A long body that follows the head around every curve, one segment after the other | `winds()`, segments called `tail_1` and so on | Arthropleura |
| `ColorPalette` | Colors in the wild: each region on its own, in sets (`oneOf`), or where it snows (`inSnow`). `ColorPairs` knows what a color is on the other sex, and is only asked when an animal is made or its sex changes | in `load` | everybody; most; Nuralagus; those with `hers` or `his` |
| `SwimRoute`, `ShoalGoal`, `Shoal`, `RiverbedGoal`, `SipGoal` | Where a swimmer goes without a reason, swimming as one behind a leader, resting on the bottom, and what small ones eat in the water | distances, water above and below, `depth` in the spawn rule, `skips()` for those that jump out of the water | Megalodon; Ichthyosaurus, Elasmosaurus, Leptolepis and most critters in the water, deep down with `staysDeep()`; Diplocaulus |
| `ToolRecipe` | A recipe in which a tool stays in the grid and wears | `"type": "dinomod:shapeless_with_tool"` | String from wool |
| `Breeding`, `Offspring`, `Delivery` | Finding a mate, then an egg (`Laying`) or a pregnancy (`Carrying`) | `EggTraits` or `Gestation` | everybody |
| `FoodLaying` | Eggs to eat, without a mate | `foodEggs()` | Dodo |
| `NestDefence` | Who goes after an egg thief: the parents, everybody, or nobody | `nestDefence()` | everybody; Compsognathus; Dodo |
| `ReplacedAnimals` | Which animals of vanilla no longer appear in the Overworld | one entry each | Dodo, Aurochs, Lystrosaurus, Myotragus, Nuralagus, Leptolepis |
| `Flying`, `Diving`, `Stranding` | Air, water, and out of it | `Flight`, `Dive` in `load` | Pteranodon, Argentavis, Quetzalcoatlus; Spinosaurus, Megalodon, Mosasaurus, Deinosuchus, Ichthyosaurus, Archelon, Elasmosaurus, Dunkleosteus; Megalodon, Mosasaurus, Ichthyosaurus, Elasmosaurus, Dunkleosteus |
| `BreatheGoal` | Coming up for air now and then, and drifting at the surface | none | Archelon |
| `BeachNights`, `BeachRoute`, `Landfall` | [Nests in the sand](SPAWNING.md#nests-in-the-sand): in which night somebody comes to which beach, her way up and back, and how far she is. `NestAshoreGoal` walks it, `RunToSeaGoal` brings the young ones back. `TurtleNestBlockEntity` is a `NestBlockEntity` under sand | `inSand()` on `EggTraits`, `BeachNester` on the entity | Archelon |
| `WarnOffGoal` | Warning whoever comes close, and attacking who does not leave | how close, how patient, and when it wants to be alone | Ankylosaurus, Stegosaurus, Pachycephalosaurus, Deinosuchus, Quetzalcoatlus; Archelon while she is ashore |

- `Attacks.NIPS` are bites that scare nobody. With `BITES` every plant eater runs from it.
- What the strikes of `Holding` do besides hurting goes into `afterStrike`, with `action()` as `PIN`. A snarl or a jerk in between that does not hurt goes into `onActionTick`.
- `afterStrike` also runs for what a leap hits but cannot hold, with `action()` as `LAND`.
- **A new goal that notices somebody from a distance** asks `Noticing.slipsPast` with its own distance. Without that, riding quietly is worth nothing there.
- **What an animal costs in a herd** is `DinosaurSpecies.herdPoints`: the size of its eggs, or what its `Mammal` says.
- How fast a target moves is measured by `Quarry`. Players do not report their speed to the server.
- `isTimid()` is true for whoever runs instead of fighting: newborns, wild young mammals, and wild ones that trust at any age.
- How long reaching out takes is up to the length of `seize`. Only the claws always close at 0.40 s, like the jaws in a bite.
- A species whose paw or claws hurt instead of its head overrides `strikesWith`, and can ask the part for its `bone()`. If they come in lower than its head, it also overrides `placeToStrike` with `placeToStrikeLow`, or it goes for the head or the chest of a giant, ends up right under it and hits nothing. The Mammoth does the same for his tusks.
- The next small pet for a shoulder: a `Perch`, the animations `shoulder` and `shoulder_call`, and an `AlarmGoal` if it warns. The key, saving, and coming down are all in `Perching`.
- The next one with a trunk or with hands: a `Trunk` in `grasp()`, the animations `grab`, `hold` and `throw`, and the `GrabGoal` instead of the `HuntGoal`. What hangs there is a passenger without a seat (`Riding.seated`).
- **The next one that seizes with its jaws,** like the Sarcosuchus: `Jaws` with a `DeathRoll` in `grasp()`, the animations of the Deinosuchus, `LungeGoal` and `DrownGoal`. What it holds is a passenger that `JawsLayer` draws at the skull. A player is really beside the head, in the little box of a swimmer, so his view does not turn with the roll and he never gets into a block.
- The roll is three actions that `Drowning` puts together at whole turns, never in between. Dragging is no action but the way it swims and walks backwards (`DragCycle`).
- More seats: one more point in the list of its `Mount`. The first one steers. Who sits where is in `Riding`, and everybody can change to a free one if the animal has `Stations`. Never count passengers to find a rider or a seat, because prey hangs there as well.
- **The next giant:** `tramples()`, `bellyHeight()`, `newbornSize()`, `neckBones()`, and `"place": "open"` in its spawn rule.
- Food from the ground is taken with the animation `pick_up`. Whoever has none grazes, or takes its low attack if it eats no plants.
- **The next saddle with something on it,** like a smithy for the Ankylosaurus: a list of `Station`s, each with its kind, the middle of its box and its size, measured from the joint of the bone of the `Mount`. One chest or one bed is fine as well. A new kind is a line in `Station.Kind`, in `Stations.use` and in `en_us.json`.
- **Places on a model are mirrored:** in the code its right is +x, in the model files its left.
- The furnace is vanilla's own (`PortableFurnace`), without a block. It thinks it stands below the world, where setting its block to burning does nothing.
- Vanilla wakes whoever has no block to sleep in. `LivingEntityMixin` asks `Stations.isInBed`.
- **Plant eaters among the mammals only open the tip of the mouth.** No shared code turns a jaw, only the animations do. The Mammoth stays under 26 degrees when he trumpets and under 17 otherwise.
- Baskets that always look full, like those of the Ankylosaurus: list their bones in `saddleLoad()`.
- The next ambusher, like a Dilophosaurus: a `Hide` with a `Stalk`, the animations `stalk`, `stalk_idle` and `growl`, and a `StalkGoal` right before the goal that attacks openly. `Hiding` knows when it is over: the target is closer than `ambush`, gone, hurts it, or has looked at it for too long. With a `Pounce` the `StalkGoal` also leaps, without one it only gets close.
- To hide a part of the model until it is back, like wool, set the size of its bones to 0 in `adjust` while `harvesting().isEmpty()`, which clients know as well.
- **The next species with two looks:** a `Sexes` with two `Look`s. The attributes of the species are those of the bigger one, and factors for its health are at most 1. `parts()` only has the boxes that are really there, so never keep a list of them. Ask `attacks()` and `charging().canCharge()`, which depend on the sex, and never the `species()`.
- **Fall damage goes on to the rider,** who only stands 3 blocks. Whoever should land softly overrides `causeFallDamage`.
- Horns or tusks far apart miss whoever stands between them. Give them a bigger `biteMargin` in the `Physique`.

| Test | For |
|---|---|
| `HitTest_paddock.java` | `Pen` with holes, gates and glass, life in a pen, coming home, hunters at the fence, the trough with a hopper, one duty at a time, saving, a herd and an open park, how much of a small pen ten Aurochs use, the way through the gate, twenty holes, giants at the fence and on ordinary steps. `DINO_CASE` picks one, all of them take more than 5 minutes |
| `HitTest_stand.java` | The skeleton stand with every species: putting in and taking out, old remains, breaking, explosions, pistons, hoppers, saving, every setting, hanging. `ClientShow_stand.java` shows all skeletons |
| `HitTest_fossils.java` | Every fossil on the stand, what the loot tables give, how many dig sites there are and how far from nests, and three of each kind: what is in them, and brushing it. `ClientShow_fossils.java` shows all eight |
| `HitTest_elbowroom.java` | How much of twelve species is in walls: in pens, turned step by step right next to a wall, and with a rider in front of a wall and in a gate |
| `HitTest_cover.java` | `Cover` with 13 kinds of attackers in the open and behind stone, glass, zoo glass and leaves, `Searching` alone and in a pack, the gate from its posts |
| `HitTest_levels.java` | Levels of wild ones, inheriting, mutations, limits, saving, old saves, experience, giving it, rows that close, commands, a table of the strongest, and 18 fights. `DINO_CASE` picks cases. `ClientShow_levels.java` shows the screen and the spyglass |
| `HitTest_book.java` | The compendium: every step by really doing it, two players, saving, dying, an old world, goals, whether every species has all that its page needs, and the cost. `DINO_CASE` picks cases. `ClientShow_book.java` shows all pages, at several scales and in German |
| `HitTest_hold.java` | `Pouncing` and `Holding`: every digit of 22 leaps, nothing by chance. Compare with a run from before the change |
| `HitTest_deinosuchus.java` | `Lunging`, `Drowning` and `Hiding` in the water, every way out of the jaws, `RivalGoal`, `GuardNestGoal`. `ONLY` picks cases |
| `HitTest_scorpion.java` | `Stinging`, `Venom`, `Hiding`, `Victims`, and `Holding` with `SEIZE` |
| `HitTest_scorpion_things.java` | `Harvesting`, the strong arrow, no taming, the egg, two spawn rules |
| `HitTest_work_alarm.java` | `Work`, `DigChore` and `AlarmGoal` of a Parasaurolophus: every digit. Compare with a run from before the change |
| `HitTest_compsognathus.java` | `Stealing`, `ShyGoal`, `Perching`, `Collecting`, `Pockets` |
| `HitTest_smilodon.java` | `StalkGoal`, `Hiding` without a burrow, a hold with one bite, `Noticing`, `HandFeeding`, young ones from the spawn rule, herd points |
| `HitTest_mammoth.java` | `Grasping` with a trunk and everything that ends it, seats, `FellChore`, `TreeBreaker` with logs, wool, `ShieldYoungGoal`. `ONLY` picks single cases |
| `HitTest_brachiosaurus.java` | `Striking`, `BrowseGoal`, `Stations`, four seats and all ways that end, trampling, hills, giant trees, the cost of four of them. `ONLY` picks single cases |
| `HitTest_argentavis.java` | `Grasping` with claws |
| `HitTest_quetzalcoatlus.java` | `Slinging` and every way out of it, three seats, `Swallowing`, a beak as a `Trunk`, room to take off, gliding. `ONLY` picks cases |
| `HitTest_elasmosaurus.java` | `GuardYoungGoal`, a calf beside its mother in `ShoalGoal`, bites that catch several fish, `Blow` under water, `Mammal` in the water with a mother who guards. `DINO_CASE` picks cases |
| `HitTest_dunkleosteus.java` | Eggs under water (`EggTraits.Medium`): algae, brush, magma, ice, on land, hatching. `NestLook`, a family at a nest in the sea, `CircleNestGoal`, thieves, laying from above, armor. `DINO_CASE` picks cases |
| `HitTest_ichthyosaurus.java` | `SwimForFoodGoal`, `HandFeeding` with `take_food` beside grown ones, joy, `Dive.leap` with a rider at different speeds, `LeapTogetherGoal`, fleeing together under water, birth in the water. `DINO_CASE` picks cases |
| `HitTest_archelon.java` | Speeds with and without a rider, `BreatheGoal`, the chest with its lid, biting back, warm eggs, loot. `DINO_CASE` picks cases. `ClientShow_archelon.java` takes the pictures |
| `HitTest_beach_night.java` | A whole night from sea to sea, how tracks get old, the brush, the egg and who hatches, the young ones, defending the nest, what is there in the morning, nothing where a player has built, and the cost. `ClientShow_beach_night.java` shows it on a real beach |
| `HitTest_mosasaurus.java` | `StrikeFromBelowGoal` at one who stays, one who swims away, a boat and a big one, `Mauling` with and without a rider, hit regions, loot. `DINO_CASE` picks cases |
| `HitTest_sea_duel.java` | A `Duel` between a Mosasaurus and a Megalodon, wild, tame and with a rider who interferes: every phase, and how exactly the bitten one is in the jaws. `DINO_CASE` picks cases |
| `HitTest_seafinds.java` | Old saves of a Megalodon from the time when one tamed him with arrows, and what the blocks of a real dig site under the sea hold. Needs `DINO_LEVEL=dinomod:land` and `DINO_SEED=335` |
| `HitTest_pups.java` | Young ones that live alone: where their rule puts them, whether their mother finds a way, who hides from her. `DINO_SPECIES` picks the species, `DINO_CASE` cases, and it needs `DINO_LEVEL=dinomod:land` |
| `HitTest_megaloceros.java` | `Sexes`, `Shedding`, `males` in a spawn rule, `RearguardGoal`, `DefendYoungGoal`, `SparGoal`, charge, kick, jump and fall with a rider |
| `HitTest_pachycephalosaurus.java` | `Concussion`, `Dizziness`, `Shaking`, `ShakeTreeGoal`, `WarnOffGoal`, `SparGoal` without antlers, charge and `ram`, how many blows knock whom out. `ONLY` picks cases |
| `HitTest_doedicurus.java` | `Rolling` on flat ground, slopes, walls, edges and in water, pins, every way out with a rider, `Sheltering`, the shell, `Mining`, `MineChore` with hills, water, houses and two workers, `HandFeeding`. `ONLY` picks cases |
| `HitTest_together.java` | The critters with the zoo: in a pen, a tiny one beside the edge of a wall, long tails and necks at walls |
| `HitTest_critters.java` | Crawling, rolling up, flying by day and by night, birds in a tree, lines, a tame tiny one, biting back in the water. `ONLY` picks cases |
| `HitTest_reach_food.java` | `ScavengeGoal`: how long every species needs to reach food, as an adult and as a newborn. Compare with a run from before the change |
| `HitTest_giant_trip.java` | Walks through plains and savannas until a whole herd of the rare giants has come by itself, and counts everybody. Needs `DINO_LEVEL=normal` |
| `HitTest_scorpion_desert.java` | Whether wild scorpions find places to appear and to hide. Needs `DINO_LEVEL=normal` |
| `HitTest_sealife.java` | How much of the sea's life a player sees: in sight within 32 and 64 blocks from the surface and 10 blocks down, in six seas, during a boat trip and at a river, and what it costs. Needs `DINO_LEVEL=dinomod:land` and `DINO_SEED=335`. `ClientShow_sealife.java` takes pictures at ten random places of a sea (`DINO_CASE=random,deep`) and measures the frame time (`fps`) |
| `HitTest_places.java` | For the spawn rules outside caves: how many places around a player fit, and how many of those nobody sees. Needs `DINO_LEVEL=normal` |
| `HitTest_newcomers.java` | Who comes by itself in swamps, deserts, plains, snowy plains and taigas. Needs `DINO_LEVEL=normal` |
| `HitTest_rex_small.java` | How many bites of a Tyrannosaurus hit somebody small who does not move: Dodo, Compsognathus, Leptictidium, husk, higher and lower ground, with a Triceratops to compare. 25 tries each, also on old versions |
| `HitTest_crowd.java` | Tyrannosaurus, Allosaurus, Spinosaurus and Utahraptor against 1, 4 and 10 Aurochs, ten fights each, and against a player at their feet or running around them: who wins, how many bites hit, hits per minute. Also on old versions. Takes 5 minutes, needs `DINO_LIMIT=480`, `ONLY` picks cases |
| `HitTest_stuck.java` | Big species get away from a corner, from between trees and from a log under a branch, and not out of a pen. With `DINO_WORLD=stuck_rex_world` the Tyrannosaurus that stood still forever walks off |
| `HitTest_tailspin.java` | The tail spin: whom it hits, once each, how far they fly by size, walls, owner and own animals, the pause, the key G |
| `HitTest_blows.java` | The blows of a ridden Deinosuchus: which one for which look, whom it hits |
| `HitTest_commands.java` | The commands the owner gets to try, as a player, with their answers |
| `HitTest_cost.java` | What 60 wild dinosaurs around one player cost per tick, and which of our methods the time goes to. Compare two sets of species within one run, the computer can be twice as slow half an hour later |
| `HitTest_boxes_full.java` | The hitboxes of all adults, to compare two versions, see [BABY_GUIDE.md](BABY_GUIDE.md#checking) |

## Numbers

- **Movement box** (`sized`): square, just wide enough to reach the middle of each foot, and up to the back. Head and tail stick out on purpose. A bigger box makes him float at ledges.
- **Speeds follow the animation.** The natural speed of a run is its stride divided by its length. Pick the attributes so he really moves about that fast, or the legs look rushed or slow.
- Blocks per tick are `(MOVEMENT_SPEED * modifier)² * 2.16`. Use `groundSpeed` and `speedModifierFor` instead of guessing.
- **Seat:** the point where the rider sits, in pixels of the resting model, and which bone it moves with. The rider's position in the game ends up about 0.6 blocks lower than that. That is right.
- **Hit regions** list bones, and every listed bone needs cubes of its own that are not flat, or the game stops while loading. Long ones are split into up to three boxes. The Triceratops has 57 boxes, so do not list every small part.
- `HuntGoal.Reach` is measured from the center of the body, not from the head. It only says where a species likes its targets. Jaws come down in an arc, so somebody small has to be right where they get to the ground. `Striking.reach` measures that from the animation (`BiteReach`) and narrows the numbers for him, so nobody has to guess it, also not after a change to the animation. `Striking.willHit` tells whether an attack would hit somebody who keeps moving like now.
- A hunter with the animation `bite_near` bites at its feet with it and picks whoever it can reach in a crowd (`HuntGoal.fightsAtItsFeet`). Without it, it backs up first. All three animations come from `animate_close.py`.
- **`closestPoint` is misleading between two giants.** It takes the nearest part of the body, which is often a tail, and that is somewhere else a moment later. The Ankylosaurus and the Tyrannosaurus backed away from it forever, and the Ankylosaurus also stood still and kept missing a Stegosaurus, whose tail was the only thing in reach. So he steps closer after a miss. `HuntGoal.placeToBite` looks for a part of the target where the jaws come down. In other goals aim at `target.position()` when it matters, like `TailFightGoal`.

- **Eight legs:** `FootPlanter` has two kinds of legs. With `left_leg_1` in the model it takes those of a spider, `leg_n`, `_knee`, `_shin` and `_foot` for four pairs: each bends in its own direction, and the body stays where it is, because they are long enough to reach down. Everybody else sinks to the lowest foot. The movement box of a spider is only its body, or it would not fit into a cave.

## Attacks

- `Attacks` says what a species does on the ground, and both riders and `HuntGoal` use it. A new move is a new `DinosaurAction` with the ticks in which it hurts, plus one line in `Attacks`.
- Young ones do not do everything. `DinosaurAction.from` has to know a new move that is not an attack, and fixed damage has to be multiplied with `might().damage()`, which knows its age, its sex and the config.
- **New actions and colors go at the end of their enum.** Clients and servers exchange the position in the list.
- `DinosaurAction.strikesWith` says which regions hurt during an attack: head and horns, only the front legs for a stomp, and only the tail for a whip. Add a line there for anything new.
- A tail is too fast to check what it touches in every tick, so `Attacks.Whip` also has a box behind him, which counts with and without a rider.
- A rider's attack also hits everything in `Mount.BiteArea`, which is a box in front of him.
- **An animation can turn him around.** Rotate the bone `root` around y, like moving it along z makes him lunge. The game takes that out of the model and turns the dinosaur himself (`Animation.turn`, `turnWithAction`), so his hitboxes, his rider and where he walks next are right. Client and server both do it for themselves, because half a turn in 0.3 seconds is too fast for what the server sends. They stay within 2 degrees of each other.
- `SPIN` is such a turn. It counts as a whip: while the club hits, what was in front of him is already behind him.
- **Vanilla's knockback pushes to where the attacker faces.** Whoever a tail hits stands behind him, so it pulled them closer. For whips `biteOnce` pushes away from his body instead.
- What only one species does in an action, like the dust when a club comes down, goes into `onActionTick` of its class.
- What only its hits do, like bleeding or making slow, goes into `afterStrike`. `glow` lets a color region shine, also at night, and `adjust` moves bones on top of every animation, like the plates that make room for the rider of a Stegosaurus.
- `TailFightGoal` is a `HuntGoal` that does not care which end points at the target, and `WarnOffGoal` warns players before it attacks them.
- What the key G does is `pounce()` of its class. By default it leaps or uses its claws.
- `Attacks.BITES` also makes plant eaters run from it, and a herd that defends itself attacks it (`isScary`: awake, at least adolescent, cannot fly and too big for a shoulder). A meat eater with `Attacks` of its own scares nobody.
- A species that leaps but has no `hold()` hits, lands and lets go, and needs no `pin` animation.
- Rooted actions (`isRooted`) stop him, and only the `root` bone moves him then. The others play on top of walking.

## Traps

- **With a rider, the rider's game moves him, not the server.** The server only gets positions, a few ticks late on a real server. So `getDeltaMovement` is wrong there: use `moved()`, and smooth it, because positions do not arrive evenly. To change his speed from the server, tell the rider's game, like `Charging` does with an entity event. Whatever has to hit at the right place waits a moment, like the jaws of a ridden lunge (`RIDER_LAG` in `Lunging`). When something misses, print the positions on both sides first.
- **An action that plays while he moves replaces the bones it uses, it is not added to them.** So its animation needs the whole pose of those bones. Only `groggy`, `stir` and `jump_land` are added.
- **A rider switches off every goal that uses a flag.** What he has to do with a rider as well, like warning him, needs a goal without flags (`AlarmGoal`).
- **Vanilla sounds can have something in them that does not fit.** The steps of a ravager jingle, because it wears a harness, so every wild dinosaur sounded like it had a bell. Ravager steps are only for saddled ones, `HOGLIN_STEP` and `POLAR_BEAR_STEP` are clean.
- **`Entity.playSound` leaves the sound where it started.** Right for steps, but a call that lasts a few seconds stays behind him. `play` in `DinosaurEntity` lets it move along.
- **The server still runs his `MoveControl` while he is ridden.** Anything that moves him there needs a check for `riding().rider() == null`. Without it the Triceratops was steered by two sides at once, sped up twice as fast and turned badly.
- **`registerGoals` runs before the fields of `DinosaurEntity` are set.** A goal must not ask for `charging()`, `pack()` and so on in its constructor, only later.
- **The body does not follow by itself when he turns on the spot.** Vanilla turns it once he moves, and something this heavy hardly does while it turns. So his body stood still and then jumped up to 20 degrees per tick. `DinosaurMoveControl` turns `yBodyRot` as well now, and `createBodyControl` limits how fast it can follow. Set both when you turn him yourself, like `turnTowards`.
- **When standing, the body follows the head.** A goal that wants to point the tail at something has to make the head look ahead too, like `TailFightGoal`. Otherwise head and goal pull the body in opposite directions, and he freezes.
- **Armor needs toughness against dinosaurs.** Our attacks do about 20 damage, and vanilla lets such big hits through: 12 armor took away 8%. With 10 armor and 8 toughness it is 20%, and with 16 and 12 almost half.
- `updateControlFlags` switches his goals off with a rider, but goals that already run get `stop()`. Clean up there.
- What a rider holds down needs two messages, pressed and released, and has to be reset when somebody gets on or off.
- An action that is already playing makes `perform` fail. Use `start` when something has to interrupt it, like running into a wall.
- Everything that can end a special move needs a thought: passing out, deep water, no stamina, getting off, cliffs, walls, dying.
- **`flyTowards` slows down in front of its goal and sees the ground behind it as a wall.** To pass a place at full speed, use `flyThrough` and aim at the place itself, never past it. At 26 blocks per second it takes about 8 blocks to level out, so `SnatchGoal` starts that early.
- `Footing` answers whether he can walk somewhere in a straight line, and `hasWall` whether something solid is the reason he cannot. Use them instead of testing blocks yourself. Paths are made of whole blocks, so a big body can stand where none of them fits. Then `DinosaurNodeEvaluator.wayOut` starts the path at the closest place it can walk to.
- `MoveControl` forgets where to go after every tick. A goal that uses `setWantedPosition` has to call it every tick, also when it only thinks every fifth one. Otherwise he keeps braking and hardly moves.
- **Vanilla animals stand still when no player is within 32 blocks** (`noActionTime`). Ours are seen from 160, so they looked like statues. `StrollGoal` turns that off. Any other goal made from `RandomStrollGoal` needs the same.
- **A herd of giants needs more room than others.** Whatever counts in fixed blocks, like the shelter for the young in `PackHunt`, has to grow with `bodyRadius()`.
- **Never use vanilla's `FollowOwnerGoal` or a plain random stroll for a tame one.** They count from the middle of the body and send everyone to the same spot, so the owner ends up inside of them. Use `FollowGoal` and `StrollGoal`, and `Company` for anything else that brings him near his owner.
- **The herd needs nothing from a species.** `DinosaurEntity` adds its goals (`HerdTargetGoal`, `HerdGuardGoal`, `HerdHomeGoal`), and `FollowGoal` runs at the `runSpeed` of its `Mount`. What it costs is the size of its eggs. A new goal that attacks somebody has to ask `canAttack`, or a passive herd fights anyway.
- `FootPlanter` finds four-legged animals by itself: the `finger_middle` bones have to be as low as the toes.
- **The config changes health and damage.** Damage of a special move is multiplied with `might().damage()`, and whether something is big goes by `might().naturalHealth()`, not by `getMaxHealth()`. Ask `DinoModConfig` only on the server. What a rider's game has to know as well needs to be synced, like `mayBreakTrees()`.
- **A dead one may still lie there.** `isKnockedOut()` is also true for a [carcass](LOOT.md#how-it-works), so ask `isAlive()` as well before you wake, feed or tame it.
- `No data fixer registered for ...` in the log is normal.

- **An action fades out in its last 5 ticks.** If another one goes on from its last pose, like `SEIZE` into `PIN`, it has to be in `DinosaurAction.leadsOn`, or it stands up for a moment in between.
- **`addEffect` changes the effect that is already there** instead of putting a new one in its place. What you got from `getEffect` before is different afterwards, so remember its numbers and not the effect. The second sting counted as the third because of that.
- **An unloaded chunk does not call `remove`,** only `setRemoved`, which is final. Whatever a dinosaur does to somebody else has to end by itself.
- **A target can outlast the wish to fight it.** Goals that look for targets ask `canAttack`, `HuntGoal` does not. A goal that sets a target itself asks `canBeSeenAsEnemy()`, not only `isAlive()`, or it goes on after a player who switched to creative mode.
- **`isOrderedToSit()` is also true** while the owner is up there and nobody steers, or somebody sleeps on it (`Riding.isWaiting`).
- **Water is only measured around the movement box:** `waterDepth()` is never much more than its height. A flat animal with a deep `swimDepth` needs a higher box than its body, or it never swims.
- **Measure how fast a swimmer really is** at the surface. A `swimAcceleration` of 0.13 is far too slow for one.
- What is under the ground must not be hit through it: ask `Hiding.covers`. Its shadow gives it away as well.
- **Goals are made before the fields of `DinosaurEntity`,** because vanilla's constructor calls `registerGoals`. A goal must not ask for `inventory()` or any other system in its constructor.
- **Paths end up to 2 blocks short,** which is fine for a giant. Whoever is small has to go on with `DinosaurNavigation.closeIn`, or it never reaches what lies there.
- **Two entities that move together do not tick in a fixed order.** Whatever sits on a player is drawn where the player is drawn (`getRenderOffset`), or it trembles.
- **A calm little swimmer only thinks and steers every 2 to 6 ticks,** and glides on in between (`Gliding`). Its `tickCount` stands still while it glides, like for those nobody sees. Whoever steers with `FreeSteering` makes up for that by itself. The parts of a body that only moved along get their places when somebody asks for `parts()`, so never keep one of them for later without asking again.
- **Never go through all dinosaurs of a level to find those in one place.** There are up to a thousand at sea. `DinosaurTracker.dinomod$grid()` knows who is there, and `Pack.mates` and every search for entities use it.
- **What comes in shoals is drawn with one texture for all looks** (`SkinSheet`). 60 fish took 10 ms per frame before, because each has five color regions, and now less than 1. A layer or a glow on one of those tears the shoal apart again.
- **Architectury 13.0.12 cannot register particles on Fabric,** the method is there and does nothing. `Ripples` makes its own on the client, without a type.
- **The next animal that breaks blocks:** a `Mine` with its two tags and its swings. Only `Mining.take` breaks anything, so `mobGriefing` and block entities are checked in one place. A block that shall count as nature, not as a building, goes into the tag `natural`, or nobody ever digs next to it.
- **What the rider's game moves can only be checked by what arrives.** `Rolling` on the server works out the speed from positions and looks for the wall itself. The client never says that it hit one.

## Testing

**A feature gets 15 minutes of testing at most, all runs and repeats together.** Test only what you just wrote, the most important things first, and say what was not tested. `check_compile.py` in the tools folder compiles without Gradle.

The full suite runs only before a release build:

- the old animals that shared changes touch: their tests from [the list](#shared-systems-who-uses-what), and the one of the Tyrannosaurus after changing something all species share
- `HitTest_balance.java` after changing `HuntGoal` or anyone's strength
- NeoForge
- what animals cost (`HitTest_cost.java`)
- land and spawning (`HitTest_places.java`, `HitTest_newcomers.java`, `HitTest_giant_trip.java`)
- the build, `.\gradlew.bat build`

Two scripts in `C:\Users\Axt_e\Documents\Blockbench-models\tools` test without touching the owner's screen. Both put a throwaway class into the repo, so **remove the class and its call before you build or commit.** `run_test.py <class>.java fabric` does all of that in a copy, so there is nothing to remove.

| | `server_test.py fabric 300` | `client_show.py fabric 300` |
|---|---|---|
| Copy | `HitTest_triceratops.java` or `HitTest_example.java` (Tyrannosaurus) to `HitTest.java` next to `DinoMod` | `ClientShow_example.java` to `client/ClientShow.java` |
| Call | `HitTest.init();` in `DinoMod.init` | `ClientShow.init();` in `DinoModClient.init` |
| Shows | Numbers: speeds, damage, distances, who attacks whom | Screenshots in `shots_<loader>`, and how it feels with a real rider's game |

- A test with `// PATCH` lines has to run with `run_test.py`, which changes its copy for them. `queue_tests.py` runs several tests one after the other, each as soon as no other Gradle runs, also not the owner's game.
- A new test takes its fake players, `clean()` and `step()` from `HitTest_scorpion.java` or `HitTest_compsognathus.java`. Name temporary copies after yourself, so two agents do not overwrite each other.
- **Hit boxes of a calm one are not exact on the server.** They move along with it, but its pose is only worked out every 4 ticks, or every second without a player within 32 blocks (`DinosaurEntity.mayGuessPose`). That is most of what an animal costs. **A calm wild one that nobody can see** even lives 15 times slower (`skipsTick`): its `tickCount` stands still in between, so whatever counts in its own ticks stays right, and whatever has to be on time asks for the game time, like `Visit`. Whoever fights, runs away, acts, flies, is hurt or carries somebody has them right in every tick.
- **Traps of a test:** keep a player within 120 blocks of small ones and 180 of big ones, or calm wild ones live 15 times slower. Force the chunks. An animal has no hit boxes and is not known to the others before its first tick, so wait two ticks before you click or hit it. `clean()` leaves items lying. Each case starts where the last one left the random numbers. Whoever flees stops dead at the edge of the ticking chunks, about 175 blocks away, and nothing hurts it there.
- An animal with `setNoAi` never stands on the ground (`onGround()`). Use `removeAllGoals` when something needs that.
- **Vary where they start** when a goal depends on places, like who guards the young or who wins a duel. One arrangement hides mistakes.
- Pictures: wait 40 ticks and more after a teleport of over 60 blocks. The local player is not drawn while the camera is somebody else, so use a fake one.
- Two agents can test at the same time with `DINO_PORT` set to a port of their own, each in its own folder. The hidden screen is still only for one at a time. **Do not start two builds within 30 seconds:** that damaged Gradle's shared Loom cache once, and then every build says `Failed to remap 1 mods`. Move the folder with the broken mappings in `~/.gradle/caches/fabric-loom/1.21.1` aside, and the next build makes it again.
- **Work on something big in a branch with its own folder:** `git worktree add -b <name> ../dinomod_<name>`, and `DINO_REPO` set to it. Then nobody waits for the entity classes.
- **Let two of them fight, many times.** `HitTest_duel.java` lets an Ankylosaurus fight four rounds or more against each of the big ones, and says who won, how often each one hit, and how long he stood around. One round says little. It showed that his armor was worth nothing, and that he sometimes stood still next to his enemy.
- Measure how far the body turns in every tick, also after a move and not only during it. Jumps are easy to miss in pictures.
- Is the owner playing? Then never build in the repo. Copy it without `build`, `run`, `.git` and `.gradle`, and set `DINO_REPO` to the copy for both scripts.
- How a group moves is easier to judge as a picture: log positions once a second and draw the paths from above.
- `HitTest_balance.java` lets the big ones fight each other, also packs. Fixing how giants stand to each other made the Tyrannosaurus a lot stronger.
- Measure the special move over time. "It works" hides a charge that is twice as fast as planned.
- Test the ends as well: walls, cliffs, water, no stamina, knocked out in the middle of it, something small, medium and huge in the way.
- The test players on the server do not tick. Their `invulnerableTime` never runs out, so reset it, or every second hit is missing. They also do not fly when they are hit.
- For screenshots, `orbit` shows what the rider sees and `side` is closer. The hotbar hides the feet in `orbit`, so use `side` for them.
- Look at uneven ground, stairs, lying down, the hit boxes, first person and the inventory icon.

Then start the game for the owner and tell him what to try. He decides about speed, damage and sounds. Sounds cannot be tested by you, so say that.
