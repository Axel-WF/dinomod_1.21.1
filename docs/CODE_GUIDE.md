# Getting a dinosaur into the game

The step after [MODEL_GUIDE.md](MODEL_GUIDE.md): model, skin, animations and saddle are approved. The [README](../README.md) explains what every system does. This is about how to add a species, and what goes wrong.

## An animal is finished when

**It is plugged into every system of the mod, completely, end to end.** Go through every line. Leaving a system out, like work or a saddle, is the owner's decision, never something for later. For what it does that others can as well, look into [the shared systems](#shared-systems-who-uses-what) first.

Copy the species that is closest: `TyrannosaurusEntity` for a hunter on its own, `UtahraptorEntity` for a pack, `TriceratopsEntity` for a plant eater that fights, `AllosaurusEntity` for a pack without the pounce, `AnkylosaurusEntity` for a loner that warns first and fights with its tail, `ParasaurolophusEntity` for one that runs away, `SpinosaurusEntity` for a swimmer, `PteranodonEntity` for a flyer, `ArgentavisEntity` for a flyer that hunts from above, `MegalodonEntity` for the sea, `ChimerarachneEntity` for many legs, no neck, and shooting, `PulmonoscorpiusEntity` for one that hides, holds its prey or stings, `CompsognathusEntity` for a tiny one that nobody rides, `SmilodonEntity` for an ambusher, `BrachiosaurusEntity` for a giant with blows instead of bites and stations on its saddle, `MammothEntity` for a mammal that grazes, a herd that shields its young, a trunk, two riders, wool or wood, `MegalocerosEntity` for a shy herd, and for males and females that look different, `DeinosuchusEntity` for one that lurks in the water, drags its prey in, or guards a nest.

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
| Eggs and incubating | `EggTraits` in `load`, with one of three sizes, `null` if it lays none. Color region 2 is the belly and 3 the pattern, because the egg shows them | Triceratops |
| Growing | growth minutes and the shape of its babies in `load`, see [BABY_GUIDE.md](BABY_GUIDE.md) | Utahraptor |
| Males and females | `Sexes`, if they differ in more than the symbol | Megaloceros |
| Breeding and mutations | egg layers need nothing (`Breeding`). Mammals [cannot breed yet](TAMING.md#breeding-and-mutations) | Utahraptor |
| Taming: egg layer | 0 meals in `load`, so it only comes from eggs | Compsognathus |
| Taming: mammal | a `Mammal` instead of eggs and meals, `LostGoal`, social, `HurtByTargetGoal` and `JoinPackGoal`, so the grown ones defend their young. [Fed by hand](PROGRESSION.md#hand-feeding) | Smilodon |
| Food: what it eats | item tags `<species>_favorites` and `<species>_foods`, `ScavengeGoal` twice (once for staying). Plant eaters `GrazeGoal` twice, hunters `HuntPreyGoal` | Triceratops, Smilodon |
| Food: who eats it | its loot drops the mod's meat, which the meat eaters' tags take. `dinomod:easy_prey` if even a Compsognathus dares | all |
| Fear and rivals | `Attacks.BITES` makes plant eaters run from it. `AlarmGoal` and `FleeGoal` for the shy, `RivalGoal` with `<species>_rivals`, `quietness()` for who treads softly | Parasaurolophus, Deinosuchus |
| Water and terrain | `swim`, `swim_idle` and the swimming numbers, `Dive` and the tag `can_breathe_under_water` for divers, `LeaveWaterGoal`; for the big ones `TreeBreaker`, `tramples()`, `bellyHeight()` | Spinosaurus, Brachiosaurus |
| Flying | `Flight` in `load` | Pteranodon, Argentavis |
| Sounds | `DinosaurSounds` in `load` | Compsognathus |
| Spawner | `data/dinomod/spawns/<species>.json`: biomes, weight, group, young, points, `realm` and `place`. One more file if it also lives in caves, see [SPAWNING.md](SPAWNING.md#who-lives-where). Rivers and swamps need `"place": "shallows"`. **No animal ever uses vanilla's spawning:** no spawn placement, no biome spawns | Tyrannosaurus, Deinosuchus |
| Biomes of `dinomod:land` | the spawn rule and the nests name the mod's own biomes, or tags that have them | Tyrannosaurus |
| Wild nests and families | egg layers: one line in `NESTS` of `world/nests.py` in the tools folder, which writes the structure, its biome tag and its weight. Parents, new eggs and `GuardNestGoal` come by themselves | Utahraptor |
| Herd | social if it lives in packs. Herd points come from the egg size or the `Mammal`, and the party screen and herd station take it by themselves. Goals `FollowGoal`, `HerdGoal`, `StrollGoal`, `SitWhenOrderedToGoal` | Compsognathus, Smilodon |
| Work | `job()` and a `WorkGoal`, see [work antennas](PROGRESSION.md#how-to-build-it). Work of a new kind is a `Chore` | Parasaurolophus, Mammoth |
| Inventory | there by itself, `slotsWithoutSaddle()` for fewer slots without a saddle | Compsognathus |
| Saddle and seats | `<species>_saddle` model and texture, the item in `ModItems` with its model, recipe **and** advancement (or the recipe book never shows it), seats and bite area in `Mount`, `pounce()` for the key G | Triceratops, Mammoth |
| Stations | `saddleStations()` | Brachiosaurus |
| Loot and trophy | `loot_table/entities/<species>.json` and the trophy, see [LOOT.md](LOOT.md#a-new-species). Carcass and remains come by themselves | Triceratops |
| Config | the factors work by themselves. Damage of a special move is multiplied with `might().damage()`, see [Traps](#traps) | `Pouncing`, `Charging` |
| Commands | `/dinomod egg`, `nest`, `tame`, `growth`, `animate` and `wildlife` take it from `dinosaurs()`, its actions and its spawn rule. Try each | all |
| Tests | `HitTest_<species>.java`. The rest runs [at the end](#testing) | Compsognathus |
| Docs | README, `ANIMALS.md` "(in the mod)", `SPAWNING.md`, `TAMING.md`, `LOOT.md`, `BABY_GUIDE.md`, `KNOWN_ISSUES.md`, and `blockbench/<species>.bbmodel` | all |

## The next remade animal

For those that replace one of vanilla's, like the Aurochs. They are no `DinosaurEntity`: no torpor, colors, boxes per bone or saddle. `DodoEntity` is the example, everything else in the package `animal` is shared.

- `animal/<Species>Entity.java` extends vanilla's animal and implements `RemadeAnimal`. It has an `AnimalSpecies` (strides, young, coats, moves), an `AnimalBody`, two synced bytes for that, and hands over in `defineSynchedData`, `onSyncedDataUpdated`, `aiStep`, saving, `finalizeSpawn`, `getBreedOffspring`, `getAgeScale` and `getDefaultDimensions`. Copy those lines.
- Goals: do not call `super.registerGoals()`. Ready to use: `MoveGoal` (a move now and then), `SleepGoal`, `ShowMoveGoal` (for `/dinomod animate`), and for silly ones `CuriousGoal`, `GawkGoal`, `DanceForFoodGoal`, `StumbleGoal` and `CirclingPanicGoal`. A goal starts a move with `body().play` and always ends it in `stop`.
- Animations: `idle`, `walk`, `run` and `flap` (falling) play by themselves, everything else is a `Move`. One that ends with the name of the young, like `sit_chick`, is played by them instead.
- One line in `Replacements`: which animal of vanilla, how many come together, more biomes. That covers everything while vanilla's mobs are on. `data/dinomod/spawns/<species>.json` with `"realm": "small"` covers the rest. Vanilla code that makes the old one without asking the biome needs a mixin with `Replacements.insteadOf`, like `ZombieMixin`.
- `ModEntityTypes` (type and attributes, not `dinosaurs()`), `ModItems`, `DinoModClient` (`AnimalRenderer`), `en_us.json`, loot table, recipes with advancements, tags: its meat next to that of the old animal in all `<species>_foods` and `minecraft:meat`, and `dinomod:easy_prey` if even a Compsognathus dares to attack it.
- What the old one has that is hard coded, like the egg of the chicken, is done right before vanilla would do it, see `DodoEntity.aiStep`.
- Tests, run with `dodo_run.py`: `HitTest_dodo.java` (`ONLY` picks cases) while building, `HitTest_dodo_land.java` (new land with vanilla's mobs on and off) and `HitTest_dodo_cost.java` [at the end](#testing).

## Shared systems: who uses what

One system, one file, one test. The class of an animal only says what it uses, with its own numbers. **No shared class asks which species it is.** If something is missing, extend the system. Its test shows [at the end](#testing) that the others did not change.

| System | What it does | Numbers | Who |
|---|---|---|---|
| `Pouncing` | Leaping at prey | `Pounce` in `load` | Utahraptor, Chimerarachne, Compsognathus, Smilodon |
| `Holding` | Holding prey after a leap or with `SEIZE`, with strikes at fixed ticks | `hold()` | Utahraptor, Pulmonoscorpius, Smilodon |
| `Stinging`, `Venom` | A needle: torpor for dinosaurs, effects for everybody else | `sting()` | Pulmonoscorpius |
| `Hiding` | Staying hidden until prey is close: in the ground with the `BurrowGoal`, sneaking up on it with the `StalkGoal`, or in the water with the `AmbushGoal` | `hide()`, with a `Burrow`, a `Stalk` or a `Lurk` | Pulmonoscorpius; Smilodon; Deinosuchus |
| `Noticing` | How close somebody who treads softly has to come until a wild one notices him. All goals that look for players, prey or danger ask it | `quietness()` | Smilodon, Deinosuchus |
| `HandFeeding`, `LostGoal` | Winning over the wild young of mammals, and how those behave without their parents | `Mammal` in `load` | Smilodon, Mammoth, Megaloceros |
| `Sexes`, `Dimorphism` | How males and females look, how strong they are and how they attack. `Dimorphism` is asked by growing, stamina, attacks, charging and hit boxes, so nobody else has to know about it | last argument of `load` | Megaloceros |
| `Shedding` | Losing something and growing it back | `Shed` in a `Look` of `Sexes` | Megaloceros stag |
| `Overlay` | A picture over the skin under a condition | in `DinoModClient` | Megaloceros: spots, velvet |
| `RearguardGoal`, `DefendYoungGoal` | For a herd that runs: one covers it, and some fight for the young | when he is brave, how close is too close | Megaloceros |
| `SparGoal`, `PlayGoal` | Two measure their strength; the young jump | who is ready | Megaloceros |
| `PackHunt`, `ShieldYoungGoal` | Who of a herd attacks, and who stands around the young. The goal comes right before the one that attacks | how many attack, how far apart they stand | Mammoth, Brachiosaurus. `PackHunt` also for all packs |
| `Victims` | Who a leap, a grab or a sting gets, and who is never one | none | everybody with one of those |
| `Harvesting` | Something from a tame one, for a tool, with a pause, shorter for those that are well fed if it `needsFood` | `harvest()` | Pulmonoscorpius, Mammoth |
| `Work`, `WorkGoal` | A job at the work antenna. What it does there is one `Chore` each: `DigChore`, `CollectChore`, `FellChore` | `job()`, and a `Haul` for what it carries in sight | Parasaurolophus; Compsognathus; Mammoth |
| `TreeBreaker` | What belongs to a tree, and breaking it, with the logs for the inventory if it `gathersWood` | `breaksTrees`, `gathersWood()`, `tramples()` for those that walk small ones down all the time | everybody big; Mammoth; Brachiosaurus |
| `Riding` | Who sits where, who may get on, and who steers | list of seats in `Mount` | everybody; two on the Mammoth, four on the Brachiosaurus |
| `Collecting` | Finding things that lie around, claiming and picking them up. For the antenna and for the herd (`CollectGoal`) | reach of its mouth | Compsognathus |
| `Stealing` | Food out of a player's inventory with a leap, and what is in its mouth | `steal()` | Compsognathus |
| `Perching` | Sitting on the shoulder of its owner | `perch()` | Compsognathus |
| `AlarmGoal` | Noticing danger: a wild one calls its herd, a tame one warns its owner, from the ground, with a rider or from a shoulder | when it is awake, and a `Shyness` if it also runs from players | Parasaurolophus, Compsognathus, Megaloceros |
| `Pockets` | The inventory, with fewer slots without a saddle | `slotsWithoutSaddle()` | Compsognathus |
| `Grasping`, `GrabGoal` | Carrying prey: through the air in claws, in a trunk that throws it, or in the jaws | `grasp()`, with `Claws`, a `Trunk` or `Jaws` | Argentavis; Mammoth; Deinosuchus |
| `Lunging`, `LungeGoal` | Throwing itself at prey with its jaws, out of the water or on land, and seizing it | `Jaws` in `grasp()` | Deinosuchus |
| `Drowning`, `DrownGoal` | What happens to prey in the jaws: dragging it into the water, rolling with it, shaking it, letting go or eating it | `DeathRoll` in `Jaws` | Deinosuchus |
| `RivalGoal` | Two species that fight when they meet, until one gives up | entity type tag `<species>_rivals`, and how close | Spinosaurus, Deinosuchus |
| `GuardNestGoal` | Warning, and then attacking, whoever stays at its [wild nest](SPAWNING.md#the-family) | none | All, added by `DinosaurEntity` |
| `BaskGoal`, `ReturnToWaterGoal`, `Shore` | Lying in the sun at the bank, going back into the water, and finding it | how far it goes | Deinosuchus |
| `Striking`, `BlowGoal` | Blows that hit everything in an area once: arcs of a neck, jaws or a tail in any direction, rings around the feet. `Striking.start` takes whatever reaches a target, and a rider swings to where he looks. The goal is for those that have nothing else, all others call `start` in their own | `blows()`, with damage as a multiple of its attack damage, and `Ticks` if the same animation hits at another moment | Brachiosaurus; Deinosuchus |
| `Browsing`, `BrowseGoal` | Eating leaves from treetops, and bending the neck for each height. `NeckReach` measures where the mouth gets to | `browse()`, `neckBones()` | Brachiosaurus |
| `Stations` | Chest, crafting table, furnace and bed on a saddle, and changing seats: what somebody looks at, using, saving and dropping it. `StationAim` is the player's side | `saddleStations()` | Brachiosaurus |
| `SaddleLayer` | What shines on a saddle, also at night | a picture `<species>_saddle_glow.png` next to its texture, and `saddleEmbers()` for bones that only glow while the furnace burns | Brachiosaurus |
| `Charging` | Running things over | `Charge` in `load` | Triceratops, Megaloceros stag |
| `Bleeding` | Wounds that go on bleeding | called in `afterStrike` | Allosaurus, Smilodon |
| `AnimalBody`, `AnimalSpecies`, `AnimalAnimator` | Everything a [remade animal](#the-next-remade-animal) has on top of vanilla's: moves, coats, leaving by itself, drawing | `AnimalSpecies.load` | Dodo |
| `Replacements` | Who comes instead of vanilla's animals | one line each | Dodo |
| `Flying`, `Diving`, `Stranding` | Air, water, and out of it | `Flight`, `Dive` in `load` | Pteranodon, Argentavis; Spinosaurus, Megalodon, Deinosuchus; Megalodon |

- What the strikes of `Holding` do besides hurting goes into `afterStrike`, with `action()` as `PIN`. A snarl or a jerk in between that does not hurt goes into `onActionTick`.
- `afterStrike` also runs for what a leap hits but cannot hold, with `action()` as `LAND`.
- **A new goal that notices somebody from a distance** asks `Noticing.slipsPast` with its own distance. Without that, riding quietly is worth nothing there.
- **What an animal costs in a herd** is `DinosaurSpecies.herdPoints`: the size of its eggs, or what its `Mammal` says.
- How fast a target moves is measured by `Quarry`. Players do not report their speed to the server.
- `isTimid()` is true for whoever runs instead of fighting: newborns, and wild young mammals.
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
| `HitTest_megaloceros.java` | `Sexes`, `Shedding`, `males` in a spawn rule, `RearguardGoal`, `DefendYoungGoal`, `SparGoal`, charge, kick, jump and fall with a rider |
| `HitTest_reach_food.java` | `ScavengeGoal`: how long every species needs to reach food, as an adult and as a newborn. Compare with a run from before the change |
| `HitTest_giant_trip.java` | Walks through plains and savannas until a whole herd of the rare giants has come by itself, and counts everybody. Needs `DINO_LEVEL=normal` |
| `HitTest_scorpion_desert.java` | Whether wild scorpions find places to appear and to hide. Needs `DINO_LEVEL=normal` |
| `HitTest_places.java` | For the spawn rules outside caves: how many places around a player fit, and how many of those nobody sees. Needs `DINO_LEVEL=normal` |
| `HitTest_newcomers.java` | Who comes by itself in swamps, deserts, plains, snowy plains and taigas. Needs `DINO_LEVEL=normal` |
| `HitTest_blows.java` | The blows of a ridden Deinosuchus: which one for which look, whom it hits |
| `HitTest_commands.java` | The commands the owner gets to try, as a player, with their answers |
| `HitTest_cost.java` | What 60 wild dinosaurs around one player cost per tick, and which of our methods the time goes to. Compare two sets of species within one run, the computer can be twice as slow half an hour later |
| `HitTest_boxes_full.java` | The hitboxes of all adults, to compare two versions, see [BABY_GUIDE.md](BABY_GUIDE.md#checking) |

## Numbers

- **Movement box** (`sized`): square, just wide enough to reach the middle of each foot, and up to the back. Head and tail stick out on purpose. A bigger box makes him float at ledges.
- **Speeds follow the animation.** The natural speed of a run is its stride divided by its length. Pick the attributes so he really moves about that fast, or the legs look rushed or slow.
- Blocks per tick are `(MOVEMENT_SPEED * modifier)² * 2.16`. Use `groundSpeed` and `speedModifierFor` instead of guessing.
- **Seat:** the point where the rider sits, in pixels of the resting model, and which bone it moves with. The rider's position in the game ends up about 0.6 blocks lower than that. That is right.
- **Hit regions** list bones, and every listed bone needs cubes of its own. Long ones are split into up to three boxes. The Triceratops has 57 boxes, so do not list every small part.
- `HuntGoal.Reach` is measured from the center of the body, not from the head.
- **`closestPoint` is misleading between two giants.** It takes the nearest part of the body, which is often a tail, and that is somewhere else a moment later. The Ankylosaurus and the Tyrannosaurus backed away from it forever, and the Ankylosaurus also stood still and kept missing a Stegosaurus, whose tail was the only thing in reach. So he steps closer after a miss. `HuntGoal.placeToBite` looks for a part of the target where the jaws come down. In other goals aim at `target.position()` when it matters, like `TailFightGoal`.

- **Eight legs:** `FootPlanter` has two kinds of legs. With `left_leg_1` in the model it takes those of a spider, `leg_n`, `_knee`, `_shin` and `_foot` for four pairs: each bends in its own direction, and the body stays where it is, because they are long enough to reach down. Everybody else sinks to the lowest foot. The movement box of a spider is only its body, or it would not fit into a cave.

## Attacks

- `Attacks` says what a species does on the ground, and both riders and `HuntGoal` use it. A new move is a new `DinosaurAction` with the ticks in which it hurts, plus one line in `Attacks`.
- Young ones do not do everything. `DinosaurAction.from` has to know a new move that is not an attack, and fixed damage has to be multiplied with `growth().strength()`.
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
- `Footing` answers whether he can walk somewhere in a straight line, and `hasWall` whether something solid is the reason he cannot. Use them instead of testing blocks yourself.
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

## Testing

**While an animal is being built, test only this animal and only what you just wrote, on one loader, and keep it short.** `check_compile.py` in the tools folder compiles without Gradle.

Everything else runs once at the end, on the merged version, before it goes to `main`:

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
- **Traps of a test:** force the chunks. An animal has no hit boxes and is not known to the others before its first tick, so wait two ticks before you click or hit it. `clean()` leaves items lying. Each case starts where the last one left the random numbers. Whoever flees stops dead at the edge of the ticking chunks, about 175 blocks away, and nothing hurts it there.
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
