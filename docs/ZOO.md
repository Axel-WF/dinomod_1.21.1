# Zoo

**Status:** the [fence](#fence), the [paddock station](#paddock-station), the [skeleton stand](#skeleton-stand), the [fossils](#fossils), the [aquarium glass](#aquarium-glass) and [tanks](#tanks) are built. Everything else is planned with the owner.

Pens, glass cases, aquariums and a museum: a place to show what a player has raised, alive or not.

## Decided by the owner

- Fences like in Jurassic Park: a concrete base, steel posts and cables. **Not electric.**
- A block registers the dinosaurs. They roam, take it easy and do not wander off.
- Glass cases for small live animals.
- Aquarium glass.
- Lamps and warning signs for the top of the posts.
- [Skeleton stands](#skeleton-stand) with a slot that takes the remains of any dinosaur. They show it as a skeleton, or embalmed, looking exactly like it did alive.
- Skeletons are a new model for each species, and all have the same color.
- [Fossils](#fossils) are found by brushing, like in vanilla's archaeology. They are rare, everywhere in the world, and more common in the bone desert.
- Every species has a fossil of its own, which decides what the stand shows.
- They lie in suspicious sand where the land is sandy, and in suspicious gravel everywhere else. Both are vanilla's, there is no new block. Cobblemon is the example.
- **Fossils are only there to collect and to show.** They never bring an animal back, also not the Megalodon.
- The skeleton models come from the session that makes the dinosaurs, for all species that exist and for every new one, the small animals too. They should look good, but nobody has to go to great lengths for them. The Tyrannosaurus is the sample, and he approved its look.
- **No toys:** no goat lift, mud pool, scratching post or ball.

He liked the first draft as a whole, and these suggestions in it were not discussed one by one:

- Nobody breaks out.
- Grazing in a pen leaves the grass as it is, and still feeds.
- Only tame dinosaurs can be registered.
- Villagers as [visitors](#later), last.

Everything with a number is a first value, to tune by playing.

## Fence

Built, in the package `zoo`. How players use it is in the [README](../README.md#fences-and-gates).

| Block | What it does |
|---|---|
| Concrete base | A low wall with a rounded top. Optional, posts stand anywhere |
| Steel post | Use a post on another one, and it goes on top. Strings its cables by itself (`Cables`) |
| Steel cable | Has no item |
| Steel gate | Panels that make one gate together, in any size. It rolls up into its top row, which stays. The owner chose this for the pens over doors that swing or slide |
| Post lamp | Shines when it is dark outside, or with redstone |
| Warning sign | On top of a post or on its side, with six pictures |
| Clear glass, and panes of it | No visible edges between two blocks. Bulletproof: dinosaurs smash other glass, but not this. For small live animals and for windows |
| [Aquarium glass](#aquarium-glass) | Thick glass for tanks. No visible edges, no dinosaur breaks it, and water has no surface towards it |

- 3 iron ingots make 16 posts. A pen of 48 x 48 blocks, 8 high, takes about 256 of them, so 48 ingots.
- **Cables are real blocks** with a thin model, so they cost nothing to draw. Every one needs something to hold on to at both ends (`updateShape`). That is why a whole row goes when one is cut.
- **On a slope** the lower post also strings cables that end at the ground, if the next post stands higher. Otherwise there would be a hole.
- **A cable stops every body, no matter how small**, but no arrows and no items (`Bars`). Hunters do not see through it either, because vanilla asks the same shape.
- Using a post opens and closes the gate next to it, because of an open gate there is hardly anything left to click.
- **A gate knows where it should end up** (`OPENS`), and each panel whether it is open now (`OPEN`). So redstone may change its mind while it moves. The rows go one after the other, and a row waits while somebody is below it, also only with his tail.
- **Its bars are only for the eye** (`SteelGateBlockEntity`, `SteelGateRenderer`): they follow the panels that are closed, so nothing has to be sent.
- Everything is painted and written by `build_zoo_fence.py` in the tools folder. `HitTest_zoo_fence.java` tests it, and `ClientShow_zoo.java` makes pictures. `check_model_planes.py` finds faces that lie in the same plane and would flicker, also with the bars of the gate, which it knows from the renderer.

## Aquarium glass

Built is the glass, `zoo/AquariumGlassBlock`. How players use it is in the [README](../README.md#fences-and-gates).

- Thick, and does not show the surface of the water behind it, so one looks right in.
- **No shader and no mixin.** The renderer of water, also the one of Embeddium, leaves out the side against a block that covers it, and asks for that shape in the world. Blocks and light ask for the shape that was noted without a world, where this glass covers nothing. So the glass must not be `noOcclusion`.
- It looks like vanilla's glass, with a soft grid: the lines are pale, and only one thin one lies between two blocks, so that they do not hide the fish. It has a light blue tint, so that a tank does not look empty.
- A Megalodon is 25 blocks long. How big his tank has to be needs a test: `SeaHuntGoal`, `CruiseGoal` and `Diving` were made for the open sea. For the Spinosaurus and the Deinosuchus a pool with one glass side is enough.
- A Megalodon is won over as a [pup](../README.md#pups-at-the-coast), so he may grow up in his tank.

## Tanks

Built, in the package `zoo`. How players use it is in the [README](../README.md#tanks).

- **No block and no station.** `zoo/Tank` is a measured body of water, and `Residing` is the dinosaur's side, as for a pen. Only those who live in the water ask, every 5 to 7 seconds.
- **It is a tank** when it has an end in every direction within 96 blocks, no more than 131,072 blocks of water, nothing that lets the water out below its highest layer, and enough walls that are not in the tag `dinomod:natural_ground`.
- **What can fool it:** natural water with a few built blocks at its edge, like a pond with a dock of planks, or a flooded mineshaft. Then those in it stay, which harms nobody. A waterlogged stair or fence in a wall counts as water, so the water behind it is measured as well and the tank is none.
- **Cost:** open water is told apart by looking along four straight lines, about 0.02 ms: it runs far, or nothing around it was built. A measurement counts for 10 seconds for everybody in the same water. A big one is spread over ticks, 2,500 blocks in each, about 0.5 ms a tick: 33 ticks for 82,000 blocks.
- **The paddock station** measures the water when there is some right behind it, behind a wall and no fence. Only tame ones that are in the tank can be chosen.
- **They breathe:** the Mosasaurus, the Elasmosaurus and the Ichthyosaurus come up now and then in a tank (`BreatheGoal`). In the open sea they stay down as before.
- **The way home:** small swimmers in a bucket (`Bucketing`, `AnimalBucketItem`, one item for each species that `SimpleAnimal.isSmallSwimmer()` names, its picture from `bucket_icons.py` in the tools folder), bigger ones in the net of a Quetzalcoatlus (`Slinging`), which only lets go of them in water. The giants are too heavy for it by the rule for the net.

### How big a tank has to be

The station says "too tight" below this (`Tank.hasRoomFor`): sides of 4 times the radius of the body, and 6 blocks more water than it is high.

| Animal | Smallest tank | Deep | Tried, for 5 minutes |
|---|---|---|---|
| Ichthyosaurus | 12 x 12 | 8 | |
| Megalodon | 45 x 45 | 11 | 45 x 45, 12 deep, wild and tame: nothing of him beyond the glass |
| Mosasaurus | 54 x 54 | 12 | 54 x 54, 12 deep, wild and tame: nothing of him beyond the glass |
| Elasmosaurus | 59 x 59 | 9 | |

**Nose and tail stay inside** (`Diving.keepOffWalls`). Only the box runs into walls, and it is far narrower than the animal is long. So from a radius of 2 blocks on, the hit boxes of all of it are kept in the tank, with some room for the tips: whoever reaches out is pushed back and turns to the middle, and in a tank it swims at half its speed. In other water, one that hangs with nose or tail in a wall gets away from it. Tanks count as boxes for this, from their furthest water to their furthest water.

## Paddock station

Built, in the package `zoo`. How players use it is in the [README](../README.md#paddocks).

- **It stands in front of the fence** and not in it, so it never has to hold cables. The board towards the visitors is `PaddockStationRenderer`, and `PaddockBoard` decides what it says.
- **`Pen` measures the ground** column by column, starting behind the fence, every 10 seconds and whenever somebody opens the screen. Steps of up to 3 blocks are no border, because a Tyrannosaurus, Triceratops, Brachiosaurus, Spinosaurus and Mammoth get up those. Everything higher is, so there is no list of fence blocks. Only posts, cables, gates and the station are different: nobody steps or jumps onto the tag `not_stepped_on` (`DinosaurEntity.move`, `Footing`, `DinosaurNodeEvaluator`). They still have to be 3 high, because a raptor may leap onto lower ones. Gates always count as closed. Trees do not close a pen.
- **The side of the visitors is never in the pen.** When the ground behind the fence leads there, there is a hole. The same when it is more than 128 x 128 blocks.
- **A pen that has been closed is remembered**, also over a restart, and everybody stays on that ground. So the hole is where the way out leaves it. If it never was closed, it is where that way climbs over a fence, or where it is narrowest.
- **In a pen everybody goes its own way** (`StrollGoal`): mostly to where nobody is, and one time in three to one of its kind. The rules of a wild herd (`HerdGoal`) would keep them in a heap.
- **The way in** may be up to 160 blocks long, around the whole fence to an open gate (`DinosaurNavigation.findLongWay`). Only without one they turn up inside.
- **Strolling works the same for those told to [wander](../README.md#everyone-else):** `Grounds` is either a `Pen` or a `Range`, the 24 blocks around one spot, which nobody measures.
- **`Residing` is the dinosaur's side**, like `Work` is for the antenna. A dinosaur is in the herd, at an antenna or in a pen, never in two of them.
- **Hunting across the fence** is decided in `Residing.allows`. `DinosaurEntity.canAttack` asks it before a hunt, and `Cover` before every hit, because giants reach over a fence.
- **In the open park** nothing keeps hunters away.
- **Flying animals** stay on the ground, as long as nobody scares them. An aviary comes [later](#later).

### How big a pen has to be

| Animal | Length | Smallest pen |
|---|---|---|
| Compsognathus | 2 | 5 x 5 |
| Utahraptor | 8.5 | 16 x 16 |
| Triceratops | 17.8 | 32 x 32 |
| Tyrannosaurus | 22.6 | 40 x 40 |
| Brachiosaurus | 33.2 | 56 x 56 |

The station says when a pen is too small for somebody: its ground has to be as big as a square with sides of 3 times `bodyRadius()`, 39 x 39 for a female Tyrannosaurus. The player may ignore that.

### What had to be solved

1. ~~Bodies pass through walls.~~ **Mostly done**, see [KNOWN_ISSUES.md](KNOWN_ISSUES.md#1-bodies-pass-through-walls). In a pen also the middle of a dinosaur stays `bodyRadius()` away from the fence. That needs no new collision.
2. ~~Blows go through walls.~~ **Done** for everything solid, see [hiding in the README](../README.md#hiding).
3. ~~Wild hunters hunt tame dinosaurs.~~ **Done.** Whoever is in a closed pen is no prey, and does not hunt what walks by outside.
4. ~~Raptors jump.~~ **Done:** they get up 2 blocks, so a fence of posts and cables has to be 3 high. They only leap further at prey, and there is none for them in a pen.

## Skeleton stand

Built, in the package `zoo`. How players use it is in the [README](../README.md#skeleton-stands).

- **One slot** for [remains](PROGRESSION.md#remains-and-cloning) of any species, or a [fossil](#fossils). It keeps the item as it is, so whoever wants to clone the dinosaur later can take it out again.
- **The stand is one block and very low:** a plate 2 pixels high with a small brass sign. Whoever wants a pedestal builds one below.
- **A rod carries whoever swims,** because its fins hang lower than its belly. It ends in the middle of the body, also behind the plate.
- **On the plate or behind it.** Below a giant nobody finds the sign, so whoever is longer or wider than 2 blocks stands behind the plate when it is put in: on the ground, centered, with its nearest point half a block behind the plate. The player can change that. What hangs is always centered.
- **Always in its real size.**

### How it works

- **`Exhibit.from` is the only place that knows which items fit.** A fossil is an adult male in the usual colors. Nobody knows how it looked, so `Exhibit.canBe` says that it is never embalmed.
- **`Remains` have an age** (`grown`). Those from before that count as adults.
- **`StandPose`** picks one moment from the animations of a species: the longest stride for walking and running, the loudest moment of a roar, right before an attack hits. A species only has the poses it has animations for.
- **`StandFigure` works out everything once** and is thrown away when something changes: the pose, the size, the wires, and for a skeleton every corner of the model (`FigureMesh`). Drawing it is only moving those corners.
- **Embalmed** is a `DinosaurEntity` that only the client has (`Likeness`) and that never joins the world. It holds still (`DinosaurEntity.holdStill`), and the normal `DinosaurRenderer` draws it.
- **Skeletons** take the pose of the living model by the names of the bones. So the shape of babies and the antlers of a stag work without extra code.
- **The middle of what one sees** comes from the resting pose, and it turns around that. The jaws of the Megalodon keep their place in the living model, so their middle is 114 pixels in front of it. With the middle of the current pose it would jump whenever somebody picks another one. Only the height belongs to the pose, so that something always touches the ground.
- **The game asks twice per frame** for everything that is bigger than its block. `StandFigure.isWanted` draws it once, and not at all when nothing of it is in view.
- **The screen needs no packets of its own.** Its buttons are those of vanilla's menus, and `SkeletonStandBlockEntity` checks every setting.
- It is no container for hoppers, only for its own menu.
- `HitTest_stand.java` tests it, and `ClientShow_stand.java` makes pictures.

### Skeleton models

One per species, made by the session for the dinosaurs. The steps are those in [MODEL_GUIDE.md](MODEL_GUIDE.md), without color regions, animations and saddle.

- **Files:** `geo/entity/<species>_skeleton.geo.json` and `textures/entity/<species>_skeleton.png`. The stand looks for these files, and there is no list of species in the code. Both have to be there.
- **The same bone names, parents, pivots and size** as in the living model. Bones may be missing or empty.
- **Done for all 54 species**, see the section "Skeleton" in [MODEL_GUIDE.md](MODEL_GUIDE.md). A new one is only offered embalmed until it has its own.
- What only one sex has, has the same bone names as in the living model.
- **Everybody with an animation `glide` or `fly`** can also hang from the ceiling, in flight.
- **Chimerarachne, Pulmonoscorpius** and all other insects, crabs and trilobites have no bones, so theirs is an empty, pale shell. It is open, so both sides of its faces have to be drawn.
- **Megalodon:** only his giant jaws, because sharks have cartilage instead of bones.

## Fossils

So that a museum does not need a dead pet for every piece.

### How Cobblemon does it

From its wiki, [fossils](https://wiki.cobblemon.com/index.php/Fossil) and [dig sites](https://wiki.cobblemon.com/index.php/Fossil_Dig_Sites):

- One item for each fossil, 15 in all.
- They are in vanilla's suspicious sand and gravel, and only at small dig sites that fit into their biome: a fallen birch, a frozen pond, a den in the jungle. There are 23 kinds.
- Each kind of site has one fossil that is always there, and a few others by chance. The rest of the blocks give bones, coal, ores and so on.

### Ours

- **One item per species**, with an icon of its own: a plate of rock with the skull in it. It must not look like the [trophies](LOOT.md#what-each-one-drops), which are teeth and horns too. That of the Chimerarachne is a piece of amber with the spider inside, which is how the real ones were found.
- **A dig site** is a small place with bones sticking out of the ground, so that one can spot it, and 4 to 6 blocks to brush.
- **One fossil is always there.** The others give bones, flint, clay, coal and seldom an emerald.
- **Which species** depends on the land. Mostly those that live there, now and then any other one.
- **Breaking a block instead of brushing it destroys what is inside**, like in vanilla.

| Land | Looks like | Blocks | Fossils |
|---|---|---|---|
| Deserts, badlands, beaches | A rib cage in the sand | Sand | Allosaurus, Ankylosaurus, Pulmonoscorpius, Priosphenodon, Lystrosaurus, Proganochelys |
| Plains, savannas | A horned skull in a hollow | Gravel | Triceratops, Stegosaurus, Parasaurolophus, Brachiosaurus, Tyrannosaurus, Doedicurus, Aurochs, Dodo, Ceratogaulus, Kalligramma, Titanomyrma |
| Forests, taigas | Ribs under the roots of a fallen tree | Gravel | Utahraptor, Compsognathus, Stegosaurus, Allosaurus, Tyrannosaurus, Pachycephalosaurus, Leptictidium, Ailuravus, Confuciusornis, Deinogalerix, Anurognathus, Protoluciola |
| Swamps, jungles, rivers | Ribs in a washed out bank | Gravel | Spinosaurus, Deinosuchus, Parasaurolophus, Quetzalcoatlus, Geiseltaliellus, Diplocaulus, Beelzebufo, Arthropleura, Meganeura, Cephalaspis, Eurypterus |
| Snow lands | A mammoth in the ice, one tusk broken | Gravel | Mammoth, Smilodon, Megaloceros |
| Mountains, stony shores | A spine or a wing over a crack in the rock | Gravel | Pteranodon, Argentavis, Ankylosaurus, Myotragus, Nuralagus |
| Oceans | A giant jaw with teeth | Gravel, sand in warm seas | Megalodon, Mosasaurus, Ichthyosaurus, Archelon, Elasmosaurus, Dunkleosteus, Leptolepis, Walliserops, Dactylioceras, Passaloteuthis, Anomalocaris, Opabinia, Stethacanthus, Macropoma, Keichousaurus |
| Caves | A small skull with amber and webs | Gravel | Chimerarachne, Pulmonoscorpius |
| Bone desert | The giant skeletons that are there already | Sand | **All of them** |

### How often

- The next site is about 480 blocks away, in caves about 670. That is as rare as [nests](SPAWNING.md#in-the-world).
- **The bone desert has no sites of its own.** Its giant skeletons stand about 110 blocks apart, each with up to 6 blocks of suspicious sand (`SkeletonFeature`). With a chance of 1 in 10 per block, about every third skeleton has a fossil. That is roughly 7 times as many as elsewhere.
- **New sites only appear in new land,** not where somebody has already been. The skeletons in the bone desert work at once, also those that stand there already, as long as nobody has brushed their sand.

### How it works

Built, in the package `fossil`. How players find them is in the [README](../README.md#fossils).

- **`world/dig_sites.py` in the tools folder writes all the data:** the structures with their biome tags, the loot tables and the models of the items. It takes everybody who has a skeleton. In which land a species is common is one word in `LANDS`.
- **A structure like the nests** (`DigSiteStructure`), one file for each `DigLand`. It looks for its place with `NestSpot`. Biome tags decide where, also those that other mods use. A biome that fits two lands belongs to the first one in `DigLand`.
- **Not next to a nest:** a site keeps away from every point of the grid of the nests, because nobody knows yet whether there will be one. Giant trees, volcanoes, pools and skeletons keep away from both (`Landmark.isNear`).
- **`DigPlan` works out everything from the place alone**, because the game builds a site chunk by chunk. The bones follow the slope, and each column of the ground is dug or filled from where it was. The edges are noise, so nothing is a circle or a box.
- **`DigLand` says what each one looks like:** its bones, how deep it goes, what the ground turns into, and where there may be something to brush.
- **One clear thing per site**, which one recognizes at once, and at least two versions of it, mirrored and tilted by chance. Bones are curves (`DigPlan.bend`). Every step in them is a stair of smooth quartz, because that has the color of bone blocks, and their round ends then only show where a bone really ends. Walls have no such color.
- **`dig_preview/preview.py` in the tools folder draws them without a game** in about a minute, on flat or sloping ground. Try a new shape there first.
- Suspicious sand and gravel fall and break when nothing is below them, and what is inside is lost. So a site always puts something solid under them.
- One loot table for each land (`archaeology/fossil_<land>`) for the block that always has a fossil, `archaeology/dig_site` for the others, and `archaeology/fossil` with all species. Data packs can change them.
- **The game rolls the loot when somebody starts brushing.** So sites that exist already have a new species from the moment it joins the tables.
- **The fossils have no list either:** `ModItems` makes one for each species in `ModEntityTypes.dinosaurs()`.
- `HitTest_fossils.java` tests them, `HitTest_fossils_old.java` an old world, and `ClientShow_fossils.java` makes pictures.

## Later

- **The main entrance:** two big doors that swing, like the gate in Jurassic Park, with torches and a sign on top. An idea, not decided.
- **Visitors:** villagers come to look and pay emeralds, more for rare species, colors and good pens.
- **Small flyers** leave a pen that is open on top. Until there is an aviary, birds and butterflies need glass above them. Tame insects stay around their place anyway.
- **Aviary** with a net as a roof. `FlyGoal` takes the highest block as the ground, so it would see the net as the ground.
- Catching wild ones with tranquilizer arrows, only for the zoo.

## Order

1. Fence, gate, lamps, warning signs and clear glass. **Done**
2. Paddock station with the four problems above, and the trough. **Done**
3. Skeleton stand with the embalmed look, for all species at once. **Done**
4. Skeletons. **Done**
5. Fossils and dig sites. **Done**
6. Aquarium glass and a tank for the Megalodon. **Glass and living in a tank done**
7. Aviary and visitors
