# Progression

**Status:** planned with the owner. The [work antenna](#work-antenna) works, with the Parasaurolophus, the Compsognathus and the Mammoth as helpers, tame dinosaurs leave their [remains](#remains-and-cloning), and players lead a [herd](../README.md#your-herd). Young mammals are tamed by [hand feeding](#hand-feeding). Nothing else is built yet.

From the first night to the Great Hunt: which dinosaur a player gets when, what it is good for, and what all the breeding is for. **Every dinosaur should help to get the next one.**

## Decided by the owner

- Five stages, see below. New animals are chosen to fill them.
- Helpers do simple work from early on: gathering, farming, mining.
- Mammals are tamed by [hand feeding](#hand-feeding), but only the young ones. Dinosaurs come from [eggs](EGGS.md).
- Doedicurus is almost as high as a player, and the first miner. The Ankylosaurus comes later, because he even beats a Tyrannosaurus.
- The endgame is [the Great Hunt](#the-great-hunt): waves of real animals instead of fantasy bosses. You have to breed and raise dinosaurs to survive it.
- Hunts take place in an arena in a dimension of its own, so nobody can build, dig or cheat.
- Tame dinosaurs can die for good there. A [cloning machine](#remains-and-cloning) brings them back as babies.
- The helpers start with the Parasaurolophus.
- One [screen to choose dinosaurs](#choosing-dinosaurs) for everything that needs some: the antenna and the herd station now, the altar later.
- **No points to spend and no level for the player.** Whoever has the materials can build it.
- Every player has a [compendium](COMPENDIUM.md), first a book, later a computer, with a page for each animal, goals, trophies and his own pictures.
- A camera, and a hologram of a dinosaur, see [there](COMPENDIUM.md#camera).
- [Amber](COMPENDIUM.md#amber) is the special material of the mod.
- Dinosaurs have [levels and stats](STATS.md) like in ARK. Wild ones have a level from 1 to 100, tame ones gain more, and a mutation gives a level.
- Enough species for now. Next is what ties them together.
- A herd has 12 points: small ones cost 1, medium ones 2, giants 3. Only those in a herd teleport to their owner, when they are lost. All others are told together to stay, follow, wander or attack, see [everyone else](../README.md#everyone-else).

Everything with a number below is a first value, to tune by playing. What is not in this list is a suggestion.

## Stages

Nothing is locked. Whoever dares to rob a Tyrannosaurus on the first day may try. The danger of the nest and the price of the saddle make the order.

| Stage | Materials | Goal | Helpers | Animals |
|---|---|---|---|---|
| 1. Survivor | Wood, stone, copper | Stay alive, find the first nest | Adalatherium: seeds and small fields. Castorocauda: waters crops | Remade farm animals |
| 2. Egg thief | Iron, tranquilizer arrows | Steal a first egg and hatch it at a campfire | Doedicurus: stone. Dung beetle: fertilizer | Parasaurolophus, Utahraptor, Compsognathus: picks things up |
| 3. Rider | First saddle, thermometer | Ride, travel, steal from guarded nests | Parasaurolophus: berries and seeds | Pteranodon, Pachycephalosaurus: knocks out without arrows, Triceratops, Stegosaurus, Chimerarachne, Pulmonoscorpius, Smilodon, Megaloceros, Ichthyosaurus: the first mount for the sea, Archelon: a slow one with a chest, from eggs nobody guards in the morning |
| 4. Rancher | Diamonds, redstone incubator | Raise the giants, start breeding | Ankylosaurus: ore. Mammoth: wood | Ankylosaurus, Spinosaurus, Allosaurus, Argentavis, Mammoth, Deinosuchus, Elasmosaurus: a ship that swims, Dunkleosteus: its egg hatches under water |
| 5. Master | Nether, smart incubator, cloning machine | Breed for stats and colors, win the Great Hunt | | Tyrannosaurus, Megalodon, Mosasaurus, Brachiosaurus: a base that walks. Quetzalcoatlus: flies your dinosaurs over the sea |

- Strong and slow is a puzzle of its own: nobody beats an Ankylosaurus early, but everybody can outrun him with his egg.
- Every stage ends with a small Hunt as a test.

## Work antenna

An antenna that a player sticks onto a container. His dinosaurs work around it and bring everything there.

### For the player

- **Placing:** sneak and right-click the top or any side of a container. It works with chests, barrels, hoppers and everything from other mods that takes items from pipes. When the container goes, the antenna drops.
- **Sending them to work:** right-click the antenna and choose, see [below](#choosing-dinosaurs). It has 4 places.
- **Who works:** the [Parasaurolophus](#parasaurolophus) gathers, the [Compsognathus](../README.md#little-thieves) picks up what lies around the [Mammoth](../README.md#mammoths) brings wood, and the [Doedicurus](../README.md#the-first-miner) stone and coal.
- **Its light:** green when somebody works, yellow when nobody does, red when the container is full.
- **Price:** 3 copper ingots and a smooth stone slab, so that it already fits stage 1.
- **The screen** also says what everybody is doing, for example when the container is full or there is no way to it.

### For the dinosaur

- It works up to 24 blocks away from the antenna, only on ground it can walk to.
- What it finds goes into a bag of its own, apart from the inventory that belongs to its owner. With 16 items, or after 5 minutes, it walks to the container and empties it there. When it is sent away, the rest goes into its inventory.
- It empties its bag through a thin wall when there is no way in, but not from further away than 6 blocks.
- It eats from what it carries when it is hungry, so it feeds itself.
- It runs from hunters and defends itself like always, and goes back to work afterwards. It does not join the fights of its owner. Newborns do not work.
- Told to stay, ridden or knocked out it pauses.
- It only works while it is loaded, like growing and hatching. Nothing is added up later.

### Parasaurolophus

- He walks to a patch of grass, digs with his bill (the `graze` animation) and finds something: mostly sweet berries, often seeds, seldom pumpkin or melon seeds.
- He also picks ripe berry bushes and leaves them standing, unless the game rule `mobGriefing` is off. Thorns do not hurt dinosaurs.
- About one find every 40 seconds, so roughly 90 per hour. He eats some of it, so measured over an hour about 75 arrived. More than wandering around, less than a real farm.
- Digging does not hurt the grass, or the land around a base would turn into dirt. Every patch needs 10 minutes until there is something in it again, so more dinosaurs need more land.

### How to build it

- One goal for all jobs: look for work, walk there, do it, carry it home. A species only says **what** it works on, with which animation, and which loot table it uses. Then Doedicurus and the others are a few lines each.
- The finds are loot tables in `data/dinomod/loot_table/gameplay/`, so data packs can change them.
- The dinosaur remembers its antenna, and the antenna who is registered. When they disagree, for example after one of them was not loaded, the antenna is right.
- **Containers of other mods:** vanilla's `Container` is not enough. Fabric has `ItemStorage.SIDED` and NeoForge `Capabilities.ItemHandler.BLOCK`. That is the first code that has to differ between the loaders, so keep it to one small method: put this in there, and return what does not fit.
- `GrazeGoal` already knows how to reach the ground with the mouth. Share that part instead of copying it.
- `work.speed` in the [config](../README.md) changes how often they find something.
- **A new helper:** `withJob(...)` behind its species and a `WorkGoal` in its goals, a block tag `<species>_digs` and a loot table `gameplay/digging/<species>`. Mining is a `Mine` in the species. Whatever is none of digging, collecting, felling and mining is a `Chore` of its own.
- **What it carries in sight:** `Job.haul` shows the first item of its bag on the model (`Haul`), like the logs on the tusks of a Mammoth, and plays `load`, `haul` and `unload` for it.

## Choosing dinosaurs

One screen for everything that needs dinosaurs, after a sketch of the owner:

1. **Info panel** at the top. The antenna shows its light, what the job is and how full the container is. The altar will show the Hunt, the offering and the points.
2. **Registered dinosaurs** in the middle, one place for each. Click one to send it away again.
3. **List of your dinosaurs** at the bottom, to scroll. Click one to register it.

- Every entry shows a small picture in its own colors, name, sex, health and how far away it is.
- **The list has your tame dinosaurs within 48 blocks.** Those further away are not loaded, so the game does not know how they are, and they would have to walk there anyway.
- The ones that do not fit stay in the list in grey, with the reason: too young, does not know this job, works somewhere else, knocked out.
- Every dinosaur is registered in one place at a time. Registering it somewhere else asks first.
- **Teammates:** at an antenna they can also register and send away each other's dinosaurs, so anybody can rearrange the workers. In a Hunt everybody only registers his own. For now a team is a vanilla one, see `/team`. Mods such as FTB Teams can be added in `Party`.
- A place remembers name, species and colors, so it still shows a dinosaur that is not loaded. When it dies or changes its owner the place gets free, and when the block goes, everybody is.

What the block decides is in `RosterHost`: how many places there are, who fits, who may move whom, and what the info panel says. Everything else is shared: `RosterMenu` and `RosterScreen`. The altar needs points instead of places, which is not built yet.

## Hand feeding

For mammals and other small animals that lay no eggs. **Built** (`HandFeeding`), for the Smilodon, the Mammoth, the Megaloceros, the Doedicurus, the Ichthyosaurus, the Elasmosaurus, the Megalodon and the Mosasaurus. How it works for the player is in the [README](../README.md#feeding-by-hand).

Decided by the owner:

- Grown mammals can never be tamed, only the wild young, and only while no awake grown one of its kind is close. Dead, asleep or lured away all count.
- It has to be less than half grown when it starts. Once it has eaten from a hand it does not outgrow the chance, as long as it still trusts somebody.
- Its favorite food raises its **trust**. Then it chews for about 2 minutes before it takes more.
- Come slowly. Running scares it away, and hitting it costs trust.
- The Ichthyosaurus is the exception and easy to win: his young ones eat from a hand while the grown ones watch, and only chew for 12 seconds. The mother of an Elasmosaurus guards hers like on land, and warns first.
- Trust fades slowly when nobody comes for a day. It belongs to whoever fed it the most.

For the next mammal, first values:

- The Smilodon needs 5 meals, the Megaloceros 6, the Mammoth 8, the Doedicurus 10, the Ichthyosaurus 5, the Elasmosaurus 8 and the Megalodon and the Mosasaurus 12. That, the pause, what one costs in a herd and how its young whimper are in its `Mammal`.
- In its goals it needs the `LostGoal`, and in the water the `SwimForFoodGoal` as well. In its class `social` has to be true, or its parents are nobody to it.
- Its spawn rule says how many young come with a pair, see [SPAWNING.md](SPAWNING.md#who-lives-where). Nothing but a young one ever makes a tame one, so do not make them too rare.
- Its `Mammal` ends with a `Gestation`: how many minutes a mother carries her young, and how often there are two.
- Megalodons and Mosasaurus are no mammals and lay no eggs either. Their [pups](../README.md#pups-at-the-coast) are fed by hand, 12 meals, and their mother comes back again and again. Tame ones [bear their pups alive](../README.md#pregnancy).

## New helpers

Apart from the remade farm animals, these are the only ones in the [stages](#stages) without a model. The next models, in this order:

| Animal | Size | Job |
|---|---|---|
| Adalatherium | 2.1 blocks | Digs up seeds, harvests and replants small fields |
| Castorocauda | 2.3 blocks | Swims, then shakes its wet fur over the crops, and they grow faster |
| Dung beetle | 1 block | Makes fertilizer |

Helpers stay slower than a player who does it himself, or a farm built with redstone. They save walking, not playing.

## Remains and cloning

- **Built:** when a tame dinosaur dies, it leaves its **remains**, a small pile of bones with its species, colors, sex, name, the bonus from its egg and the [points it was born with](STATS.md), see `Remains`.
  - Small ones leave it at once. The body of a big one has to go first: cut up, eaten or rotted. The owner gets a message with the place.
  - Sneak and right-click picks it up, and players can put it down anywhere, for example in a graveyard.
  - Explosions, fire and pistons do nothing to it, and as an item it never disappears. Breaking the pile in creative mode or dropping the item into the void does destroy it, like any other item, and other players can take it. It falls onto the ground below, or lands up to 6 blocks beside it when that place is taken, but never in a cave under that ground. Without any, as in the void or in the middle of a lava lake, its owner gets it, and when he is not there it waits at the spawn point of the world.
- The **cloning machine** is a big glass tank full of liquid, like the one Mewtwo comes from. The baby floats inside and grows until the tank opens.
- It comes out as a **baby** and has to grow up again. So death costs time, but not the bloodline.
- One set of remains makes one baby, so nobody can copy his best dinosaur.
- Until then they can stand in a museum, see the [skeleton stand](ZOO.md#skeleton-stand).
- It costs a lot of power and material, and belongs to the end of stage 4.

## The Great Hunt

The endgame, and the reason to breed. An altar at home opens the way to an arena, where the animals come in waves.

### How it goes

Decided by the owner, except where it says suggestion.

1. Players place an **altar** at home, put an offering on it and [choose their dinosaurs](#choosing-dinosaurs). Each one costs **points**. Suggestion: 12 per Hunt, 3 for a Tyrannosaurus, 1 for a Utahraptor, the same points as for [spawning](SPAWNING.md#how-many).
2. Players and dinosaurs appear at a **second altar in the middle of the arena**.
3. The animals come from all sides and go for that altar. Whoever hurts them becomes their target, player or dinosaur. So a strong team protects the altar by fighting, not by standing around.
4. **It is lost when the altar breaks or the player dies.** Then the wild ones disappear, and the dinosaurs that are still alive go back to the altar at home. The player comes back into the empty arena once, to collect the remains, and leaves through the altar. The offering is gone.
5. When it is won, the altar gives the reward, and everybody goes home.

- What dies stays dead, and leaves its [remains](#remains-and-cloning).
- Wild ones leave no loot and no carcass, or this would be the best farm in the game.
- **Nobody comes in by another way.** [Pods](PODS.md), buckets, nets and eggs do nothing in the arena, or the points would mean nothing.
- **The nether star comes from the Hunts,** and the terminal for pods needs one. For that the Wither can no longer be built. Suggestion: only from the day the Hunts are there, because of the beacon, and with a setting for modpacks that need him.

### The arena

- One empty dimension with a place for every group, 1000 blocks apart, like in the owner's mod Dungeonal Dimensions. Several groups can hunt at the same time.
- Unlike there, places are **used again**, because nothing in them can be damaged. So the world does not grow with every Hunt.
- Nobody can break, place, burn or flood anything. Our own dinosaurs break no trees there either.
- About 150 blocks wide, with an invisible ceiling, so nobody flies away.
- Normal rules, not those of the Nether, where water evaporates.
- Everybody returns to where he came from. That has to be saved, and so do the wave and who is still alive. After a restart it goes on, and when nobody comes back for 5 minutes it is lost.
- The first arenas are simple ones to test with. Better ones can come later, one for each kind.

### Kinds

The offering decides who comes. Most trophies have no other use yet, see [LOOT.md](LOOT.md).

| Hunt | Offering | Who comes | Possible |
|---|---|---|---|
| Predators | Teeth, sickle claw | Utahraptors, then Tyrannosaurus | Now |
| Herbivores | Horns, tail club | A stampede that does not run away this time | Now |
| Mammals | Saber teeth, tusks, antlers | Mammoths, Smilodons, Megaloceros and others | Now |
| Insects | Stinger, silk | Swarms, out of the ground | Needs more than the Chimerarachne and the Pulmonoscorpius |
| Mixed | One of each | Everybody. The finale | Last |

- Three sizes each: small for stage 2 and 3, medium for stage 4, large for bred dinosaurs only.
- Many small ones and a few giants per wave, with a theme for each wave.
- The last one is an **alpha**: a real species, but bigger, scarred and in a rare color.
- Rewards: colors that do not appear in the wild, decorations for saddles, parts for the smart incubator and the cloning machine.

### Risk

**Many giants at once are expensive.** One costs far more than a cow. Measure 5, 10 and 20 of them fighting before planning the waves, and never let the next wave come before most of the last one is gone.

## What to play for

There is no end, but there are three big goals, for three kinds of players:

1. **Win the Great Hunt:** the last one is an alpha.
2. **Breed a line** that is stronger than anything in the wild, in colors nobody else has, see [STATS.md](STATS.md#breeding).
3. **Fill the compendium,** the museum and the [zoo](ZOO.md), later with visitors.

A Hunt at sea is a suggestion, now that the Mosasaurus, the new Megalodon and the others live there. It needs an arena full of water.

## Order

What comes next is in the [roadmap](ROADMAP.md).

1. Work antenna with the Parasaurolophus. **Done**
2. Nests in the world, parents and the theft, in a session of their own, see [SPAWNING.md](SPAWNING.md)
3. Hand feeding: **done**. Then Doedicurus and the other small helpers
4. Remains and the herd. **Done**
5. [Breeding](TAMING.md#breeding-and-mutations) with colors and mutations. **Done**
6. [Levels and stats](STATS.md). **Done**
7. The [compendium](COMPENDIUM.md) as a book, [amber](COMPENDIUM.md#amber), the camera, the skulls of metal, the hologram and the computer: **done**
8. Better [setups for eggs](EGGS.md#setups)
9. Cloning machine
10. Measure how many giants the game can take in one fight, then a first Hunt with predators. Then the others

## Open

- What powers the incubators and the cloning machine: fuel, redstone or something of our own.
- Hunts for several players: more animals come for more players, and everybody registers his own dinosaurs, that is decided. Open is whether it is lost with the first death or the last, and whether they share the points. Suggestion: the last, and everybody has points of his own.
