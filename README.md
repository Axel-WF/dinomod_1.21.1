# DinoMod

Dinosaurs for Minecraft 1.21.1, on Fabric and NeoForge through Architectury.

Open problems are listed in [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md). To make a new dinosaur, start with [docs/MODEL_GUIDE.md](docs/MODEL_GUIDE.md) and go on with [docs/CODE_GUIDE.md](docs/CODE_GUIDE.md).

## Run

```powershell
.\gradlew.bat :fabric:runClient
.\gradlew.bat :neoforge:runClient
```

## Build

```powershell
.\gradlew.bat build
```

Jars land in `fabric/build/libs` and `neoforge/build/libs`.

## Our own land

Choose the world type **DinoMod** when you create a world: large continents and biomes, wide plains, large rivers, and mountains up to 312 blocks high. Minecraft warns about experimental settings, as with every world type that is not its own. It has 33 biomes of its own, from redwood forests, taigas with giant spruces and groves of giant cherry trees to hot springs, tar pits and a bone desert. Every wood has a giant tree and a medium one, and 3 x 3 saplings grow into them, if there is enough room. They tip over when nothing connects them to the ground anymore. How it works is in [docs/WORLD.md](docs/WORLD.md).

## Vanilla mobs

The game rule `dinomodVanillaMobs` decides whether vanilla mobs still appear by themselves in the Overworld. It is **off in new worlds**, because our [small animals](#small-animals) have taken their place. A world keeps the value it was made with. See [docs/SPAWNING.md](docs/SPAWNING.md#vanilla-mobs).

- Turn it on under **More > Game Rules** while creating a world, or switch with `/gamerule dinomodVanillaMobs <true or false>`. Mobs that already live in a world stay.
- Chickens, cows, pigs, sheep, rabbits and fish never appear by themselves in the Overworld, with the rule on or off: ours do. Those that are there already, and those from spawn eggs, stay.
- Off means no animals, monsters, fish, villagers, patrols, traders or bee nests, nothing from vanilla mobs in spawners, and sleeping trial spawners. Mobs of other mods that spawn in the same ways stay away too.
- Spawn eggs, `/summon`, breeding, and golems and withers built by players still work. The Nether, the End and dimensions of other mods do not change.

## Settings

`config/dinomod.json` appears when the game starts for the first time. Change it and use `/dinomod reload`, no restart needed. On a server only the server's file counts.

| Setting | Changes | |
|---|---|---|
| `hunger.speed` | How fast they get hungry. 0 means never, but then wild ones do not hunt for food either | 0 to 100 |
| `hunger.starving` | Whether tame ones with an empty stomach lose health | true or false |
| `stamina.sprint_cost` | What sprinting and charging cost | 0 to 100 |
| `stamina.recovery` | How fast stamina comes back | 0 to 100 |
| `taming.speed` | How much every meal counts. 2 means half the food and half the time | 0 to 100 |
| `taming.sleep_time` | How long they stay knocked out | 0.1 to 100 |
| `breeding.mutations` | How often a baby has a new color and one more level. 20 means always | 0 to 100 |
| `fighting.wild_health`, `wild_damage` | Health and damage of wild ones | Health 0.1 to 100, damage 0 to 100 |
| `fighting.tame_health`, `tame_damage` | The same for tame ones | |
| `work.speed` | How often dinosaurs at a [work antenna](#work-antennas) find something | 0.1 to 100 |
| `world.dinosaurs` | How many wild ones there are. 0 means no new ones | 0 to 100 |
| `world.break_trees` | Whether the big ones break trees. The game rule `mobGriefing` has to be on as well | true or false |
| `levels.experience` | How much tame ones [learn](#levels) from what they do. What you give them always counts in full | 0 to 100 |
| `levels.birth_cost` | How much harder levels are for those born with a high one. With 1 they cost twice as much at 100, with 0 the same for all | 0 to 100 |
| `levels.highest_wild` | The highest level of wild ones | 1 to 100 |

- Numbers are factors: 1 is normal, 2 is twice as much, 0.5 is half.
- Minecraft allows no more than 1024 health, about 3 times that of a Tyrannosaurus.
- With a mistake in the file everything stays as it was, and `/dinomod reload` says what is wrong.
- Growth speed, breeding speed and vanilla mobs are game rules, so every world can have its own: [`dinomodGrowthSpeed`](#growing), [`dinomodBreedingSpeed`](#breeding) and [`dinomodVanillaMobs`](#vanilla-mobs).

## Wild dinosaurs

They appear by themselves in the Overworld, each species in its own biomes. Who lives where and how it works is in [SPAWNING.md](docs/SPAWNING.md#the-spawner).

- Land you enter for the first time, or after more than a day in the game, already has dinosaurs in it.
- Later ones appear out of sight: behind you, behind a hill, or too far away to see. Never closer than 48 blocks.
- Only on natural ground, and not where torches or other lights shine.
- Small ones are everywhere, those of medium size are common, and a large one is an event: about 20 to 5 to 1, see [SPAWNING.md](docs/SPAWNING.md#how-many).
- They leave when nobody was near for a day in the game. Tame ones, named ones, knocked out ones and those you have hurt stay.
- `/dinomod wildlife` says who is around and how much room is left. The game rule `doMobSpawning` turns new ones off.

### Wild nests

Every species that lays eggs has nests in its own biomes and in its own kind of place: the Argentavis on the highest peak, the Pteranodon at a cliff, the Spinosaurus at the water, the Chimerarachne in a cave. All of them are in [SPAWNING.md](docs/SPAWNING.md#in-the-world).

- They only appear in land that nobody has entered before.
- The parents live there with up to 3 eggs, in herds with a few others. One of them always guards the nest.
- **Come closer than 14 blocks and they roar.** Then you have 4 seconds to leave. Sneaking lets you get closer unnoticed.
- **Take an egg and both attack at once.** Sneak and right-click with empty hands for that.
- As long as both parents live there are new eggs, about 3 per hour. Break the nest and that is over.
- `/dinomod nest find <species>` says where the next one is.

## Adding or editing a dinosaur model

Sources live in `blockbench/` as Bedrock Entity projects.

- Export with **File > Export > Export Bedrock Geometry** to `common/src/main/resources/assets/dinomod/geo/entity/<species>.geo.json`.
- Save the texture to `common/src/main/resources/assets/dinomod/textures/entity/<species>.png`.
- Use box UV, and rotate bones rather than single cubes.
- Every model needs the bones `root`, `body`, `neck_lower`, `neck_upper` and `head`, and on each side `left_`/`right_` `thigh`, `shin`, `metatarsus`, `foot` and `toe_middle`. Species without legs leave those out and have a `walkStride` of 0.
- Hitboxes are built from the model: the species' entity class lists which bones can be hit, and as which region. Press F3+B in-game to see them (red head, green body, yellow legs, blue tail, purple wings, white horns, orange frill).
- `DinosaurSpecies.load` in the entity class ties the model, hitboxes and animations together, with everything that depends on the size of the animal:
  - `Physique`: legs, water depths, how much space it takes lying down, how high it jumps, whether it breaks trees, and in its `Agility` how fast it turns, speeds up and brakes.
  - `DinosaurSounds`: every sound with its volume and pitch.
  - `Mount`: how it carries a rider, see [Riding](#riding). Without a `seat` nobody rides it, and its saddle is only for carrying things.
  - `Attacks`: what it does when it attacks on the ground: `BITES` for meat eaters, and a move of its own for every plant eater, like `UPPERCUTS`. `stomps` also gives it a tail whip for whoever is behind it.
  - `Pounce`: how far it leaps and how hard it hits. `null` if it does not leap.
  - `Flight`: how it flies, see [Flying](#flying). `null` if it does not.
  - `Dive`: how it dives, see [Diving](#diving). `null` if it does not. `aquatic` is for those that [live in the sea](#living-in-the-sea). Its entity type also belongs in the tag `minecraft:can_breathe_under_water`.
  - `Charge`: how it runs things over, see [Charging](#charging). `null` if it does not.
  - `social`: whether it lives in packs or herds, which fight together.
  - `Mammal`: how its young are [won over by hand](#feeding-by-hand), instead of eggs.
  - `Sexes`: how males and females differ, if more than a symbol tells them apart, see [below](#males-and-females).
- What only some can do is a method of the entity class that returns their numbers, `null` for everybody else:
  - `hold()`: what it can [hold](#pouncing-and-packs), how long, and when that hurts (`Hold`, `Holding`).
  - `grasp()`: what it takes hold of and [carries](#carrying) (`Grasp`, `Grasping`).
  - `sting()`: what its needle does (`Sting`, `Stinging`).
  - `hide()`: how it [lies in wait](#scorpions) or [sneaks up](#ambushers) (`Hide`, `Hiding`).
  - `harvest()`: what a tame one [gives](#scorpions), for what, and how often (`Harvest`, `Harvesting`).
  - `withJob(...)` behind `DinosaurSpecies.load`: what it does for a [work antenna](#work-antennas).
  - `steal()`: how it [steals from players](#little-thieves) (`Steal`, `Stealing`).
  - `blows()`: attacks that hit [a whole area](#the-walking-base), instead of its bites or next to them (`Blow`, `Striking`).
  - `browse()`: how it eats leaves from [treetops](#the-walking-base) (`Browse`, `Browsing`).
  - `concussion()`: whether its blows make others [dizzy](#hot-heads) and knock dinosaurs out (`Concussion`, `Dizziness`).
  - `shake()`: how it [shakes trees](#hot-heads) (`Shake`, `Shaking`).
  - `saddleStations()`: what there is [on its saddle](#the-walking-base) for those who sit on it (`Station`, `Stations`).
  - `tramples()`: the biggest tree it walks down without noticing.
  - `bellyHeight()`: how tall somebody may be to walk around between its legs.
  - `neckBones()`: the bones that share the way it looks. Three of them, unless its neck has more.
  - `newbornSize()`: how big its babies are, compared to an adult.
  - `perch()`: where it sits on [your shoulder](#little-thieves) (`Perch`, `Perching`).
  - `quietness()`: from how far away others [notice](#ambushers) it, compared to anybody else (`Noticing`).
  - `handTaming()`: how even grown ones are won over [by hand](#feeding-by-hand) (`HandTaming`, `HandFeeding`).
  - `foodEggs()`: which eggs to eat a female lays without a mate, and how often (`FoodEggs`, `FoodLaying`).
  - `nestDefence()`: whether the parents, the whole family or nobody attacks a thief (`NestDefence`).
  - `withPockets(...)` behind `DinosaurSpecies.load`, and `saddleLoad()`: for those that need their saddle to carry more, and what of it only shows while it is full.
- Lengths there are in blocks at scale 1, and the game multiplies them by the dinosaur's `scale` attribute. The normal scale of the Utahraptor, the Parasaurolophus, the Argentavis, the Chimerarachne, the Pulmonoscorpius, the Smilodon, the Doedicurus, the Ichthyosaurus and the Megaloceros is 0.7 (that of its hinds 0.62), that of the Pachycephalosaurus 0.7 as well (females 0.65), that of the Dodo as well, that of the Compsognathus 0.5, that of the Archelon 0.77 (males 0.7) and that of the Deinosuchus 1.2, set in `createAttributes`, so their real lengths are divided by it in their entity classes. Speeds and step height are not scaled.

## Colors

Every dinosaur has up to six color regions. Paint the texture in full color, and add a region map of the same size that says what can change color:

- `textures/entity/<species>_regions.png` uses one plain color per region: 1 red `#FF0000`, 2 green `#00FF00`, 3 blue `#0000FF`, 4 yellow `#FFFF00`, 5 magenta `#FF00FF`, 6 cyan `#00FFFF`. Leave everything else transparent, and it keeps its painted color.
- The game takes the shading from the painted texture. The lightest scales of a region get the color itself, the others darker shades of it.
- The species' `ColorPalette` lists the colors each region has in the wild and how common they are. The first one is the default. `DinosaurColor` has all colors, including some that never appear in the wild.
- For the Tyrannosaurus: 1 upper coat, 2 lower coat, 3 stripes, 4 spikes and brows, 5 eyes, 6 claws. His teeth always stay ivory.
- For the Utahraptor: 1 upper coat, 2 lower coat, 3 stripes, 4 feathers, 5 eyes, 6 claws. His teeth keep their own ivory.
- For the Pteranodon: 1 upper coat, 2 lower coat, 3 markings, 4 wing skin, 5 eyes, 6 crest.
- For the Spinosaurus: 1 upper coat, 2 lower coat, 3 bands, 4 sail and fins, 5 eyes, 6 claws and teeth.
- For the Megalodon: 1 back, 2 belly, 3 stripes and fin tips, 4 fins, 5 eyes, 6 teeth.
- For the Mosasaurus: 1 back, 2 belly, 3 speckles, 4 saddles on the back, mask and edges of the fins, 5 eyes. Always as a set: blue-grey in a third of them, sand with brown stripes, green, black and white or rusty, and one in 46 is black and crimson.
- For the Elasmosaurus: 1 back, 2 belly, 3 bands of the neck, 4 mask and tail fin, 5 eyes. Always as a set: blue-grey, sea green, navy, sand or nearly black, and one in 50 is pale with a coral mask.
- For the Dunkleosteus: 1 flank, 2 belly, 3 dark back and tips of the fins, 4 armor of bone, 5 eyes. Always as a set: grey with a rusty armor in a third of them, blue, brown, green or iron grey, and one in 26 is black with an armor like bone and red eyes.
- For the Ichthyosaurus: 1 coat, 2 belly, 3 dark back and fins, 4 stripe and edges of the fins, 5 eyes. Always as a set: sea green in a third of them, deep green, steel, slate or with a belly of sand, and one in 29 is rose.
- For the Archelon: 1 skin, 2 belly and spots, 3 shell, 4 rim and ridge of the shell, 5 eyes, 6 beak. Always as a set: moss green in a third of them, deep blue, swamp green, dark grey, seldom charcoal with a white belly, and one in 29 is rose.
- For the Triceratops: 1 upper coat, 2 belly, face and lower legs, 3 spots, 4 front of the frill, 5 eyes, 6 horns, beak and claws.
- For the Parasaurolophus: 1 upper coat, 2 belly and lower face, 3 back, stripes and spots, 4 crest and comb, 5 eyes, 6 bill and hooves.
- For the Ankylosaurus: 1 upper coat with its bands, 2 belly, lower face and inner legs, 3 head shield and rings on the tail, 4 spikes, horns and club, 5 eyes, 6 beak and claws.
- For the Stegosaurus: 1 upper coat, 2 belly, lower face and inner legs, 3 stripes and the feet of the plates, 4 plates, 5 eyes, 6 beak, claws and tail spikes.
- For the Allosaurus: 1 upper coat, 2 lower coat and light rings on the tail, 3 stripes, 4 horns over the eyes, 5 eyes, 6 claws and teeth.
- For the Argentavis: 1 coat, 2 breast and the bands under the wings, 3 long feathers of wings and tail, 4 mane and edges of the feathers, 5 eyes, 6 beak and feet.
- For the Chimerarachne: 1 armor, 2 underside, 3 pattern and joints, 4 bands, 5 eyes, 6 fangs and claws. Its wild colors only come in sets (`ColorPalette.oneOf`): dark grey, blue-green in one of four, and seldom amber.
- For the Pulmonoscorpius: 1 armor, 2 underside, 3 plates on the back, 4 bands and spikes, 5 eyes, 6 claws and needle. The same goes for its colors: night blue with teal, pale sand in about one of four, brown in one of seven, and seldom black with red. Region 3 glows in the dark.
- For the Compsognathus: 1 coat, 2 face and belly, 3 mask, tip of the tail and fringe, 4 patch on flanks and arms, 5 eyes, 6 snout, legs and claws. Brown, grey or olive, each with the patches that stand out on it.
- For the Dodo: 1 plumage, 2 belly, 3 pattern, 4 beak and legs, 5 eyes. Brown in six of ten, otherwise grey, and seldom white, always as a set.
- For the other [small animals](#small-animals) the comment above their colors in `SimpleAnimals` says what each region is. Their colors come in sets as well. Where it snows, the Nuralagus is white (`inSnow`).
- For the Smilodon: 1 coat, 2 belly, face and inner legs, 3 spots, 4 mane and tip of the tail, 5 eyes, 6 teeth and claws. Its colors come in sets as well: fawn in nearly half of them, grey in one of five, red-brown in one of six, sandy in one of ten, and seldom white or nearly black.
- For the Deinosuchus: 1 upper coat, 2 belly, 3 bands, 4 plates, 5 eyes, 6 claws. Its colors come in sets: mud-brown in half of them, olive in one of five, green in one of eight, nearly black in one of eight, and seldom sand.
- For the Mammoth: 1 long hair, 2 chin, inner legs and shorn skin, 3 dark strands, 4 mane, hump and crown, 5 eyes, 6 toenails. Brown in nearly half of them, red-brown in a quarter, dark in one of five and seldom blond, always as a set. The tusks belong to no region and stay ivory.
- For the Megaloceros: 1 coat, 2 pale parts, 3 dark parts, 4 mane, 5 eyes, 6 hoofs. Chestnut in nearly half of them, brown in a quarter, rust, dark grey and seldom white, always as a set. Antlers, velvet and the spots of the calves belong to no region.
- For the Doedicurus: 1 shell, 2 skin, 3 horn on tail and club, 4 spikes, 5 eyes, 6 claws. Sandy brown in half of them, grey in a quarter, red-brown in one of five and seldom pale, always as a set.
- For the Brachiosaurus: 1 coat, 2 underside, 3 blotches, 4 crest and the ring around the eyes, 5 eyes, 6 claws and teeth. Slate blue in four of ten, brown in one of five, dark grey or olive in one of six each, and seldom pale, always as a set.
- For the Quetzalcoatlus: 1 coat, 2 belly and beak, 3 dark skin and wing tips, 4 wing skin, 5 face, 6 crest and throat. Golden in half of them, dark brown in one of four, grey in one of six, and seldom white, always as a set. His eyes are always amber.
- For the Pachycephalosaurus: 1 coat, 2 belly and throat, 3 back and bands, 4 ring of the dome, 5 eyes, 6 beak and claws. Green like ferns in nearly half of them, sandy in a quarter, grey-blue in one of seven, mossy in one of nine and seldom black with red, always as a set. Dome, knobs and spikes belong to no region, and only males have the ring.
- Pictures that only show now and then, like the spots of the calves, are an `Overlay` in `DinoModClient`, with its own picture `<species>_<name>.png` and a condition. They lie over the colors and under the wounds.

Try them with `/dinomod color <targets> random` or `/dinomod color <targets> <region> <color>`.

## Wounds

Every dinosaur shows how much health it has left. From about 90% on there are scratches, then bites and open cuts, and near death blood runs down its sides. As it heals they go away again. Color and saddle do not matter.

- `textures/entity/<species>_wounds.png` holds all of it in one picture, with one pixel per UV unit, so usually half as big as the skin.
- The color of a pixel is what you see. Its alpha says when: 255 shows in the first of 8 steps, and every later step is 24 lower (231, 207, down to 87). Leave everything else transparent.
- Leave out eyes, teeth, claws, horns and the inside of the mouth.
- `WoundTextures` makes the steps from it, and `WoundLayer` draws them between the skin and the saddle.

## Animations

Animate in the same Blockbench project, then export with **Animation > Export Animations** to `common/src/main/resources/assets/dinomod/animations/entity/<species>.animation.json`.

- Needed: `animation.<species>.idle`, `walk`, `run`, `roar`, `bite`, `bite_low`, `bite_run`, `eat`, `fall`, `sleep`, `wake`, `stir`, `groggy`, `swim` and `swim_idle`. `pick_up` is for those whose bite is no bite, like the paw of a Smilodon: it plays when they take food from the ground. A trunk needs `grab`, `hold` and `throw`, wool that can be shorn `shake`, and felling trees `fell`, `load`, `haul` and `unload`. The Brachiosaurus has `neck_sweep_left` and `_right`, `tail_whip_left` and `_right`, `stomp` and `stomp_ridden`, and his `graze` is for treetops, with `graze_low` for the ground. Turtles that bury their eggs need `dig`, `lay`, `cover` and `pant`. `nuzzle`, the `slide` of the Deinosuchus and the `sting_run` of the Pulmonoscorpius are made, but not used yet. Species that leap also need `pounce`, `land` and, if they hold their prey down, `pin`, and species that fly `take_off`, `touch_down`, `fly`, `glide`, `hover`, `dive`, `slam`, `bite_fly` and `tumble`, and species that dive `dive`, `dive_idle` and `bite_swim`. Species that live in the sea need `roar`, `bite`, `bite_swim`, `eat`, `fall`, `sleep`, `wake`, `stir`, `groggy`, `swim`, `swim_idle`, `dive`, `dive_idle`, `breach`, `thrash`, `stranded` and `gasping`. The Triceratops, the Mammoth and the Megaloceros have `uppercut` and `uppercut_run` instead of the bites, and species that charge also need `scrape`, `charge`, `toss` and `dazed`. The Parasaurolophus has `stomp`, `tail_whip` and `tail_whip_run` instead of the bites, and also `warn` and `graze`. The Ankylosaurus and the Stegosaurus have `spin`, `tail_whip`, `tail_whip_run`, `warn` and `graze`. `spin` turns the bone `root` around, which turns the dinosaur himself. Flyers that carry prey also need `grab`, `carry` and `drop`, which only move the legs: in `grab` the claws are open from 0.25 seconds on and shut at 0.40, and in `drop` they open at 0.15. Those that reach out for prey to hold it need `seize`, which ends in the first pose of `pin`, and the claws close at 0.40. Those with a needle need `sting`. Those that dig themselves in need `dig_in`, `buried` and `dig_out`, which end and start in the pose of `buried`: the game does not move them down, the animation does. Two that spar need `spar_start`, `spar` and `spar_end`, those that lose something `shed`, and young ones that play `leap`. `stamp` is a second warning. Those that sneak up need `stalk` and `stalk_idle`, which start in the same pose, and `growl`. Silk takes `silk`, `silk_run` and, for listening, `sense`. Those that sit on a shoulder need `shoulder` and `shoulder_call`, and those that run off with loot `carry`. The Doedicurus has `spin` and `tail_whip_left` and `_right` for his club, `mine_low`, `mine_mid`, `mine_high` and `mine_club`, `hide_start`, `hide` and `hide_end`, `curl`, `roll`, `uncurl` and `dazed`, and `somersault` for the young ones. Young ones that eat from a hand under water need `take_food`, `shy` and `leap`.
- `peck_up` and `swallow` are for swallowing small prey: the second one starts in the last pose of the first. `net_grab`, `net_drop` and `carry` only move the legs of a flyer with a net, and `fly_carry` and `hover_carry` replace `fly` and `hover` with somebody in it. `wing_blow` is a blow with a folded wing. The `threat`, `stalk` and `stalk_idle` of the Quetzalcoatlus are made, but not used yet.
- For one that lurks and drags its prey into the water: `lurk`, `lurk_swim`, `lunge`, `lunge_miss`, `drag`, `drag_swim`, `drop`, and the roll in three parts: `death_roll_start`, `death_roll` and `death_roll_end`. Every turn of the roll takes 0.8 seconds, all three have to meet in the same pose, and the last one ends upright.
- `sunbathe` is an endless one, for the `BaskGoal`. `snap_left`, `snap_right`, `tail_whip_left` and `tail_whip_right` are for its `blows()`.
- Only rotation and position keyframes with plain numbers work, linear or smooth. No scale, no Molang.
- Walk and run stay in place, and both start as the right foot lands. The species' `walkStride` and `runStride` say how many blocks one cycle covers; the game speeds the cycle up or down to match how fast the dinosaur really moves, and mixes from walk to run as he gets faster.
- In attacks, moving the `root` bone forward moves the dinosaur itself. The bites use this to lunge. Up, down and sideways the root does nothing, so use `body` for that.
- Bites and other attacks hurt whatever the head or the horns touch during the ticks listed in `DinosaurAction`.
- `charge` is a third gear after walk and run, for running with the head down. It starts as the right hind foot lands and has its own `stride` in `Charge`. `toss` plays on top of it.
- Whatever has its `finger_middle` on the ground stands on four feet, and the game rests all four on uneven ground (`FootPlanter`).
- `bite_run` plays on top of the run, so leave out the `root`, `body` and leg bones. The same goes for `tail_whip_run`, which only moves the tail, and `warn`, which only moves the neck and the head.
- `fall` has to end, and `wake` has to start, in the first pose of `sleep`. Those three need a key for every bone that any walking or idle animation moves. Lying hitboxes are sized from that same pose.
- `stir` is added on top of `sleep` when he is about to wake up, and `groggy` on top of standing and walking when he is about to pass out.
- In `pounce` the feet leave the ground at 0.40 seconds, and the flying pose has to last until the end. The game moves the body and cuts the animation off when it lands. `land` and `pin` start in that flying pose. In `pin` of the Utahraptor the prey lies 1.2 blocks in front of the centre (at scale 1, like the model), and the jaws shut at 0.70, 1.50 and 2.30. That of the Pulmonoscorpius stands 3.25 blocks away and is stung at 1.20 and 2.20. That of the Smilodon lies 2.6 blocks away and is bitten at 2.30. The numbers are in `Hold`.
- `swim` and `swim_idle` replace the whole pose while the water carries him, `swim_idle` when he drifts. The species' `swimStride` says how many blocks one beat of the tail covers, to one side and back.
- The water has to reach the same height in both: `swimDepth` in `Physique`, measured from the feet of the standing model (114 pixels for the Tyrannosaurus, 41 for the Utahraptor, 23 for the Pteranodon, 117 for the Spinosaurus, 72 for the Megalodon, 77 for the Mosasaurus, 27 for the Ichthyosaurus, 32 for the Archelon, 29 for the Elasmosaurus, 56 for the Dunkleosteus, 82 for the Triceratops, 60 for the Parasaurolophus, 58 for the Ankylosaurus, 68 for the Stegosaurus and the Allosaurus, 26 for the Argentavis, 20 for the Chimerarachne, 19 for the Pulmonoscorpius, 14 for the Compsognathus, 10 for the Dodo, 46 for the Smilodon, 78 for the Mammoth, 62 for the Megaloceros, 56 for the Deinosuchus and the Quetzalcoatlus, 16 for the Doedicurus, 182 for the Brachiosaurus, 43 for the Pachycephalosaurus). In water less deep than that he stands and walks.
- `dive` and `dive_idle` take their place under water, so all four start in the same phase, and `dive` is as long as `swim`. How far one beat takes it there is the `stride` in `Dive`. `bite_swim` plays on top of them, like `bite_run`.
- Species that jump also need `jump` and `jump_land`. `jump` is not played but picked by vertical speed: its start is leaving the ground, its middle the highest point, and its end coming down. It replaces the whole pose, also when falling off a ledge. `jump_land` is added on top after touching down.
- In the air and under water the game tilts the whole body along its way and into its curves (`Attitude`), so `fly`, `glide` and `dive` keep it level. `hover` has its own angle.
- `fly` and `hover` start with the wings in the same place, so they can be mixed at any point. `take_off` leaves the ground at 0.40 seconds and ends in the first pose of `fly`, `touch_down` starts in the first pose of `hover`, and `slam` in that of `dive`. Wings only fold and unfold in those three.
- `bite_fly` plays on top of the others, like `bite_run`. `tumble` loops while it falls unconscious.
- Wing hitboxes cover the bones on the ground and the skin in the air. The skin is a bone with a single flat cube, right under the bone that spreads it.
- Eyelids (`left_eyelid`, `right_eyelid`) hide inside the head. To close them, move them 0.7 outwards and 4 down, 1.25 down on the Utahraptor, 1 outwards and 3.5 down on the Spinosaurus, 1 outwards and 4.5 down on the Triceratops, 1 outwards and 1.5 down on the Parasaurolophus, 1 outwards and 2.4 down on the Ankylosaurus and the Stegosaurus, or 1 outwards and 4 down on the Allosaurus. On the Pteranodon it is 0.7 outwards, and on the Argentavis 0.8 outwards and 2.85 down. The Megalodon's are the white skin over his eyes: 2.9 outwards. The Mosasaurus moves his 1.9 outwards. The Ichthyosaurus and the Archelon move theirs 3.35 outwards, the Elasmosaurus his 1, and the Dunkleosteus his 1.8 outwards and 2.5 down. The Pulmonoscorpius only has some on the first pair of eyes: 1 outwards, nothing down. On the Pachycephalosaurus it is 1.2 outwards. On the Compsognathus it is 0.9 outwards, 0.1 up and 1 forward, on the Smilodon 1 down and 1.3 forward, on the Mammoth 1.25 outwards, 3 down and 1.25 forward, and on the Megaloceros 1.2 outwards. On the Deinosuchus it is 1.05 outwards and 0.6 down. On the Brachiosaurus it is 1.25 outwards and 0.4 down. On the Quetzalcoatlus it is 1.1 outwards and 0.3 down. On the Doedicurus it is 1 down and 1.35 forward.
- `eat` only moves the jaw, because it plays both standing and lying down.
- For small peaceful ones: `flutter` is an endless one that plays by itself while it falls. Whoever has it also falls slowly. `stare`, `trip`, `dance`, `sit` and `roost` (sleeping at night, `sleep` is for those that are knocked out) each have a goal, see [the shared systems](docs/CODE_GUIDE.md#shared-systems-who-uses-what). `dance`, `sit` and `roost` are endless.
- F3+T reloads animations for looks. Hitboxes and lunges need a restart.

Watch one in-game with `/dinomod animate @e[type=dinomod:tyrannosaurus,limit=1,sort=nearest] roar` (or `bite`, `bite_low`, `bite_run`, and for the Utahraptor `pounce`, `land` and `pin`).

## Knocking out

- Torpor is hidden. Tranquilizer arrows add 30, strong ones and the sting of a [Pulmonoscorpius](#scorpions) 60, doubled on the head and halved on the tail, and less when the bow is not fully drawn. At 1600 the Brachiosaurus passes out, at 1200 the Mosasaurus, at 1100 the Megalodon and the Deinosuchus, at 900 the Tyrannosaurus, the Quetzalcoatlus and the Elasmosaurus, at 850 the Spinosaurus and the Mammoth, at 800 the Triceratops, at 750 the Dunkleosteus, at 700 the Ankylosaurus, at 650 the Stegosaurus, at 500 the Archelon, at 450 the Allosaurus, at 300 the Argentavis and the Smilodon, at 280 the Ichthyosaurus, at 260 the Megaloceros, at 250 the Utahraptor, at 240 the Pachycephalosaurus, at 220 the Pulmonoscorpius, at 200 the Parasaurolophus and the Doedicurus, at 180 the Chimerarachne, at 170 the Pteranodon, at 25 the Compsognathus, and at 20 the Dodo. The other [small animals](#small-animals) need 5 to 35, and the Aurochs 220. Wings, horns, the frill, the crest of the Parasaurolophus and the armor of the Dunkleosteus count like the tail.
- The other way is a [Pachycephalosaurus](#hot-heads): its headbutts add torpor as well.
- Awake, it drains 2 per second, starting 5 seconds after the last dose. Knocked out, he sleeps for 10 minutes if nothing keeps him under.
- From 70% he runs from whoever drugs him, unless they are close enough to bite. He also runs when something he cannot reach keeps shooting him (`FleeGoal`).
- Knocked out in the air, he drops with his rider, and both take fall damage. Half way there he flies slower and sways.
- The signs: from half way he staggers, hangs his head and slows down. Asleep, he breathes faster, twitches and blinks when he is about to wake up.
- `/dinomod torpor set <targets> <amount>` changes it, and `/dinomod torpor log <true|false>` switches the chat messages. They are off at first.
- Narcotic: poppy + rotten flesh or a brown mushroom. Tranquilizer arrow: arrow + narcotic. Strong tranquilizer arrow: tranquilizer arrow + scorpion venom.

## Taming

- Right-click a knocked out dinosaur to open its inventory. It eats one item every 30 seconds, best food first.
- The Tyrannosaurus needs 30 meals, about 15 minutes, and the Utahraptor 10, about 5 minutes. The Pteranodon needs 10 as well and the Spinosaurus 25. Beef, porkchop and mutton are whole meals, other raw or cooked meat is half of one. The Pteranodon only eats fish: raw cod and salmon are whole meals, tropical and cooked fish half of one. The same goes for the Spinosaurus, who also takes raw meat for half a meal. For the Megalodon fish is only half a meal. The Triceratops needs 25 and eats plants: hay bales, pumpkins and melons are whole meals, wheat, carrots, potatoes, beetroots, melon slices and apples half of one. The Parasaurolophus needs 12: hay bales, apples and pumpkins are whole meals, wheat, carrots, potatoes, beetroots, melon slices, berries and kelp half of one. The lists are the item tags `dinomod:<species>_favorites` and `dinomod:<species>_foods`. The Ankylosaurus needs 20: hay bales, sweet berries and beetroots are whole meals, wheat, carrots, potatoes, apples, melon slices, glow berries, pumpkins and mushrooms half of one. The Stegosaurus also needs 20, and eats the same as the Triceratops. The Allosaurus needs 18 and the Argentavis 15, and both eat the same as the Tyrannosaurus. The Chimerarachne needs 10. It only takes raw meat, and spider eyes are whole meals, rotten flesh half of one. The Deinosuchus needs 30: beef, porkchop, mutton and prime meat are whole meals, fish and other meat half of one. The Brachiosaurus needs 35: hay bales, pumpkins, melons and apples are whole meals, leaves, wheat, carrots, potatoes, beetroots, melon slices, berries and bamboo half of one. The Quetzalcoatlus needs 25: raw cod, salmon, chicken, rabbit and prime meat are whole meals, other fish and meat half of one.
- They only sleep for 10 minutes, so the Tyrannosaurus needs narcotics: use the button in his inventory, or right-click him with one. Each adds 90 torpor, one more minute for him and more for smaller animals.
- Hurting him sets the taming back, and waking up undoes it. He goes to the player who last fed him or opened his inventory.
- Once tame, right-click switches between staying and following (one key tells [all of them](#everyone-else) at once, or lets them wander), and sneaking + right-click opens his inventory. With a saddle on, right-click gets on him instead. He fights for his owner, and eats from his inventory when he is [hungry](#food) or hurt. He never teleports to his owner, because looking after him is part of the game. Only those in [your herd](#your-herd) do, when they are lost.
- Following, he keeps a distance that fits his size, counted from the end of his body: 4 to 7 blocks of room between him and you. He runs as fast as you ride, a bit faster to catch up, and heads for where you are going. Several of them spread out around you, each in a place of its own, and stroll without walking over you. Stand under one for more than a second or two and he steps aside. He waits longer while you look at him, and stays while you use his inventory (`FollowGoal`, `Company`).
- The Pulmonoscorpius, the Compsognathus, the Archelon and the Dunkleosteus cannot be tamed like this, only by hatching their [eggs](docs/EGGS.md). Knocked out such a one eats nothing and shows nobody its inventory, but narcotics still keep it asleep. The same goes for the Smilodon, the Mammoth, the Megaloceros, the Doedicurus, the Ichthyosaurus, the Elasmosaurus, the Megalodon and the Mosasaurus, whose young are won over [by hand](#feeding-by-hand), and for the Dodo, who trusts you at any age.
- `/dinomod tame <targets>` tames dinosaurs right away.

### Feeding by hand

Mammals lay no eggs, and nobody ever tames a grown one. Once you have a pair, they can [have young of their own](#pregnancy). Their young learn to trust you (`HandFeeding`). So far those are the Smilodon, the Mammoth, the Megaloceros and the Doedicurus, and in the sea the [Ichthyosaurus](#the-first-mount-for-the-sea), whose young ones eat from your hand under water while the others watch, the [Elasmosaurus](#the-gentle-giant-of-the-sea), whose mother does not, and the Megalodon and the [Mosasaurus](#the-king-of-the-deep-sea), whose [pups](#pups-at-the-coast) live alone. A [Dodo](#dodos) is much easier: he is no mammal, but he eats from your hand at any age, also with others around. So do all other [small animals](#small-animals).

- Find one that is less than half grown. About every third pair of Smilodons has a cub, every third herd of Mammoths one or two calves, every second herd of Megaloceros as well, and more than half of the pairs of Doedicurus.
- **It only eats while no grown one of its kind is awake within 24 blocks.** Lure them away, put them to sleep with arrows, or fight them.
- Hold out food it does not eat, and it puffs smoke, and a line above the hotbar says what it eats, like "It eats fish".
- Then the cub stays where it is and whimpers (`LostGoal`). Come slowly: it runs from everybody who sprints, and from whoever hits it, but never far.
- Right-click it with its favorite food. A Smilodon wants beef, porkchop, mutton, raw meat or raw prime meat, 5 meals in all, a Mammoth hay, wheat, sweet berries or apples, 8 meals, and a Megaloceros apples, sweet berries, wheat or carrots, 6 meals. A Doedicurus wants carrots, potatoes, beetroots, wheat, sweet berries or apples, 10 meals. All of them chew for 2 minutes after each. Hearts and a message show how much it trusts you.
- Every hit by a player costs a meal. After a day without food it forgets one, and then another one every quarter of a day.
- Once it trusts somebody it may get older than half grown. With several players it goes to whoever fed it the most. After the last meal it follows, and grows up like any other baby.
- `Mammal` in `DinosaurSpecies.load`, or `handTaming()` for everybody else, has the numbers of a species, and `taming.speed` in the [settings](#settings) counts here as well.

## Food

- Every dinosaur has a food bar: next to the health bar in the inventory, and orange above the stamina while riding. It only empties while the dinosaur is loaded.
- A full stomach lasts 2 hours for a meat eater and 1 hour for a plant eater. A newborn gets hungry twice as fast, but fills up with a tenth of the food.
- Below 75% it looks for food, and eats until it is almost full:
  - **From its inventory**, best food first. Only tame ones do this. Every whole meal also heals 10 health, half a one 5.
  - **From the ground.** Throw a steak and it comes from up to 16 blocks away. One that was told to stay only takes what it can reach.
  - **Whatever it kills**, for meat eaters. A cow is 2.5 meals. Monsters and golems give nothing. A pack shares it.
  - **Grass**, for the Triceratops, the Parasaurolophus, the Pachycephalosaurus, the Ankylosaurus, the Stegosaurus, the Mammoth, the Megaloceros and the Doedicurus. The Mammoth and the Megaloceros also find it under snow. They graze for about 5 minutes until they are full, and then rest for about 12. Each mouthful is only 1% and turns the grass block to dirt, so a herd needs space. Tall grass and ferns go first. They also graze when told to stay, as far as the head reaches. With the game rule `mobGriefing` off the grass stays, but still feeds them.
  - **Whatever they peck up**, for the Dodo and the other [small animals](#small-animals). That leaves the grass as it is. Those in the water find something there.
  - **Leaves**, for the Brachiosaurus, see [The walking base](#the-walking-base). He grazes as well where there is no tree.
- A full stomach holds this many whole meals: Brachiosaurus 30, Megalodon and Mosasaurus 25, Tyrannosaurus, Deinosuchus and Elasmosaurus 20, Spinosaurus and Mammoth 18, Triceratops and Ankylosaurus 16, Stegosaurus 15, Quetzalcoatlus, Archelon and Dunkleosteus 14, Allosaurus 12, Parasaurolophus and Megaloceros 10, Doedicurus 9, Argentavis, Smilodon, Pachycephalosaurus and Ichthyosaurus 8, Utahraptor 6, Pteranodon, Chimerarachne and Pulmonoscorpius 5, Compsognathus and Dodo 1.
- Who is not [tamed while knocked out](#taming) has its food tags as well. A Pulmonoscorpius eats like a Chimerarachne, but no spider eyes. An Archelon likes seagrass, kelp and sea pickles best, and takes dried kelp, cod, salmon, tropical fish and ink sacs as well. A Compsognathus likes raw chicken, raw dodo, dodo eggs, rabbit and spider eyes best, and takes other meat, cod, salmon, sweet berries and melon slices for half a meal. Besides what [wins it over](#feeding-by-hand), a tame Smilodon takes chicken, rabbit and cooked meat for half a meal, a Mammoth carrots, potatoes, beetroots, melon slices, pumpkins, melons and glow berries, and a Megaloceros hay bales, potatoes, beetroots, melon slices, pumpkins, glow berries and mushrooms, and a Doedicurus hay bales, melon slices, pumpkins, glow berries, mushrooms and kelp. A Dodo takes wheat, beetroots, melon slices, sweet berries and glow berries for half a meal.
- Below 25% it gets slower and weaker bit by bit, down to 70% of its speed and half its damage. Its owner gets a message, and another one when the stomach is empty.
- A tame one with an empty stomach loses a sixtieth of its health every minute, so it dies after an hour. Not on peaceful. While its stomach is empty it also [grows](#growing) at half the speed. Wild ones get hungry as well, but always find enough to not get weak.
- `/dinomod food set <targets> <percent>` makes dinosaurs hungry or full. 0 is starving, 100 is full.
- `maxFood` in `DinosaurSpecies.load` is the stomach of a species, and `Food` does the rest. A species with a `graze` animation eats grass and needs the `GrazeGoal`, or the `PeckGoal` if it is small and leaves the grass alone. `DinosaurEntity.hunger()` goes from 0 for full to 1 for starving.

## Loot

What each species drops is in [docs/LOOT.md](docs/LOOT.md): meat, prime meat from the big ones, thick hide, bones, and a trophy like a tooth or a horn when a player or his dinosaur made the kill.

- **Big ones leave a carcass** (`Carcass`): the Tyrannosaurus, the Spinosaurus, the Allosaurus, the Triceratops, the Ankylosaurus, the Stegosaurus, the Megalodon, the Mosasaurus, the Elasmosaurus, the Dunkleosteus, the Archelon, the Mammoth, the Deinosuchus, the Brachiosaurus, the Quetzalcoatlus, the Parasaurolophus, the Megaloceros, the Smilodon and the Argentavis. Hit the body to cut it up: 2 items per hit with a sword or an axe, 1 with anything else, at most two hits per second. After 10 minutes it is gone, with all that is left in it.
- Its saddle and inventory drop right away.
- Hungry meat eaters come for the meat. Wild ones smell a body from 40 blocks away, and tame ones notice it within 16. They leave hide, bones and trophies, and never eat their own kind. A hungry hunter eats what lies there before it hunts again, and a pack shares. A body it cannot reach within a minute it leaves alone for five.
- Smaller ones drop everything at once, like any mob.
- Thick hide replaces leather in every saddle.
- Raw meat and raw prime meat can be cooked. For meat eaters raw prime meat is a whole meal, and the others are mostly half of one. The Spinosaurus prefers fish, so for him both raw ones are half a meal, and he does not take them cooked.

## Work antennas

A Parasaurolophus can gather berries and seeds for you, a [Compsognathus](#little-thieves) picks up everything that lies around, a [Mammoth](#mammoths) brings wood, and a [Doedicurus](#the-first-miner) stone and coal. The plan behind it is in [PROGRESSION.md](docs/PROGRESSION.md#work-antenna).

- Craft the antenna from 3 copper ingots and a smooth stone slab. Sneak and right-click a chest or anything else that holds items to stick it on, also from other mods.
- Right-click the antenna and click a dinosaur in the list. Click it again at the top to send it away.
- It works up to 24 blocks around, brings everything to the container, and eats some of it. While it works it does not follow you.
- The Compsognathus carries 16 things at once, or 64 with a basket. He leaves alone what a player threw away in the last 10 seconds, and two of them never run for the same thing.
- `WorkGoal` decides when somebody works and brings everything home. What he does out there is a `Chore`: `DigChore`, `CollectChore`, `FellChore` and `MineChore`. Each `Job` names one.
- The light is green when somebody works, yellow when nobody does, and red when the container is full.
- Players in the same `/team` can move each other's dinosaurs there.

## Your herd

A herd travels close around you and fights when you say so.

- Craft a Herd Station from 4 sticks, a bone, leather or thick hide, and 2 planks. Right-click it and choose your dinosaurs, like at the work antenna.
- There is room for **12 points**: small ones cost 1, medium ones 2 and giants 3. That is the size of their eggs. Of those that lay none, the Megalodon, the Mosasaurus, the Mammoth and the Elasmosaurus are giants, a Smilodon, a Megaloceros and an Ichthyosaurus cost 2, and a Doedicurus 1. Babies cannot join.
- **Tap H** while you look at an animal to send the herd at it. Tap it while you look at nothing, and they come back. Villagers, golems and pets take the wheel, so that you never hit them by accident.
- **Hold H** for the wheel, point at an order and let go. You keep walking meanwhile. They hear you from up to 64 blocks away.

| Order | What they do |
|---|---|
| Attack | Fight what you were looking at |
| Follow | Come with you, and stop fighting |
| Stay | Wait right there |
| Go home | Walk to the station you used last, and wait there. It has to be within 64 blocks |
| Add, Remove | Take the dinosaur you look at into the herd, or out of it |
| Passive | Never fight, unless you tell them to attack |
| Defensive | Fight whoever hurts you or them, and whoever you hurt. This is normal |
| Aggressive | Also attack monsters and wild hunters that come close, but never villagers, pets or players |

- They only hurt villagers, golems, pets and other players when those are their target, not when they stand next to it. A dinosaur you ride bites whatever is in front of it.
- They swim after you through rivers and lakes, and the big ones break trees when they fall behind. The others go around the trunks.
- Whoever is stuck or far behind for about 10 seconds turns up near you. Never in a fight, and not in another dimension, in the air or in the water.
- A dinosaur is either in the herd or at a work antenna.

### Everyone else

**The key J is for all your other dinosaurs within 64 blocks,** however many there are. Babies and those that fly or swim listen as well.

- **Tap J** and everybody stays where they are. That is the quick way out of a crowd that follows you.
- **Hold J** for the wheel:

| Order | What they do |
|---|---|
| Attack | All that can fight go for what you were looking at, and then back to what they did before. Never for villagers, golems, pets or your own dinosaurs |
| Wander | Stroll, graze and rest within 24 blocks of where they were told, without following you. They leave the grass as it is |
| Stay | Wait right there |
| Follow | Come with you |

- Whoever wanders does not hunt or fight for you, and only defends itself, like one that stays. Right-click it and it follows again.
- Ride one, lead it on a leash or carry it in a net, and it wanders around wherever you leave it.
- Those in your herd, at an antenna or in a pen do not listen, and neither do the [tiny ones](#critters), which take no orders, or whoever is knocked out, ridden or carried.

## Levels

Every dinosaur has points in up to nine stats, and its level is the sum of them. The plan and the numbers behind it are in [STATS.md](docs/STATS.md).

| Stat | One point gives |
|---|---|
| Health, stamina, food, torpor | +2% |
| Attack | +1.5% |
| Speed | +0.25%, on land, in water and in the air |
| Recovery | Heals and gets its stamina back 2% faster |
| Carrying | One more row in its inventory for every 10 points, up to 6 |
| Work | 1% faster at the antenna, and room for 1% more in its bag |

- **Look at one through a spyglass** to see its nature and its level: "Violent Triceratops, level 87". The nature is what it was born best at. It takes at least 10 points there, or it is Balanced.
- Wild ones have a level from 1 to 100. About half are below 30, and 1 in 20 is above 80.
- **Its inventory shows its points,** next to its health and food. Each bar has three parts: orange for those from birth, white for those from mutations, and blue for those from training. Point at a stat to see what it does. The arrow folds the panel away, and with JEI, EMI or REI it is folded from the start, because their lists are there as well.
- **Its young ones inherit** each stat from one of the two parents, with the orange and the white points. So the best baby takes the best of both, and may be born with more than level 100.
- **It learns** once it is a juvenile, up to 50 levels, and you give out a point for each with the + in its inventory:
  - From what it kills itself: 5 for a zombie, about 50 for a Triceratops, more for one with a high level. Young ones, tame ones, animals somebody has bred, players and golems give nothing, and mobs out of a spawner a fifth. After 20 monsters in the same place it learns less and less there, until some time has passed. You still get your own experience.
  - From carrying you somewhere: about 15 a minute, for slow ones and fast ones. Riding in circles gives nothing.
  - From [work](#work-antennas): up to 3 a minute.
- **You can give it your own experience:** right-click it with a bottle o' enchanting, or press the orb in its inventory to give it one of your levels.
- The first level costs as much as your own first one, and so on. All 50 together cost about 5400. Whoever was born with level 100 needs twice as much.
- Rows that close, because a saddle or points are gone, first empty into the others. The rest falls on the ground.
- Tiny ones like insects have no level. Dinosaurs from before there were levels got one when they were loaded: wild ones by chance, tame ones level 1 with a point to give out.
- `/dinomod level set <targets> <level>`, `/dinomod points set <targets> <stat> <born> [<mutated>] [<trained>]` and `/dinomod nature set <targets> <nature>` change all that.
- `Talents` are the points from birth, and an egg and the remains have them as well. `Levels` belongs to one dinosaur. A species only has the stats it uses (`DinosaurSpecies.stats()`).

## Compendium

A book with a page for every animal. It fills up with what a player does himself.

- **Everybody gets one** when he joins a world for the first time. Another one is a book and a feather. It opens with a right-click, or with a key from the controls while it is in the inventory. That key is on none until somebody chooses one.
- **What a player knows belongs to him,** not to the book. It survives his death, a lost book costs nothing but a new one, and everybody has his own.
- **It locks nothing.** Whoever does not want a book plays as before, and is not told about it either.
- **Left and right arrow, the mouse wheel** or the arrows on the page turn it. A right-click or Backspace goes back to all animals. Dragging turns the animal.

| Tab | Shows |
|---|---|
| Goals | The [stage](docs/PROGRESSION.md#stages) one is in, and three things to do next. They are only hints. Beside them the album begins, with all pictures of the [camera](#field-camera), the newest first |
| Animals | All of them, or only those of the land, sea, air, or the small ones. A black shape is one that nobody has seen yet |
| Trophies | Every trophy, found or as a sketch, and the skulls |
| Fossils | Whose bones lie in which land |

**Looking opens the page, pictures earn the skulls.** Each of these opens its own part of the page, in any order:

| Step | How | Shows |
|---|---|---|
| Seen | Get close and look at it | Name, land, size, and when that was |
| Watched | Be there when it does something: roar, sleep, eat, hunt, leap, have a baby. Or take a [picture](#field-camera) of it, also from far away | Facts, what it loves, both sexes, and what there is to photograph |
| Egg | Hold one of its eggs, or feed one by hand | What the egg needs, or how to win a young one over |
| Raised | One of yours grows up | Its strength and its saddle |
| Bred | Two of yours have a young one | The colors it can have |
| Found | Hold its fossil, and its trophy if it leaves one | Its skeleton beside it |

| Skull | Needs |
|---|---|
| Copper | Pictures for half of the places on its page, rounded up |
| Silver | Copper, an egg held or one fed by hand, and one raised |
| Gold | Silver, pictures for all places, a young one bred, and its fossil with its trophy |

- **Seeing and watching earn no skull.** A watched moment only shows what is worth a picture, and pointing at an empty place says how to get it. Hunters have one for a hunt, from the moment they choose their prey, and those that eat plants one for a fight. Below the pictures the page says how many there are, for example 2 of 6, and pointing at the line under the name shows what each skull still needs.
- **A click on a skull** at the top of the page takes it out of the book, each one once. It is a block for the museum, with the name of the animal and of its finder on the sign, and it is only there to show. No explosion breaks it, and it never disappears while it lies on the ground. The creative tab has those of the Tyrannosaurus, and `/dinomod skull <species> gold` gives any other.
- **Colors and sexes** can be clicked, and the animal on the page changes. A star is a color from a [mutation](#breeding).
- **From before:** whoever has already played gets what the game still knows when he opens it for the first time: the animals in his [herd](#your-herd) and those that are loaded, and the fossils and trophies he carries or has in his ender chest. All others follow as soon as he meets them again.

### Field camera

- **One of the first things an explorer needs,** because only pictures earn skulls.
- **Crafting:** first a camera lens: a glass pane with a gold nugget on the left, right and top, and redstone below. Then the camera: 3 gold ingots on top, the lens between two pieces of leather, and 3 planks of any wood at the bottom.
- **Hold use** to look through it, scroll to zoom up to 8 times, and attack to take a picture. It says who is in it, its level, what it does, and whether that is new.
- **Pictures fill the pages:** each page has up to six places, for example for its roar, its sleep or its nest. An animal that only stands there gives a portrait for the album.
- **Only one of each:** before a new picture takes the place of an old one, the game shows both and asks.
- **They are files on the player's own computer,** in `dinomod_pictures` in his game folder, one folder for each world or server. Nobody else gets them. On another computer they are missing, but not what he has learned with them.

### Computer

The same compendium on a big screen, for later in the game. It belongs to nobody: whoever uses it sees his own.

- **Crafting:** 2 [amber](#amber) blocks, 2 blocks of redstone, 3 iron ingots, a glass pane and a block of copper. It is two blocks wide and two high, and its screen shines.
- **All tabs of the book,** with everything on one page, and a **search** for names (click on it, or Ctrl + F).
- **An animal** stands there as a big hologram. Drag it to turn it, choose a pose, or show its real skin. Beside it are your own ones of this species: a click on a name shows what each of its [points](#levels) comes from.
- **My animals:** all tame animals you have, with level, nature, health and what they do, sorted as you like. The map shows where they are. Those that are not loaded are dim, and it says on which day they were seen last.
- **Family tree:** the parents and grandparents of every animal that was [bred](#breeding), all its brothers and sisters, and the eggs that are on their way. Blue is what comes from the father, amber what comes from the mother, and white what is new. Whoever is dead or belongs to somebody else is still in it.
  - The small blue arrows at a card lead to its other family, and the arrows below through all families.
  - Eggs are in it while they are within 6 chunks, in a nest there, or in your bag.
  - Animals that were born before there was this have empty places above them.

## Amber

- **Where:** in stone and deepslate between the heights of -16 and 80, most of it around 32. Under forests, jungles, taigas and swamps there is three to six times as much as elsewhere, but still less than diamonds. A stone pickaxe is enough.
- **Inside** 15 of 100 pieces is an insect, and inside 10 of 100 the **Amber Deinocroton**, a tick from the time of the dinosaurs. Amber with an insect counts as amber in every recipe.
- **Give the tick to one of a pair** with a right-click. Their next young ones have a [mutation](#breeding) twice as often, in 1 of 10 instead of 1 of 20. A second one, or one for the other parent, does not add anything.
- **For building:** a block out of 9 pieces, and 8 amber glass out of 8 glass and one piece.

## Remains

When a tame dinosaur dies, it leaves a small pile of bones that remembers its species, colors, sex, age, name and the [points](#levels) it was born with. Keep it: a machine to bring it back as a baby is [planned](docs/PROGRESSION.md#remains-and-cloning).

- Small ones leave it at once. Cut up the body of a big one to get it, or wait until it is gone. The chat says where it lies.
- Sneak and right-click with empty hands picks it up. Right-click says who it was.
- Show them on a [skeleton stand](#skeleton-stands).
- It never disappears, and fire, lava and explosions do nothing to it. Only the void destroys it, and breaking the pile in creative mode.

## Fences and gates

For pens like in Jurassic Park. The rest of the zoo is planned in [docs/ZOO.md](docs/ZOO.md), and what comes after it in the [roadmap](docs/ROADMAP.md).

- **Steel posts** string cables to each other by themselves, when they stand in a straight line with at most 5 blocks between them. 3 iron ingots make 16 posts.
- Use a post on another one to make it higher. Sneak to place it next to it instead.
- Break one piece of cable, and that whole row is gone. Right-click a post with an empty hand, and it strings all of its cables again.
- Nobody gets through the cables, but arrows and thrown food do.
- **Concrete base** is the low wall below the posts. They stand on anything else as well.
- **Steel gate:** put panels next to each other and on top of each other, and they are one gate. Right-click it or a post next to it with an empty hand, or use redstone. It rolls up into its top row, which stays closed, so build it one block higher than you need. It waits while somebody stands below it. A Tyrannosaurus fits through 7 blocks wide and 12 high.
- **Post lamps** go on top of a post, and shine at night or with redstone.
- **Warning signs** go on top of a post or on its side. Right-click with an empty hand for another picture.
- **Clear glass** shows no edges between two blocks, and no dinosaur breaks it. Melt normal glass once more in a furnace. Six blocks make 16 panes.
- **Aquarium glass** is thick glass for tanks. Water behind it shows no surface towards the glass, so you look right in, from outside and from inside. It shows a thin, pale grid between its blocks, and no dinosaur breaks it. Craft 8 from 8 clear glass around an iron ingot.


## Paddocks

- **Build a fence out of posts and cables that is at least 3 blocks high,** counted from the highest ground next to it. Nobody steps onto those, not even giants. Glass, walls and cliffs count as well from 4 blocks on, because giants step over 3. The station says so when a wall is too low. A gate counts as closed, even while it is open.
- **Paddock Station** (5 planks, 1 green dye, 2 iron ingots): put it outside, with its back to the fence and at most 4 blocks away from it. Right-click it and choose up to 12 of your dinosaurs, like at the work antenna.
- It tells you whether the pen is closed. If somebody makes a hole, it says where, and sparks show you the place. Sneak and right-click if you do not want a fence any more. It also says who needs more room.
- **Without a fence** it is an open park: they stay within 24 blocks. Sneak and right-click to change that to 16, 32 or 48.
- **Who lives there** strolls all over the pen, alone or with others, grazes and rests, and does not follow you or fight for you. Grass in a pen stays as it is.
- **Whoever is outside walks in** when a gate is open, also all around the fence. If all gates are closed, it turns up inside. So you can also choose one that stands next to the fence.
- **Hunters leave them alone** while the pen is closed, and they do not hunt what walks by outside. Nobody hurts anybody across the fence, not even a giant that reaches over it.
- **Feeding Trough** (5 planks): put food in it by hand or with a hopper. Everybody in the pen eats from it when hungry. It may also be a part of the fence, so that you can fill it from outside. Without one, meat eaters starve in there.
- **The board on the station** shows visitors who lives there, one species after the other: how many there are, males, females and young ones, and their favorite food. Everybody you gave a name gets a page as well, with species, sex and age.
- A dinosaur is in your herd, at an antenna or in a pen, never in two of them. Animals that never leave the water live in a [tank](#tanks), which the station looks after as well.

## Tanks

- **A tank is water that you closed in,** anywhere, also in the middle of the sea. Nothing marks it. Its walls can be of any block, and a lid is up to you.
- **Who lives in the water and is in there stays:** tame or wild, also the small wild ones of the sea that are gone otherwise. They swim calmly, do not jump out, are saved, and a tame one does not follow you as long as it is in there.
- **Nobody appears in a tank by himself,** and those in it take no room of the wild ones around it.
- **It has to be closed and built.** At least 8 sides of blocks in its walls, and one in 10, must be of blocks that do not grow like that: glass, planks, bricks, stone bricks, concrete and so on. So a pond, a flooded cave or a lake under ice is no tank.
- **At most 96 blocks long and wide,** and 130,000 blocks of water.
- **When a wall breaks,** they may swim out, and wild ones are ordinary wild ones again. It takes up to 20 seconds until they notice.
- **Small swimmers go home in a bucket.** Use a bucket of water on one, and use the full bucket to pour it out again, like vanilla's fish. It is who it was: colors, sex, age, health, level, name and owner. That works for the Leptolepis, Macropoma, Stethacanthus, Cephalaspis, Keichousaurus, Diplocaulus, Dactylioceras, Passaloteuthis, Eurypterus, Anomalocaris, Opabinia and Walliserops, but not for somebody else's. A wild one that you pour into the sea is one of the sea again, everywhere else it stays.
- **A Paddock Station works for a tank as well:** put it outside, with its back to the wall. It tells you how big the tank is, whether it is one, how many wild ones are in it, and for whom it is too small. You choose your tame ones that are in it, and its board shows them like those of a pen.
- **Giants need a lot of water,** about 45 x 45 blocks and 11 deep for a grown Megalodon, 55 x 55 and 12 deep for a Mosasaurus. They do not fit into a net: raise them in the tank from a pup, or let them swim there.
- **Whoever breathes air,** like the Mosasaurus, the Elasmosaurus and the Ichthyosaurus, comes up now and then in a tank.
- **Bigger ones fly home,** in the [net of a Quetzalcoatlus](#the-flying-truck).

## Skeleton stands

For a museum. A stand shows the [remains](#remains) of any dinosaur, or a [fossil](#fossils), in its real size, and gives them back unharmed whenever you want.

- **Skeleton Stand** (3 stone, 2 iron ingots, 1 copper ingot): a flat plate with a brass sign, on the ground or at a ceiling. Use it with the remains, or right-click it and put them into the slot.
- **Two looks:** its skeleton, or embalmed, exactly as it was alive, with its colors and mutations. Young ones stay small, and males and females look different. A Megalodon leaves only his jaws, and insects, crabs and trilobites an empty shell.
- **Poses:** standing, walking, running, swimming, flying, roaring, attacking or sleeping. Everybody has those that it had alive.
- **Turn it** in steps of 15 degrees, or by a quarter with shift.
- **On the plate or behind it:** big ones stand on the ground behind the plate, so that visitors find the sign. Small ones stand on it. One button changes that.
- **Hanging:** put the stand at the bottom of a block, and everybody who can fly hangs from it on wires. The others do not.
- **The sign** says name, species, sex and age.
- Explosions, fire and pistons do nothing to a stand, and hoppers take nothing out of it. If you break it, it drops the remains.
- A Tyrannosaurus is 23 blocks long and 11 high, so plan a big hall. For a pedestal build one below the stand.

## Holograms

An animal made of blue light that floats above its projector, turns slowly and moves.

- **Hologram Projector** (amber, 2 amethyst shards, 2 copper ingots, redstone, 3 iron ingots): right-click it and choose an animal. It gives light while it shows somebody.
- **Only animals whose page in your [compendium](#compendium) is golden.** In creative mode all of them.
- **As you like it:** male or female, its usual colors or a look you know, and the poses of a [skeleton stand](#skeleton-stands), but here they move. A roar comes again every few seconds.
- **Small or in real size:** small is about 2 blocks high. A Tyrannosaurus in real size needs a hall, and starts 2 blocks above the ground.
- Everybody can change it, like a skeleton stand, but only to animals and looks that he knows himself. It stands still when nobody is near.

## Fossils

Every species has a fossil, 54 in all. They are only there to collect and to show on a [skeleton stand](#skeleton-stands): a fossil never brings an animal back. The stand shows the skeleton of an adult male. It cannot be embalmed, because nobody knows how it looked.

- **Look for bones that stick out of the ground.** Each kind of land has its own dig site: a rib cage in the desert, a horned skull in the plains, ribs under a fallen tree or in the bank of a river, a mammoth in the ice, a spine or a wing over a crack in the mountains, a giant jaw on the sea floor, and a small skull with amber in caves.
- **Brush the suspicious sand or gravel there**, 4 to 6 blocks. One of them always has a fossil, the others give bones, flint, clay, coal and seldom an emerald. Whoever breaks a block destroys what is inside.
- Mostly it is a species that lives in such a land, now and then any other one.
- **In the bone desert** one block in ten at the giant skeletons has a fossil, of any species.
- The next site is about 480 blocks away. With cheats, `/locate structure dinomod:dig_site_desert` finds one, or `plains`, `forest`, `wet`, `snow`, `mountain`, `sea` and `cave`.
- Sites only appear in land that nobody has been to yet.

## Breeding

A tame, grown male and female of the same species have young. The heart in the inventory turns on the breed mode, for each of them on its own. Most lay an egg, the others [carry their young](#pregnancy).

- Keep them within 8 blocks of each other. Point at the heart to see why nothing happens yet: too young, hungry, busy, nobody close by, or no room.
- They look at each other for 10 seconds, with hearts. Then she lays the egg next to her, an Archelon on land and not in the water. If there is a [nest](docs/SPAWNING.md#the-block) of the right size next to her with room in it, she uses that.
- Craft a small nest from a hay bale and 8 sticks, a medium one from 3 hay bales and 6 sticks, and a large one from 5 hay bales and 4 logs. Breaking a nest only gives sticks. The two for the [sea](#the-armored-fish) take 4 cobblestone, 3 gravel, 2 kelp and more, and give cobblestone.
- **An egg on the ground gets cold**, so look after it like any other, see [EGGS.md](docs/EGGS.md). In a nest nothing happens to it, until you take it out and place it. Whoever owns the mother gets the baby.
- Then she needs a break, as long as her egg takes to hatch: 30 to 60 minutes. He needs none. `/gamerule dinomodBreedingSpeed <percent>` changes that.
- Each part of the baby's pattern has the color of its mother or its father, and each of its [stats](#levels) the points of one of them.
- **Mutations:** in 1 of 20 young ones one color is new, one that this species never has there in the wild. It also gets one more point in a stat by chance. The chat says so. After 30 of them in a line no new ones come.

### Pregnancy

The Smilodon, the Mammoth, the Megaloceros, the Doedicurus, the Ichthyosaurus, the Elasmosaurus, the Megalodon and the Mosasaurus lay no eggs. The mother carries her young and gives birth.

| Species | Minutes | Twins |
|---|---|---|
| Mammoth | 60 | 1 in 50 |
| Megalodon, Mosasaurus | 60 | 1 in 10 |
| Megaloceros | 45 | 1 in 20 |
| Smilodon | 40 | 3 in 20 |
| Doedicurus | 30 | 3 in 20 |
| Ichthyosaurus | 30 | 1 in 5 |
| Elasmosaurus | 60 | 1 in 20 |

- In her inventory a pink heart with a small one in it takes the place of the breed mode, with the minutes it still takes. They turn yellow while her stomach is empty. The herd station, the work antenna and the paddock station show the same heart, so you find her among the others.
- She does not mate again meanwhile, but you can ride her, and she can work.
- **She gets hungry half again as fast.** With an empty stomach the young one waits, but it is not lost. The time in which she was more than 25% full gives it the same bonus as a [well kept egg](docs/EGGS.md#health-and-bonus), up to 10%.
- **If she dies, the young one is lost.**
- It is born beside her when she is not running and has room there, an Ichthyosaurus, an Elasmosaurus, a Megalodon and a Mosasaurus in the water. It belongs to her owner, stays if she was told to stay, and follows her until it is a juvenile.
- Then she needs a break, half as long as she carried it.
- `/gamerule dinomodHatchingSpeed <percent>` counts here as well, and `dinomodBreedingSpeed` for the break. `/dinomod pregnancy set <targets> <percent>` makes her pregnant, and 100 is birth.
- Everything about finding a mate is in `Breeding`. What comes after that is a `Delivery`: `Laying` for eggs, `Carrying` for these. A species only gives a `Gestation(minutes, twins)`.

## Males and females

Every animal is one or the other, and most look different once they are grown. The difference starts to show when they are half grown, their colors from the start. The name of such a one ends with ♂ or ♀.

| | The male | The female |
|---|---|---|
| Tyrannosaurus | A tenth smaller, with colored stripes and brows | The bigger and stronger one, dull stripes |
| Megalodon, Chimerarachne, Pulmonoscorpius | Clearly smaller. The spider has thicker feelers | Bigger |
| Pteranodon | Long crest in bright colors | A fifth smaller, with a stub |
| Triceratops | Long horns, colored frill | Shorter horns, a smaller, pale frill |
| Spinosaurus | High, colored sail | Low, brown sail |
| Parasaurolophus, Geiseltaliellus, Brachiosaurus | Long or high crest in bright colors | Short, dull crest |
| Stegosaurus | Big, colored plates | Smaller, brown plates |
| Allosaurus | Red horns over the eyes | Small, brown ones |
| Ichthyosaurus | Higher fins on back and tail | Just as big |
| Archelon | A bit smaller, with a long tail | Bigger |
| Mosasaurus | Bigger head and tail fin, and scars on some old ones | Just as big |
| Elasmosaurus | Bigger, higher tail fin | 0.92 as big |
| Dunkleosteus | Higher back fin | A tenth bigger |
| Utahraptor | Bigger crest, bright feathers on head, arms and tail | In camouflage, just as big |
| Compsognathus | Bright patch | Dull patch, a bit smaller |
| Mammoth, Lystrosaurus, Myotragus, Smilodon | Long tusks, horns or sabers, a cheek ruff on the cat | Smaller, with short ones |
| Ankylosaurus, Doedicurus | Big club | Smaller club |
| Argentavis, Dodo, Deinosuchus | Bigger, with more mane or beak | A bit smaller |
| [Megaloceros](#giant-deer), [Pachycephalosaurus](#hot-heads), [Quetzalcoatlus](#the-flying-truck), [Aurochs](#small-animals) | Antlers, dome, crest or hump | Without, and smaller |

- **The bigger one is the stronger one:** the smaller sex has as much less health, damage, stomach and resistance to torpor as it is smaller, mostly a tenth. The numbers in this file are those of the bigger one.
- **Colors come in pairs** (`ColorPalette.hers` and `his`). An animal gets those of its sex once, and keeps them as its own. A son who inherits the color of his mother gets the one that a male has instead, and the other way round. Mutated colors look the same on both.
- `/dinomod sex <targets> male` or `female` changes everything, also the colors.
- Animals from before this keep the colors they had.

## Growing

Babies hatch from [eggs](docs/EGGS.md): place one 2 blocks from a campfire, cover it with straw every evening and give it water. Eggs come from [breeding](#breeding), creative mode or `/dinomod egg <species>`. `/gamerule dinomodHatchingSpeed <percent>` changes how fast they hatch. How growing works is in [GROWING.md](docs/GROWING.md), and how to make the babies of a new species in [BABY_GUIDE.md](docs/BABY_GUIDE.md).

- `/dinomod nest <place> <species> <eggs>` builds a [nest](docs/SPAWNING.md#the-block) with eggs of that species in it.
- `/dinomod growth set <targets> <percent>` makes dinosaurs younger or older. 0 is a newborn, 100 an adult.
- A spawn egg used on an adult gives a newborn.
- They grow up by themselves while they are loaded: the Brachiosaurus in 3 hours, the Tyrannosaurus, the Spinosaurus, the Triceratops, the Ankylosaurus, the Stegosaurus, the Megalodon, the Mosasaurus, the Mammoth and the Deinosuchus in 2 hours, the Quetzalcoatlus and the Elasmosaurus in 1 hour and 40 minutes, the Allosaurus, the Archelon and the Dunkleosteus in 1 and a half, the Argentavis and the Megaloceros in 1 and a quarter, the Smilodon and the Ichthyosaurus in 1, the Utahraptor, the Pteranodon, the Parasaurolophus, the Pachycephalosaurus, the Chimerarachne, the Pulmonoscorpius and the Doedicurus in 45 minutes, the Compsognathus in 30, the Dodo in 20. The other [small animals](#small-animals) take 10 to 25, and the Aurochs an hour. The steps are too small to see.
- `/gamerule dinomodGrowthSpeed <percent>` changes how fast. 100 is normal, 200 is twice as fast, and 0 stops growing.
- The inventory says how far it has grown. Point at it to see the stage and how long it still takes. The owner also gets a message for every new stage.
- It needs room for its body: it steps away from walls, and stops growing where it does not fit. Then the number in the inventory is red. Head and tail do not count.
- A newborn has a quarter of the size (a Brachiosaurus, a Deinosuchus and a Quetzalcoatlus [less](docs/GROWING.md#numbers)) and a tenth of the health and damage. Both rise evenly until it is an adult.
- Smaller ones run, fly and dive more slowly: half as fast as an adult at birth. Tame ones still keep up with a player who walks.
- What it can do depends on its stage (`GrowthStage`):

| Stage | Grown | What it can do |
|---|---|---|
| Baby | 0 to 10% | Follows its owner. Cannot fight, and runs from whoever hurts it, also when it is tame |
| Juvenile | 10 to 50% | Defends itself and its owner, but only bites weakly |
| Adolescent | 50 to 100% | Hunts, roars, pounces, charges, flies, and carries a saddle and a rider |
| Adult | 100% | Breaks trees |

- When somebody hurts a baby, the adults of its herd or pack come to help. A Parasaurolophus herd runs away together instead, and a [Megaloceros](#giant-deer) herd does too, but the mothers fight.
- The young sound higher and quieter, and scare no Parasaurolophus until they are half grown.
- `/dinomod animate` plays any animation at any age. The stomp of a Brachiosaurus is `quake`, and eating from treetops is `browse`.

## Riding

- Every saddle takes leather or thick hide, only the [platform](#his-platform) of the Brachiosaurus has to be thick hide. Craft the Tyrannosaurus saddle from 5 leather, 2 iron ingots, wool and string, the Spinosaurus saddle from the same with dried kelp instead of string, the Megalodon saddle from 3 leather, 2 barrels, 2 iron ingots, wool and dried kelp, the Mosasaurus saddle from 2 leather, 2 gold ingots, 2 sea lanterns, a nautilus shell, wool and planks, the Utahraptor saddle from 3 leather, 1 iron ingot, wool and string, the Pteranodon saddle from 3 leather, 1 iron ingot, wool and 2 string, the Triceratops saddle from 3 leather, 2 iron ingots, 2 gold ingots, wool and a hay bale, the Parasaurolophus saddle from 3 leather, 2 iron ingots, wool, 2 string and a chest, the Ankylosaurus saddle from 2 leather, 2 iron ingots, wool, 2 chests, a lantern and an iron pickaxe, the Stegosaurus saddle from 3 leather, 2 iron ingots, wool, 2 arrows and a bow, the Allosaurus saddle from 3 leather, 2 iron ingots, wool, 2 bones and string, the Argentavis saddle from 3 leather, 2 iron ingots, wool, 2 string and a spyglass, the Chimerarachne saddle from 3 leather, 2 string, a moss carpet and 2 amethyst shards, the Pulmonoscorpius saddle from 3 leather, 2 glass bottles, wool and a gold ingot, the Smilodon saddle from 3 leather, red wool, an iron ingot and 2 strings or leads, the island of the Archelon from 3 leather, 3 planks, a sapling, a chest and a lantern, the Mammoth saddle from 2 leather, an iron axe, 3 planks, 2 green wool and a chain, and the Megaloceros saddle from 3 leather, 2 blue wool, an iron ingot and a bell. Put it on with a right-click, or in the saddle slot of his inventory. Only his owner can steer him, and only a Mammoth and a Brachiosaurus take others along. The basket of the Compsognathus takes 1 leather, 4 sticks or bamboo, and 2 string or wool, and nobody rides him. The Deinosuchus saddle takes 2 leather, 3 planks, 2 string, a lantern and sugar cane. The Quetzalcoatlus saddle takes 3 leather, 3 planks, a chest, 2 string and a lead for the net. The Doedicurus pack takes 3 leather, a stone pickaxe, a torch and wool, so it needs no iron. The Ichthyosaurus saddle takes 3 leather, 2 seagrass, wool and 1 iron ingot. That of the Elasmosaurus is a small ship: 2 leather, 3 planks, wool for the sail, a stick, string and a lantern, which glows at night. That of the Dunkleosteus is a deep sea diver's: 2 leather, 2 copper ingots and a glass pane for the helmet, 2 chains, wool and an iron ingot.
- Right-click to get on, sneak to get off. With a saddle on, the button in his inventory switches between staying and following.
- The movement keys walk him to where you look, and sprint makes him run. He turns in curves (`RiderControl`), and only while walking, so you can look around and shoot while he stands.
- Sprinting costs 5 stamina per second. That is the blue bar above your own food. The Quetzalcoatlus has 400, so he flies fast for 80 seconds. A Megaloceros hind has 375, so she runs for 75 seconds, a stag, the Brachiosaurus and the Archelon 300 for 60. The Ichthyosaurus has 260 for 52, the Elasmosaurus 240 for 48, the Mosasaurus 230 for 46. The Tyrannosaurus, the Mammoth, the Deinosuchus and the Dunkleosteus have 200 for 40 seconds, the Megalodon and the Parasaurolophus 220 for 44 seconds, the Allosaurus 190 for 38 seconds, the Spinosaurus, the Triceratops, the Argentavis and the Pachycephalosaurus 180 for 36 seconds, a female of the last one 198 for 40, the Ankylosaurus and the Stegosaurus 160 for 32 seconds, the Utahraptor and the Pulmonoscorpius 150 for 30 seconds, the Chimerarachne and the Doedicurus 140 for 28 seconds, the Pteranodon 100 for 20 and the Smilodon 80 for 16. It comes back in 10 seconds while they stand or walk. Once it is empty they need a quarter of it to sprint again.
- `maxStamina` in `DinosaurSpecies.load` is the base of a species, and `Stamina.max()` what a single dinosaur has. Only riders use it up: hunting and fleeing are free.
- With a saddle on, his harness jingles with every step (`stepSound`). Not that of a Smilodon, who is [silent](#ambushers).
- The rider's body leans with the saddle, while the head keeps pointing where he looks (`RiderLean`).
- Getting on switches to third person, and getting off back to first. The camera key still works.
- Attack bites where you look, hold it to keep biting. It hits everything in a box in front of him, which is much bigger than his jaws. Without a rider only the jaws hurt. The Triceratops, the Mammoth and a Megaloceros stag do not bite: they sweep horns, tusks or antlers up and throw what they hit into the air. A Megaloceros hind, and a stag without antlers, kicks. The Parasaurolophus rears up and kicks as well. When you look behind him or sprint, he whips his tail instead, which hits everything behind him. R roars, which can be changed in the controls. The inventory key opens his inventory. The Ankylosaurus spins around and hits with his club, so afterwards he faces the other way. Looking behind him or sprinting makes him whip his tail as well. The Stegosaurus does the same with his spikes.
- On a Utahraptor, a Chimerarachne and a Smilodon the jump key jumps, about 2.5 blocks high and without losing speed, on a Pachycephalosaurus about 1.8. A Megaloceros gets up to 3, and lands softly from up to 9 blocks, also for its rider. Hold it to keep jumping. The others on land cannot jump.
- On a Utahraptor and a Smilodon G pounces at the place you look at, once every 6 seconds, which can be changed in the controls. What it hits is held down like in a hunt.
- On a Tyrannosaurus G is his [tail spin](#hunting), once every 10 seconds.
- On a Triceratops and a Megaloceros stag hold G to [charge](#charging). A hind, and a stag without antlers, kicks with G instead.
- On a male Pachycephalosaurus G charges as well, and a female swings her head. Attack is a headbutt, to the side when you look aside, and [shakes the tree](#hot-heads) you stand in front of.
- On a Doedicurus G curls him up, and he [rolls](#rolling) with you on top. Attack breaks the stone you look at, or swings his club. See [The first miner](#the-first-miner).
- On an Argentavis G reaches for whatever is in front of its feet in the air, and lets go of it again. On a Mammoth it is the trunk that reaches out, and hurls what it holds. See [Carrying](#carrying).
- **A Mammoth carries two.** The front seat is for his owner, who steers. Somebody else can get on behind him while he sits there, and shoot and use things. When the owner gets off the other one may stay, but then nobody steers.
- **A Brachiosaurus carries four, and a whole base.** Attack sweeps his neck to the side you look to, or his tail if you look back, and G stamps on the ground. See [The walking base](#the-walking-base).
- **A Quetzalcoatlus carries three, and other dinosaurs in a net.** G takes yours into it and sets them down again. With nobody of yours around, G reaches out with his beak. See [The flying truck](#the-flying-truck).
- On a Chimerarachne G shoots silk where you look, once every 2 seconds, also while it runs. See [Silk](#silk).
- On a Pulmonoscorpius G stings what is in front of it, once every 2 seconds. It stops for that. Attack uses the claws. See [Scorpions](#scorpions).
- On a Deinosuchus G lunges at the place you look at and seizes what is there. While it holds something, G rolls over with it in the water, and shakes and drops it on land. Attack bites, but snaps to the side when you look aside, and whips the tail when you look back. See [Giant crocodiles](#giant-crocodiles).
- Ridden at a run the Tyrannosaurus, the Spinosaurus, the Allosaurus, the Triceratops, the Ankylosaurus, the Stegosaurus, the Mammoth and the Deinosuchus break trees, at a walk they do not. The logs of what a Mammoth runs down go into his inventory. Leaves of grown trees give way to all of them except those that fly, only trunks and leaves placed by players are in their way (`LeavesBlockMixin`). The Utahraptor, the Parasaurolophus, the Chimerarachne, the Pulmonoscorpius, the Smilodon, the Megaloceros, the Pachycephalosaurus and the Doedicurus never do. While following they do it as soon as they are 4 blocks too far behind (`FollowGoal`), and never with a giant tree. A Brachiosaurus [does not notice small ones](#the-walking-base) at all.
- He throws his rider off when he passes out.
- The plates next to the rider of a Stegosaurus lean aside to make room for him (`adjust`).
- The species' `Mount` says where the rider sits, how fast he walks and runs, where a rider's bite hits, where he gets off, and how far away the third person camera is.
- The saddle is its own model, `geo/entity/<species>_saddle.geo.json` with the texture `textures/entity/<species>_saddle.png`. Its bones move with the dinosaur's bones of the same name, so those need the same pivot, rotation and parent.
- What shines on it in the dark is a third picture, `textures/entity/<species>_saddle_glow.png`, laid out like the texture and black or empty everywhere else. Without that file nothing shines. Bones in `saddleEmbers()` only glow while the furnace on the saddle burns, everything else always does.
- **A lamp that really gives light** (`SaddleLight`): `saddleLight()` says how bright. It only exists in the game of whoever sees it, no block is ever set in the world. A real block always wins, and nothing stays behind when the animal goes away.

## Charging

- Hold G on a Triceratops, without any other key. He scrapes the ground for half a second, unless he is running already, then gets faster for 3 seconds up to 14 blocks per second. He goes where you look, but the faster he is the wider his curves get, up to about 18 blocks around. Let go to slow down, or press back to brake harder.
- What he hits takes 5 to 30 damage, more the faster he really is, and each target at most once per second.
- Small ones, like players and most mobs, fly aside while he runs on. Medium ones, like a Utahraptor or an iron golem, cost him a third of his speed. Huge ones, like a Tyrannosaurus, stop him, but stagger for 2 seconds. Trees break.
- Walls he cannot climb knock him silly for 2 seconds when he is faster than 6 blocks per second. Water more than 1 block deep ends the charge as well.
- It costs twice the [stamina](#riding) of sprinting, so 18 seconds from full to empty.
- A Megaloceros stag charges the same way, a bit faster and with better turns, but hurts less.
- A male [Pachycephalosaurus](#hot-heads) is the smallest one who charges: up to 12 blocks per second within 1.6 seconds, for 3 to 13 damage, and what he hits is dizzy.
- `Charge` has the numbers for a species, and `Charging` does the rest.

## Herds

- Wild Triceratops leave everyone alone until somebody hurts one of them. Then all of them within 32 blocks fight back.
- They charge from 14 to 42 blocks away, run on past their target and turn around (`ChargeGoal`). At most two of them charge at the same target at once. Closer targets get the uppercut.
- Without a rider he turns much less while charging, so step aside. Stand in front of a wall and he runs into it. He stops at cliffs and deep water.
- Horns and frill take half damage, and half the torpor from tranquilizer arrows. Aim for his face, or shoot him from the side or behind.
- When calm, wild dinosaurs that live in herds, packs, pairs or swarms move like a flock (`HerdGoal`). There is no leader: each looks at the mates around it, keeps its distance, walks the way they walk and stays with them. Every half minute or so one sets off, the others join in, and later they all stop to rest. They go around trees, walls, cliffs and water together.
- Wild Stegosaurus live in small groups and warn like the [Ankylosaurus](#loners) before they hit. The angrier they are, the brighter their plates glow, and while they warn the plates pulse. Whoever hurts one has all of them against him.
- Arrows bounce off the big plates on their back, also tranquilizer arrows, so aim lower. Other hits there do a quarter less damage (`HitRegion.PLATE`).
- The spikes on their tail ignore half of the armor and slow down whoever they hit for 3 seconds.

## Bleeding

- Wild Allosaurus hunt in packs like the raptors: some bite while the others circle. They do not pounce, but every bite makes a wound that bleeds (`Bleeding`).
- A wound takes half a heart per second for 10 seconds, and armor does not help. Each further bite adds one, up to 3, and starts the 10 seconds again. Milk stops it.
- The young ones do not bite deep enough for that. Undead, golems, slimes and others without blood do not bleed. They are in the tag `dinomod:bloodless`.

## Carrying

- An Argentavis takes animals and monsters into its claws, up to the size of a cow or a zombie (`Grasping`). Never players, and no dinosaurs.
- With a rider it carries them without hurting them. Fly low over one and press G. Press it again to let go, or land to set it down gently. Falling hurts it like anybody else.
- Wild ones soar above the highest place around. When they are hungry they gain height, fold their wings and drop on an animal, and fly off with it (`SnatchGoal`). They leave players alone unless they are hurt.
- Without a rider its claws take 2 health every second.
- Whatever it carries is a passenger, so it is saved with it.
- **A Mammoth takes hold with his trunk,** up to the size of a cow, and players as well. Without a rider he does it now and then in a fight. After a second he hurls what he holds more than 10 blocks ahead and up. The grab hurts a little, the fall does the rest.
- With a rider it hangs there until he presses G again, for at most 5 seconds.
- 12 damage to the Mammoth free whoever hangs there. Players hit the trunk with the attack key, and cannot just get off. A raised shield keeps the trunk away. Nobody in creative gets caught.
- **A Deinosuchus takes hold with its jaws** and drags what it has into the water. See [Giant crocodiles](#giant-crocodiles).
- **A Quetzalcoatlus carries your dinosaurs in a net,** and players he does not like in his beak for a moment. See [The flying truck](#the-flying-truck).
- `grasp()` of a species says how it carries: `Grasp.Claws`, `Grasp.Trunk`, `Grasp.Jaws` or `Grasp.Sling`, with the numbers.

## Silk

- A Chimerarachne hardly looks around. Its tail feels steps through the ground, up to 20 blocks away and also behind walls (`FeelStepsGoal`). The first step only makes it raise its tail and listen. Whoever still walks 1.5 seconds later is hunted.
- **Sneak or stand still**, and it never notices you, unless you come closer than 3 blocks. Someone it hunts already is forgotten after 5 seconds of that.
- **It avoids light.** From light level 8 it looks for a darker place (`LurkGoal`), and it leaves whoever stands in light level 10 or more alone. So by day and next to torches you are safe, as long as you do not hurt it.
- When it is not hungry, it only cares about those who come closer than 8 blocks.
- It shoots a ball of silk from up to 14 blocks away (`SilkBall`). That hardly hurts, but makes slow for 5 seconds, and big animals less. Then it leaps at its prey and bites (`SnareGoal`). A shield stops the silk.
- It never roars before it attacks. Cobwebs do not hold it.
- Its eyes glow in the dark, so watch out for six small lights.

## Scorpions

- By day a wild Pulmonoscorpius lies buried in sand or gravel, and only its tail sticks out (`BurrowGoal`, `Hiding`). It bursts out when a player comes closer than 5 blocks, or 4 if he sneaks, when somebody hurts it, digs next to it or drops sand on it, and when night falls. It needs a level place about 5 blocks wide for that, and the open sky.
- In caves and at night it is always awake, and notices players within 16 blocks.
- **It seizes what is not bigger than a zombie or a cow** and holds it for 3 seconds (`SeizeGoal`). The tail rises first, then it stings, and again a second later. 10 damage before that, and it lets go. Its claws take half damage, so aim between them. Whoever was held is safe from that for 10 seconds, but not from the claws.
- **Venom** never puts a player to sleep (`Venom`). Each sting within 15 seconds makes it worse: slow and weak, then much slower, then dark as well. The effect `dinomod:venom` counts them, so potions and spider silk do not make it worse. A raised shield keeps stings and claws out, but not while you look away. Milk cures it. It does nothing to whoever is in the tag `dinomod:bloodless`, like undead and golems.
- **Dinosaurs pass out from it.** A sting hardly hurts and adds 60 torpor, so 15 of them put a Tyrannosaurus to sleep and 5 a Utahraptor. The head takes twice as much, horns, frill and tail half, and the plates of a Stegosaurus stop the needle. A tame one leaves alone what it has put to sleep.
- Right-click a tame, grown one with a glass bottle for a bottle of venom, once every 10 minutes.
- Its plates glow a little in the dark, day or night (`glow`).

## Ambushers

A Smilodon lives in the snow and in the mountains, alone or as a pair, and sometimes with a cub.

- **It sneaks up on you** (`StalkGoal`, `Hiding`), mostly from behind, like on any other prey. One quiet growl when it starts is all the warning you get.
- **Look at it, and it freezes.** The closer it is, the easier it is to notice: up to 60 degrees off your view next to you, and 20 from far away. After you have looked at it for 5 seconds it gives up. Closer than 13 blocks it attacks openly then, from further away it loses interest for half a minute.
- From about 8 blocks it leaps, up to 9 far. Hurt it before that, and the ambush is over. When it is not hungry it leaves you alone, like the other hunters.
- **What it hits goes down,** up to the size of a cow. It snarls twice and then bites once, after 2.3 seconds, with its long teeth: 10 damage, and a wound that [bleeds](#bleeding). That is close to death without armor, but iron armor or a quick hit saves you. Whoever does 10 damage before that gets free. What is too big for that bleeds right after the leap. A shield stops it.
- Otherwise it hits with its right front paw, and only on the run with its teeth (`strikesWith`). Of a giant it hits the legs. In an open fight a grown Allosaurus is stronger.
- Whoever hurts a cub or one of a pair has the other grown ones after him, without any sneaking.
- **Nobody hears it walk** (`Noticing`). While you ride one without sprinting, or walk next to your own, wild ones notice you and him only from half as far away: a Tyrannosaurus from 10 blocks instead of 20, a Parasaurolophus from 16 instead of 32.
- It steps up 2 blocks without jumping, so steep slopes do not slow it down. But it is soon out of breath.
- For another ambusher: a `Hide` with a `Stalk`, and the `StalkGoal` before the goal that attacks.

## Mammoths

They live in the snow, in herds of 2 to 3 with at least one pair, and leave everyone alone until somebody hurts one of them.

- **The herd protects its young** (`ShieldYoungGoal`). At most two attack at a time, the others stand around the calves and face outwards. One of them always stays there, also when there are only two. Whoever comes too close to its place is attacked by it as well. Without calves they close ranks the same way.
- He trumpets first, then swings his tusks up and throws what he hits into the air. Now and then he [grabs](#carrying) somebody instead.
- He is slow, but steps up 3 blocks, and walks through snow as if it were not there.
- **Wood:** at a [work antenna](#work-antennas) he fells small trees with his tusks, carries the logs home, and plants a sapling where the tree stood (`FellChore`). Only natural trees with a thin trunk and 3 to 40 logs: never giant trees, fallen trunks, bushes or houses. He carries 32 logs, 64 with a saddle, and finishes the tree he has begun. With the game rule `mobGriefing` off he fells nothing.
- **Wool:** right-click a tame, grown one with shears for 8 to 12 brown wool, which goes into your inventory if there is room. He shakes himself and has no long hair until it is back after 20 minutes. It grows half again as fast while he is more than 60% full.

## Giant deer

A Megaloceros is the best mount for long ways: faster than most horses, with a lot of breath, and good at jumping. In the wild 3 to 6 of them live together in the snow, in taigas and in forests: one stag, seldom two, and his hinds and calves.

- **Stags and hinds look different.** He has antlers and a mane, she is smaller, a little faster and lasts longer. The calves look all the same, with white spots, until the antlers start to grow at 60%. His name and hers end with ♂ and ♀.
- **They are shy.** They run from hunters, and from players closer than 14 blocks, or 24 if they sprint. Sneaking gets you up to 6 blocks away. All of them run the same way.
- **The stag stays behind** (`RearguardGoal`). He stands between you and his herd, snorts and stamps. Closer than 8 blocks, or when you hurt one of them, he charges. Then he runs after the others.
- Hinds only fight for their calves (`DefendYoungGoal`): they kick whoever has hurt one or has almost caught it.
- **He sheds his antlers** about every 3 days in the game and leaves both on the ground. They grow back within a day, first small and with velvet on them. Until then he kicks like a hind and cannot charge. Never while somebody rides him.
- Now and then two grown stags spar on level ground (`SparGoal`). Nobody gets hurt, and it is over as soon as something disturbs them. Tame ones only start while you stand still close by, and come along when you leave.
- For testing: `/dinomod sex <targets> male`, and `/dinomod animate <targets> shed`.

## Hot heads

A Pachycephalosaurus is hardly higher than a horse, but his skull is as hard as a hammer. 3 to 5 of them live together in forests and hills.

- **Males and females look different.** He has the high dome with a ring in color, she is a bit smaller with a flat head. The young look like her until the dome starts to grow at 60%.
- **Keep away from them** (`WarnOffGoal`). Closer than 9 blocks they snort at you. After two warnings they go for whoever is still within 5.5 blocks: the males scrape the ground and [charge](#charging), the females swing their heads. The others help.
- **Whoever is hit is dizzy** for 2.5 seconds (`Dizziness`): he sees stars, staggers and hardly gets anywhere. Giants like a Triceratops keep their heads.
- **They knock dinosaurs out without arrows** (`Concussion`). Every point of damage a blow does also adds 6 [torpor](#knocking-out), so that is 36 per headbutt and up to 78 for a charge, on dinosaurs of any size. A Triceratops passes out after about 23 blows with two thirds of its health left, a Tyrannosaurus after 25. His own kind has to be put to sleep with arrows, because they hit each other on the head. A wild one can do that to your dinosaurs, too.
- **They shake trees** (`Shaking`). Ride up to a trunk and attack: what the leaves can drop falls down, like saplings, sticks and apples, and the tree stays. It takes 10 minutes until something hangs loose in it again. Nothing falls out of giant trees, and with the game rule `mobGriefing` off out of none. Hungry ones do it on their own now and then, and eat what they like.
- Who charges into a wall or a trunk is [dazed](#charging) himself. A trunk drops something all the same.
- Now and then two grown males spar like the [stags](#giant-deer), dome against dome.
- To [tame](#taming) one, 10 meals: apples, sweet berries and hay bales are whole ones. Wheat, carrots, potatoes, beetroots, melon slices, pumpkins, glow berries and saplings are half of one.
- The saddle takes 3 leather, 2 string or leads, white wool and a gold ingot.
- For testing: `/dinomod sex <targets> male`, and `/dinomod animate <targets> ram_tree` in front of a tree.

## The first miner

A Doedicurus is a giant armadillo, 4 blocks long and hardly as high as you. He is meant to be one of your first helpers. They live alone or as pairs in plains, savannas, light forests and wooded badlands.

- **At a [work antenna](#work-antennas)** he digs stone and coal (`MineChore`), and works in four square pits, 14 blocks north, east, south and west of the container. Each one is 19 blocks wide and gets one block deeper with every ring, so it stays a stair that you can walk down, 9 deep at most (`Pit`).
- He takes stone, deepslate, sandstone, calcite and coal ore home. Earth, sand and gravel on top are thrown away. **He leaves every other ore for you**, and trees as well.
- He never digs next to water, lava or a cave, and never touches anything somebody built. A pit with something built in it or within 2 blocks is given up. Torches, lanterns, ladders, scaffolding and rails are fine. How far the four pits got is saved in the antenna.
- He carries 32 blocks, 64 with his pack.
- **With a rider** he breaks the stone you look at, one block with each of his four hits, straight into his inventory. What does not fit falls down. If you look at anything else he swings his club.
- With the game rule `mobGriefing` off he breaks nothing at all.
- His pack has a lantern that really gives light, at night and in caves. Monsters still appear there, see [known issues](docs/KNOWN_ISSUES.md).

**In a fight** he hits with the club on his tail, to either side, in front of him and behind (`TailFightGoal`). That is for enemies up to the size of an iron golem. From bigger ones he rolls away, or ducks under his shell when there is no way out (`TakeCoverGoal`, `Sheltering`). Only a quarter of the damage gets through the shell, and arrows bounce off. Under it, and as a ball, everything is shell. His head and his legs are not.

### Rolling

Tap G and he rolls until you press it again, or hold it and he rolls until you let go (`Rolling`).

- He needs 2.5 seconds for his full 14 blocks per second, and steers and stops like something heavy. Downhill he gets faster, up to 18, and uphill slower. Steps of one block are no problem.
- You run on top of the ball, and your view stays level. The pack is inside the shell while he rolls, only its belts are left.
- **What stands in the way flies aside** like pins and loses at most 6 health. Giants stop him.
- A wall at full speed [dazes](#charging) him. A slow bump only throws him back.
- He lands softly from any height, and so do you. Rolling costs as much stamina as running. Without any left, and in deep water, he opens up again.


## The walking base

The Brachiosaurus is the biggest of all, 33 blocks long and 23 high. He lives in herds of 2 to 3 in plains and savannas, and is rare: count on walking for half an hour. Every third herd has a young one.

- **He minds nobody.** You can walk around under his belly, and small animals as well: whoever is not taller than 4.5 blocks is not pushed (`bellyHeight`).
- **He eats from treetops** (`BrowseGoal`): 10 to 24 blocks up, with his neck bent for the lower ones. Each mouthful takes up to 5 leaves and fills as much as 3 of grass. Only leaves that grew, never logs, and never what somebody placed. With the game rule `mobGriefing` off the leaves stay, but still feed him.
- **Trees with up to 48 logs fall over when he walks into them** (`tramples`), like oaks, birches and dark oaks. Giant spruces and jungle trees stop him, and he goes around them, also with a rider who sprints. He breaks nothing else. `mobGriefing` and `world.break_trees` turn it off.
- **He fights when somebody hurts him or his herd,** and the others [stand around the young one](#herds). His blows hit everything in an area once (`Striking`), and each one takes a moment before it does:

| Blow | Where | Hits after | Damage |
|---|---|---|---|
| Neck, to the left or the right | 9 to 18.5 blocks ahead, 20 wide. Throws you to the side it swings to | 0.7 to 1.1 s | 24 |
| Tail, to the left or the right | 6.5 to 16 blocks behind, 17 wide | 0.7 to 0.95 s | 24 |
| Stomp | Up to 8.5 blocks around his front feet, only close to the ground. Throws you up | 1.8 s | 36, and 12 at the edge |

- He pauses for at least 4 seconds from one to the next and is slow to turn, so whoever sprints away in time gets away. The view of everybody nearby shakes a little with the stomp. Turn that off with **Damage Tilt** in Minecraft's accessibility settings.

### His platform

Craft it from 4 thick hide in the corners, 2 chests, a crafting table, a bed and a furnace, and put it on like a saddle.

- **Getting on:** right-click him anywhere, also at the legs. Sneak to get off, and you stand on the ground next to him. So does everybody when he dies, passes out or loses his platform, and whoever leaves the game. If the owner is alone and steers, the animal leaves the game with him and is back when he is, like a horse.
- **Four seats.** Front left is for his owner, who steers. Others can get on while he is up there, and shoot, eat and use things. Look at a free seat and right-click to change to it. When the owner takes another seat, the animal waits.
- **Four stations.** Look at one and right-click. Its name shows below the crosshair. Everybody up there can use them.
  - **Chest** with 54 slots of its own, for several people at once.
  - **Crafting table.**
  - **Furnace,** a real one: it goes on smelting while he walks, and stops when he is not loaded.
  - **Bed:** sleep at night while he stands, with no monsters near. It does not set your spawn point. He does not move while somebody sleeps, and when he is hurt everybody wakes up.
- What is in the chest and the furnace is saved with him, and falls down when he dies or the platform comes off.

## Little thieves

A Compsognathus is as big as a cat, and lives in swarms of 5 to 8 in forests and jungles.

- **Wild ones steal food** (`Stealing`). If there are at least three of them and they are hungry, they circle you and leap at you, one after the other. That does not hurt, but whoever hits you takes one piece of food out of your inventory. Never anything else, and nothing out of chests.
- He runs off with it in his mouth. Hit him within 30 seconds, and he drops it. After that he eats it.
- A raised shield keeps them off. After a theft you have 45 seconds of peace from all of them.
- **They are cowards.** Hit one, and the whole swarm runs. Alone or as two they run from everybody bigger (`ShyGoal`), and from hunters all of them do. Only when you have less than half of your health left, four or more really attack, with one heart per bite.
- They hunt the tiny ones among the [small animals](#small-animals), whatever else is not bigger than a chicken, and [dodos](#dodos).
- **On your shoulder** (`Perching`): look at your own grown one from close by and press G. G again, and he hops down. He also does when you sleep, swim, die or go to another dimension. There is room for one. Nothing can hit him up there, and in first person you do not see him.
- When you leave the game he waits where you were and climbs up again when you are back.
- **Up there he warns you** like a [Parasaurolophus](#warning-the-others): he chirps when a hunter comes closer than 40 blocks, or when a mob within 24 blocks is after you.
- **In your herd he collects** what lies within 10 blocks around you, and keeps it in his own inventory (`CollectGoal`). At a [work antenna](#work-antennas) it goes into the container. Both use `Collecting`.
- He has 9 slots, and 27 with his basket. Take it off, and what does not fit falls on the ground.

## Loners

- Wild Ankylosaurus live alone, walk slowly and want to be left alone (`WarnOffGoal`). When you come closer than 6 blocks to any part of him, he lifts his club and grunts. After three warnings he hits whoever is still within 2.5 blocks. Go away and he forgets about you. Little ones do not do this.
- He turns twice as fast as a Triceratops and hits in both directions: with a spin in front of him and a whip behind him (`TailFightGoal`). Whatever he hits takes 20 damage and flies about 10 blocks. The club is heavy, so 3 seconds pass from one swing to the next: that is your chance.
- His armor takes away a fifth of a bite of the Tyrannosaurus and more of smaller hits. Tranquilizer arrows go through it.

## Warning the others

- A Parasaurolophus never attacks first. It notices meat eaters up to 32 blocks away when it can see them, and up to 14 when it cannot (`AlarmGoal`). It calls through its crest, and every one of the herd within 48 blocks runs away. When the hunter is close or already after somebody, it only hoots and runs at once. The same happens when somebody hurts one.
- Pteranodons, unconscious hunters and the [young](#growing) scare nobody. A Megalodon only does right at the shore.
- It runs 10.2 blocks per second, a bit faster than a Tyrannosaurus and slower than a Utahraptor. Whatever catches up gets the tail. When there is no way out, it turns around and kicks (`FleeGoal`).
- A tame one stays and warns its owner instead, also with a rider: it hoots when a hunter comes closer than 40 blocks, even behind a hill, and when a mob within 24 blocks is after it or its owner. It leaves out your own dinosaurs, waits 10 seconds between two warnings, and mentions the same hunter again after a minute.
- When calm, it grazes, see [food](#food).

## Flying

- On a Pteranodon, an Argentavis or a Quetzalcoatlus the jump key takes off, from the ground or the water, and starts a landing in the air. Press it again to stay up. Flying down into the ground lands as well.
- Forward flies where you look, up and down included. Without a key he slows down and hovers, so you can look around and shoot. Back brakes, then backs up slowly. Sneak does not get you off in the air.
- He flies 14 blocks per second, or 24 while sprinting, which costs [stamina](#riding). It comes back in 25 seconds while he hovers. Without any he flies at normal speed, but never falls out of the sky.
- Look down more than 50 degrees while sprinting to dive, up to 40 blocks per second and without costing stamina. What he hits takes 6 to 20 damage, more the faster he is, and everything within 3 blocks half of that. After a miss it takes him a second to get up. The dive never hurts him or his rider.
- Those are the numbers of the Pteranodon. The Argentavis flies 16 and 26 blocks per second, dives at up to 45 and hits for 8 to 26.
- Without a rider he comes down by himself. A tame one flies after his owner from more than 24 blocks away, and stays above until the owner is on the ground.
- Wild Pteranodons take off every minute or so, circle over the nearest shore and land again (`SoarGoal`). They leave players alone, and fly away from whatever hurts them (`FlyAwayGoal`). Wild Argentavis hunt from the air, see [Carrying](#carrying).
- `Flight` has the numbers for a species. `Flying` decides when it is in the air, `FreeSteering` turns wishes into curves, and `WingBeats` picks the animation. `FreeMotion`, `FreeSteering` and `Attitude` know nothing about air, so they work under water too.

## The flying truck

A Quetzalcoatlus is as tall as a giraffe, and his wings are 20 blocks wide. He lives alone or as a pair in open land: plains, savannas, swamps, beaches and rivers. The male has a tall crest, the female is a little smaller.

- **The net:** fly low over your own dinosaur or stand beside it and press G. It is pulled up and sleeps in the net while you fly, also over the sea. Press G again close to the ground, and it stands there. From high up, over deep water or where it has no room he keeps it and tells you why.
- **Tame sea animals travel the same way:** pick one up at the surface of the water and set it down in a tank or any other water that is deep and wide enough for all of it. It does not run out of breath in the net, however long you fly. He never sets one down on dry land, and when in doubt keeps it. That is the Ichthyosaurus, the Archelon and the Dunkleosteus; the Elasmosaurus, Megalodon, Mosasaurus and Deinosuchus are too heavy.
- He carries everybody up to the size of a Triceratops or a Stegosaurus, but no giants. **Up to three at once**, like three Utahraptors that stand together: the nearest ones first. Those of your team count as well. Whoever sits on one of them gets off first.
- The heavier the net, the slower he flies, down to two thirds of his speed, and the more stamina hurrying takes.
- Nothing can hurt what hangs in the net. If he dies, passes out or loses his saddle, it floats down to the ground. When you leave the game with him, it is still in there when you are back.
- **He carries three.** The owner sits in front and steers, the others can shoot and use things. Behind the disc on his saddle is a large chest: look at it from any seat and use it.
- **He flies slowly, but far:** 12 blocks per second, or 20 while sprinting. A little downwards he glides without getting tired, however fast he is. He is no good at hovering: that takes stamina, and without any he sinks.
- **He needs room to take off:** 11 blocks above him, and 6 to each side. Otherwise he stays on the ground and you get a hint.
- **Wild ones stalk through the grass like storks** and swallow what is small enough: dodos and other [small animals](#small-animals), fish, a Compsognathus, and newborn dinosaurs. Never pets, and nobody with a name.
- **Come too close, and he rattles his beak.** After three warnings he picks you up, shakes you for a second and throws you 6 to 10 blocks away. That costs 2 health and the fall. Hit him for 12 damage, and he lets go. A raised shield keeps the beak away.
- He is weak on the ground for his size, and flies away from whoever is much bigger.
- Shoot him in the air, and he comes down slowly. Feed him fish or meat while he sleeps, or find his nest in open land.

For another one that carries others: a `Grasp.Sling` with the numbers and the points for the ropes, and a model `<species>_net`. `Slinging` does the rest. A `Gulp` in `gulp()` is for whoever swallows small prey whole, with the `SwallowGoal` and the `SmallPreyGoal`. A big glider has a `Glider` in its `Flight`.

## Diving

- At the surface the Spinosaurus swims like the others, only faster. Look down while going forward or hold V to go under. V can be changed in the controls.
- Under water, forward goes where you look, at 8 blocks per second or 12 while sprinting. Jump rises and V sinks, with or without forward. Near the surface he comes up by himself unless you look down. Sneak gets you off anywhere. The Deinosuchus does 10, or 16 while sprinting.
- He never drowns, not even unconscious: then he floats at the surface. Your own air lasts three times as long while you ride him.
- He bites with a sweep of his head, up and down as well, and 35% harder than on land (the Deinosuchus 15%). He only roars at the surface.
- He climbs banks up to 3 blocks high, and stands up by himself where the water gets shallower than about 7 blocks.
- Wild ones stroll along the shore, and spend a good part of their time in water nearby: they swim, dive, eat fish, or lie in wait with only their sail and eyes above it (`HauntWaterGoal`, `Haunt`). Without water nearby they behave like a Tyrannosaurus.
- Tame ones follow their owner into the water, dive when the owner does, and fight there. Told to stay, they float in place.
- `Dive` has the numbers for a species, and `Diving` decides when it is under water. The movement box starts at the belly there, because the legs are folded away.

## Giant crocodiles

A Deinosuchus lives alone in swamps, mangroves and big rivers. It is as strong as a Spinosaurus, and much harder to see.

- **It lurks** (`AmbushGoal`, `Hiding`): only eyes and nostrils are out of the water, and it comes closer without a sound. Other animals notice it only from close. In shallow water it lies at the bank.
- **It lunges** up to 12 blocks far (`LungeGoal`, `Lunging`), also onto a bank 2 blocks high, and from below at whoever swims. A raised shield stops it. After a miss it needs 7 seconds.
- **It seizes** players, and animals up to the size of a cow or a Utahraptor, and drags them backwards into the water (`DrownGoal`, `Drowning`). There it rolls 2 to 4 times: every turn does 6 damage, and your air runs out as well. Then it eats or drops what it has. What is too big is only bitten.
- **To get free,** hit it with the attack key: 14 damage are enough, also from friends. Full iron armor survives a grab, because it only rolls twice then. Without armor and without hitting back you are dead.
- Without water nearby it shakes its prey twice and drops it.
- **On land it is slow.** It can run for 3 seconds, then it needs 8 to get its breath back. Get 14 blocks away from the water, and it lets you go. By day it lies in the sun with its mouth open (`BaskGoal`), and hisses before it gets up to attack.
- It bites to both sides, and hits with its tail whatever stands behind it (`Striking`, the same as for the [Brachiosaurus](#the-walking-base)).
- **Arrows bounce off the plates** on its back and its tail, tranquilizer arrows as well, and other hits do less there. Head, sides, legs and belly are open.
- **It fights a Spinosaurus** as soon as they meet (`RivalGoal`). That is close: in the water the crocodile has the better chances, on land the Spinosaurus. Whoever is down to a quarter of its health swims away. Neither looks for the other. The entity type tag `<species>_rivals` says who fights whom.
- **It guards its nest** (`GuardNestGoal`). It hisses when you come close, and attacks if you stay. Sneaking does not help there.
- Knocked out in deep water it floats, so you can feed it there.
- **Nothing is faster in the water,** and it dives. Whoever sits on it stays on when it rolls.

For another one that does this: `Grasp.Jaws` with a `DeathRoll`, the animations above, and the goals `LungeGoal` and `DrownGoal`. A `Hide.Lurk` and the `AmbushGoal` let it hide in the water before.

## Living in the sea

- The Megalodon has no legs and never leaves the water. He holds his depth without a rider's keys, and at the surface his back and fin are out of the water. Riding him works like [diving](#diving), at 9 blocks per second or 15 while sprinting.
- Sprint steeply up to the surface to leap out of it, about 3 blocks high. Any other way he stops at the surface and at beaches, so he does not strand himself by accident.
- **Out of the water he dies.** He has breath for 30 seconds, then loses all his health in 20 more. Until then he hops to the nearest water within 32 blocks. With a rider he hops where the rider looks. Water more than 1 block deep is enough to breathe, and from 2.5 blocks on he swims again.
- Attack is a heavy lunge, or a quick snap while sprinting. R shows his jaws. He never drowns, and your own air lasts three times as long while you ride him.
- Knocked out he rolls onto his back and floats up to the surface.
- Wild ones cruise all the time, now and then with the fin out or with a leap (`CruiseGoal`). They notice players in the water or right next to it within 40 blocks, and smell anything that bleeds in the water within 56, even through walls (`SmellPreyGoal`).
- They hunt in passes: charge, bite, swim on, turn around (`SeaHuntGoal`). Boats break with the first bite. Someone on land is safe: he circles off the shore until they come back in, or leaves when he keeps getting shot.
- Tame ones follow their owner in the water and wait there while the owner is on land.
- The [Ichthyosaurus](#the-first-mount-for-the-sea) and the [Archelon](#the-giant-turtle) live in the sea as well.
- The fish and other small ones make no sound while they swim, crawl or jump. You only hear a quiet splash when something scares them.
- For another species like this, set `aquatic` in its `Dive`. `Diving` keeps it in the water, `Stranding` is what happens on land, and `Flopping` picks the animation for that.

## Pups at the coast

Nobody tames a grown Megalodon or a grown [Mosasaurus](#the-king-of-the-deep-sea). Their pups live alone in shallow water close to land, between kelp and seagrass if there is any, and call for their mother.

- **Win one over:** hold raw beef, porkchop, mutton or prime meat and wait in the water. It takes 12 meals with 25 seconds in between. Whoever sprints or hits it scares it away.
- **Its mother comes back** every 3 or 4 meals (`MotherVisits`, `SearchYoungGoal`). First you hear her roar far away. From then on her pup listens and takes nothing more, and about 7 seconds later she comes out of the deep. She circles around her pup for half a minute and calls.
- **Hide from her:** between kelp or seagrass (4 blocks of it right around you), behind rocks, on land, or simply more than 24 blocks away from the pup. She does not find you then and leaves. Right next to the pup she always does.
- When she has found you, she attacks. Get out of the water or 40 blocks away from the pup, and she lets go and swims off. After 70 seconds she does that anyway.
- She only comes where the water is deep enough for her. Right at the shore, in less than about 5 blocks of water, she does not get to you, and gives up.
- For another species: `withVisits()` on its `Mammal`, the `SearchYoungGoal`, and a [spawn rule](docs/SPAWNING.md#the-sea) with `grown` for its pups. `dinomod:hides_divers` are the plants.

## The king of the deep sea

A Mosasaurus is as long as a Megalodon, 24.9 blocks, and swims alone in the deep oceans, up to 40 blocks deep. His pups live [at the coast](#pups-at-the-coast), and are won over there.

- **He comes from below.** When there are about 15 blocks of water under you, he sinks down there first. You hear him growl, a big shadow is under you, and bubbles rise around you. After 3 seconds of that he shoots straight up with open jaws, takes boats apart and throws up whoever is in them. **Swim away sideways as soon as you see bubbles,** and he misses. Then he hunts like a Megalodon for a while, before he tries it again.
- **He seizes his prey.** Whoever is small enough, so any player, hangs in his jaws and is shaken for 2 seconds. Hurt him enough and he lets go. A shield stops his jaws.
- Whoever gets close behind him is hit by the tail.
- **Tame ones** can be ridden with the throne, at 8.5 blocks per second or 15.5 while sprinting. Its two sea lanterns shine. Attack bites, G seizes what is in front of him or lets go of it, R roars.
- **He and the Megalodon are rivals.** Two grown wild and healthy ones notice each other from 128 blocks away, drop whatever they are hunting and swim at each other. It always comes to a duel: they circle around each other, ram each other and bite, until one of them is down to a third of his health and flees. Seldom one of them dies. After that they leave each other alone for a Minecraft day. They only care about each other then, so it is a good moment to watch, or to get away. Tame ones fight like that as well when you send yours at a wild one, but not while you ride him.

For another one that does this, see `Mauling`, `StrikeFromBelowGoal` and `DuelGoal` in the [code guide](docs/CODE_GUIDE.md#shared-systems-who-uses-what).

## The first mount for the sea

An Ichthyosaurus is the dolphin of his time: 5.7 blocks long, fast, and he hurts nobody. In all seas but the frozen ones 4 to 8 of them swim together close to the surface, mostly with one or two young ones.

- **They leap one after another,** 4 to 5 blocks high, now and then, and above all when somebody can see it (`LeapTogetherGoal`). They also like to pass by boats and divers.
- **Win over a young one:** hold raw cod, salmon or tropical fish and wait in the water. It comes, shies away once, and stops with its snout in front of your hand (`SwimForFoodGoal`). Right-click it 5 times, with 12 seconds in between. The grown ones only watch. After the last meal it rolls over for joy and is yours.
- **Do not rush in.** When somebody sprints closer than 5 blocks, or hits one, all of them flee. The same when a hunter comes, like a Megalodon.
- **Riding** works like on a Megalodon, at 7 blocks per second or 13 while sprinting. Sprint up out of the deep and he leaps about 8 blocks high, less from close below the surface. Attack snaps, R whistles.
- Tame ones follow you in the water, and defend you. Out of the water he has breath for 30 seconds as well.
- `trusting()` on a `Mammal` says that the grown ones do not mind.

## The giant turtle

An Archelon is 9.7 blocks long and 10 wide with her flippers spread. She flies slowly through all seas but the frozen ones, and hurts nobody who leaves her alone.

- **She breathes air:** every 45 to 90 seconds she comes up and drifts at the surface for a while, with her head out (`BreatheGoal`). That is the best moment to look at her from a boat.
- **She bites back.** Whoever hits her gets the beak, but she does not go further than 8 blocks after him.
- **Nobody tames a grown one.** Hatch one of her eggs, see [EGGS.md](docs/EGGS.md). Most of them come from [a beach at night](#a-night-on-the-beach).
- **Her saddle is the island of a castaway,** with a palm, a lantern that lights up the night, and a chest with 54 slots behind the only seat. Turn around on it and use the chest: its lid opens while somebody looks into it. The island stays dry as long as she does not dive.
- **Riding:** 3.2 blocks per second in the water or 5.3 while sprinting, at the surface and below it. She crawls on land, 1.2 or 1.9 blocks per second, and climbs one block. Your air lasts three times as long. Attack bites, R hisses.
- Barnacles grow on every wild one, and on a tame one three days after she has grown up.
- She is at home on land as well: she never dries out, and a tame one follows you there.

## A night on the beach

Now and then a wild Archelon comes out of the sea at night to bury her eggs in a beach of sand, red sand or gravel (`BeachNights`). Stay at a beach for a few nights and you will see it. It takes about two minutes:

1. She crawls up to 20 blocks from the water in a straight line, and stops to catch her breath.
2. She digs a hole behind her, lays her eggs, and pushes the sand back over them.
3. She crawls back in a curve. Behind her stays a track, three blocks wide.

- **In the morning** you find the track, and a low heap of sand at its end. That also happens on beaches where nobody was at night. The wind blows half of the track away after half a day, and all of it after about a day, piece by piece.
- **Brush the sand away.** It takes a [brush](https://minecraft.wiki/w/Brush), three layers and about 4 seconds. Between the small white eggs are 1 to 3 big ones. Sneak and right-click with both hands empty to take one.
- **While she is there, keep away.** Closer than 7 blocks to her body she opens her beak and hisses. After two warnings she bites whoever is still within 3 blocks, and so does anybody who touches her nest. Walk away, she is slow, and then she goes on with her work. Once she is back in the sea nobody guards it.
- **If nobody takes the eggs,** the young ones dig themselves out in the second night after, up to 9 of them, and run crosswise to the sea. They trip a lot. Most of them swim away and are never seen again, one in five stays.
- A stretch of 96 blocks has at most one nest, and then none for three nights. She never nests where somebody has built something within 5 blocks, or in the light of torches. Tracks never replace anything, and whatever you build takes their place.
- With `/gamerule mobGriefing false` or `doMobSpawning false` nobody comes ashore.
- `/dinomod nest night` sends one to the beach around you right away, and `/dinomod nest <place> archelon <eggs>` buries a nest.
- For another species like this: `inSand()` on its `EggTraits`, a rule that lets it appear in the sea, `BeachNester` with a `Landfall`, the goals `NestAshoreGoal` and `RunToSeaGoal`, and the animations `dig`, `lay`, `cover` and `pant`.

## The gentle giant of the sea

An Elasmosaurus is 19.7 blocks long, and most of that is neck. In all seas but the frozen ones one or two of them pass by now and then, always with a calf at their side.

- **He eats fish** and leaves everybody else alone, also those who bleed. One sweep of his jaws can catch several of a shoal at once. He snaps at whoever is beside him as well (`Blow`).
- **The mother guards her calf** (`GuardYoungGoal`). Come closer to it than 16 blocks in the water, and she comes between it and you, holds that place and warns you twice, then she roars. If you are still closer than 8 blocks to it after that, she attacks, and only lets go once you are 36 blocks away from it. Whoever hits the calf has her after him at once.
- **Win over the calf:** it eats raw cod, salmon and tropical fish from your hand under water, 8 times with 15 seconds in between, but not while a grown one is awake within 24 blocks. So lure the mother away or knock her out. Alone it whimpers for her. After the last meal it swings its neck and slaps the water for joy.
- **Riding** works like on a Megalodon, at 6 blocks per second or 11 while sprinting. He turns slowly. Sprint up out of the deep and the whole giant leaps out of the water.
- Out of the water he has breath for 45 seconds.

## The armored fish

A Dunkleosteus is 8.5 blocks long, slow, and has blades of bone instead of teeth. One or two of them swim in all oceans but the frozen ones and the shallow sea, between 4 and 20 blocks deep.

- **His front half is armor.** It only takes half of the damage, like the frill of a Triceratops. Flanks and belly are soft, and the head hurts him twice as much between the plates.
- **He hunts** when he is hungry or smells blood, and swallows fish whole. Players he leaves alone, unless they bleed, hit him or come close to his nest.
- **His nest lies on the bottom of the sea,** between rocks and kelp, or between corals where it is warm. One parent always circles above it. Come closer than 14 blocks, and both turn towards you and clap their blades together once. Leave within 4 seconds, or they attack (`GuardNestGoal`, `CircleNestGoal`).
- **He can only be tamed from an egg, and that one hatches under water.** Lay it on the ground of the sea, a lake or a pool, 2 blocks from a magma block. Instead of water it needs a **brush**: algae grow on it, about 3 times until it hatches after 45 minutes. On land it dries out and dies slowly. See [EGGS.md](docs/EGGS.md#under-water).
- **Riding** works like on a Megalodon, at 5.5 blocks per second or 11 while sprinting. He turns slowly and leaps about 4 blocks high.
- Out of the water he has breath for 35 seconds.
- `underWater()` on `EggTraits` says that eggs belong in water. Nests, mothers, thieves and the thermometer go by that.

## Hunting

- The Tyrannosaurus attacks players he sees within 20 blocks of his centre, or 16 if they sneak, and anything that hits him. He gives up beyond 64 blocks, or 10 seconds after losing sight. For the Utahraptor, the Allosaurus and the Smilodon it is 24 and 19 blocks, and they give up beyond 48, the Allosaurus beyond 56. The Spinosaurus notices players within 16 blocks, or 28 if they are in the water or right next to it. The Deinosuchus does the same, but only close to the water.
- That goes for hungry ones. A full one of these leaves players alone who stay more than 8 blocks away from its body.
- Wild hunters go hunting when their [food](#food) drops below 60%, and stop when they are full (`HuntPreyGoal`). After that they are peaceful for about 40 minutes. They look for animals and other dinosaurs within 32 blocks, **also for tame dinosaurs**, but not for dogs, cats and horses that belong to somebody, or for villagers.
- They only pick a fight they can win: the prey may have up to 80% of the hunter's health, and only a third if it is a dinosaur that fights back. That is all of them except the Parasaurolophus, the Megaloceros, the Doedicurus, the Compsognathus, the Dodo and most other [small animals](#small-animals). Raptors add up the health of their pack. Prey that defends its herd counts its mates within 32 blocks as well, so a Tyrannosaurus only goes for a Triceratops when it is less than a quarter grown and alone.
- A wild hunter eats animals whole, so they drop nothing. Dinosaurs that belong to somebody still drop their inventory.
- **Big ones leave crumbs alone.** A hunter does not bother with prey that has less than a 45th of its health: chickens and rabbits for a Tyrannosaurus, cod, salmon and the other small fish for a Megalodon or a Mosasaurus. Below 35% food it takes them as well, and always when they bleed or started it. Those made for small prey, like the Quetzalcoatlus, the Elasmosaurus and whoever goes fishing, take it anyway.
- **A chase that gets nowhere ends.** When a wild hunter has not hit its prey for 7 seconds and is not getting closer either, it leaves that one and goes for the nearest other prey. It does not come back to the first one for 30 seconds, and if there is nobody else, it rests that long. Sneaking up, lying in wait and waiting for its turn in the pack do not count. This is not about players: how a hunter loses you has not changed.
- `HuntGoal` charges in a straight line at where the target is heading and bites on the run. Targets that stand still get the lunging bites, from where the jaws really come down for somebody of that size. A species whose attack comes in lower than its head, like the paw of the Smilodon, says what it aims for in `placeToStrike`.
- **The Tyrannosaurus, the Spinosaurus and the Allosaurus also bite right in front of their toes.** They pull the head in and snap at whoever stands there or walks past, and in a crowd they take whoever they can reach best at that moment. After any attack they need a second before they do that again, and a second and a half against a single enemy. The Spinosaurus steps back while he does it.
- **Tail spin:** with two or more enemies close to him, or one behind him or between his legs, the Tyrannosaurus growls, turns once all the way around and sweeps his tail over the ground, at most every 10 seconds. It hits everybody within about 11 blocks once. Whoever is up to about as big as an Aurochs flies about 9 blocks, bigger ones less far, and a Triceratops only stumbles. A Brachiosaurus hardly moves.
- The Utahraptor jumps onto ledges up to 2 blocks high, and over fences and walls, when they are in his way (`Footing`, `DinosaurMoveControl`).
- The Spinosaurus follows into deep water and bites there, from below if he has to (`SwimHuntGoal`). The [Deinosuchus](#giant-crocodiles) is at home there anyway. The others on land stay out of water more than 1 block deep, and go around or wait at the shore. Only tame ones swim, to follow their owner or to go home. If they end up in it, `LeaveWaterGoal` takes them to the nearest shore. They climb banks up to 2 blocks high.
- While fighting or fleeing, grown ones that [break trees under a rider](#riding) also do it on their own (`TreeBreaker`). Only grown trees count, not placed leaves or log buildings, and the `mobGriefing` game rule turns it off.

### At walls

- **Heads and tails bend away from walls**, fences and trunks (`Elbowroom`). A Tyrannosaurus lays its tail along the wall behind it and turns its head aside.
- They stop their strolls before their head is in a wall, and do not turn into one while they stand.
- With a rider they stop when the head is about to touch the wall. Trunks do not count, so you still get through forests.
- In narrow corners and while they hunt a bit of them can still get into a block.

### Hiding

- **Nothing solid lets an attack through** (`Cover`): no bite, tail, stomp, leap or grab, with or without a rider. It counts from the middle of its body, so a head that reaches into a wall hurts nobody. One free line is enough, so whoever shoots out through a gap can be bitten through it.
- Leaves protect nobody, they only hide you. Neither do trees that it runs down.
- **Glass:** they see you through it and smash it. That takes the force out of the attack, so it is a second until the next one can hurt. A Compsognathus is too small for that, and with the game rule `mobGriefing` off nobody does it. The [clear glass](#fences-and-gates) of the zoo always holds.
- Wild meat eaters that lose sight of a player give up after 10 seconds, also a whole pack. Then they search: they go to where they saw you last, look around and growl, and leave after about 25 seconds (`Searching`, `SearchGoal`).
- Hollow trunks are good places to hide. Go to the middle, because they reach in at the ends.

## Pouncing and packs

- The Utahraptor crouches for 0.4 seconds, then leaps 4 to 10 blocks, up to 3 blocks higher, to where its target will be (`Pouncing`). Step aside at the right moment or raise a shield, and it misses. It needs 6 seconds before the next leap.
- What it hits takes 4 damage. Players and mobs up to 1.4 blocks wide and 2.2 high are pinned for up to 3 seconds and get three bites of 2 damage. From bigger ones it just drops down.
- A pinned player lies on the ground and cannot walk or jump, but can look, hit, shoot, eat and use items. 8 damage make the raptor let go sooner. Being pinned is the effect `dinomod:pinned`, so it always ends by itself. After that, `dinomod:wary` keeps everyone from holding the same victim for at least 10 seconds. Nobody grabs what another one holds. Only one with a rider still bites it.
- Leaping (`Pouncing`) and holding (`Holding`) are two systems. A species may have one, both or none: a [Pulmonoscorpius](#scorpions) holds without leaping, a Chimerarachne leaps without holding.
- Wild raptors within 32 blocks join a hunt, and so do tame ones with the same owner. They take turns (`PackHunt`): one attacks, or two in a pack of four or more, while the others circle about 7 blocks away from all sides. During a pin the rest keep off. Wild ones also pause between attacks.
- When calm, a wild pack roams together like a [herd](#herds).
- A wild raptor that is alone and below a quarter of its health runs away.
- For another pack hunter, set `social` in its species and use `PackHuntGoal`, `JoinPackGoal` and `HerdGoal`.

## Dodos

The dodo takes the place of the chicken (`DodoEntity`). In the Overworld chickens no longer appear by themselves, and small zombies walk instead of riding on one. Chickens that are there already, and those from spawn eggs and commands, stay.

He is small and harmless, but a dinosaur of the mod like all others: wild nests, eggs to incubate, colors from both parents, growing, hunger, torpor, wounds, your herd and its commands. Only nobody rides him.

- He lives in groups of 5 to 9 in plains, savannas, forests, jungles and on beaches, and there are nearly always some around, see [SPAWNING.md](docs/SPAWNING.md#small-animals).
- **Taming:** hold out seeds. He comes and dances for you. Right-click him with them, 3 times in all, and wait 20 seconds in between while he chews. That works with grown ones too.
- **Two kinds of eggs.** Every grown female lays a dodo egg every 5 to 10 minutes, wild or tame, without a mate. That one is for cakes and pumpkin pies, or to throw, and nothing ever hatches from it. Eggs with a chick inside come from [breeding](#breeding) and from [wild nests](#wild-nests).
- **Nobody defends the nest.** Take an egg, and the whole family comes and stares at you.
- **He is afraid of nobody.** He comes up to you and follows you for a while. Once you stand still or walk slowly, he stands in front of you and stares. In front of a big meat eater he does the same, until it eats him. Only when he is hurt does he run, and then in circles.
- He trips over his own feet about every two and a half minutes, and more often when he runs. That does not hurt him. He falls slowly and never gets hurt by it.
- At night he sleeps with his head under his wing, and only a blow wakes him. A tame one gets up when you leave.
- He carries 9 stacks, and gives feathers and dodo meat. Meat eaters eat that like chicken.
- All hunters take him, even the Compsognathus (entity type tag `dinomod:easy_prey`).
- To try it: `/dinomod animate @e[type=dinomod:dodo] trip` (`stare`, `graze`, `dance`, `sit`, `roost`), and `/dinomod nest find dodo`.

## Small animals

Thirty-one animals that give every land some life, twenty of them [smaller still](#critters). They have no abilities of their own, but they are dinosaurs of the mod like all others: colors, wounds, torpor, hunger, breeding, growing, your herd and its commands.

| Animal | Like | Lives in | Eats from your hand | Gives | When you hurt it |
|---|---|---|---|---|---|
| Aurochs | Wild cattle | Plains, meadows, savannas, forests, floodplains | 5 times wheat, hay or apples | Milk, 3 to 5 beef, 1 to 3 leather | The herd fights |
| Leptictidium | A hopping mouse with a trunk | Forests, jungles | 3 times sweet berries, glow berries or spider eyes | 1 raw meat | Runs |
| Ailuravus | A giant squirrel | Forests, jungles, taigas | 3 times apples, pumpkin seeds or sweet berries | 1 to 2 raw meat, 0 to 1 leather | Runs |
| Geiseltaliellus | A lizard with a crest | Jungles, swamps, rivers | 2 times melon slices, glow berries or spider eyes | 0 to 1 raw meat | Runs on two legs |
| Lystrosaurus | A pig with tusks and a beak | Plains, savannas, badlands, deserts, volcanic land | 3 times carrots, potatoes or beetroots | 1 to 3 porkchops | Fights |
| Ceratogaulus | A gopher with two horns on its nose | Plains, savannas, mountains | 3 times carrots, potatoes or beetroots | 1 raw meat | Fights |
| Myotragus | A small goat | Mountains, taigas, snow | 3 times wheat, hay or sweet berries | Wool, 1 to 2 mutton | Runs |
| Nuralagus | A giant rabbit | Forests, taigas, mountains, snow, mushroom islands | 2 times carrots or dandelions | 1 to 2 rabbit, 1 to 2 rabbit hide, seldom a rabbit's foot | Runs |
| Priosphenodon | A lizard with a beak | Deserts, badlands, volcanic land, beaches | 3 times cacti, melon slices or dandelions | 1 raw meat | Runs |
| Diplocaulus | A newt with a head like a boomerang | Swamps, rivers, in the water | 3 times cod, salmon or spider eyes | 0 to 1 raw meat, 0 to 2 slime balls | Swims away |
| Leptolepis | A small fish, in shoals of 6 to 12, and up to 40 in the sea. Now and then one jumps out of the water | Rivers, swamps, coasts, seas | 2 times kelp | 1 cod | Swims away |

- **Taming:** at any age, also with others around. Between two meals it chews for 10 to 60 seconds. Those on land come when you hold their food.
- **Breeding:** the Geiseltaliellus, the Priosphenodon and the Diplocaulus lay [eggs](docs/EGGS.md) and have [nests](#wild-nests). All others [carry their young](#pregnancy).
- **The Aurochs** is the only one you can ride, with a saddle from 3 leather, 2 wheat, an iron ingot and a bucket. He has one seat, no special key and 9 stacks of room without the saddle. Grown tame cows give a bucket of milk, once a minute. The bulls are bigger, nearly black and have a hump, and most herds have just one.
- **The Myotragus** gives 1 to 3 wool when you shear a tame, grown one, in the color of its coat. It takes 10 minutes to grow back, or two thirds of that when it is well fed.
- **String:** one wool and any sword or axe, anywhere in the crafting grid, make 4 string. The tool stays there and wears a little.
- They have no inventory and no work, and only nests and herds are defended by those that fight.
- They are one class (`SimpleAnimalEntity`), and each of them is only numbers in `SimpleAnimals`. How to add one is in [CODE_GUIDE.md](docs/CODE_GUIDE.md#the-next-remade-animal).

### Critters

Ten more on land and in the air, and ten in the water. They have all systems of the others, and are simple as well.

| Animal | Like | Lives in | Eats from your hand | Gives | When you hurt it |
|---|---|---|---|---|---|
| Meganeura | A giant dragonfly | Swamps, rivers, jungles, close to water | 2 times spider eyes | Seldom a phantom membrane | Flies off |
| Kalligramma | A butterfly with eyes on its wings | Meadows, plains, cherry groves, flower forests | 2 times any small flower | | Flies off |
| Protoluciola | A firefly, in swarms of 8 to 14 | Swamps, rivers, meadows, forests, cherry groves, taigas | Sugar or glow berries, once | Seldom glowstone dust | Flies off |
| Anurognathus | A fluffy pterosaur, small as a bat | Forests, taigas, swamps, rivers, hot springs | 2 times spider eyes | | Flies off |
| Titanomyrma | A giant ant, in lines. Few are queens with wings | Forests, redwood forests, plains, savannas, jungles, badlands | 2 times sugar or honey | | All of them bite |
| Confuciusornis | A bird. Males have two long ribbons | Forests, cherry groves, taigas, araucaria highlands | 2 times seeds. Sneak up to it | 1 to 2 feathers, 0 to 1 raw meat | The flock flies off |
| Arthropleura | A millipede of 2 blocks | Redwood forests, jungles, swamps, dark forests | 3 times ferns or moss carpets | | Curls up |
| Beelzebufo | A round toad with a wide mouth | Swamps, jungles | 3 times spider eyes, rabbit or raw meat | 1 raw meat, 0 to 1 slime ball | Bites |
| Proganochelys | A turtle with spikes | Savannas, deserts, floodplains, beaches | 4 times melon slices, seagrass or dandelions | 1 turtle scute | Pulls everything in |
| Deinogalerix | A hairy hedgehog without spines | Taigas, groves, dark and windswept forests | 3 times spider eyes, rabbit or raw meat | 1 raw meat | Bites |
| Walliserops | A trilobite with a trident | Oceans, shallow seas, on the ground | 2 times seagrass or dried kelp | | Rolls up |
| Dactylioceras | An ammonite, swims shell first | Oceans, shallow seas | 2 times cod or tropical fish | Seldom a nautilus shell | Swims away |
| Passaloteuthis | A small squid, in shoals | Oceans, shallow seas | 2 times cod or tropical fish | 1 to 2 ink sacs | Leaves ink behind |
| Eurypterus | A sea scorpion with paddles | Rivers, swamps, shallow seas, on the ground | 3 times cod or spider eyes | | Pinches |
| Anomalocaris | A hunter with two spiny arms | Oceans, shallow seas | 3 times cod or salmon | | Grabs |
| Opabinia | Five eyes and a trunk with a claw | Deep and cold oceans, close to the ground | 2 times seagrass or spider eyes | | Swims away |
| Stethacanthus | A shark, in small packs. Males have an anvil on their backs. It jumps as well | Oceans, shallow seas | 4 times cod or salmon | 1 to 2 cod | Bites |
| Macropoma | A coelacanth, hangs head down | Deep oceans | 3 times cod or salmon | 1 to 2 cod | Swims away |
| Keichousaurus | A tiny marine reptile with a long neck | Shallow and warm seas, beaches, rivers, swamps, hot springs | 3 times cod or tropical fish | 0 to 1 raw meat | Swims away |
| Cephalaspis | A fish with a horseshoe for a head, digs | Rivers, swamps, on the ground | 2 times seagrass or kelp | 1 cod | Swims away |

- **The first five are tiny** (`isTiny`). There are many of them, so they have none of what nobody would notice: no torpor, so tranquilizers do nothing, no hunger, no orders, no place in your herd and no nests.
- **A tame tiny one lives where you won it over,** up to 8 blocks around that place, and so do its young. It never disappears, so you can keep butterflies and fireflies in a garden or behind glass. Right-click it to turn on the breed mode. They come when you hold their food.
- **By night** the Protoluciola glows, a warm spark that pulses softly and is seen from more than 40 blocks away, and the Anurognathus hunts. By day they sit in the grass and hang on trunks. The other two in the air sleep by night.
- They grow up in 8 to 30 minutes. The Confuciusornis, the Beelzebufo and the Proganochelys lay eggs and have [wild nests](docs/SPAWNING.md#in-the-world), all others bear their young.
- The Keichousaurus comes ashore on sunny days. When one lies in the sun, the others follow.
- Those that roll up take a quarter of the damage while they are closed.
